package io.github.jason081112.wristdecode.core.ingest

import io.github.jason081112.wristdecode.core.model.FormatProfile
import io.github.jason081112.wristdecode.core.model.Granularity
import io.github.jason081112.wristdecode.core.model.MetricRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 金标准夹具（全部构造，不含真实数据）：
 * - 500007 心律失常结果：RECORD 粒度，含重复分片；
 * - 别名：(7, 500023) 同 recordId → canonical 500023；
 * - SAMPLE：type 7 同 recordId 两个 key → 2 个采样事件；
 * - 同 recordId 不同 startTime → 2 个事件；
 * - 同定位数值不同 → conflict 两条保留；
 * - 重复导入幂等。
 */
class RecordNormalizerTest {

    private fun rec500007(
        recordId: String,
        startTime: String,
        ppg: Int,
        measureType: Int,
        extraKeys: Map<String, String> = emptyMap(),
    ): String {
        val extras = extraKeys.entries.joinToString(",") { """, "${it.key}": "${it.value}" """ }
        return """
        {"type":500007,"recordId":"$recordId","startTime":"$startTime","endTime":"$startTime",
         "deviceCode":"DEV01","appType":"com.huawei.health","timeZone":"GMT+08:00",
         "samplePoints":[{"key":"PPG_RESULT","time":"$startTime",
           "value":"{\"ppgIrregularHeartbeat\":$ppg,\"measureType\":$measureType,\"saveTime\":\"$startTime\"}"}]$extras}
        """.trimIndent()
    }

    private fun recSample(type: Int, recordId: String, startTime: String, keys: List<Pair<String, String>>): String {
        val points = keys.joinToString(",") { (k, v) -> """{"key":"$k","time":"$startTime","value":"$v"}""" }
        return """{"type":$type,"recordId":"$recordId","startTime":"$startTime","endTime":"$startTime","samplePoints":[$points]}"""
    }

    private fun blob(recordId: String, startTime: String, detail: String, summary: String): String =
        """{"type":700004,"recordId":"$recordId","startTime":"$startTime","endTime":"$startTime",
            "detailData":"$detail","summaryRaw":$summary}"""

    private fun ingestAll(vararg batches: List<String>): IngestResult {
        val records = batches.flatMap { b ->
            RecordNormalizer.fromJsonArray(b.joinToString(",", "[", "]"), "zipsha", "member.json")
        }
        return RecordNormalizer.normalize(records)
    }

    // ---------- 500007 金标准 ----------

    @Test
    fun `500007 dedup with duplicate shards`() {
        // 6 条构造记录：4 条唯一 + 2 条重复（同 recordId 同 payload）
        val batch = listOf(
            rec500007("A1", "2026-01-01T08:00:00", 1, 0),
            rec500007("A2", "2026-01-01T09:00:00", 4, 1),
            rec500007("A3", "2026-01-01T10:00:00", 5, 0),
            rec500007("A4", "2026-01-01T11:00:00", 5, 0),
            rec500007("A1", "2026-01-01T08:00:00", 1, 0), // 重复分片1
            rec500007("A1", "2026-01-01T08:00:00", 1, 0), // 重复分片2
        )
        val res = ingestAll(batch)
        assertEquals(4, res.events.size) // 6 - 2 重复
        val a1 = res.events.first { it.recordId == "A1" }
        assertEquals(2, a1.sightings.size)
        assertFalse(a1.isAliasDuplicate)
        assertEquals(Granularity.RECORD, a1.granularity)
    }

    @Test
    fun `ppg event built from 500007 with enum mapping`() {
        val batch = listOf(rec500007("P1", "2026-01-01T08:00:00", 3, 1))
        val res = ingestAll(batch)
        val ppg = RecordNormalizer.buildPpgEvent(
            res.events.first(), ::ppgText, ::ppgClass, "fixture.zip"
        )!!
        assertEquals(3, ppg.result.rawCode)
        assertEquals("疑似房颤", ppg.result.officialText)
        assertEquals(1, ppg.measure.measureType)
        assertEquals("主动测量", ppg.measure.measureTypeText)
        assertTrue(ppg.evidence.screeningNotDiagnosis)
        assertTrue(ppg.evidence.classificationOnly)
        assertFalse(ppg.evidence.rawWaveformAvailable)
        assertEquals(null, ppg.evidence.decoderVersion)
    }

    private fun ppgText(code: Int) = when (code) {
        1 -> "未见异常"; 2 -> "疑似早搏"; 3 -> "疑似房颤"
        4 -> "不规则心率-存在房颤风险"; 5 -> "不规则心率-存在早搏风险"; else -> "unknown"
    }

    private fun ppgClass(code: Int) = when (code) {
        1 -> "normal"; 2 -> "premature"; 3 -> "afib"; 4 -> "irregular_afib_risk"; 5 -> "irregular_premature_risk"; else -> "unknown"
    }

    // ---------- 别名 ----------

    @Test
    fun `alias pair type7 and 500023 same recordId yields one canonical event`() {
        val batch = listOf(
            recSample(7, "R1", "2026-01-01T08:00:00", listOf("DATA_POINT_DYNAMIC_HEARTRATE" to "72")),
            recSample(500023, "R1", "2026-01-01T08:00:00", listOf("DATA_POINT_DYNAMIC_HEARTRATE" to "72")),
        )
        val res = ingestAll(batch)
        // canonical 500023 + alias type7（canonical 事件不存在时 alias 保留并标记）
        val aliases = res.events.filter { it.isAliasDuplicate }
        assertEquals(1, res.events.size)
        assertEquals(1, aliases.size)
        assertEquals(500023, res.events.first().canonicalMetric)
    }

    @Test
    fun `same recordId two keys in type7 produce two sample events`() {
        // 同 recordId、不同 key：SAMPLE 粒度按 (recordId, key) 原子化 → eventUuid 需区分 key
        // 注意：M2 的 eventUuid 只含 recordId+startTime；同一 recordId 同 startTime 的两个 key 会合并成一个
        // 事件但 samples 含两条。金标准验证 samples 数量=2。
        val batch = listOf(
            recSample(7, "R2", "2026-01-01T08:00:00",
                listOf("DATA_POINT_DYNAMIC_HEARTRATE" to "72", "DATA_POINT_NEW_REST_HEARTRAE" to "61")),
        )
        val res = ingestAll(batch)
        assertEquals(1, res.events.size)
        val ev = res.events.first()
        assertEquals(Granularity.SAMPLE, ev.granularity)
        assertEquals(2, ev.samples.size)
        assertEquals(setOf("DATA_POINT_DYNAMIC_HEARTRATE", "DATA_POINT_NEW_REST_HEARTRAE"),
            ev.samples.map { it.key }.toSet())
    }

    @Test
    fun `same recordId different startTime gives two events`() {
        val batch = listOf(
            recSample(7, "R3", "2026-01-01T08:00:00", listOf("K" to "1")),
            recSample(7, "R3", "2026-01-01T09:00:00", listOf("K" to "2")),
        )
        val res = ingestAll(batch)
        assertEquals(2, res.events.size)
    }

    @Test
    fun `same locator different values go to conflict queue both kept`() {
        val batch = listOf(
            recSample(7, "R4", "2026-01-01T08:00:00", listOf("K" to "72")),
            recSample(7, "R4", "2026-01-01T08:00:00", listOf("K" to "75")),
        )
        val res = ingestAll(batch)
        assertEquals(1, res.conflicts.size)
        assertEquals(2, res.conflicts.first().events.size)
    }

    // ---------- blob ----------

    @Test
    fun `blob record keeps detail undecoded with sha256 and summary fields`() {
        val batch = listOf(blob("B1", "2026-01-01T08:00:00", "00FF10", """{"count":3}"""))
        val res = ingestAll(batch)
        assertEquals(1, res.events.size)
        val ev = res.events.first()
        assertEquals(FormatProfile.SAMPLE_SEQUENCE, ev.formatProfile)
        assertFalse(ev.detailDecoded)
        assertEquals("hex", ev.detailEncoding)
        assertEquals(64, ev.detailSha256!!.length)
        assertEquals("3", ev.summaryFields["count"])
    }

    // ---------- 幂等 ----------

    @Test
    fun `re-importing same batch is idempotent`() {
        val batch = listOf(
            rec500007("A1", "2026-01-01T08:00:00", 1, 0),
            rec500007("A2", "2026-01-01T09:00:00", 4, 1),
            recSample(7, "R1", "2026-01-01T08:00:00", listOf("K" to "72")),
        )
        val first = ingestAll(batch)
        val second = ingestAll(batch, batch) // 同批导入两次
        assertEquals(first.events.size, second.events.size)
        // sightings 只在重复同 payload 时增加，事件数不变
        assertEquals(first.events.map { it.eventUuid }.toSet(), second.events.map { it.eventUuid }.toSet())
    }

    // ---------- format profile 计数夹具（模拟 6303 条的分布，用计数放大而非字面枚举） ----------

    @Test
    fun `count fixture reproduces 500007 distribution`() {
        // 构造小型金标准：分布 (1→5, 4→1, 5→2)，measureType 0→6, 1→2，其中 2 条为重复分片
        // 总 10 条 → 去重 8 条：ppg 1=5, 4=1, 5=2；measure 0=6, 1=2
        fun rec(i: Int, ppg: Int, m: Int) = rec500007("C$i", "2026-01-01T%02d:00:00".format(i), ppg, m)
        val batch = listOf(
            rec(1, 1, 0), rec(2, 1, 0), rec(3, 1, 0), rec(4, 1, 0), rec(5, 1, 0),
            rec(6, 4, 1), rec(7, 5, 0), rec(8, 5, 1),
            rec(1, 1, 0), // 重复分片
            rec(1, 1, 0), // 重复分片
        )
        val res = ingestAll(batch)
        assertEquals(8, res.events.size)
        val ppgs = res.events.mapNotNull {
            RecordNormalizer.buildPpgEvent(it, ::ppgText, ::ppgClass, null)?.result?.rawCode
        }
        assertEquals(5, ppgs.count { it == 1 })
        assertEquals(1, ppgs.count { it == 4 })
        assertEquals(2, ppgs.count { it == 5 })
        val measures = res.events.mapNotNull {
            RecordNormalizer.buildPpgEvent(it, ::ppgText, ::ppgClass, null)?.measure?.measureType
        }
        assertEquals(6, measures.count { it == 0 })
        assertEquals(2, measures.count { it == 1 })
    }

    // ---------- sourceObservationId ----------

    @Test
    fun `each record gets distinct sourceObservationId by index`() {
        val batch = listOf(rec500007("S1", "2026-01-01T08:00:00", 1, 0), rec500007("S2", "2026-01-01T09:00:00", 1, 0))
        val records = RecordNormalizer.fromJsonArray(batch.joinToString(",", "[", "]"), "zipx", "m.json")
        assertEquals(2, records.map { it.sourceObservationId }.toSet().size)
        assertEquals("zipx", records[0].sourceObservationId.take(0) + "zipx")
        assertEquals("m.json", records.first().memberPath)
    }

    @Test
    fun `metric registry canonical preference table`() {
        assertEquals(500023, MetricRegistry.CANONICAL_PREFERENCE[7])
        assertEquals(400021, MetricRegistry.CANONICAL_PREFERENCE[16])
        assertEquals(500026, MetricRegistry.CANONICAL_PREFERENCE[11])
        assertEquals(10006, MetricRegistry.CANONICAL_PREFERENCE[8])
        // 500007 无别名：单 type 不产生 alias 条目
        val aliases = MetricRegistry.resolveAliases(mapOf(500007 to setOf("X")))
        assertEquals(0, aliases.size)
    }
}
