package com.beckarby.daio.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.theme.DaioSpacing

@Immutable
data class DaioChartPoint(
    val label: String,
    val value: Float,
    val formattedValue: String,
)

@Composable
fun DaioLineChart(
    points: List<DaioChartPoint>,
    modifier: Modifier = Modifier,
    minValue: Float = 0f,
    maxValue: Float = 20f,
) {
    if (points.isEmpty()) return

    val lineColor = MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val range = (maxValue - minValue).coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DaioSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { point ->
                Text(
                    text = point.formattedValue,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(DaioSpacing.xs))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(horizontal = DaioSpacing.lg, vertical = DaioSpacing.sm),
        ) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            // 3 horizontal reference lines
            listOf(0f, 0.5f, 1f).forEach { ratio ->
                val y = size.height * ratio
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dashEffect,
                )
            }

            val stepX = if (points.size <= 1) 0f else size.width / (points.size - 1)
            val coords = points.mapIndexed { index, point ->
                val x = if (points.size == 1) size.width / 2f else index * stepX
                val normalized = ((point.value - minValue) / range).coerceIn(0f, 1f)
                val y = size.height - (normalized * size.height)
                Offset(x, y)
            }

            for (i in 0 until coords.lastIndex) {
                drawLine(
                    color = lineColor,
                    start = coords[i],
                    end = coords[i + 1],
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            coords.forEachIndexed { index, center ->
                val isLast = index == coords.lastIndex
                drawCircle(
                    color = if (isLast) accentColor else lineColor,
                    radius = 5.dp.toPx(),
                    center = center,
                )
                if (!isLast) {
                    drawCircle(
                        color = surfaceColor,
                        radius = 2.5.dp.toPx(),
                        center = center,
                    )
                }
            }
        }

        Spacer(Modifier.height(DaioSpacing.xs))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DaioSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEachIndexed { index, point ->
                val isLast = index == points.lastIndex
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (isLast) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
