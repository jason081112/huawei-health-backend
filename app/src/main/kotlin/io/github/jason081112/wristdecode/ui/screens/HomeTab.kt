package io.github.jason081112.wristdecode.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jason081112.wristdecode.ui.components.GlassCard
import io.github.jason081112.wristdecode.ui.components.MetricCard
import io.github.jason081112.wristdecode.ui.components.SectionTitle
import io.github.jason081112.wristdecode.ui.theme.WristColors

/** 首页·总览（Tab 1）。 */
@Composable
fun HomeTab(
    onOpenImport: () -> Unit,
    onOpenSleepTrend: () -> Unit,
    onOpenRhythmList: () -> Unit,
    onOpenEventDetail: () -> Unit,
    onOpenSport: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("腕上解码", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Button(
            onClick = onOpenImport,
            colors = ButtonDefaults.buttonColors(containerColor = WristColors.Primary),
        ) { Text("导入健康数据 ZIP", color = Color(0xFF1A0B2E)) }

        // PPG 主卡
        GlassCard {
            Text("心律失常筛查（PPG）", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column {
                    Text("215", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = WristColors.AccentWarm)
                    Text("异常", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
                }
                Column {
                    Text("3,747", fontSize = 40.sp, fontWeight = FontWeight.Bold)
                    Text("测量", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
                }
                Column {
                    Text("5.7%", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = WristColors.Primary)
                    Text("异常率", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("房颤风险 9 · 早搏风险 206 · 未见异常 3532", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
            Text("筛查提示不等于诊断", fontSize = 11.sp, color = WristColors.OnSurfaceDim.copy(alpha = 0.7f))
        }

        // 睡眠小卡
        GlassCard(onClick = onOpenSleepTrend) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("睡眠", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
                    Text("6h 32m", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("评分 82 · 效率 91%", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
                }
                Text("查看睡眠趋势 ›", fontSize = 12.sp, color = WristColors.Primary)
            }
        }

        // 运动小卡
        GlassCard(onClick = onOpenSport) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("运动", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
                    Text("本周 4 次", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Text("查看 ›", fontSize = 12.sp, color = WristColors.Primary)
            }
        }

        // KPI 三格
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("心率", "72", "bpm", modifier = Modifier.weight(1f))
            MetricCard("血氧", "98", "%", modifier = Modifier.weight(1f))
            MetricCard("步数", "8,432", modifier = Modifier.weight(1f))
        }

        // 统计条
        GlassCard {
            Text("84% 夜间集中 · 114 主动测量 · 64 天有异常", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }

        // 最近需关注
        SectionTitle("最近需关注")
        GlassCard(onClick = onOpenEventDetail) {
            Text("12/01 02:10 · 不规则心率-存在房颤风险", fontSize = 14.sp, color = WristColors.AccentWarm)
            Text("自动测量", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard(onClick = onOpenEventDetail) {
            Text("11/23 10:50 · 不规则心率-存在房颤风险", fontSize = 14.sp, color = WristColors.AccentWarm)
            Text("自动测量", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
        }

        Button(onClick = onOpenRhythmList, Modifier.fillMaxWidth()) { Text("查看全部 3,747 条") }
    }
}

/** 睡眠·今夜（Tab 2）。 */
@Composable
fun SleepTab(onOpenSleepTrend: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("‹", fontSize = 20.sp)
            Text("12/18", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("›", fontSize = 20.sp)
        }
        GlassCard {
            Text("睡眠评分 82", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
            Text("6h 32m", fontSize = 44.sp, fontWeight = FontWeight.Bold)
            Text("效率 91% · 血氧 97% · 最低心率 47", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
            Text("OSA 风险：低", fontSize = 13.sp, color = WristColors.Ok)
        }

        GlassCard {
            Text("睡眠阶段", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            SleepStageChart(
                Modifier.fillMaxWidth().height(96.dp).padding(top = 12.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("12/18 · Bed time 01:33", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
                Text("Woke up 06:23", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendDot(WristColors.AccentWarm, "清醒(高)")
                LegendDot(WristColors.Primary, "REM/浅睡(中)")
                LegendDot(WristColors.Secondary, "深睡(低)")
            }
        }

        GlassCard {
            Text("近 7 天", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            MiniBarChart(Modifier.fillMaxWidth().height(72.dp).padding(top = 12.dp))
            Text("查看更多 ›", fontSize = 12.sp, color = WristColors.Primary, modifier = Modifier.padding(top = 8.dp).clickable { onOpenSleepTrend() })
        }
    }
}

private val STAGE_HEIGHTS = listOf(3f, 2.5f, 3.5f, 3f, 1.5f, 3f, 3f, 1.5f, 1.5f, 3.5f, 1f, 2.5f)
private val STAGE_LEVELS = listOf(1, 0, 1, 0, 2, 1, 0, 1, 2, 1, 2, 1) // 0低 1中 2高

private val STAGE_COLORS = mapOf(
    0 to WristColors.Secondary,   // 深/低
    1 to WristColors.Primary,     // 中
    2 to WristColors.AccentWarm,  // 高（清醒）
)

/** 阶梯块睡眠阶段图：低/中/高三档 y 高度。 */
@Composable
fun SleepStageChart(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val total = STAGE_HEIGHTS.sum()
        var x = 0f
        val blockW = size.width / total
        val levelH = size.height / 3f
        STAGE_HEIGHTS.forEachIndexed { i, w ->
            val level = STAGE_LEVELS[i]
            val blockH = (level + 1) * levelH * 0.55f
            val y = size.height - blockH
            drawRoundRect(
                color = STAGE_COLORS[level]!!,
                topLeft = Offset(x, y),
                size = androidx.compose.ui.geometry.Size(blockW * 0.94f, blockH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
            )
            x += blockW * w
        }
    }
}

/** 迷你柱图（静态高度）。 */
@Composable
fun MiniBarChart(modifier: Modifier = Modifier, heights: List<Float> = listOf(0.7f, 0.5f, 0.8f, 0.6f, 0.9f, 0.55f, 0.75f)) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        heights.forEach { h ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(WristColors.Primary.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .height((96 * h).dp),
            )
        }
    }
}

@Composable
fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.height(8.dp).width(8.dp).background(color, CircleShape))
        Text(label, fontSize = 10.sp, color = WristColors.OnSurfaceDim)
    }
}
