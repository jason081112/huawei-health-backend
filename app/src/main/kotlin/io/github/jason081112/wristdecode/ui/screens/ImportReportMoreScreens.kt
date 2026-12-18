package io.github.jason081112.wristdecode.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jason081112.wristdecode.ui.components.GlassCard
import io.github.jason081112.wristdecode.ui.components.SectionTitle
import io.github.jason081112.wristdecode.ui.theme.WristColors

/** 导入·选择与预览（子页）。 */
@Composable
fun ImportScreen() {
    var selectedUri by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf("") }
    var previewDone by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selectedUri = uri?.lastPathSegment ?: uri?.toString()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("导入健康数据", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        GlassCard {
            Text("选择华为运动健康导出的加密 ZIP。数据仅在本机解析，不上传。", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            SectionTitle("三步")
            Text("1 选择 ZIP  2 输入密码  3 预览入库", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) {
                Text(selectedUri ?: "选择 ZIP 文件")
            }
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("ZIP 解压密码") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
        GlassCard {
            SectionTitle("dry-run 预览")
            if (previewDone) {
                Text("3,747 事件 · 0 冲突 · 0 未知", fontSize = 15.sp, color = WristColors.Ok)
            } else {
                Text("尚未预览", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { previewDone = true },
                Modifier.weight(1f),
                enabled = selectedUri != null && password.isNotEmpty(),
            ) { Text("仅预览") }
            Button(
                onClick = { importing = true },
                Modifier.weight(1f),
                enabled = selectedUri != null && password.isNotEmpty(),
            ) { Text("开始导入") }
        }
        if (importing) Text("导入中…（占位）", fontSize = 13.sp, color = WristColors.Primary)
        Text("密码仅用于本地解密，不会保存", fontSize = 11.sp, color = WristColors.OnSurfaceDim.copy(alpha = 0.7f))
    }
}

/** 报告·筛查统计（子页）。 */
@Composable
fun ReportScreen() {
    val monthly = listOf("08" to 5.6f, "09" to 5.3f, "10" to 4.8f, "11" to 6.5f, "12" to 9.2f)
    val hourly = listOf(9, 21, 24, 30, 28, 38, 12, 5, 6, 3, 4, 6, 5, 3, 1, 3, 2, 1, 0, 0, 6, 5, 2, 1)
    val maxHourly = hourly.max().toFloat()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("报告 · 筛查统计", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        GlassCard {
            SectionTitle("月度异常率")
            monthly.forEach { (m, rate) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$m 月", fontSize = 12.sp, color = WristColors.OnSurfaceDim, modifier = Modifier.padding(end = 8.dp))
                    Box(Modifier.weight(1f).height(12.dp).fillMaxWidth().background(WristColors.Primary.copy(alpha = 0.2f), RoundedCornerShape(6.dp))) {
                        Box(Modifier.fillMaxWidth(rate / 10f).height(12.dp).background(WristColors.Primary, RoundedCornerShape(6.dp)))
                    }
                    Text("${rate}%", fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
        GlassCard {
            SectionTitle("24 小时分布")
            Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                hourly.forEach { h ->
                    Box(
                        Modifier.weight(1f).height((96 * h / maxHourly).dp)
                            .background(WristColors.Secondary, RoundedCornerShape(3.dp)),
                    )
                }
            }
            Text("84% 夜间集中 · 高峰 05:00 38 次", fontSize = 12.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            SectionTitle("枚举 × 测量方式")
            Text("未见异常 1：自动 3530 · 主动 2", fontSize = 13.sp)
            Text("房颤风险 4：自动 8 · 手动 1", fontSize = 13.sp)
            Text("早搏风险 5：自动 95 · 手动 111", fontSize = 13.sp)
        }
        GlassCard {
            Text("字典 SHA-256 e211a888…cff2f1362", fontSize = 11.sp, color = WristColors.OnSurfaceDim)
            Text("去重规则版本 v1 · classification_only", fontSize = 11.sp, color = WristColors.OnSurfaceDim)
            Text("筛查不替代诊断", fontSize = 11.sp, color = WristColors.AccentWarm)
        }
    }
}

/** 更多·指标（Tab 5）。 */
@Composable
fun MoreTab(onOpenImport: () -> Unit, onOpenReport: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("更多", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            io.github.jason081112.wristdecode.ui.components.MetricCard("心率", "72", "bpm", modifier = Modifier.weight(1f))
            io.github.jason081112.wristdecode.ui.components.MetricCard("血氧", "98", "%", modifier = Modifier.weight(1f))
            io.github.jason081112.wristdecode.ui.components.MetricCard("压力", "43", modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            io.github.jason081112.wristdecode.ui.components.MetricCard("步数", "8,432", modifier = Modifier.weight(1f))
            io.github.jason081112.wristdecode.ui.components.MetricCard("VO2max", "32", modifier = Modifier.weight(1f))
            io.github.jason081112.wristdecode.ui.components.MetricCard("体重", "72.0", "kg", modifier = Modifier.weight(1f))
        }
        GlassCard {
            Text("活动小时 · 锻炼强度", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("今日 12 活动小时 · 中等强度 28 分钟", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            Text("训练恢复时间", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("18h", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = WristColors.Primary)
        }
        SectionTitle("数据与设置")
        GlassCard(onClick = onOpenImport) { Text("导入健康数据 ›", fontSize = 15.sp) }
        GlassCard(onClick = onOpenReport) { Text("报告与导出 ›", fontSize = 15.sp) }
        GlassCard(onClick = onOpenSettings) { Text("我的 · 数据与设置 ›", fontSize = 15.sp) }
    }
}

/** 我的·数据与设置（子页）。 */
@Composable
fun SettingsScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("我的 · 数据与设置", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        GlassCard {
            Text("Huawei Band 9（KIM-B29）", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("单光源 PPG · 无 ECG", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        GlassCard {
            Text("PPG 事件 3,747 · 已导入 ZIP 1 个", fontSize = 13.sp)
        }
        GlassCard { Text("数据质量 ›", fontSize = 15.sp) }
        GlassCard { Text("导入历史 ›", fontSize = 15.sp) }
        GlassCard { Text("字典版本 ›", fontSize = 15.sp) }
        GlassCard { Text("导出报告 ›", fontSize = 15.sp) }
        GlassCard {
            Text("本地隐私说明", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("数据仅存本机，不上传。", fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
    }
}
