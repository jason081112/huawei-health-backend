package io.github.jason081112.wristdecode.ingest

import android.content.Context
import android.net.Uri
import com.google.gson.JsonParser
import com.google.gson.stream.JsonReader
import io.github.jason081112.wristdecode.core.dictionary.DictionaryParser
import io.github.jason081112.wristdecode.core.model.CanonicalJson
import io.github.jason081112.wristdecode.core.model.FormatProfile
import io.github.jason081112.wristdecode.core.model.FormatProfileDetector
import io.github.jason081112.wristdecode.core.model.NormalizedEvent
import io.github.jason081112.wristdecode.core.model.RawRecord
import io.github.jason081112.wristdecode.core.model.SamplePoint
import io.github.jason081112.wristdecode.core.ingest.RecordNormalizer
import io.github.jason081112.wristdecode.data.AuditLogEntity
import io.github.jason081112.wristdecode.data.ConflictQueueEntity
import io.github.jason081112.wristdecode.data.DetailBlobEntity
import io.github.jason081112.wristdecode.data.DictionaryVersionEntity
import io.github.jason081112.wristdecode.data.EnumRegistryEntity
import io.github.jason081112.wristdecode.data.EventEntity
import io.github.jason081112.wristdecode.data.FieldRegistryEntity
import io.github.jason081112.wristdecode.data.ImportDao
import io.github.jason081112.wristdecode.data.ImportSessionEntity
import io.github.jason081112.wristdecode.data.RecordSightingEntity
import io.github.jason081112.wristdecode.data.SourceFileEntity
import io.github.jason081112.wristdecode.data.TypeRegistryEntity
import io.github.jason081112.wristdecode.data.UnknownQueueEntity
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.security.MessageDigest
import java.util.Arrays
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile

/**
 * 导入编排器（Android 侧；纯逻辑已抽到 ZoneTime/ImportMapper/MetricsScanner 便于 JVM 测试）。
 *
 * 数据流：
 *  - PREVIEW：不写任何业务表（events/raw_records/conflicts 等），只在内存统计并返回 summary；
 *  - APPLY：session 落库，分批事务写入 raw_records/record_sightings/events/detail_blobs/
 *    conflict_queue/unknown_queue/audit_log，重复 payload 只追加 sighting（幂等）。
 *
 * 别名：两遍法 —— 第一遍扫描收集 type→recordId 映射，MetricRegistry.resolveAliases 定 canonical；
 * 第二遍映射写入。500007 无别名。
 *
 * 安全：临时文件在 cacheDir/import/<sessionId>/（导入后递归删除）；密码 char[] 用后清零；不写日志。
 */
class ImportOrchestrator(
    private val context: Context,
    private val dao: ImportDao,
) {

    suspend fun import(
        uri: Uri,
        password: CharArray,
        mode: ImportMode,
        onProgress: (ImportStatus, String) -> Unit = { _, _ -> },
    ): ImportSummary = withContext(Dispatchers.IO) {
        var sessionId: Long? = null
        var extractDir: File? = null
        val startedAt = System.currentTimeMillis()
        try {
            // EXTRACT：拷到 cache 临时文件，流式算 zip SHA-256
            onProgress(ImportStatus.EXTRACT, "copying")
            val tmpZip = File(context.cacheDir, "import/incoming_${startedAt}.zip")
            tmpZip.parentFile?.mkdirs()
            val zipSha256 = context.contentResolver.openInputStream(uri)!!.use { input ->
                tmpZip.outputStream().use { out -> input.copyTo(out) }
                sha256File(tmpZip)
            }

            val zip = ZipFile(tmpZip, password)

            // MANIFEST：列出加密条目
            onProgress(ImportStatus.MANIFEST, "listing")
            val members = zip.fileHeaders
                .filter { !it.isDirectory }
                .associate { it.fileName to (it.uncompressedSize) }

            // DICT_PARSE
            onProgress(ImportStatus.DICT_PARSE, "dictionary")
            val dictHeader = members.keys.firstOrNull { it.endsWith("Health detail data-Data Field Description.xlsx") }
            var dictSha: String? = null
            var dictSheetCount = 0
            if (dictHeader != null) {
                val xlsxBytes = zip.getInputStream(zip.getFileHeader(dictHeader)).readBytes()
                dictSha = CanonicalJson.sha256Hex(xlsxBytes)
                val model = DictionaryParser.parse(xlsxBytes.inputStream())
                dictSheetCount = model.sheets.size
                if (mode == ImportMode.APPLY) {
                    val dict = DictionaryVersionEntity(dictSha, System.currentTimeMillis(), dictSheetCount, "auto")
                    val latest = dao.latestDictSha()
                    dao.insertDictionaryVersion(dict)
                    dao.insertTypeRegistry(model.typeEntries.map {
                        TypeRegistryEntity(dictSha!!, it.no, it.english, it.chinese)
                    })
                    dao.insertFieldRegistry(model.structures.flatMap { (name, sheet) ->
                        sheet.fields.map { f ->
                            FieldRegistryEntity(dictSha!!, name, f.name, f.description)
                        }
                    })
                    dao.insertEnumRegistry(model.structures.flatMap { (name, sheet) ->
                        sheet.fields.flatMap { f ->
                            f.enums.map { en ->
                                EnumRegistryEntity(dictSha!!, name, f.name, en.code, en.label)
                            }
                        }
                    })
                    if (latest != null && latest != dictSha) {
                        dao.insertDictChangeLog(
                            io.github.jason081112.wristdecode.data.DictionaryChangeLogEntity(
                                oldSha = latest, newSha = dictSha!!, summary = "dict changed", changedAt = System.currentTimeMillis(),
                            )
                        )
                    }
                }
            }

            // STAGE_LOAD：解压 json 成员到 cache（仅 health detail / sample sequence / motion path 描述目录）
            onProgress(ImportStatus.STAGE_LOAD, "extracting members")
            val dir = File(context.cacheDir, "import/session_${startedAt}/extract").also { extractDir = it }
            dir.mkdirs()
            dir.setReadable(false, false); dir.setReadable(true, true)
            val jsonHeaders = members.keys.filter { path ->
                val p = path.replace('\\', '/')
                p.endsWith(".json") && (
                    p.contains("Health detail data & description") ||
                        p.contains("Sample sequence data & description") ||
                        p.contains("Motion path detail data & description")
                    )
            }
            for (h in jsonHeaders) {
                val dest = File(dir, h.substringAfterLast('/'))
                zip.getInputStream(zip.getFileHeader(h)).use { input -> dest.outputStream().use { input.copyTo(it) } }
            }

            // 两遍法：第一遍扫描 type→recordId（仅 health detail）
            onProgress(ImportStatus.STAGE_LOAD, "scan pass 1")
            val typeToIds = HashMap<Int, MutableSet<String>>()
            var rawCount = 0
            var blobCount = 0
            for (f in dir.listFiles().orEmpty()) {
                if (f.name.startsWith("health detail data") && f.name.endsWith(".json")) {
                    val arr = JsonParser.parseReader(JsonReader(InputStreamReader(FileInputStream(f), Charsets.UTF_8))).asJsonArray
                    for (el in arr) {
                        val o = el.asJsonObject
                        val type = o.get("type")?.asInt ?: continue
                        val rid = o.get("recordId")?.asString ?: ""
                        typeToIds.getOrPut(type) { mutableSetOf() }.add(rid)
                        rawCount++
                        if (o.has("detailData")) blobCount++
                    }
                } else {
                    rawCount += countJsonArray(f)
                    blobCount++
                }
            }
            val aliasMap = io.github.jason081112.wristdecode.core.model.MetricRegistry.resolveAliases(typeToIds)

            // 第二遍：解析→映射→（APPLY 写库）
            onProgress(ImportStatus.STAGE_LOAD, "scan pass 2")
            var aliasCount = 0
            var dupCount = 0
            var conflictCount = 0
            var unknownCount = 0
            var eventCount = 0

            if (mode == ImportMode.APPLY) {
                sessionId = dao.insertSession(
                    ImportSessionEntity(
                        zipSha256 = zipSha256, dictSha256 = dictSha, formatProfile = "huawei_health",
                        status = ImportStatus.STAGE_LOAD.name, startedAt = startedAt, completedAt = null,
                        errorMessage = null, mode = mode.name,
                    )
                )
                for (h in jsonHeaders) {
                    dao.insertSourceFile(
                        SourceFileEntity(
                            sessionId = sessionId!!, path = h,
                            sha256 = sha256File(File(dir, h.substringAfterLast('/'))),
                            size = File(dir, h.substringAfterLast('/')).length(),
                        )
                    )
                }
            }

            for (f in dir.listFiles().orEmpty()) {
                val isHealthDetail = f.name.startsWith("health detail data") && f.name.endsWith(".json")
                val records: List<RawRecord> = if (isHealthDetail) {
                    val json = f.readText()
                    RecordNormalizer.fromJsonArray(json, zipSha256, f.name)
                } else {
                    // sample sequence / motion path：整条当 blob/统计
                    val arr = JsonParser.parseReader(JsonReader(InputStreamReader(FileInputStream(f), Charsets.UTF_8))).asJsonArray
                    arr.mapIndexed { idx, el ->
                        val o = el.asJsonObject
                        val canonical = CanonicalJson.canonicalize(el.toString())
                        val type = o.get("type")?.asInt ?: -1
                        RawRecord(
                            type = type,
                            recordId = o.get("recordId")?.asString ?: "",
                            startTime = o.get("startTime")?.asString ?: "",
                            endTime = null, deviceCode = null, appType = null, timeZone = null,
                            payloadHash = CanonicalJson.sha256Hex(canonical),
                            canonicalJson = canonical,
                            keys = o.keySet().toList(),
                            formatProfile = FormatProfileDetector.detect(o, type),
                            sourceObservationId = io.github.jason081112.wristdecode.core.model.Identity
                                .sourceObservationId(zipSha256, f.name, idx),
                            memberPath = f.name, recordIndex = idx, raw = o,
                        )
                    }
                }

                val result = RecordNormalizer.normalize(records)
                eventCount += result.events.size
                aliasCount += result.events.count { it.isAliasDuplicate }
                dupCount += result.sightingsAdded
                conflictCount += result.conflicts.size
                unknownCount += result.unknown.size

                if (mode == ImportMode.APPLY && sessionId != null) {
                    // raw records（payload 唯一冲突 IGNORE）
                    val rawEntities = records.map {
                        io.github.jason081112.wristdecode.data.RawRecordEntity(
                            payloadHash = it.payloadHash, zipSha256 = zipSha256, memberPath = it.memberPath,
                            recordIndex = it.recordIndex, type = it.type, recordId = it.recordId,
                            payloadJson = it.canonicalJson, sourceObservationId = it.sourceObservationId,
                            dictSha256 = dictSha, createdAt = System.currentTimeMillis(),
                        )
                    }
                    val ids = dao.insertRawRecords(rawEntities)
                    dao.insertSightings(records.mapIndexed { i, r ->
                        RecordSightingEntity(
                            sourceObservationId = r.sourceObservationId, rawId = ids[i].takeIf { it != -1L },
                            sessionId = sessionId!!, zipSha256 = zipSha256, memberPath = r.memberPath,
                            recordIndex = r.recordIndex,
                        )
                    })

                    // events
                    val events = result.events.map { ev ->
                        toEventEntity(ev, sessionId!!, dictSha, aliasMap, f.name)
                    }
                    dao.insertEvents(events)

                    // blob：health detail 内含 detailData 的记录也压缩存
                    val blobs = records.mapNotNull { r ->
                        val detail = r.raw.get("detailData")?.asString ?: return@mapNotNull null
                        val summary = r.raw.getAsJsonObject("summaryData")?.toString()
                        DetailBlobEntity(
                            eventUuid = io.github.jason081112.wristdecode.core.model.Identity
                                .eventUuid(r.type.toString(), r.recordId, r.startTime, "BLOB"),
                            type = r.type, detailEncoding = "gzip_hex", detailDecoded = false,
                            detailSha256 = CanonicalJson.sha256Hex(detail),
                            blobBytes = gzip(detail.toByteArray(Charsets.UTF_8)),
                            summaryJson = summary, createdAt = System.currentTimeMillis(),
                        )
                    }
                    if (blobs.isNotEmpty()) dao.insertDetailBlobs(blobs)

                    // conflicts
                    if (result.conflicts.isNotEmpty()) {
                        dao.insertConflicts(result.conflicts.map { c ->
                            ConflictQueueEntity(
                                canonicalMetric = c.canonicalMetric, recordId = c.recordId,
                                startTime = ZoneTime.parseEpochMillis(c.startTime) ?: 0L,
                                existingEventUuid = c.events.firstOrNull()?.eventUuid,
                                incomingPayloadHash = c.events.lastOrNull()?.payloadHash ?: "",
                                payloadJson = c.events.lastOrNull()?.canonicalJson ?: "",
                                sessionId = sessionId!!, createdAt = System.currentTimeMillis(),
                            )
                        })
                    }
                    // unknowns
                    if (result.unknown.isNotEmpty()) {
                        dao.insertUnknowns(result.unknown.map { u ->
                            UnknownQueueEntity(
                                reason = "unknown_format", rawType = u.type,
                                rawKey = u.keys.firstOrNull(), payloadJson = u.canonicalJson,
                                sessionId = sessionId!!, createdAt = System.currentTimeMillis(),
                            )
                        })
                    }
                }
            }

            // VALIDATE + REPORT
            onProgress(ImportStatus.VALIDATE, "validate")
            val summary = ImportSummary(
                zipSha256 = zipSha256, dictSha256 = dictSha, formatProfile = "huawei_health",
                rawRecords = rawCount, events = eventCount, aliases = aliasCount,
                duplicates = dupCount, conflicts = conflictCount, unknown = unknownCount,
                status = ImportStatus.REPORT,
            )
            if (mode == ImportMode.APPLY && sessionId != null) {
                dao.updateSessionCounts(
                    sessionId, rawCount, eventCount, aliasCount, conflictCount, unknownCount, dupCount,
                )
                dao.updateSessionStatus(sessionId, ImportStatus.COMPLETED.name, null, System.currentTimeMillis())
                dao.insertAudit(
                    AuditLogEntity(sessionId = sessionId, event = "import_completed",
                        detail = "raw=$rawCount events=$eventCount", at = System.currentTimeMillis())
                )
            }
            onProgress(ImportStatus.REPORT, "done")
            summary
        } catch (e: Exception) {
            if (mode == ImportMode.APPLY && sessionId != null) {
                dao.updateSessionStatus(sessionId!!, ImportStatus.FAILED.name, e.message, System.currentTimeMillis())
            }
            ImportSummary("", null, "huawei_health", 0, 0, 0, 0, 0, 0, ImportStatus.FAILED, e.message)
        } finally {
            // 清理临时文件 + 密码清零
            extractDir?.parentFile?.deleteRecursively()
            Arrays.fill(password, ' ')
        }
    }

    private fun toEventEntity(
        ev: NormalizedEvent,
        sessionId: Long,
        dictSha: String?,
        aliasMap: Map<Int, Int>,
        sourceFile: String,
    ): EventEntity {
        val startMs = ZoneTime.parseEpochMillis(ev.startTime) ?: 0L
        val parts = ZoneTime.split(startMs, null)
        val ppg = if (ev.canonicalMetric == 500007) {
            ev.canonicalJson.let { JsonParser.parseString(it).asJsonObject }
                .getAsJsonArray("samplePoints")?.firstOrNull()?.asJsonObject
                ?.get("value")?.asString?.let { JsonParser.parseString(it).asJsonObject }
        } else null
        val ppgCode = ppg?.get("ppgIrregularHeartbeat")?.asInt
        return EventEntity(
            eventUuid = ev.eventUuid,
            canonicalMetric = ev.canonicalMetric,
            rawType = ev.canonicalMetric,
            recordId = ev.recordId,
            startTime = startMs,
            endTime = null,
            localDate = parts.localDate,
            localHour = parts.localHour,
            localMonth = parts.localMonth,
            valueNum = ev.samples.firstOrNull()?.value?.toDoubleOrNull(),
            valueText = ppgCode?.let { ImportMapper.ppgOfficialText(it) { null } },
            measureType = ppg?.get("measureType")?.asInt,
            deviceCode = null, appType = null, timeZone = null,
            isAliasDuplicate = ev.isAliasDuplicate,
            evidenceStatus = if (ev.canonicalMetric == 500007) ImportMapper.EVIDENCE_CLASSIFICATION_ONLY else null,
            dictVersion = dictSha,
            payloadHash = ev.payloadHash,
            sessionId = sessionId,
        )
    }

    private fun countJsonArray(f: File): Int =
        JsonParser.parseReader(JsonReader(InputStreamReader(FileInputStream(f), Charsets.UTF_8))).asJsonArray.size()

    private fun sha256File(f: File): String =
        MessageDigest.getInstance("SHA-256").also { md ->
            FileInputStream(f).use { input ->
                val buf = ByteArray(8192)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    md.update(buf, 0, n)
                }
            }
        }.digest().joinToString("") { "%02x".format(it) }

    private fun gzip(data: ByteArray): ByteArray {
        val bos = java.io.ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(data) }
        return bos.toByteArray()
    }
}
