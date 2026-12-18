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

    data class Cell(val col: String, val type: String, val value: String)
    data class Row(val cells: List<Cell>)

    private fun s(v: String): Int {
        val i = shared.indexOf(v)
        return if (i >= 0) i else { shared.add(v); shared.size - 1 }
    }

    private val shared = mutableListOf<String>()

    fun build(sheets: List<Triple<String, String, List<Row>>>): ByteArray {
        shared.clear()
        val sheetXmls = sheets.mapIndexed { idx, triple ->
            Triple(idx + 1, triple.first, renderSheet(triple.third))
        }
        val workbook = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
            append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">")
            append("<sheets>")
            sheetXmls.forEach { (num, name, _) ->
                append("<sheet name=\"").append(esc(name)).append("\" sheetId=\"").append(num)
                    .append("\" r:id=\"rId").append(num).append("\"/>")
            }
            append("</sheets></workbook>")
        }
        val rels = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
            sheetXmls.forEach { (num, _, _) ->
                append("<Relationship Id=\"rId").append(num)
                    .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                    .append(num).append(".xml\"/>")
            }
            append("</Relationships>")
        }
        val sharedXml = buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            append("<sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" count=\"")
                .append(shared.size).append("\" uniqueCount=\"").append(shared.size).append("\">")
            shared.forEach { v -> append("<si><t>").append(esc(v)).append("</t></si>") }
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
            append("<row r=\"").append(ri + 1).append("\">")
            row.cells.forEach { c ->
                val ref = c.col + (ri + 1)
                when (c.type) {
                    "s" -> append("<c r=\"").append(ref).append("\" t=\"s\"><v>").append(s(c.value)).append("</v></c>")
                    "inline" -> append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t>").append(esc(c.value)).append("</t></is></c>")
                    else -> append("<c r=\"").append(ref).append("\"><v>").append(esc(c.value)).append("</v></c>")
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun esc(v: String) = v.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    // convenience
    fun row(vararg cells: Cell) = Row(cells.toList())
    fun sCell(col: String, value: String) = Cell(col, "s", value)
    fun inlineCell(col: String, value: String) = Cell(col, "inline", value)
    fun nCell(col: String, value: String) = Cell(col, "n", value)
}
