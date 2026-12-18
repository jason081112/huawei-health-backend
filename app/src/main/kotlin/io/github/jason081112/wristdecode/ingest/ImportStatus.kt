package io.github.jason081112.wristdecode.ingest

/** 导入状态机。PREVIEW/EXTRACT/MANIFEST/DICT_PARSE/STAGE_LOAD/VALIDATE/COMMIT/REPORT/FAILED。 */
enum class ImportStatus {
    PREVIEW,
    EXTRACT,
    MANIFEST,
    DICT_PARSE,
    STAGE_LOAD,
    VALIDATE,
    COMMIT,
    REPORT,
    COMPLETED,
    FAILED,
}

enum class ImportMode { PREVIEW, APPLY }

/** 导入摘要（PREVIEW/APPLY 共用，UI 用）。 */
data class ImportSummary(
    val zipSha256: String,
    val dictSha256: String?,
    val formatProfile: String,
    val rawRecords: Int,
    val events: Int,
    val aliases: Int,
    val duplicates: Int,
    val conflicts: Int,
    val unknown: Int,
    val status: ImportStatus,
    val errorMessage: String? = null,
)
