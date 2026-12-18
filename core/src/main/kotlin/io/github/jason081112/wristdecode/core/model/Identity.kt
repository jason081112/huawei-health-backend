package io.github.jason081112.wristdecode.core.model

import java.util.UUID

/**
 * 业务身份（金标准，测试固定）：
 * - sourceObservationId = sha256hex(zipSha256 + "|" + memberPath + "|" + recordIndex)，
 *   recordIndex 为该记录在 JSON 数组内的 0 基索引；
 * - eventUuid = UUIDv5 风格（SHA-256 命名空间派生，版本位 5 / variant RFC4122），
 *   名字 = "wristdecode-evt|" + canonicalMetric + "|" + recordId + "|" + startTime + "|" + granularity。
 *   仅由业务定位决定，不含 payload hash → 幂等：重复导入不增事件。
 */
object Identity {

    private const val EVENT_NS = "wristdecode-evt"

    fun sourceObservationId(zipSha256: String, memberPath: String, recordIndex: Int): String =
        CanonicalJson.sha256Hex("$zipSha256|$memberPath|$recordIndex")

    fun eventUuid(canonicalMetric: String, recordId: String, startTime: String, granularity: String): String {
        val bytes = MessageDigestHolder.digest("$EVENT_NS|$canonicalMetric|$recordId|$startTime|$granularity")
        bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x50).toByte()
        bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte()
        val bb = java.nio.ByteBuffer.wrap(bytes)
        return UUID(bb.long, bb.long).toString()
    }

    private object MessageDigestHolder {
        fun digest(s: String): ByteArray =
            java.security.MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8))
    }
}
