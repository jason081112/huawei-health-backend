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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jason081112.wristdecode.ui.components.GlassCard
import io.github.jason081112.wristdecode.ui.components.MetricCard
import io.github.jason081112.wristdecode.ui.components.SectionTitle
import io.github.jason081112.wristdecode.ui.theme.WristColors

/** 睡眠·月度趋势（子页）。 */
@Composable
fun SleepTrendScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassCard {
            Text("平均睡眠 6h 24m", fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text("较上月 +12 分钟 · 近 30 晚", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("平均入睡", "23:52", modifier = Modifier.weight(1f))
            MetricCard("平均起床", "06:16", modifier = Modifier.weight(1f))
            MetricCard("平均评分", "79", modifier = Modifier.weight(1f))
        }
        GlassCard {
            SectionTitle("每日睡眠时长（14 晚）")
            MiniBarChart(
                Modifier.fillMaxWidth().height(96.dp),
                listOf(0.8f, 0.7f, 0.9f, 0.5f, 0.85f, 0.75f, 0.6f, 0.95f, 0.65f, 0.8f, 0.7f, 0.55f, 0.9f, 0.78f),
            )
        }
        GlassCard {
            SectionTitle("阶段平均占比")
            Text("深睡 21% · REM 24% · 浅睡 47% · 清醒 8%", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            SectionTitle("月度概览")
            Text("12 月：平均 6h 24m · 评分 79", fontSize = 13.sp)
            Text("11 月：平均 6h 12m · 评分 77", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
    }
}

/** 运动·列表（Tab 4）。 */
@Composable
fun SportTab(onOpenSportDetail: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("12 月运动日历", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("12 月 · 8 次", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            SportCalendar()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(WristColors.Primary, "跑步")
                LegendDot(WristColors.Secondary, "骑行")
                LegendDot(WristColors.OnSurfaceDim.copy(alpha = 0.3f), "无运动")
            }
        }
        GlassCard(onClick = onOpenSportDetail) {
            Text("12/14 · 跑步 · 5.2km · 32'18\"", fontSize = 14.sp)
            Text("平均配速 6'13\"/km · 心率峰 162", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard(onClick = onOpenSportDetail) {
            Text("12/08 · 骑行 · 18.6km · 1h05", fontSize = 14.sp)
            Text("平均速度 17.1km/h", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard(onClick = onOpenSportDetail) {
            Text("12/05 · 跑步 · 3.1km · 20'44\"", fontSize = 14.sp)
            Text("平均配速 6'41\"/km", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            Text("统计", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("本周 4 次 · 本月 8 次 · 总里程 42.6km", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
    }
}

private val DECEMBER_RUNS = setOf(3, 5, 8, 12, 14, 19, 22, 27)
private val DECEMBER_RIDES = setOf(6, 17)

@Composable
private fun SportCalendar() {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                Text(it, fontSize = 11.sp, color = WristColors.OnSurfaceDim, modifier = Modifier.weight(1f))
            }
        }
        for (week in 0..4) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (dow in 0..6) {
                    val day = week * 7 + dow + 1
                    Box(Modifier.weight(1f).height(28.dp), contentAlignment = Alignment.Center) {
                        if (day <= 31) {
                            val isRun = day in DECEMBER_RUNS
                            val isRide = day in DECEMBER_RIDES
                            Box(
                                Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(24.dp)
                                    .background(
                                        when {
                                            isRun -> WristColors.Primary.copy(alpha = 0.35f)
                                            isRide -> WristColors.Secondary.copy(alpha = 0.35f)
                                            else -> WristColors.Surface
                                        },
                                        RoundedCornerShape(8.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (isRun) "跑" else if (isRide) "骑" else "$day",
                                    fontSize = 10.sp,
                                    color = if (isRun || isRide) WristColors.OnSurface else WristColors.OnSurfaceDim,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 运动·详情（子页）。 */
@Composable
fun SportDetailScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("跑步 · 12/14", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("距离", "5.2", "km", modifier = Modifier.weight(1f))
            MetricCard("时长", "32'18\"", modifier = Modifier.weight(1f))
            MetricCard("配速", "6'13\"", "/km", modifier = Modifier.weight(1f))
        }
        GlassCard {
            SectionTitle("GPS 轨迹")
            Box(
                Modifier.fillMaxWidth().height(160.dp).background(WristColors.Surface, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("轨迹占位（GPS 数据未接入）", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
            }
        }
        GlassCard {
            SectionTitle("心率")
            Text("平均 148 · 最高 162 · 最低 96", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            SectionTitle("心率区间")
            listOf("热身" to 0.15f, "燃脂" to 0.35f, "有氧" to 0.3f, "无氧" to 0.12f, "极限" to 0.08f).forEach { (name, w) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, fontSize = 12.sp, color = WristColors.OnSurfaceDim, modifier = Modifier.padding(end = 8.dp))
                    Box(
                        Modifier.weight(1f).height(10.dp).fillMaxWidth()
                            .background(WristColors.Primary.copy(alpha = 0.25f), RoundedCornerShape(5.dp)),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(w).height(10.dp)
                                .background(WristColors.Primary, RoundedCornerShape(5.dp)),
                        )
                    }
                }
            }
        }
    }
}
