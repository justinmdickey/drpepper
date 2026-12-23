package dev.dickey.drpepper.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.dickey.drpepper.data.DayCount

/** Fizzy vertical bars: red gradient columns, rounded tops. */
@Composable
fun FizzBars(days: List<DayCount>, modifier: Modifier = Modifier, height: Int = 90) {
    val max = (days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    Row(
        modifier.height(height.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(if (days.size > 60) 0.dp else 4.dp)
    ) {
        for (d in days) {
            val h = (d.count.toFloat() / max.toFloat()).coerceIn(0.04f, 1f)
            Box(
                Modifier.weight(1f).fillMaxHeight(h)
                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                    .background(Brush.verticalGradient(listOf(FizzRed, FizzBarLow)))
            )
        }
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
        Text(value.toString(), modifier = Modifier.width(34.dp).padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, color = FizzMuted)
    }
}