package io.github.jason081112.wristdecode.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jason081112.wristdecode.ui.screens.EventDetailScreen
import io.github.jason081112.wristdecode.ui.screens.HomeTab
import io.github.jason081112.wristdecode.ui.screens.ImportScreen
import io.github.jason081112.wristdecode.ui.screens.MoreTab
import io.github.jason081112.wristdecode.ui.screens.ReportScreen
import io.github.jason081112.wristdecode.ui.screens.RhythmTab
import io.github.jason081112.wristdecode.ui.screens.SettingsScreen
import io.github.jason081112.wristdecode.ui.screens.SleepTab
import io.github.jason081112.wristdecode.ui.screens.SleepTrendScreen
import io.github.jason081112.wristdecode.ui.screens.SportDetailScreen
import io.github.jason081112.wristdecode.ui.screens.SportTab
import io.github.jason081112.wristdecode.ui.theme.WristColors

/** 根级 5 Tab + 子页路由。 */
enum class Tab(val label: String, val icon: ImageVector) {
    HOME("首页", Icons.Rounded.Home),
    SLEEP("睡眠", Icons.Rounded.Bedtime),
    SPORT("运动", Icons.AutoMirrored.Rounded.DirectionsRun),
    RHYTHM("心律", Icons.Rounded.Favorite),
    MORE("更多", Icons.Rounded.MoreHoriz),
}

/** 子页路由（无底部导航）。 */
enum class SubScreen(val title: String) {
    SLEEP_TREND("睡眠月度趋势"),
    SPORT_DETAIL("运动详情"),
    EVENT_DETAIL("事件详情"),
    IMPORT("导入健康数据"),
    REPORT("报告 · 筛查统计"),
    SETTINGS("我的 · 数据与设置"),
}

@Composable
fun AppRoot() {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME.name) }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }

    // 子页返回键处理
    BackHandler(enabled = sub != null) { sub = null }

    val currentTab = runCatching { Tab.valueOf(tab) }.getOrDefault(Tab.HOME)
    val currentSub = sub?.let { s -> runCatching { SubScreen.valueOf(s) }.getOrNull() }

    Box(Modifier.fillMaxSize().background(WristColors.Background)) {
        if (currentSub != null) {
            // 子页：全屏 + 顶部返回
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "‹ 返回",
                        fontSize = 15.sp,
                        color = WristColors.Primary,
                        modifier = Modifier
                            .clickable { sub = null }
                            .padding(8.dp),
                    )
                    Text(
                        currentSub.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                Box(Modifier.fillMaxSize()) {
                    when (currentSub) {
                        SubScreen.SLEEP_TREND -> SleepTrendScreen()
                        SubScreen.SPORT_DETAIL -> SportDetailScreen()
                        SubScreen.EVENT_DETAIL -> EventDetailScreen()
                        SubScreen.IMPORT -> ImportScreen()
                        SubScreen.REPORT -> ReportScreen()
                        SubScreen.SETTINGS -> SettingsScreen()
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = WristColors.Background,
                bottomBar = {
                    NavigationBar(containerColor = WristColors.Surface) {
                        Tab.entries.forEach { t ->
                            NavigationBarItem(
                                selected = currentTab == t,
                                onClick = { tab = t.name },
                                icon = { Icon(t.icon, contentDescription = t.label, Modifier.size(24.dp)) },
                                label = { Text(t.label, fontSize = 11.sp) },
                            )
                        }
                    }
                },
            ) { inner ->
                Box(Modifier.padding(inner).fillMaxSize()) {
                    when (currentTab) {
                        Tab.HOME -> HomeTab(
                            onOpenImport = { sub = SubScreen.IMPORT.name },
                            onOpenSleepTrend = { sub = SubScreen.SLEEP_TREND.name },
                            onOpenRhythmList = { tab = Tab.RHYTHM.name },
                            onOpenEventDetail = { sub = SubScreen.EVENT_DETAIL.name },
                            onOpenSport = { tab = Tab.SPORT.name },
                        )
                        Tab.SLEEP -> SleepTab(onOpenSleepTrend = { sub = SubScreen.SLEEP_TREND.name })
                        Tab.SPORT -> SportTab(onOpenSportDetail = { sub = SubScreen.SPORT_DETAIL.name })
                        Tab.RHYTHM -> RhythmTab(
                            onOpenEventDetail = { sub = SubScreen.EVENT_DETAIL.name },
                            onOpenReport = { sub = SubScreen.REPORT.name },
                        )
                        Tab.MORE -> MoreTab(
                            onOpenImport = { sub = SubScreen.IMPORT.name },
                            onOpenReport = { sub = SubScreen.REPORT.name },
                            onOpenSettings = { sub = SubScreen.SETTINGS.name },
                        )
                    }
                }
            }
        }
    }
}
