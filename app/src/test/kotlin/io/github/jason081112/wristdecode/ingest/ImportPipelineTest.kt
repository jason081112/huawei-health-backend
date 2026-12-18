package io.github.jason081112.wristdecode.ingest

import io.github.jason081112.wristdecode.core.ingest.RecordNormalizer
import io.github.jason081112.wristdecode.core.model.MetricRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 别名 + PPG 映射 + summary 组装（纯 JVM，复用 core 规则，走 app 侧 mapper）。 */
class ImportPipelineTest {

    private fun rec500007(rid: String, start: String, ppg: Int, m: Int) =
        """{"type":500007,"recordId":"$rid","startTime":"$start","endTime":"$start","deviceCode":"DEV","appType":"app","timeZone":"+0800",
           "samplePoints":[{"key":"PPG","time":"$start","value":"{\"ppgIrregularHeartbeat\":$ppg,\"measureType\":$m,\"saveTime\":\"$start\"}"}]}"""

    private fun recSample(type: Int, rid: String, start: String, key: String, value: String) =
        """{"type":$type,"recordId":"$rid","startTime":"$start","endTime":"$start","samplePoints":[{"key":"$key","time":"$start","value":"$value"}]}"""

    @Test
    fun `alias map from scan pass uses pairwise table`() {
        val typeToIds = mapOf(
            7 to setOf("R1"),
            500023 to setOf("R1"),
            16 to setOf("R2"),
            400021 to setOf("R2"),
            500007 to setOf("R3"),
        )
        val aliasMap = MetricRegistry.resolveAliases(typeToIds)
        assertEquals(500023, aliasMap[7])
        assertEquals(500023, aliasMap[500023])
        assertEquals(400021, aliasMap[16])
        assertEquals(400021, aliasMap[400021])
        assertFalse(aliasMap.containsKey(500007))
    }

    @Test
    fun `full pipeline small fixture produces summary`() {
        val json = """
            [
              ${rec500007("A1", "2026-01-01T08:00:00", 1, 0)},
              ${rec500007("A1", "2026-01-01T08:00:00", 1, 0)},
              ${recSample(7, "R1", "2026-01-01T08:00:00", "HR", "72")},
              ${recSample(500023, "R1", "2026-01-01T08:00:00", "HR", "72")}
            ]
        """.trimIndent()
        val records = RecordNormalizer.fromJsonArray(json, "z", "m.json")
        val result = RecordNormalizer.normalize(records)
        // 500007 去重 1 事件；7/500023 别名折叠为 1 事件
        assertEquals(2, result.events.size)
        assertEquals(1, result.events.count { it.canonicalMetric == 500007 })
        assertEquals(1, result.events.count { it.canonicalMetric == 500023 })
        assertTrue(result.events.none { it.isAliasDuplicate } || result.events.count { it.isAliasDuplicate } == 1)

        // summary 组装（PREVIEW 模式的等价输出）
        val summary = ImportSummary(
            zipSha256 = "z", dictSha256 = null, formatProfile = "huawei_health",
            rawRecords = 4, events = result.events.size,
            aliases = result.events.count { it.isAliasDuplicate },
            duplicates = result.sightingsAdded, conflicts = result.conflicts.size,
            unknown = result.unknown.size, status = ImportStatus.REPORT,
        )
        assertEquals(4, summary.rawRecords)
        assertEquals(2, summary.events)
        assertEquals(1, summary.duplicates)
    }

    @Test
    fun `ppg official text falls back to unknown without dict`() {
        assertEquals("疑似房颤", ImportMapper.ppgOfficialText(3) { code -> if (code == 3) "疑似房颤" else null })
        assertEquals("unknown", ImportMapper.ppgOfficialText(3) { null })
        assertEquals("unknown", ImportMapper.ppgOfficialText(99) { null })
    }
}
