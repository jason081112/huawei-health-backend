package io.github.jason081112.wristdecode.core.dictionary

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionaryParserTest {

    private fun fixture(): ByteArray {
        val typeNo = listOf(
            DictionaryParserTest.rowOf("A", "Description", "B", "Enumerated values"),
            DictionaryParserTest.rowOf("A", "描述", "B", "类型枚举"),
            DictionaryParserTest.rowOf("A", "Health type enumerated value/健康类型枚举值", "B", "Description/英文说明", "C", "Description/中文说明"),
            DictionaryParserTest.rowOf("A", "3", "B", "Sleep data", "C", "睡眠数据"),
            DictionaryParserTest.rowOf("A", "7", "B", "Heart rate", "C", "心率"),
        )
        val keyDef = listOf(
            DictionaryParserTest.rowOf("A", "Definition of data dimension key/数据维度key定义", "B", "Health type/健康类型", "C", "Sample value data structure/数据结构定义"),
            DictionaryParserTest.rowOf("A", "HEARTRATE_RATE", "B", "7", "C", "None"),
            DictionaryParserTest.rowOf("A", "AFIB_RESULT", "B", "10", "C", "ArrhythmiaResult"),
        )
        val arrhythmia = listOf(
            DictionaryParserTest.rowOf("A", "Description", "B", "ArrhythmiaResult data"),
            DictionaryParserTest.rowOf("A", "Data Field Name/数据项", "B", " Description/英文说明", "C", "Description/中文说明"),
            DictionaryParserTest.rowOf("A", "saveTime", "B", "saveTime", "C", "保存时间\n[1,longMax]\n"),
            DictionaryParserTest.rowOf("A", "measureType", "B", "measureType", "C", "测量类型\n[0,10]\n0- 自动测量\n1- 主动测量\n"),
            DictionaryParserTest.rowOf("A", "ppgIrregularHeartbeat", "B", "ppgIrregularHeartbeat", "C", "心律失常结果\n[1,10]\n* 1代表未见异常\n* 2代表疑似早搏 \n* 3代表疑似房颤\n* 4不规则心率-存在房颤风险\n* 5不规则心率-存在早搏风险\n"),
        )
        return TestXlsxBuilder.build(
            listOf(
                Triple("Health type No.", "", typeNo),
                Triple("Key health value definition ", "", keyDef), // 尾部空格
                Triple("ArrhythmiaResult", "", arrhythmia),
            )
        )
    }

    @Test
    fun `sheet names keep trailing space and map to worksheet paths`() {
        val model = DictionaryParser.parse(ByteArrayInputStream(fixture()))
        if (model.sheets.size != 3 || !model.sheets.keys.contains("Key health value definition ")) {
            throw IllegalStateException("sheets=" + model.sheets.keys + " unresolved=" + model.unresolved)
        }
        assertTrue(model.sheets.keys.contains("Key health value definition "))
        if (model.sheets["ArrhythmiaResult"] != "xl/worksheets/sheet3.xml") {
            throw IllegalStateException("arr path=" + model.sheets["ArrhythmiaResult"])
        }
    }

    @Test
    fun `type entries parsed dynamically after header`() {
        val model = DictionaryParser.parse(ByteArrayInputStream(fixture()))
        assertEquals(listOf(
            TypeEntry(3, "Sleep data", "睡眠数据"),
            TypeEntry(7, "Heart rate", "心率"),
        ), model.typeEntries)
    }

    @Test
    fun `key entries link key to type and structure`() {
        val model = DictionaryParser.parse(ByteArrayInputStream(fixture()))
        assertEquals(2, model.keyEntries.size)
        val afib = model.keyEntries.first { it.key == "AFIB_RESULT" }
        assertEquals("10", afib.healthType)
        assertEquals("ArrhythmiaResult", afib.structureName)
        val hr = model.keyEntries.first { it.key == "HEARTRATE_RATE" }
        assertEquals(null, hr.structureName) // "None" → null
    }

    @Test
    fun `arrhythmia result fields and all five enums parsed`() {
        val model = DictionaryParser.parse(ByteArrayInputStream(fixture()))
        val sheet = model.structures["ArrhythmiaResult"]!!
        val names = sheet.fields.map { it.name }
        assertEquals(listOf("saveTime", "measureType", "ppgIrregularHeartbeat"), names)

        val measureType = sheet.fields.first { it.name == "measureType" }
        assertEquals(listOf(
            EnumValue(0, "自动测量"),
            EnumValue(1, "主动测量"),
        ), measureType.enums)

        val ppg = sheet.fields.first { it.name == "ppgIrregularHeartbeat" }
        if (ppg.enums != listOf(
            EnumValue(1, "未见异常"),
            EnumValue(2, "疑似早搏"),
            EnumValue(3, "疑似房颤"),
            EnumValue(4, "不规则心率-存在房颤风险"),
            EnumValue(5, "不规则心率-存在早搏风险"),
        )) {
            throw IllegalStateException("ppg=" + ppg.enums + " desc=" + ppg.description)
        }
    }

    @Test
    fun `sha256 fingerprint is 64 hex chars`() {
        val model = DictionaryParser.parse(ByteArrayInputStream(fixture()))
        assertTrue(model.sha256.length == 64 && model.sha256.all { it in "0123456789abcdef" })
    }

    @Test
    fun `missing sheet goes to unresolved instead of throwing`() {
        val bytes = TestXlsxBuilder.build(
            listOf(Triple("Other sheet", "", listOf(DictionaryParserTest.rowOf("A", "hello"))))
        )
        val model = DictionaryParser.parse(ByteArrayInputStream(bytes))
        assertTrue(model.unresolved.any { it.contains("Key health value definition") })
        assertTrue(model.typeEntries.isEmpty())
    }

    companion object {
        fun rowOf(vararg pairs: String): TestXlsxBuilder.Row {
            val cells = ArrayList<TestXlsxBuilder.Cell>()
            var i = 0
            while (i + 1 < pairs.size) {
                cells.add(TestXlsxBuilder.sCell(pairs[i], pairs[i + 1]))
                i += 2
            }
            return TestXlsxBuilder.Row(cells)
        }
    }
}
