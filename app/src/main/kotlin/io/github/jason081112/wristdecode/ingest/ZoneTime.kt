package io.github.jason081112.wristdecode.ingest

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

/** 纯 Kotlin 时间/时区映射（可 JVM 单测，无 Android 依赖）。 */
object ZoneTime {

    /** 华为时区字符串（如 "+0800"、"+08:00"、"GMT+08:00"）→ ZoneId；异常回退 UTC。 */
    fun parseZone(tz: String?): ZoneId {
        if (tz.isNullOrBlank()) return ZoneOffset.UTC
        val cleaned = tz.trim().removePrefix("GMT").removePrefix("UTC")
        return try {
            if (cleaned.matches(Regex("^[+-]\\d{4}$"))) {
                ZoneOffset.of(cleaned.substring(0, 3) + ":" + cleaned.substring(3))
            } else {
                ZoneOffset.of(cleaned)
            }
        } catch (_: DateTimeParseException) {
            try {
                ZoneId.of(tz.trim())
            } catch (_: Exception) {
                ZoneOffset.UTC
            }
        }
    }

    data class LocalTimeParts(val localDate: String, val localHour: Int, val localMonth: String)

    /** epochMillis + 时区 → (yyyy-MM-dd, hour, yyyy-MM)。 */
    fun split(epochMillis: Long, tz: String?): LocalTimeParts {
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(parseZone(tz))
        return LocalTimeParts(
            localDate = zdt.toLocalDate().toString(),
            localHour = zdt.hour,
            localMonth = "%04d-%02d".format(zdt.year, zdt.monthValue),
        )
    }

    /** 解析华为 startTime（epoch millis 文本或 ISO-8601），失败返回 null。 */
    fun parseEpochMillis(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val s = raw.trim()
        return s.toLongOrNull() ?: try {
            Instant.parse(s).toEpochMilli()
        } catch (_: DateTimeParseException) {
            try {
                LocalDate.parse(s.substring(0, 10)).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }
    }
}
