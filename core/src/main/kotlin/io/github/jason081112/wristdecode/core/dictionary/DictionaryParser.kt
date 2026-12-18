package io.github.jason081112.wristdecode.core.dictionary

import java.security.MessageDigest
import java.util.zip.ZipInputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node

/**
 * 华为导出 XLSX 数据字典解析器（纯 java.util.zip + javax.xml，不依赖 POI）。
 *
 * 针对华为真实字典验证过的格式细节：
 * - workbook.xml + _rels/workbook.xml.rels 得 sheet 名 → worksheet 路径（sheet 名可能带尾部空格，保留原样）。
 * - 单元格取值顺序：t="s"（shared string）、t="inlineStr"、数值/公式 v。
 * - 空单元格无 <c>，按 r 属性的列字母定位。
 * - Health type No.：第 7 行为表头「...枚举值/...说明」（中英合写列 A/B/C），其后 A 列为纯数字的行是条目。
 * - Key health value definition：表头「数据维度key定义」行后，C 列为非空且非 "None" 的行是 key→type→结构名。
 * - 结构 sheet：表头行含「Data Field Name/数据项」，其后 A 列非空的行是字段；枚举写在说明单元格内，
 *   形如 "0- 自动测量\n1- 主动测量" 或 "* 1代表未见异常\n* 2代表疑似早搏"。
 * - 解析不到的 sheet/行进入 unresolved，不抛异常。
 */
object DictionaryParser {

    fun parse(xlsx: java.io.InputStream): DictionaryModel {
        val bytes = xlsx.readBytes()
        val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

        val entries = readZipEntries(bytes)
        val unresolved = mutableListOf<String>()

        // shared strings
        val shared = entries["xl/sharedStrings.xml"]?.let(::readSharedStrings) ?: emptyList()

        // workbook → sheet name -> rel id
        val wb = entries["xl/workbook.xml"]?.let(::parseXml)
        val rels = entries["xl/_rels/workbook.xml.rels"]?.let(::parseXml)
        val relMap = HashMap<String, String>() // rel id -> target path
        if (rels != null) {
            val relNodes = rels.getElementsByTagName("Relationship")
            for (i in 0 until relNodes.length) {
                val e = relNodes.item(i) as Element
                relMap[e.getAttribute("Id")] = e.getAttribute("Target").removePrefix("/")
            }
        }
        val sheets = LinkedHashMap<String, String>() // name -> worksheet path
        if (wb != null) {
            val sheetNodes = wb.getElementsByTagName("sheet")
            for (i in 0 until sheetNodes.length) {
                val e = sheetNodes.item(i) as Element
                val name = e.getAttribute("name")
                val rid = e.getAttributeNS(REL_NS, "id")
                val target = relMap[rid]
                if (target == null) {
                    unresolved.add("sheet without rel: $name")
                } else {
                    val path = if (target.startsWith("xl/")) target else "xl/$target"
                    sheets[name] = path
                }
            }
        } else {
            unresolved.add("missing xl/workbook.xml")
        }

        fun sheetRows(name: String): List<Map<Int, String>> {
            val path = sheets[name] ?: return emptyList()
            val xml = entries[path] ?: run {
                unresolved.add("missing worksheet: $name ($path)")
                return emptyList()
            }
            return readRows(xml, shared)
        }

        // a) Health type No.
        val typeEntries = mutableListOf<TypeEntry>()
        var inTypeTable = false
        for (row in sheetRows("Health type No.")) {
            val a = row[0]?.trim().orEmpty()
            if (a.contains("枚举值")) { inTypeTable = true; continue }
            if (inTypeTable && a.isNotEmpty() && a.all { it.isDigit() }) {
                typeEntries.add(TypeEntry(a.toInt(), row[1]?.trim().orEmpty(), row[2]?.trim()?.ifEmpty { null }))
            } else if (inTypeTable && a.isNotEmpty() && !a.all { it.isDigit() }) {
                // 表结束后出现非数字行（如 BaseData 的表头），不中断——继续尝试数字行即可
            }
        }

        // b) Key health value definition（sheet 名尾部带空格，动态匹配）
        val keySheetName = sheets.keys.firstOrNull { it.trim() == "Key health value definition" }
        val keyEntries = mutableListOf<KeyEntry>()
        if (keySheetName == null) {
            unresolved.add("missing sheet: Key health value definition")
        } else {
            var inKeyTable = false
            for (row in sheetRows(keySheetName)) {
                val a = row[0]?.trim().orEmpty()
                if (a.contains("数据维度key定义") || a.contains("Definition of data dimension key")) {
                    inKeyTable = true; continue
                }
                if (inKeyTable) {
                    val key = a
                    val struct = row[2]?.trim()?.ifEmpty { null }
                    if (key.isNotEmpty() && key != "None") {
                        val realStruct = if (struct == null || struct == "None") null else struct
                        keyEntries.add(KeyEntry(key, row[1]?.trim()?.ifEmpty { null }, realStruct))
                    }
                }
            }
        }

        // c) 结构 sheet：所有非元数据 sheet 都尝试解析字段表
        val metaSheets = setOf("Health type No.", "Key health value definition")
        val structures = LinkedHashMap<String, StructureSheet>()
        for ((name, _) in sheets) {
            if (name in metaSheets) continue
            val fields = mutableListOf<FieldEntry>()
            var inFieldTable = false
            for (row in sheetRows(name)) {
                val a = row[0]?.trim().orEmpty()
                if (a.contains("Data Field Name") || a.contains("数据项")) { inFieldTable = true; continue }
                if (inFieldTable && a.isNotEmpty()) {
                    val desc = row[1] ?: ""  // 英文说明
                    val cn = row[2] ?: ""    // 中文说明（含枚举）
                    fields.add(FieldEntry(a, (desc + "\n" + cn).trim(), parseEnums(cn)))
                }
            }
            if (fields.isNotEmpty()) {
                structures[name] = StructureSheet(name, fields)
            }
        }

        return DictionaryModel(sheets, typeEntries, keyEntries, structures, sha256, unresolved)
    }

    // ---------- enum extraction ----------

    /** 从中文说明里提取 "N- 文本" 或 "* N代表文本" 形式的枚举。 */
    internal fun parseEnums(text: String): List<EnumValue> {
        val out = mutableListOf<EnumValue>()
        for (raw in text.split('\n')) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            // "0- 自动测量" / "1- 主动测量" / "4不规则心率-存在房颤风险"（数字后直接接文本）
            val dash = Regex("^(\\d+)\\s*[-－]\\s*(.+)$").find(line)
            if (dash != null) {
                out.add(EnumValue(dash.groupValues[1].toInt(), dash.groupValues[2].trim()))
                continue
            }
            // "* 2代表疑似早搏" / "1代表未见异常" / "* 4不规则心率-存在房颤风险"（先剥可选 "* " 前缀）
            val body = line.removePrefix("*").trim()
            val dai = Regex("^(\\d+)\\s*代表\\s*(.+)$").find(body)
            if (dai != null) {
                out.add(EnumValue(dai.groupValues[1].toInt(), dai.groupValues[2].trim()))
                continue
            }
            // "4不规则心率-存在房颤风险"（数字后直接接文本）
            val direct = Regex("^(\\d+)\\s*([^0-9－-].*)$").find(body)
            if (direct != null) {
                out.add(EnumValue(direct.groupValues[1].toInt(), direct.groupValues[2].trim()))
            }
        }
        return out
    }

    // ---------- low-level XLSX plumbing ----------

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        ZipInputStream(bytes.inputStream()).use { zis ->
            while (true) {
                val e = zis.nextEntry ?: break
                val data = zis.readBytes()
                out[e.name] = data
                zis.closeEntry()
            }
        }
        return out
    }

    private fun newDocumentBuilder(): javax.xml.parsers.DocumentBuilder {
        val f = DocumentBuilderFactory.newInstance()
        f.isNamespaceAware = true
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        try { f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "") } catch (_: Exception) {}
        return f.newDocumentBuilder()
    }

    private fun parseXml(data: ByteArray): org.w3c.dom.Document =
        newDocumentBuilder().parse(data.inputStream())

    private fun readSharedStrings(data: ByteArray): List<String> {
        val doc = parseXml(data)
        val sis = doc.getElementsByTagName("si")
        val out = ArrayList<String>(sis.length)
        for (i in 0 until sis.length) {
            out.add(collectText(sis.item(i)))
        }
        return out
    }

    private fun collectText(node: Node): String {
        val sb = StringBuilder()
        if (node.nodeType == Node.TEXT_NODE) {
            sb.append(node.nodeValue)
        }
        if (node.hasChildNodes()) {
            for (i in 0 until node.childNodes.length) {
                sb.append(collectText(node.childNodes.item(i)))
            }
        }
        return sb.toString()
    }

    /** 解析 worksheet：行 → (列号0起 → 单元格文本)。空单元格按 r 列字母定位。 */
    internal fun readRows(sheetXml: ByteArray, shared: List<String>): List<Map<Int, String>> {
        val doc = parseXml(sheetXml)
        val rows = doc.getElementsByTagName("row")
        val out = ArrayList<Map<Int, String>>(rows.length)
        for (i in 0 until rows.length) {
            val rowEl = rows.item(i) as Element
            val cells = LinkedHashMap<Int, String>()
            val cellNodes = rowEl.getElementsByTagName("c")
            for (j in 0 until cellNodes.length) {
                val c = cellNodes.item(j) as Element
                val col = colIndex(c.getAttribute("r"))
                if (col < 0) continue
                val text = cellText(c, shared)
                if (text != null) cells[col] = text
            }
            out.add(cells)
        }
        return out
    }

    private fun colIndex(ref: String): Int {
        var n = 0
        for (ch in ref) {
            if (ch.isLetter()) n = n * 26 + (ch.uppercaseChar() - 'A' + 1)
            else break
        }
        return n - 1
    }

    private fun cellText(c: Element, shared: List<String>): String? {
        return when (c.getAttribute("t")) {
            "s" -> {
                val v = firstV(c) ?: return null
                shared.getOrNull(v.toIntOrNull() ?: -1)
            }
            "inlineStr" -> {
                val isEl = firstChild(c, "is") ?: return null
                collectText(isEl).ifEmpty { null }
            }
            "str" -> firstV(c)
            else -> firstV(c)
        }
    }

    private fun firstV(c: Element): String? = firstChild(c, "v")?.textContent?.trim()?.ifEmpty { null }

    private fun firstChild(e: Element, tag: String): Element? {
        val nodes = e.getElementsByTagName(tag)
        return if (nodes.length > 0) nodes.item(0) as Element else null
    }

    private const val REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
}
