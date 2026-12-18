package io.github.jason081112.wristdecode.core.model

import com.google.gson.JsonObject

/**
 * 格式剖面（基于记录键集合动态识别，不写死文件名）：
 * - HUAWEI_2025_ATTRIBUTE：motion 记录含单个 `attribute` 字符串字段；
 * - HUAWEI_2026_DETAIL_SUMMARY：含 `detailData` + `summaryData`（Sample sequence）；
 * - HEALTH_DETAIL：含 `samplePoints`；
 * - SAMPLE_SEQUENCE：含 `detailData` 且 type 为 700004/700013；
 * - 其他 → UNKNOWN。
 */
enum class FormatProfile {
    HUAWEI_2025_ATTRIBUTE,
    HUAWEI_2026_DETAIL_SUMMARY,
    HEALTH_DETAIL,
    SAMPLE_SEQUENCE,
    UNKNOWN,
}

object FormatProfileDetector {

    private val BLOB_TYPES = setOf(700004, 700013)

    fun detect(obj: JsonObject, type: Int?): FormatProfile {
        val keys = obj.keySet()
        return when {
            keys.contains("detailData") && keys.contains("summaryData") -> FormatProfile.HUAWEI_2026_DETAIL_SUMMARY
            keys.contains("detailData") && type != null && type in BLOB_TYPES -> FormatProfile.SAMPLE_SEQUENCE
            keys.contains("samplePoints") -> FormatProfile.HEALTH_DETAIL
            keys.contains("attribute") && keys.size == 1 -> FormatProfile.HUAWEI_2025_ATTRIBUTE
            else -> FormatProfile.UNKNOWN
        }
    }
}
