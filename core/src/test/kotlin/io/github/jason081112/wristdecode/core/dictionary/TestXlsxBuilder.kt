package io.github.jason081112.wristdecode.core.dictionary

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 手工构造最小 XLSX（zip 字节），模拟华为字典的关键结构：
 * - sheet 名带尾部空格（"Key health value definition "）
 * - sharedStrings、inlineStr、数值单元格混用
 * - 有空单元格（跳列）
 */
object TestXlsxBuilder {

    private val sharedStrings = mutableListOf<String>()

    private fun s(v: String): Int {
        val i = sharedStrings.indexOf(v)
        return if (i >= 0) i else { sharedStrings.add(v); sharedStrings.size - 1 }
    }

    /** rows: 每行是 (列字母, 值, 类型) 三元组，类型 s=shared, inline=inlineStr, n=数值 */
    fun build(sheets: List<Triple<String, String, List<Row>>>): ByteArray {

    data class Row(val cells: List<Cell>)
    data class Cell(val col: String, val type: String, val value: String)

    fun build(sheets: List<Triple<String, String, List<Row>>>): ByteArray {
        sharedStrings.clear()
        val sheetXmls = sheets.mapIndexed { idx, (_, _, rows) ->
            Triple(idx + 1, sheets[idx].second, renderSheet(rows))
        }
        val workbook = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
            append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
            append("<sheets>")
            sheetXmls.forEach { (num, name, _) ->
                append("<sheet name=\"${esc(name)}\" sheetId=\"$num\" r:id=\"rId$num\"/>")
            }
            append("</sheets></workbook>")
        }
        val rels = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
            sheetXmls.forEach { (num, _, _) ->
                append("<Relationship Id=\"rId$num\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet$num.xml\"/>")
            }
            append("</Relationships>")
        }
        val sharedXml = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            append("<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" count=\"${sharedStrings.size}\" uniqueCount=\"${sharedStrings.size}\">")
            sharedStrings.forEach { v -> append("<si><t>${esc(v)}</t></si>") }
            append("</sst>")
        }

        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zos ->
            fun put(name: String, data: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(data.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            put("xl/workbook.xml", workbook)
            put("xl/_rels/workbook.xml.rels", rels)
            put("xl/sharedStrings.xml", sharedXml)
            sheetXmls.forEach { (num, _, xml) -> put("xl/worksheets/sheet$num.xml", xml) }
        }
        return bos.toByteArray()
    }

    private fun renderSheet(rows: List<Row>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
        append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
        rows.forEachIndexed { ri, row ->
            append("<row r=\"${ri + 1}\">")
            row.cells.forEach { c ->
                val ref = "${c.col}${ri + 1}"
                when (c.type) {
                    "s" -> append("<c r=\"$ref\" t=\"s\"><v>${s(c.value)}</v></c>")
                    "inline" -> append("<c r=\"$ref\" t=\"inlineStr\"><is><t>${esc(c.value)}</t></is></c>")
                    else -> append("<c r=\"$ref\"><v>${esc(c.value)}</v></c>")
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun esc(v: String) = v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    // convenience DSL
    fun row(vararg cells: Cell) = Row(cells.toList())
    fun sCell(col: String, value: String) = Cell(col, "s", value)
    fun inlineCell(col: String, value: String) = Cell(col, "inline", value)
    fun nCell(col: String, value: String) = Cell(col, "n", value)
}
