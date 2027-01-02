package dev.dickey.drpepper.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.dickey.drpepper.data.DayCount
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Stats
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** Dashboard ranges: chip label, day count and the hero's "Last …" caption. */
enum class DashRange(val days: Int?, val chipLabel: String, val heroLabel: String, val bucketLabel: String) {
    D7(7, "7d", "Last 7 days", "Daily"),
    D30(30, "30d", "Last 30 days", "Daily"),
    D90(90, "90d", "Last 90 days", "Weekly"),
    Y1(365, "1y", "Last 12 months", "Monthly"),
    // days = null: no cutoff. Chart buckets every month from the first entry.
    ALL(null, "All", "All time", "Monthly")
}

/** Months to bucket for All: first entry's month through today's month (12 when empty). */
internal fun allMonths(entries: List<PepperEntry>, today: LocalDate): Int {
    val first = entries.minOfOrNull { it.date() }?.withDayOfMonth(1) ?: return 12
    return (ChronoUnit.MONTHS.between(first, today.withDayOfMonth(1)).toInt() + 1).coerceAtLeast(1)
}

private val ChartLeftPad = 18.dp // room for y tick labels
internal val ShortDate = DateTimeFormatter.ofPattern("MMM d")

/**
 * The "Daily" chart card: daily bars for 7d/30d (0 stub, 1 maroon, 2+ cherry), weekly bars for
 * 90d and monthly bars for 1y, with faint grid lines + tick labels. Every mode gets a short
 * x-axis date row and a tappable bar that opens a detail card with a "See logs" shortcut.
 */
@Composable
fun DashboardChart(
    entries: List<PepperEntry>,
    range: DashRange,
    today: LocalDate,
    onSeeRange: (ClosedRange<LocalDate>) -> Unit,
    modifier: Modifier = Modifier
) {
    val daily = range == DashRange.D7 || range == DashRange.D30
    val buckets = remember(entries, range, today) {
        when (range) {
            DashRange.D7 -> Stats.dailyCounts(entries, 7, today)
            DashRange.D30 -> Stats.dailyCounts(entries, 30, today)
            DashRange.D90 -> Stats.weekBuckets(entries, 13, today)
            DashRange.Y1 -> Stats.monthBuckets(entries, 12, today)
            DashRange.ALL -> Stats.monthBuckets(entries, allMonths(entries, today), today)
        }
    }
    val ticks = when (range) {
        DashRange.D7, DashRange.D30 -> listOf(0f, 1f, 2f)
        DashRange.D90 -> listOf(0f, 7f, 14f)
        DashRange.Y1, DashRange.ALL -> listOf(0f, 10f, 20f)
    }
    var tapped by remember(entries, range) { mutableStateOf(-1) }
    val selected = if (tapped in buckets.indices) tapped else -1
    val labels = remember(buckets, range) { chartLabels(buckets, range) }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().height(if (daily) 96.dp else 112.dp)) {
            Canvas(
                Modifier.matchParentSize().pointerInput(range, buckets.size) {
                    detectTapGestures { pos ->
                        val pad = with(density) { ChartLeftPad.toPx() }
                        val slot = (size.width - pad) / buckets.size
                        tapped = ((pos.x - pad) / slot).toInt().coerceIn(0, (buckets.size - 1).coerceAtLeast(0))
                    }
                }
            ) {
                drawDashboard(buckets, daily, ticks, selected)
            }
        }
        if (labels.isNotEmpty()) {
            // X-axis date row: max 5 short labels, spread evenly, inset past the y tick gutter.
            Row(
                Modifier.fillMaxWidth().padding(start = ChartLeftPad),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labels.forEach {
                    Text(it, fontSize = 10.sp, color = FizzMuted, maxLines = 1)
                }
            }
        }
        if (selected >= 0) {
            val b = buckets[selected]
            if (daily) {
                DayDetailCard(b, entries)
            } else {
                val r = if (range == DashRange.D90) b.date..b.date.plusDays(6)
                else b.date..b.date.withDayOfMonth(b.date.lengthOfMonth())
                BucketDetailCard(rangeLabel(r), b.count) { onSeeRange(r) }
            }
        }
    }
}

/** Evenly spaced indices into 0 until [count], always including both ends, capped at [max]. */
internal fun pickLabelIndices(count: Int, max: Int): List<Int> {
    if (count <= 0) return emptyList()
    if (count <= max) return (0 until count).toList()
    if (max <= 1) return listOf(0)
    return (0 until max).map { i -> (i * (count - 1).toFloat() / (max - 1)).roundToInt() }
}

/** Short x-axis labels per bucket list: daily = start/mid/end, weekly = week starts, monthly = months. */
internal fun chartLabels(buckets: List<DayCount>, range: DashRange): List<String> {
    if (buckets.isEmpty()) return emptyList()
    return when (range) {
        DashRange.D7, DashRange.D30 ->
            listOf(0, buckets.size / 2, buckets.lastIndex).distinct().map { ShortDate.format(buckets[it].date) }
        DashRange.D90 ->
            pickLabelIndices(buckets.size, 5).map { ShortDate.format(buckets[it].date) }
        DashRange.Y1, DashRange.ALL -> {
            // Month names only while the span stays inside one year; otherwise "Jan 1" style.
            val ambiguous = buckets.first().date.year != buckets.last().date.year
            pickLabelIndices(buckets.size, 4).map { i ->
                val d = buckets[i].date
                if (ambiguous) ShortDate.format(d) else d.month.getDisplayName(TextStyle.SHORT, Locale.US)
            }
        }
    }
}

/** Pure Canvas rendering: grid lines, y ticks, bars, count labels and selection stroke. */
private fun DrawScope.drawDashboard(buckets: List<DayCount>, daily: Boolean, ticks: List<Float>, selected: Int) {
    if (buckets.isEmpty()) return
    val leftPad = ChartLeftPad.toPx()
    val topPad = if (daily) 6.dp.toPx() else 16.dp.toPx() // room for count labels above tall bars
    val bottom = size.height
    val plotH = bottom - topPad
    val tickMax = ticks.last()

    val labelSize = with(density) { 9.sp.toPx() }
    val leftPaint = Paint().apply {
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
        leftPaint.color = FizzMuted.toArgb()
        drawContext.canvas.nativeCanvas.drawText(tick.toInt().toString(), 2.dp.toPx(), y + labelSize / 3f, leftPaint)
    }

    val n = buckets.size
    val plotW = size.width - leftPad
    val slot = plotW / n
    val barW = slot * 0.62f
    val radius = CornerRadius(3.dp.toPx())
    buckets.forEachIndexed { i, b ->
        val cx = leftPad + slot * i + slot / 2
        val barH = if (daily) {
            when {
                b.count <= 0 -> 3.dp.toPx() // zero = faint stub
                else -> (plotH * b.count.coerceAtMost(2) / tickMax).coerceAtMost(plotH)
            }
        } else (plotH * b.count / tickMax).coerceAtMost(plotH)
        val top = bottom - barH
        val topLeft = Offset(cx - barW / 2, top)
        val barSize = Size(barW, barH.coerceAtLeast(1f))
        if (daily) {
            drawRoundRect(
                color = when {
                    b.count <= 0 -> FizzLine          // 0 = faint white stub
                    b.count == 1 -> FizzRedDeep       // 1 = deep maroon
                    else -> FizzRed                   // 2+ = bright cherry
                },
                topLeft = topLeft, size = barSize, cornerRadius = radius
            )
            if (i == selected) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = topLeft, size = barSize, cornerRadius = radius,
                    style = Stroke(1.5.dp.toPx())
                )
            }
        } else {
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(FizzRed, FizzRedDeep), startY = top, endY = bottom),
                topLeft = topLeft, size = barSize, cornerRadius = radius
            )
            if (i == selected) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = topLeft, size = barSize, cornerRadius = radius,
                    style = Stroke(1.5.dp.toPx())
                )
            }
            centerPaint.color = FizzText.toArgb()
            drawContext.canvas.nativeCanvas.drawText(b.count.toString(), cx, top - 3.dp.toPx(), centerPaint)
        }
    }
}

/** Detail card under weekly/monthly taps: range text, count and a "See logs" shortcut. */
@Composable
private fun BucketDetailCard(rangeText: String, count: Int, onSeeLogs: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FizzCard)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$rangeText · %d drink%s".format(count, if (count == 1) "" else "s"),
            fontSize = 12.sp, color = FizzMuted, modifier = Modifier.weight(1f), maxLines = 1
        )
        Text(
            "See logs", color = FizzRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onSeeLogs)
        )
    }
}

/** Small detail card under the daily chart: "Jan 14 · 2 drinks · place". */
@Composable
private fun DayDetailCard(bucket: DayCount, entries: List<PepperEntry>) {
    val place = entries.filter { it.date() == bucket.date }.minByOrNull { it.timestamp }?.location
    val text = buildString {
        append(ShortDate.format(bucket.date))
        append(" · ")
        append("%d drink%s".format(bucket.count, if (bucket.count == 1) "" else "s"))
        if (!place.isNullOrBlank()) {
            append(" · ")
            append(place)
        }
    }
    Text(
        text,
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FizzCard)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        fontSize = 12.sp, color = FizzMuted
    )
}

/** "Weekday" chart card content: 7 fixed-height bar tracks Mo..Su, count above, day label below. */
@Composable
fun WeekdayChart(entries: List<PepperEntry>, modifier: Modifier = Modifier) {
    val counts = Stats.byDayOfWeek(entries)
    val max = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        counts.forEachIndexed { i, c ->
            val hot = c == max && c > 0
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    c.toString(), fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                    color = if (c > 0) FizzText else FizzMuted
                )
                Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(if (c <= 0) 0.04f else (c.toFloat() / max).coerceIn(0.08f, 1f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                            .background(if (hot) FizzRed else FizzRedDeep)
                    )
                }
                Text(listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")[i], fontSize = 10.sp, color = FizzMuted)
            }
        }
    }
}

/** "Top places" proportion row: label, track bar, right-aligned count. */
@Composable
fun PlaceRow(label: String, value: Int, max: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            label, Modifier.width(78.dp), fontSize = 11.sp, color = FizzText,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Box(
            Modifier.weight(1f).height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(value.toFloat() / max.coerceAtLeast(1))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(FizzRed)
            )
        }
        Text(
            value.toString(), Modifier.width(24.dp), fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold, color = FizzMuted, textAlign = TextAlign.End
        )
    }
}