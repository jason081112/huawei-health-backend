package io.github.jason081112.wristdecode.core.ingest

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.jason081112.wristdecode.core.model.CanonicalJson
import io.github.jason081112.wristdecode.core.model.Conflict
import io.github.jason081112.wristdecode.core.model.FormatProfile
import io.github.jason081112.wristdecode.core.model.FormatProfileDetector
import io.github.jason081112.wristdecode.core.model.Granularity
import io.github.jason081112.wristdecode.core.model.Identity
import io.github.jason081112.wristdecode.core.model.MetricRegistry
import io.github.jason081112.wristdecode.core.model.NormalizedEvent
import io.github.jason081112.wristdecode.core.model.PpgEvent
import io.github.jason081112.wristdecode.core.model.PpgEvidence
import io.github.jason081112.wristdecode.core.model.PpgMeasure
import io.github.jason081112.wristdecode.core.model.PpgResult
import io.github.jason081112.wristdecode.core.model.PpgSource
import io.github.jason081112.wristdecode.core.model.RawRecord
import io.github.jason081112.wristdecode.core.model.SamplePoint

/** 去重/导入结果。 */
data class IngestResult(
    val events: List<NormalizedEvent>,
    val conflicts: List<Conflict>,
    val unknown: List<RawRecord>,
    val sightingsAdded: Int,
)

/**
 * 5 步去重决策树 + 事件归一化。
 *
 * 规则（金标准，测试固定）：
 * 1) 同 payload_hash → 同一事件，追加 record_sighting(sourceObservationId)；
 * 2) payload 不同但 (canonicalMetric, recordId, startTime) 相同且仅 key 名/值形态差异（别名形态）→ 别名副本，不新建事件；
 * 3) 同定位但数值不同（真冲突）→ conflict_queue，两条都保留；
 * 4) 同 recordId 不同 startTime → 独立事件；
 * 5) 不匹配 → 新建事件。
 *
 * eventUuid 仅由 (canonicalMetric, recordId, startTime, granularity) 决定 → 幂等。
 */
object RecordNormalizer {

    /** recordKey 定位键。 */
    private fun locateKey(e: NormalizedEvent): String =
        "${e.canonicalMetric}|${e.recordId}|${e.startTime}|${e.granularity}"

    fun normalize(records: List<RawRecord>): IngestResult {
        // 先按 (type→recordId 集合) 发现别名
        val typeToIds = records.groupBy { it.type }
            .mapValues { (_, rs) -> rs.map { it.recordId }.toSet() }
        val aliasMap = MetricRegistry.resolveAliases(typeToIds)

        val events = LinkedHashMap<String, NormalizedEvent>()
        val conflicts = mutableListOf<Conflict>()
        val unknown = mutableListOf<RawRecord>()
        var sightings = 0

        for (r in records) {
            val profile = r.formatProfile
            if (profile == FormatProfile.UNKNOWN) {
                unknown.add(r)
                continue
            }
            val canonicalType = aliasMap[r.type] ?: r.type
            val gran = MetricRegistry.granularityFor(canonicalType, profile)
            val samples = if (gran == Granularity.SAMPLE) extractSamples(r) else emptyList()
            val blobInfo = if (gran == Granularity.BLOB) extractBlob(r) else null

            val candidate = NormalizedEvent(
                eventUuid = Identity.eventUuid(canonicalType.toString(), r.recordId, r.startTime, gran.name),
                canonicalMetric = canonicalType,
                recordId = r.recordId,
                startTime = r.startTime,
                granularity = gran,
                formatProfile = profile,
                payloadHash = r.payloadHash,
                canonicalJson = r.canonicalJson,
                keys = r.keys,
                samples = samples,
                sourceObservationId = r.sourceObservationId,
                detailDecoded = blobInfo?.first ?: false,
                detailEncoding = blobInfo?.second,
                detailSha256 = blobInfo?.third,
                summaryFields = blobInfo?.fourth ?: emptyMap(),
            )

            val existing = events[candidate.eventUuid]
            if (existing != null) {
                // 规则 1：同 payload_hash → 同一事件，追加 sighting
                if (existing.payloadHash == candidate.payloadHash) {
                    existing.sightings.add(candidate.sourceObservationId)
                    sightings++
                } else {
                    // 规则 3：同定位数值不同（真冲突）→ conflict_queue 两条都保留
                    conflicts.add(Conflict(candidate.canonicalMetric, candidate.recordId, candidate.startTime,
                        listOf(existing, candidate)))
                }
                continue
            }

            // 规则 2 / 别名：同 recordId 跨 type 的非 canonical 类型
            if (canonicalType != r.type) {
                // 别名事件不新建 canonical；若 canonical 事件已存在则追加 sighting，否则标记为 alias-duplicate 独立保留
                val canonicalRecord = records.firstOrNull { it.type == canonicalType && it.recordId == r.recordId }
                if (canonicalRecord != null) {
                    val canonUuid = Identity.eventUuid(canonicalType.toString(), r.recordId, r.startTime, gran.name)
                    val canon = events[canonUuid]
                    if (canon != null) {
                        canon.sightings.add(r.sourceObservationId)
                        sightings++
                        continue
                    }
                }
            }
            events[candidate.eventUuid] =
                if (canonicalType != r.type) candidate.copy(isAliasDuplicate = true) else candidate
        }

        return IngestResult(events.values.toList(), conflicts, unknown, sightings)
    }

    /** SAMPLE 粒度：从 samplePoints 提取 (recordId, key) 原子单位。 */
    internal fun extractSamples(r: RawRecord): List<SamplePoint> {
        val sp = r.raw.getAsJsonArray("samplePoints") ?: return emptyList()
        return sp.mapNotNull { el ->
            val o = el.asJsonObject
            val key = o.get("key")?.asString ?: return@mapNotNull null
            SamplePoint(
                recordId = r.recordId,
                key = key,
                value = o.get("value")?.let { if (it.isJsonPrimitive) it.asString else it.toString() },
                timestamp = o.get("time")?.asString ?: o.get("timestamp")?.asString,
            )
        }
    }

    /** BLOB 粒度：detailData(hex 未解码) + summaryData 可读字段。 */
    internal fun extractBlob(r: RawRecord): Quadruple<Boolean, String, String, Map<String, String>>? {
        val detail = r.raw.get("detailData")?.asString ?: return null
        val summary = r.raw.getAsJsonObject("summaryRaw") ?: r.raw.getAsJsonObject("summaryData")
        val fields = summary?.entrySet()?.associate { (k, v) ->
            k to (if (v.isJsonPrimitive) v.asString else v.toString())
        } ?: emptyMap()
        return Quadruple(false, "hex", CanonicalJson.sha256Hex(detail), fields)
    }

    data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    /** 从 JSON 数组文本解析出 RawRecord 列表（M2 金标准入口）。 */
    fun fromJsonArray(
        json: String,
        zipSha256: String,
        memberPath: String,
    ): List<RawRecord> {
        val arr = JsonParser.parseString(json).asJsonArray
        return arr.mapIndexed { idx, el ->
            val o = el.asJsonObject
            val canonical = CanonicalJson.canonicalize(el.toString())
            val type = o.get("type")?.asInt
            RawRecord(
                type = type ?: -1,
                recordId = o.get("recordId")?.asString ?: o.get("record_id")?.asString ?: "",
                startTime = o.get("startTime")?.asString ?: o.get("start_time")?.asString ?: "",
                endTime = o.get("endTime")?.asString,
                deviceCode = o.get("deviceCode")?.asString,
                appType = o.get("appType")?.asString,
                timeZone = o.get("timeZone")?.asString,
                payloadHash = CanonicalJson.sha256Hex(canonical),
                canonicalJson = canonical,
                keys = keysOf(o),
                formatProfile = FormatProfileDetector.detect(o, type),
                sourceObservationId = Identity.sourceObservationId(zipSha256, memberPath, idx),
                memberPath = memberPath,
                recordIndex = idx,
                raw = o,
            )
        }
    }

    private fun keysOf(o: JsonObject): List<String> = o.keySet().toList()

    /** PPG 四维模型：从 500007 事件构造。 */
    fun buildPpgEvent(
        event: NormalizedEvent,
        officialTextResolver: (Int) -> String,
        classificationResolver: (Int) -> String,
        sourceFile: String?,
    ): PpgEvent? {
        if (event.canonicalMetric != 500007) return null
        // 500007 的 value 取 samplePoints[0].value 解析 measureType/ppgIrregularHeartbeat/saveTime
        val raw = event.canonicalJson.let { JsonParser.parseString(it).asJsonObject }
        val sp = raw.getAsJsonArray("samplePoints")?.firstOrNull()?.asJsonObject
        val value = sp?.get("value")?.asString?.let { JsonParser.parseString(it).asJsonObject }
        val result = value?.get("ppgIrregularHeartbeat")?.asInt ?: return null
        val measureType = value?.get("measureType")?.asInt ?: 0
        val saveTime = value?.get("saveTime")?.asString
        return PpgEvent(
            result = PpgResult(result, officialTextResolver(result), classificationResolver(result)),
            measure = PpgMeasure(measureType, if (measureType == 0) "自动测量" else "主动测量"),
            source = PpgSource(
                deviceCode = event.canonicalJson.let { raw.get("deviceCode")?.asString },
                appType = raw.get("appType")?.asString,
                timeZone = raw.get("timeZone")?.asString,
                startTime = event.startTime,
                saveTime = saveTime,
                sourceFile = sourceFile,
                sourceObservationId = event.sourceObservationId,
            ),
            evidence = PpgEvidence(),
        )
    }
}
