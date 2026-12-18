package io.github.jason081112.wristdecode.core.model

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import java.security.MessageDigest

/**
 * 规范化 JSON（canonical JSON）与 payload 哈希。
 *
 * 规范化规则（金标准，测试固定）：
 * - 对象键按 Unicode 字典序排序，无空白分隔符；
 * - 数组保序；
 * - 数值统一用 BigDecimal 文本（stripTrailingZeros + toPlainString：1.50→1.5、1E+3→1000、1.0→1）；
 * - 字符串原样（Gson 转义）；null 保留；
 * - key 重复：约定「后值覆盖前值」（Gson LinkedTreeMap 语义）。
 */
object CanonicalJson {

    fun canonicalize(rawJson: String): String {
        val el = JsonParser.parseString(rawJson)
        val sb = StringBuilder()
        write(el, sb)
        return sb.toString()
    }

    /** payload_hash：对规范化后的完整 JSON 记录计算 SHA-256，十六进制小写。 */
    fun payloadHash(rawJson: String): String = sha256Hex(canonicalize(rawJson))

    private fun write(el: JsonElement, sb: StringBuilder) {
        when {
            el.isJsonObject -> {
                sb.append('{')
                el.asJsonObject.entrySet()
                    .sortedBy { it.key }
                    .forEachIndexed { i, (k, v) ->
                        if (i > 0) sb.append(',')
                        writeString(k, sb)
                        sb.append(':')
                        write(v, sb)
                    }
                sb.append('}')
            }
            el.isJsonArray -> {
                sb.append('[')
                el.asJsonArray.forEachIndexed { i, item ->
                    if (i > 0) sb.append(',')
                    write(item, sb)
                }
                sb.append(']')
            }
            el.isJsonPrimitive -> {
                val p = el.asJsonPrimitive
                when {
                    p.isNumber -> sb.append(java.math.BigDecimal(p.asString).stripTrailingZeros().toPlainString())
                    p.isBoolean -> sb.append(if (p.asBoolean) "true" else "false")
                    else -> writeString(p.asString, sb)
                }
            }
            el.isJsonNull -> sb.append("null")
            else -> throw IllegalStateException("unexpected json element")
        }
    }

    private fun writeString(s: String, sb: StringBuilder) {
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '' -> sb.append("\\f")
                else -> if (ch < ' ') sb.append("\\u%04x".format(ch.code)) else sb.append(ch)
            }
        }
        sb.append('"')
    }

    fun sha256Hex(data: String): String =
        sha256Hex(data.toByteArray(Charsets.UTF_8))

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
