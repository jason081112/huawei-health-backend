package io.github.jason081112.wristdecode.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jason081112.wristdecode.ui.theme.WristColors

/** 毛玻璃风格卡片：半透明表面 + 细白描边 + 24dp 圆角。 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val clickableMod = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    Card(
        modifier = modifier.fillMaxWidth().then(clickableMod),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = WristColors.SurfaceGlass),
        border = BorderStroke(1.dp, WristColors.Border),
        content = { Column(Modifier.padding(16.dp)) { content() } },
    )
}

/** 大数字指标卡。 */
@Composable
fun MetricCard(
    label: String,
    value: String,
    unit: String? = null,
    sub: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    GlassCard(modifier = modifier, onClick = onClick) {
        Text(label, fontSize = 12.sp, color = WristColors.OnSurfaceDim)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = WristColors.OnSurface)
            if (unit != null) Text(unit, fontSize = 13.sp, color = WristColors.OnSurfaceDim)
        }
        if (sub != null) Text(sub, fontSize = 12.sp, color = WristColors.OnSurfaceDim)
    }
}

/** 区块标题。 */
@Composable
fun SectionTitle(text: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        if (trailing != null) trailing()
    }
}

/** 可点胶囊 chip。 */
@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .background(
                if (selected) WristColors.Primary.copy(alpha = 0.25f) else WristColors.Surface,
                RoundedCornerShape(50),
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text,
            fontSize = 12.sp,
            color = if (selected) WristColors.Primary else WristColors.OnSurfaceDim,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

/** 简单横向比例条（weight, color 数组）。 */
@Composable
fun RatioBar(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 12.dp,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(height).padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        segments.forEach { (w, c) ->
            Box(
                Modifier
                    .weight(w)
                    .fillMaxWidth()
                    .background(c, RoundedCornerShape(4.dp)),
            )
        }
    }
}
