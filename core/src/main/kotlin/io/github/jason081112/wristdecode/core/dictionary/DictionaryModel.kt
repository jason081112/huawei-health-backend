package io.github.jason081112.wristdecode.core.dictionary

/** 解析结果的通用条目：字段名 + 说明文本 + 解析出的枚举。 */
data class FieldEntry(
    val name: String,
    val description: String,
    val enums: List<EnumValue> = emptyList(),
)

data class EnumValue(val code: Int, val label: String)

/** Health type No. sheet 中的一行：类型编号 → 中英文名。 */
data class TypeEntry(val no: Int, val english: String, val chinese: String?)

/** Key health value definition sheet 中的一行：key → 健康类型 → 数据结构名。 */
data class KeyEntry(val key: String, val healthType: String?, val structureName: String?)

/** 一个业务结构 sheet（如 ArrhythmiaResult）的字段表。 */
data class StructureSheet(val name: String, val fields: List<FieldEntry>)
package io.github.jason081112.wristdecode.core.dictionary

/** 字典解析结果。解析不到的内容进入 unresolved，绝不抛异常丢弃。 */
data class DictionaryModel(
    /** 全部 sheet 名（保留原始尾部空格）→ worksheet 内部路径（如 worksheets/sheet1.xml）。 */
    val sheets: Map<String, String>,
    /** Health type No.：类型编号 → 中英文名。 */
    val typeEntries: List<TypeEntry>,
    /** Key health value definition：key → type → 结构名。 */
    val keyEntries: List<KeyEntry>,
    /** 业务结构 sheet 的字段表（按 sheet 名索引，sheet 名保留原始空格）。 */
    val structures: Map<String, StructureSheet>,
    /** 字典文件 SHA-256 十六进制指纹。 */
    val sha256: String,
    /** 无法解析/未匹配的内容（sheet 名、行、字段），供审计。 */
    val unresolved: List<String>,
)
