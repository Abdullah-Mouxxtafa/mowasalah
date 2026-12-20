package com.mowasalah.app.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mowasalah.app.ui.theme.Blue
import com.mowasalah.app.ui.theme.BlueBright
import com.mowasalah.app.ui.theme.BlueSoft
import com.mowasalah.app.ui.theme.CardWhite
import com.mowasalah.app.ui.theme.Green
import com.mowasalah.app.ui.theme.Ink
import com.mowasalah.app.ui.theme.Muted
import com.mowasalah.app.ui.theme.Red

const val DEMO_WALLET = "محفظة تجريبية — لا يتم تحويل أموال حقيقية"

@Composable
fun BusMark(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val bodyTop = size.height * 0.22f
        val bodyHeight = size.height * 0.42f
        drawRoundRect(
            color = color,
            topLeft = Offset(0f, bodyTop),
            size = Size(size.width, bodyHeight),
            cornerRadius = CornerRadius(size.height * 0.2f, size.height * 0.2f),
        )
        val wheel = size.height * 0.13f
        drawCircle(color, wheel, Offset(size.width * 0.28f, bodyTop + bodyHeight + wheel * 0.15f))
        drawCircle(color, wheel, Offset(size.width * 0.72f, bodyTop + bodyHeight + wheel * 0.15f))
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false,
    color: Color = Blue,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        modifier = modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) {
        if (busy) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
        } else {
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun AppCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardWhite,
        shadowElevation = 2.dp,
        content = content,
    )
}

@Composable
fun DemoNote(modifier: Modifier = Modifier) {
    Text(
        DEMO_WALLET,
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.9f),
        textAlign = TextAlign.Center,
    )
}

@Composable
fun MessageBanner(text: String?, color: Color = Red) {
    if (text.isNullOrBlank()) return
    Text(
        text,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.1f)).padding(12.dp),
        color = color,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}

@Composable
fun LoadingPane() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Blue)
    }
}

@Composable
fun EmptyPane(title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

data class NavItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun BottomPill(items: List<NavItem>, current: String?, onSelect: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(28.dp),
        color = CardWhite,
        shadowElevation = 8.dp,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val selected = current == item.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) Blue else Color.Transparent)
                        .clickable { onSelect(item.route) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    androidx.compose.material3.Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (selected) Color.White else Muted,
                    )
                    Text(
                        item.label,
                        color = if (selected) Color.White else Muted,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

@Composable
fun BarChart(values: List<Float>, labels: List<String>, color: Color = BlueBright) {
    val max = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    Row(
        Modifier.fillMaxWidth().height(140.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        values.forEachIndexed { index, value ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    Modifier
                        .width(18.dp)
                        .height((90f * (value / max)).dp.coerceAtLeast(4.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(color),
                )
                Spacer(Modifier.height(6.dp))
                Text(labels.getOrElse(index) { "" }, style = MaterialTheme.typography.bodyMedium, color = Muted, maxLines = 1)
            }
        }
    }
}

@Composable
fun LineChart(values: List<Float>, labels: List<String>) {
    Column(Modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            if (values.isEmpty()) return@Canvas
            val max = values.max().coerceAtLeast(1f)
            val step = if (values.size == 1) 0f else size.width / (values.size - 1)
            val points = values.mapIndexed { index, value ->
                Offset(step * index, size.height - (value / max) * (size.height - 8f) - 4f)
            }
            for (index in 0 until points.lastIndex) {
                drawLine(BlueBright, points[index], points[index + 1], strokeWidth = 6f)
            }
            points.forEach { drawCircle(Blue, 7f, it) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Muted) }
        }
    }
}

@Composable
fun SoftStat(title: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(tint).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = Ink)
        Text(title, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
}

@Composable
fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = Ink)
}

@Composable
fun BlueSoftChip(text: String) {
    Text(
        text,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(BlueSoft).padding(horizontal = 12.dp, vertical = 6.dp),
        color = Blue,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
    )
}
