package io.github.jason081112.wristdecode.core.model

/**
 * 指标粒度与别名（金标准规则，测试固定）。
 *
 * 三档粒度：
 * - RECORD：整条 record 一个事件（500007 心律失常结果、运动、睡眠会话）；
 * - SAMPLE：原子单位 (recordId, key)（心率/血氧/压力/体温类，type 7 可能同 recordId 多 key）；
 * - BLOB：整条 record 一个 blob 事件（700004/700013，detailData hex 未解码）。
 */
enum class Granularity { RECORD, SAMPLE, BLOB }

object MetricRegistry {

    /** canonical 选择偏好（pairwise 表，数据驱动发现别名，此表只定 canonical 归属）：
     *  自定约定：新版 400xxx/500xxx 编号视为 canonical（官方后续审计口径），legacy 7/16/11/8 为别名。
     *  - (7, 500023) → 500023（心率，新版编号优先）
     *  - (7, 500024) / (500023, 500024) → 500024（静息心率，官方口径 500024）
     *  - (16, 400021) → 400021（血氧）
     *  - (11, 500026) → 500026（压力）
     *  - (8, 10006) → 10006（体重）
     *  - 500007 心律失常结果无别名。
     */
    val ALIAS_CANONICAL: Map<Set<Int>, Int> = mapOf(
        setOf(7, 500023) to 500023,
        setOf(7, 500024) to 500024,
        setOf(500023, 500024) to 500024,
        setOf(16, 400021) to 400021,
        setOf(11, 500026) to 500026,
        setOf(8, 10006) to 10006,
    )

    /** 兼容旧 API：单 type 偏好（pairwise 的退化形式）。 */
    val CANONICAL_PREFERENCE: Map<Int, Int> = mapOf(
        7 to 500023,
        16 to 400021,
        11 to 500026,
        8 to 10006,
    )

    /** 发现别名对：同 recordId 跨多个 type → 用 pairwise 表选 canonical。返回 map: type → canonicalType。 */
    fun resolveAliases(typeToRecordIds: Map<Int, Set<String>>): Map<Int, Int> {
        val byRecordId = HashMap<String, MutableSet<Int>>()
        for ((type, ids) in typeToRecordIds) {
            for (id in ids) byRecordId.getOrPut(id) { mutableSetOf() }.add(type)
        }
        val aliasMap = HashMap<Int, Int>()
        for ((_, types) in byRecordId) {
            if (types.size < 2) continue
            val canonical = ALIAS_CANONICAL[types] ?: CANONICAL_PREFERENCE[types.first()] ?: types.first()
            for (t in types) aliasMap[t] = canonical
        }
        return aliasMap
    }

    fun granularityFor(type: Int, formatProfile: FormatProfile): Granularity = when {
        formatProfile == FormatProfile.SAMPLE_SEQUENCE -> Granularity.BLOB
        type == 500007 -> Granularity.RECORD
        type == 700004 || type == 700013 -> Granularity.BLOB
        formatProfile == FormatProfile.HUAWEI_2026_DETAIL_SUMMARY -> Granularity.RECORD
        formatProfile == FormatProfile.HUAWEI_2025_ATTRIBUTE -> Granularity.RECORD
        formatProfile == FormatProfile.SAMPLE_SEQUENCE -> Granularity.BLOB
        type in SAMPLE_TYPES -> Granularity.SAMPLE
        else -> Granularity.RECORD
    }

    val SAMPLE_TYPES = setOf(7, 500023, 500024, 16, 400021, 11, 500026, 400011)
}
