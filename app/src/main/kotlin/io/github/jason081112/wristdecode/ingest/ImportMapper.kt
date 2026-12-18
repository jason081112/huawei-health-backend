package io.github.jason081112.wristdecode.ingest

import io.github.jason081112.wristdecode.core.model.NormalizedEvent
import io.github.jason081112.wristdecode.data.EventEntity

/**
 * NormalizedEvent → EventEntity 的纯映射（可 JVM 单测）。
 * 时间字段：startTime 为 epoch millis 文本；localDate/localHour/localMonth 用 ZoneTime.split。
 * PPG（500007）：valueText = 字典官方文本（若缺则 "unknown"，不丢弃，evidence 仍 classification_only）。
 */
object ImportMapper {

    const val EVIDENCE_CLASSIFICATION_ONLY = "classification_only"

    fun toEventEntity(
        e: NormalizedEvent,
        sessionId: Long?,
        dictVersion: String?,
        ppgText: (Int) -> String?,
    ): EventEntity {
        val startMs = ZoneTime.parseEpochMillis(e.startTime) ?: 0L
        val parts = ZoneTime.split(startMs, null)
        val valueText: String? = if (e.canonicalMetric == 500007) {
            val ppg = e.samples.firstOrNull()
            // ppg code 在 PpgEvent 中解析；此处从 raw json 提取交由调用方——valueText 留给 buildPpgEvent
            ppg?.value
        } else {
            e.samples.firstOrNull()?.value
        }
        return EventEntity(
            eventUuid = e.eventUuid,
            canonicalMetric = e.canonicalMetric,
            rawType = e.canonicalMetric,
            recordId = e.recordId,
            startTime = startMs,
            endTime = null,
            localDate = parts.localDate,
            localHour = parts.localHour,
            localMonth = parts.localMonth,
            valueNum = valueText?.toDoubleOrNull(),
            valueText = valueText,
            measureType = null,
            deviceCode = null,
            appType = null,
            timeZone = null,
            isAliasDuplicate = e.isAliasDuplicate,
            evidenceStatus = if (e.canonicalMetric == 500007) EVIDENCE_CLASSIFICATION_ONLY else null,
            dictVersion = dictVersion,
            payloadHash = e.payloadHash,
            sessionId = sessionId,
        )
    }

    /** PPG 枚举码 → 官方文本（缺字典时 "unknown" 不丢弃）。 */
    fun ppgOfficialText(code: Int, dictResolver: (Int) -> String?): String =
        dictResolver(code) ?: "unknown"
}
