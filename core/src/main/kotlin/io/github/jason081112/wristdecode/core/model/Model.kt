package io.github.jason081112.wristdecode.core.model

import com.google.gson.JsonObject

/** 原始记录的归一化视图（由 IngestPipeline 从 JSON 记录构造）。 */
data class RawRecord(
    val type: Int,
    val recordId: String,
    val startTime: String,
    val endTime: String?,
    val deviceCode: String?,
    val appType: String?,
    val timeZone: String?,
    val payloadHash: String,
    val canonicalJson: String,
    val keys: List<String>,
    val formatProfile: FormatProfile,
    val sourceObservationId: String,
    val memberPath: String,
    val recordIndex: Int,
    val raw: JsonObject,
)

/** 采样级原子单位（SAMPLE 粒度）。 */
data class SamplePoint(
    val recordId: String,
    val key: String,
    val value: String?,
    val timestamp: String?,
)

/** 归一化事件。 */
data class NormalizedEvent(
    val eventUuid: String,
    val canonicalMetric: Int,
    val recordId: String,
    val startTime: String,
    val granularity: Granularity,
    val formatProfile: FormatProfile,
    val payloadHash: String,
    val canonicalJson: String,
    val keys: List<String>,
    val samples: List<SamplePoint>,
    val isAliasDuplicate: Boolean = false,
    val sightings: MutableList<String> = mutableListOf(),
    val sourceObservationId: String,
    // blob 级字段
    val detailDecoded: Boolean = false,
    val detailEncoding: String? = null,
    val detailSha256: String? = null,
    val summaryFields: Map<String, String> = emptyMap(),
)

/** 冲突：同定位数值不同，两条都保留。 */
data class Conflict(
    val canonicalMetric: Int,
    val recordId: String,
    val startTime: String,
    val events: List<NormalizedEvent>,
)

/** PPG 四维模型。 */
data class PpgEvent(
    val result: PpgResult,
    val measure: PpgMeasure,
    val source: PpgSource,
    val evidence: PpgEvidence,
)

data class PpgResult(
    val rawCode: Int,
    val officialText: String,
    val classification: String,
)

data class PpgMeasure(val measureType: Int, val measureTypeText: String)

data class PpgSource(
    val deviceCode: String?,
    val appType: String?,
    val timeZone: String?,
    val startTime: String,
    val saveTime: String?,
    val sourceFile: String?,
    val sourceObservationId: String,
)

data class PpgEvidence(
    val classificationOnly: Boolean = true,
    val rawWaveformAvailable: Boolean = false,
    val decoderVersion: String? = null,
    val screeningNotDiagnosis: Boolean = true,
)
