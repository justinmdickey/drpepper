package dev.dickey.drpepper

import dev.dickey.drpepper.data.DayCount
import dev.dickey.drpepper.data.EntryDraft
import dev.dickey.drpepper.ui.DashRange
import dev.dickey.drpepper.ui.allMonths
import dev.dickey.drpepper.ui.chartLabels
import dev.dickey.drpepper.ui.pickLabelIndices
import dev.dickey.drpepper.ui.rangeLabel
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ChartLabelsTest {

    @Test fun pickLabelIndicesIncludesBothEnds() {
        assertEquals(listOf(0, 3, 6, 9, 12), pickLabelIndices(13, 5))
        assertEquals(listOf(0, 4, 7, 11), pickLabelIndices(12, 4))
        assertEquals(listOf(0, 1, 2, 3), pickLabelIndices(4, 5))
        assertEquals(listOf(0), pickLabelIndices(1, 5))
        assertEquals(emptyList<Int>(), pickLabelIndices(0, 5))
    }

    @Test fun dailyLabelsAreStartMidEnd() {
        val buckets = (0 until 7).map { DayCount(LocalDate.of(2025, 12, 15 + it), 0) }
        val labels = chartLabels(buckets, DashRange.D7)
        assertEquals(3, labels.size)
        assertEquals("Dec 15", labels.first())
        assertEquals("Dec 18", labels[1])
        assertEquals("Dec 21", labels.last())
    }

    @Test fun weeklyLabelsUseWeekStartsCappedAtFive() {
        val start = LocalDate.of(2025, 10, 6) // a Monday
        val buckets = (0 until 13).map { DayCount(start.plusWeeks(it.toLong()), 0) }
        val labels = chartLabels(buckets, DashRange.D90)
        assertEquals(5, labels.size)
        assertEquals("Oct 6", labels.first())
        assertEquals("Oct 27", labels[1])
        assertEquals("Dec 29", labels.last())
    }

    @Test fun monthlyLabelsWithinOneYearUseMonthNames() {
        val buckets = (0 until 12).map { DayCount(LocalDate.of(2025, 1 + it, 1), 0) }
        val labels = chartLabels(buckets, DashRange.Y1)
        assertEquals(4, labels.size)
        assertEquals(listOf("Jan", "May", "Aug", "Dec"), labels)
    }

    @Test fun monthlyLabelsAcrossYearsIncludeDay() {
        // Dec 2025 .. Jun 2026 spans two years -> "Dec 1" style labels.
        val buckets = (0..6).map { DayCount(LocalDate.of(2025, 12, 1).plusMonths(it.toLong()), 0) }
        val labels = chartLabels(buckets, DashRange.Y1)
        assertEquals("Dec 1", labels.first())
        assertEquals("Jun 1", labels.last())
    }

    @Test fun allMonthsCoversFirstEntryThroughToday() {
        val entries = listOf(
            EntryDraft(LocalDate.of(2025, 12, 15)).toEntry(),
            EntryDraft(LocalDate.of(2026, 6, 1)).toEntry()
        )
        // Dec 2025 .. Jan 2027 inclusive = 14 months.
        assertEquals(14, allMonths(entries, LocalDate.of(2027, 1, 1)))
        assertEquals(12, allMonths(emptyList(), LocalDate.of(2027, 1, 1)))
    }

    @Test fun allLabelsSpanYearsLikeMonthly() {
        val buckets = (0..13).map { DayCount(LocalDate.of(2025, 12, 1).plusMonths(it.toLong()), 0) }
        val labels = chartLabels(buckets, DashRange.ALL)
        assertEquals("Dec 1", labels.first())
        assertEquals("Jan 1", labels.last())
    }

    @Test fun rangeLabelCollapsesSameMonth() {
        val same = LocalDate.of(2026, 1, 4)..LocalDate.of(2026, 1, 10)
        assertEquals("January 4th – 10th", rangeLabel(same))
        val across = LocalDate.of(2026, 1, 28)..LocalDate.of(2026, 2, 3)
        assertEquals("January 28th – February 3rd", rangeLabel(across))
    }
}