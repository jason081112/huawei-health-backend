package io.github.jason081112.wristdecode.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jason081112.wristdecode.ui.components.GlassCard
import io.github.jason081112.wristdecode.ui.components.PillChip
import io.github.jason081112.wristdecode.ui.components.RatioBar
import io.github.jason081112.wristdecode.ui.components.SectionTitle
import io.github.jason081112.wristdecode.ui.theme.WristColors

/** 心律·事件列表（Tab 5）。 */
@Composable
fun RhythmTab(onOpenEventDetail: () -> Unit, onOpenReport: () -> Unit) {
    var enumFilter by remember { mutableIntStateOf(0) } // 0 全部 4 房颤 5 早搏 1 未见异常
    var measureFilter by remember { mutableIntStateOf(0) } // 0 全部 1 自动 2 主动

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("心律事件", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("报告 ›", fontSize = 13.sp, color = WristColors.Primary, modifier = Modifier.clickable { onOpenReport() })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip("全部", enumFilter == 0) { enumFilter = 0 }
            PillChip("房颤风险 9", enumFilter == 4) { enumFilter = 4 }
            PillChip("早搏风险 206", enumFilter == 5) { enumFilter = 5 }
            PillChip("未见异常", enumFilter == 1) { enumFilter = 1 }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip("自动", measureFilter == 1) { measureFilter = 1 }
            PillChip("主动", measureFilter == 2) { measureFilter = 2 }
        }

        MonthGroup("12 月", listOf(
            EventRow("12/01 02:10", "不规则心率-存在房颤风险", "自动", onOpenEventDetail),
            EventRow("12/02 03:22", "不规则心率-存在早搏风险", "自动", onOpenEventDetail),
            EventRow("12/09 01:48", "未见异常", "自动", onOpenEventDetail),
        ))
        MonthGroup("11 月", listOf(
            EventRow("11/23 10:50", "不规则心率-存在房颤风险", "自动", onOpenEventDetail),
            EventRow("11/12 21:36", "不规则心率-存在房颤风险", "手动", onOpenEventDetail),
            EventRow("11/04 08:57", "不规则心率-存在房颤风险", "手动", onOpenEventDetail),
            EventRow("11/04 10:50", "不规则心率-存在房颤风险", "手动", onOpenEventDetail),
            EventRow("11/04 11:18", "不规则心率-存在房颤风险", "手动", onOpenEventDetail),
        ))
        MonthGroup("更早", listOf(
            EventRow("10/05 04:02", "不规则心率-存在早搏风险", "自动", onOpenEventDetail),
            EventRow("09/10 02:20", "不规则心率-存在房颤风险", "自动", onOpenEventDetail),
            EventRow("08/25 05:10", "不规则心率-存在房颤风险", "自动", onOpenEventDetail),
        ))
    }
}

@Composable
private fun MonthGroup(title: String, rows: List<EventRow>) {
    SectionTitle(title)
    rows.forEach { it.content() }
}

private data class EventRow(val time: String, val text: String, val measure: String, val onClick: () -> Unit) {
    @Composable
    fun content() {
        GlassCard(onClick = onClick) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("$time · $text", fontSize = 14.sp, color = if (text == "未见异常") WristColors.OnSurface else WristColors.AccentWarm)
                    Text("500007 · PPG", fontSize = 11.sp, color = WristColors.OnSurfaceDim)
                }
                PillChip(measure, selected = true) { }
            }
        }
    }
}

/** 事件详情（子页）。 */
@Composable
fun EventDetailScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("事件详情", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        GlassCard {
            SectionTitle("结果")
            Text("不规则心率-存在房颤风险", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = WristColors.AccentWarm)
            Text("ppgIrregularHeartbeat = 4 · 字典 v e211a888", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            SectionTitle("方式")
            Text("自动测量（measureType = 0）", fontSize = 14.sp)
        }
        GlassCard {
            SectionTitle("来源")
            Text("设备 Band 9 KIM-B29 · 时区 +0800", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
            Text("12/01 02:10 · 来源 Health detail data-xxx_0.json", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
            Text("导入会话 #1", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            SectionTitle("证据")
            Text("classification_only · 无原始波形", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            Text("筛查提示，不建议作为诊断依据，建议结合临床评估", fontSize = 13.sp, color = WristColors.AccentWarm)
        }
        GlassCard {
            SectionTitle("回溯链")
            Text("ZIP e211a888… → 字典 e211a888… → 事件", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
            Text("原始值：{\"ppgIrregularHeartbeat\":4,\"measureType\":0,\"saveTime\":\"...\"}", fontSize = 11.sp, color = WristColors.OnSurfaceDim)
        }
    }
}
