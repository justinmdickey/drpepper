package dev.dickey.drpepper.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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

/** Dashboard ranges: chip label, day count and the hero's "Last …" caption. */
enum class DashRange(val days: Int, val chipLabel: String, val heroLabel: String) {
    D7(7, "7d", "Last 7 days"),
    D30(30, "30d", "Last 30 days"),
    D90(90, "90d", "Last 90 days"),
    Y1(365, "1y", "Last 12 months")
}

private val ChartLeftPad = 18.dp // room for y tick labels
internal val ShortDate = DateTimeFormatter.ofPattern("MMM d")

/**
 * The "Daily" chart card: daily bars for 7d/30d (0 stub, 1 maroon, 2+ cherry, tappable for a
 * detail card), weekly bars for 90d and monthly bars for 1y, with faint grid lines + tick labels.
 */
@Composable
fun DashboardChart(
    entries: List<PepperEntry>,
    range: DashRange,
    today: LocalDate,
    modifier: Modifier = Modifier
) {
    val daily = range == DashRange.D7 || range == DashRange.D30
    val buckets = remember(entries, range, today) {
        when (range) {
            DashRange.D7 -> Stats.dailyCounts(entries, 7, today)
            DashRange.D30 -> Stats.dailyCounts(entries, 30, today)
            DashRange.D90 -> Stats.weekBuckets(entries, 13, today)
            DashRange.Y1 -> Stats.monthBuckets(entries, 12, today)
        }
    }
    val ticks = when (range) {
        DashRange.D7, DashRange.D30 -> listOf(0f, 1f, 2f)
        DashRange.D90 -> listOf(0f, 7f, 14f)
        DashRange.Y1 -> listOf(0f, 10f, 20f)
    }
    var tapped by remember(entries, range) { mutableStateOf(-1) }
    val selected = if (daily && tapped in buckets.indices) tapped else -1

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().height(if (daily) 96.dp else 112.dp)) {
            Canvas(
                Modifier.matchParentSize().then(
                    if (daily) Modifier.pointerInput(range, buckets.size) {
                        detectTapGestures { pos ->
                            val pad = with(density) { ChartLeftPad.toPx() }
                            val slot = (size.width - pad) / buckets.size
                            tapped = ((pos.x - pad) / slot).toInt().coerceIn(0, (buckets.size - 1).coerceAtLeast(0))
                        }
                    } else Modifier
                )
            ) {
                drawDashboard(buckets, daily, ticks, selected)
            }
        }
        if (daily && selected >= 0) {
            DayDetailCard(buckets[selected], entries)
        }
    }
}

/** Pure Canvas rendering: grid lines, y ticks, bars, count labels and x date labels. */
private fun DrawScope.drawDashboard(buckets: List<DayCount>, daily: Boolean, ticks: List<Float>, selected: Int) {
    if (buckets.isEmpty()) return
    val leftPad = ChartLeftPad.toPx()
    val labelH = 14.dp.toPx()
    val topPad = if (daily) 6.dp.toPx() else 16.dp.toPx() // room for count labels above tall bars
    val bottom = size.height - labelH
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
            centerPaint.color = FizzText.toArgb()
            drawContext.canvas.nativeCanvas.drawText(b.count.toString(), cx, top - 3.dp.toPx(), centerPaint)
        }
    }

    if (daily && n >= 3) {
        // start / mid / end date labels under the plot
        val y = size.height - 3.dp.toPx()
        leftPaint.color = FizzMuted.toArgb()
        leftPaint.textAlign = Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText(ShortDate.format(buckets.first().date), leftPad, y, leftPaint)
        centerPaint.color = FizzMuted.toArgb()
        drawContext.canvas.nativeCanvas.drawText(ShortDate.format(buckets[n / 2].date), leftPad + plotW / 2, y, centerPaint)
        leftPaint.textAlign = Paint.Align.RIGHT
        drawContext.canvas.nativeCanvas.drawText(ShortDate.format(buckets.last().date), size.width, y, leftPaint)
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