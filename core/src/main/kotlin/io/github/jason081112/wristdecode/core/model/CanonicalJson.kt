package io.github.jason081112.wristdecode.core.model

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.stream.JsonWriter
import java.io.StringWriter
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
        val sw = StringWriter()
        JsonWriter(sw).use { w -> write(el, w) }
        return sw.toString()
    }

    /** payload_hash：对规范化后的完整 JSON 记录计算 SHA-256，十六进制小写。 */
    fun payloadHash(rawJson: String): String = sha256Hex(canonicalize(rawJson))

    private fun write(el: JsonElement, w: JsonWriter) {
        when {
            el.isJsonObject -> {
                w.beginObject()
                el.asJsonObject.entrySet()
                    .sortedBy { it.key }
                    .forEach { (k, v) ->
                        w.name(k)
                        write(v, w)
                    }
                w.endObject()
            }
            el.isJsonArray -> {
                w.beginArray()
                el.asJsonArray.forEach { write(it, w) }
                w.endArray()
            }
            el.isJsonPrimitive -> {
                val p = el.asJsonPrimitive
                when {
                    p.isNumber -> w.value(java.math.BigDecimal(p.asString).stripTrailingZeros().toPlainString())
                    p.isBoolean -> w.value(p.asBoolean)
                    else -> w.value(p.asString)
                }
            }
            el.isJsonNull -> w.nullValue()
            else -> throw IllegalStateException("unexpected json element")
        }
    }

    fun sha256Hex(data: String): String =
        sha256Hex(data.toByteArray(Charsets.UTF_8))

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
