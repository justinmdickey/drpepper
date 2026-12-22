package dev.dickey.drpepper.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.dickey.drpepper.data.DayCount
import dev.dickey.drpepper.data.Formats

/** Horizontal bars — readable, no chart library. Value on the right. */
@Composable
fun HorizontalBars(items: List<Pair<String, Int>>, modifier: Modifier = Modifier, colorFor: (String) -> Color = { MaterialTheme.colorScheme.primary }) {
    if (items.isEmpty()) return
    val max = items.maxOf { it.second }.coerceAtLeast(1)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for ((label, value) in items) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(96.dp))
                Box(
                    Modifier.weight(1f).height(22.dp)
                        .padding(end = 8.dp)
                ) {
                    Canvas(Modifier.fillMaxWidth().height(22.dp)) {
                        val w = size.width * value.toFloat() / max.toFloat()
                        drawRoundRect(color = colorFor(label), topLeft = Offset.Zero, size = androidx.compose.ui.geometry.Size(w, size.height))
                    }
                }
                Text(value.toString(), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val DonutColors = listOf(
    Color(0xFFE9B949), Color(0xFFF08A4B), Color(0xFFE5646E), Color(0xFFA98BFF),
    Color(0xFF5B9BF5), Color(0xFF3CC4B5), Color(0xFF6CC56F), Color(0xFF8C8C8C)
)

@Composable
fun DonutChart(items: List<Pair<String, Int>>, modifier: Modifier = Modifier) {
    val total = items.sumOf { it.second }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(120.dp)) {
            if (total <= 0) {
                drawCircle(color = MaterialTheme.colorScheme.outline, style = Stroke(18f))
                return@Canvas
            }
            var start = -90f
            items.forEachIndexed { i, (_, value) ->
                val sweep = value.toFloat() / total.toFloat() * 360f
                drawArc(
                    color = DonutColors[i % DonutColors.size],
                    startAngle = start, sweepAngle = sweep,
                    useCenter = false, style = Stroke(18f)
                )
                start += sweep
            }
        }
        Spacer(Modifier.width(16.dp))
        Column {
            items.forEachIndexed { i, (key, value) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                    Box(Modifier.size(10.dp)) {
                        Canvas(Modifier.fillMaxWidth().height(10.dp)) { drawRect(color = DonutColors[i % DonutColors.size]) }
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("${Formats.label(key)} · $value", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** Polyline of daily counts with today labelled at the right end. */
@Composable
fun LineChart(days: List<DayCount>, modifier: Modifier = Modifier) {
    val max = (days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            if (days.size < 2) return@Canvas
            val stepX = size.width / (days.size - 1)
            val points = days.mapIndexed { i, d ->
                Offset(i * stepX, size.height - 8f - (d.count.toFloat() / max.toFloat() * (size.height - 16f)))
            }
            val color = MaterialTheme.colorScheme.primary
            for (i in 1 until points.size) drawLine(color, points[i - 1], points[i], strokeWidth = 3f)
            points.forEach { drawCircle(color, radius = 5f, center = it) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text(days.firstOrNull()?.date?.toString().orEmpty(), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.weight(1f))
            Text(days.lastOrNull()?.date?.toString().orEmpty(), style = MaterialTheme.typography.bodySmall)
        }
    }
}