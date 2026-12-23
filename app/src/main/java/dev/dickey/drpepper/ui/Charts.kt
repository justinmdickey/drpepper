package dev.dickey.drpepper.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.data.DayCount
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Stats
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Chart range modes for [AdaptiveBars]: 14 daily bars, ~13 weekly, 12 monthly. */
enum class BarRange { D14, W90, M365 }

private val ChartLeftPad = 18.dp // room for y tick labels
private val BarCountFormatter = DateTimeFormatter.ofPattern("MMM d")

/** Fizzy vertical bars: red gradient columns, rounded tops. */
@Composable
fun FizzBars(days: List<DayCount>, modifier: Modifier = Modifier, height: Int = 90, showCounts: Boolean = false) {
    val max = (days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Row(
        modifier.height(height.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(if (days.size > 60) 0.dp else 4.dp)
    ) {
        for (d in days) {
            val h = (d.count.toFloat() / max.toFloat()).coerceIn(0.04f, 1f)
            val barModifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(h)
                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                .background(Brush.verticalGradient(listOf(FizzRed, FizzBarLow)))
            if (showCounts) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        d.count.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (d.count > 0) FizzText else FizzMuted,
                        modifier = Modifier.fillMaxWidth().height(14.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Box(barModifier)
                }
            } else {
                Box(Modifier.weight(1f).fillMaxHeight(h)
                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                    .background(Brush.verticalGradient(listOf(FizzRed, FizzBarLow)))
                )
            }
        }
    }
}

/**
 * Adaptive bar chart over [entries]: one bar per day (D14), per Monday-start week (W90) or
 * per calendar month (M365), with a summary line, tap-for-detail card and y grid lines.
 */
@Composable
fun AdaptiveBars(
    entries: List<PepperEntry>,
    today: LocalDate,
    range: BarRange,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    height: Int = 150
) {
    val buckets = remember(entries, today, range) {
        when (range) {
            BarRange.D14 -> Stats.dailyCounts(entries, 14, today)
            BarRange.W90 -> Stats.weekBuckets(entries, 13, today)
            BarRange.M365 -> Stats.monthBuckets(entries, 12, today)
        }
    }
    val total = buckets.sumOf { it.count }
    val unitLabel = when (range) {
        BarRange.D14 -> "per day"
        BarRange.W90 -> "per week"
        BarRange.M365 -> "per month"
    }
    val perUnit = if (buckets.isEmpty()) 0.0 else total.toDouble() / buckets.size

    var tapped by remember(entries, range) { mutableStateOf(-1) }
    val selected = if (tapped in buckets.indices) tapped else buckets.lastIndex

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("%d drinks · %.1f %s".format(total, perUnit, unitLabel), fontSize = 12.sp, color = FizzMuted)
        Box(Modifier.fillMaxWidth().height(height.dp)) {
            Canvas(
                Modifier.matchParentSize().then(
                    if (interactive) Modifier.pointerInput(range, buckets.size) {
                        detectTapGestures { pos ->
                            val slot = (size.width - with(density) { ChartLeftPad.toPx() }) / buckets.size
                            tapped = ((pos.x - with(density) { ChartLeftPad.toPx() }) / slot).toInt().coerceIn(0, buckets.lastIndex)
                        }
                    } else Modifier
                )
            ) {
                drawAdaptive(buckets, range, selected)
            }
        }
        if (interactive && buckets.isNotEmpty()) {
            BarDetailCard(buckets[selected], entries, range)
        }
    }
}

/** Pure Canvas rendering: grid lines, y ticks, bars, count labels and x labels. */
private fun DrawScope.drawAdaptive(buckets: List<DayCount>, range: BarRange, selected: Int) {
    if (buckets.isEmpty()) return
    val leftPad = ChartLeftPad.toPx()
    val labelH = 15.dp.toPx()
    val topPad = if (range == BarRange.D14) 8.dp.toPx() else 16.dp.toPx()
    val bottom = size.height - labelH
    val plotH = bottom - topPad
    val ticks = when (range) {
        BarRange.D14 -> listOf(0f, 1f, 2f)
        BarRange.W90 -> listOf(0f, 7f, 14f)
        BarRange.M365 -> listOf(0f, 10f, 20f)
    }
    val tickMax = ticks.last()

    val labelSize = with(density) { 9.sp.toPx() }
    val tickPaint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.LEFT
        textSize = labelSize
    }
    val centerPaint = Paint().apply {
        isAntiAlias = true
        textAlign = Paint.Align.CENTER
        textSize = labelSize
    }

    for (tick in ticks) {
        val y = bottom - plotH * tick / tickMax
        drawLine(FizzLine, Offset(leftPad, y), Offset(size.width, y), strokeWidth = 1f)
        tickPaint.color = FizzMuted.toArgb()
        drawContext.canvas.nativeCanvas.drawText(tick.toInt().toString(), 2.dp.toPx(), y + labelSize / 3f, tickPaint)
    }

    val n = buckets.size
    val plotW = size.width - leftPad
    val slot = plotW / n
    val barW = slot * 0.62f
    val radius = CornerRadius(4.dp.toPx())
    buckets.forEachIndexed { i, b ->
        val cx = leftPad + slot * i + slot / 2
        val left = cx - barW / 2
        val barH = when (range) {
            BarRange.D14 -> when {
                b.count <= 0 -> 3.dp.toPx() // zero = faint stub
                else -> (plotH * b.count.coerceAtMost(2) / tickMax).coerceAtMost(plotH)
            }
            else -> (plotH * b.count / tickMax).coerceAtMost(plotH)
        }
        val top = bottom - barH
        val barSize = Size(barW, barH.coerceAtLeast(1f))
        val topLeft = Offset(left, top)
        when (range) {
            BarRange.D14 -> drawRoundRect(
                color = when {
                    b.count <= 0 -> FizzLine          // 0 = faint white stub
                    b.count == 1 -> FizzRedDeep       // 1 = deep cherry
                    else -> FizzRed                   // 2 = bright cherry
                },
                topLeft = topLeft, size = barSize, cornerRadius = radius
            )
            else -> drawRoundRect(
                brush = Brush.verticalGradient(listOf(FizzRed, FizzRedDeep), startY = top, endY = bottom),
                topLeft = topLeft, size = barSize, cornerRadius = radius
            )
        }
        if (i == selected) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = topLeft, size = barSize, cornerRadius = radius,
                style = Stroke(1.5.dp.toPx())
            )
        }
        if (range != BarRange.D14 && b.count > 0) {
            centerPaint.color = FizzText.toArgb()
            drawContext.canvas.nativeCanvas.drawText(b.count.toString(), cx, top - 3.dp.toPx(), centerPaint)
        }
        when (range) {
            BarRange.D14 -> if ((n - 1 - i) % 7 == 0) {
                // every 7 days back from today; the newest bar (today) is marked in red
                centerPaint.color = if (i == n - 1) FizzRed.toArgb() else FizzMuted.toArgb()
                drawContext.canvas.nativeCanvas.drawText(BarCountFormatter.format(b.date), cx, size.height - 3.dp.toPx(), centerPaint)
            }
            BarRange.W90 -> {} // count labels above bars are enough
            BarRange.M365 -> {
                centerPaint.color = FizzMuted.toArgb()
                drawContext.canvas.nativeCanvas.drawText(
                    b.date.month.getDisplayName(TextStyle.NARROW, Locale.US),
                    cx, size.height - 3.dp.toPx(), centerPaint
                )
            }
        }
    }
}

/** Small detail card under the chart describing the selected bucket. */
@Composable
private fun BarDetailCard(bucket: DayCount, entries: List<PepperEntry>, range: BarRange) {
    val title = when (range) {
        BarRange.D14 -> bucket.date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        BarRange.W90 -> "Week of " + bucket.date.format(DateTimeFormatter.ofPattern("MMM d"))
        BarRange.M365 -> bucket.date.format(DateTimeFormatter.ofPattern("MMMM"))
    }
    val subtitle = when (range) {
        BarRange.D14 -> when {
            bucket.count <= 0 -> "no drink"
            else -> {
                val place = entries.filter { it.date() == bucket.date }.minByOrNull { it.timestamp }?.location
                if (place.isNullOrBlank()) null else place
            }
        }
        BarRange.W90 -> "%.1f a day on average".format(bucket.count / 7.0)
        BarRange.M365 -> null
    }
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FizzCard)
            .border(1.dp, FizzLine, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = FizzText)
        val drinks = "%d drink%s".format(bucket.count, if (bucket.count == 1) "" else "s")
        Text(
            if (range == BarRange.D14 && bucket.count <= 0) subtitle ?: "no drink"
            else drinks + (subtitle?.let { " · $it" } ?: ""),
            fontSize = 12.sp, color = FizzMuted
        )
    }
}

/** Track-and-fill row used by Stats (by format, top spots). */
@Composable
fun HBarRow(label: String, value: Int, max: Int, modifier: Modifier = Modifier) {
    Row(modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.width(92.dp), style = MaterialTheme.typography.bodySmall, color = FizzText)
        Box(
            Modifier.weight(1f).height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(FizzCard)
        ) {
            Box(
                Modifier
                    .fillMaxWidth(value.toFloat() / max.coerceAtLeast(1))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(7.dp))
                    .background(Brush.horizontalGradient(listOf(FizzRed, Color(0xFF8A1226))))
            )
        }
        Text(value.toString(), modifier = Modifier.width(56.dp).padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, color = FizzMuted)
    }
}
