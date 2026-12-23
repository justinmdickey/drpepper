package dev.dickey.drpepper

import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Stats
import dev.dickey.drpepper.data.Variants
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsTest {
    private fun entry(daysAgo: Int, format: String, variant: String = Variants.ORIGINAL, rating: Int = 0, qty: Int = 1, loc: String = "") =
        PepperEntry(timestamp = LocalDate.now().minusDays(daysAgo.toLong())
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            location = loc, format = format, variant = variant, rating = rating, quantity = qty)

    private fun entryAt(date: LocalDate, format: String, qty: Int = 1, sizeOz: Double = 0.0) =
        PepperEntry(timestamp = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            format = format, quantity = qty, sizeOz = sizeOz)

    @Test fun totalsAndByFormat() {
        val entries = listOf(
            entry(0, Formats.CAN, qty = 2), entry(1, Formats.FOUNTAIN), entry(1, Formats.CAN)
        )
        assertEquals(4, Stats.total(entries))
        assertEquals(Formats.CAN to 3, Stats.byFormat(entries).first())
    }

    @Test fun lastNDaysIsZeroFilledAndOrdered() {
        val days = Stats.lastNDays(listOf(entry(0, Formats.CAN, qty = 2), entry(2, Formats.CAN)), 4)
        assertEquals(4, days.size)
        assertEquals(0, days[0].count) // 3 days ago
        assertEquals(1, days[1].count) // 2 days ago
        assertEquals(2, days[3].count) // today
    }

    @Test fun streakCountsBackFromToday() {
        val entries = listOf(entry(0, Formats.CAN), entry(1, Formats.CAN), entry(3, Formats.CAN))
        assertEquals(2, Stats.currentStreak(entries))
        assertEquals(0, Stats.currentStreak(listOf(entry(2, Formats.CAN))))
    }

    @Test fun ratingDistributionIgnoresUnrated() {
        val entries = listOf(entry(0, Formats.CAN, rating = 5), entry(0, Formats.CAN, rating = 5), entry(0, Formats.CAN))
        assertEquals(2, Stats.ratingDistribution(entries).first { it.first == 5 }.second)
        assertEquals(5.0, Stats.averageRating(entries), 0.001)
    }

    @Test fun totalOzUsesFormatDefault() {
        assertEquals(40.0, Stats.totalOz(listOf(entry(0, Formats.CAN, qty = 2), entry(0, Formats.FOUNTAIN))), 0.001)
    }

    @Test fun byDayOfWeekIsMondayFirstAndCountsQuantity() {
        // 2024-01-01 was a Monday.
        val counts = Stats.byDayOfWeek(listOf(entryAt(LocalDate.of(2024, 1, 1), Formats.CAN, qty = 3)))
        assertEquals(7, counts.size)
        assertEquals(3, counts[0])
        assertEquals(0, counts[6])
    }

    @Test fun thisMonthFiltersByYearAndMonth() {
        val entries = listOf(
            entryAt(LocalDate.of(2024, 3, 10), Formats.CAN, qty = 2),
            entryAt(LocalDate.of(2024, 2, 28), Formats.CAN),
            entryAt(LocalDate.of(2023, 3, 15), Formats.CAN)
        )
        assertEquals(2, Stats.thisMonth(entries, LocalDate.of(2024, 3, 1)))
    }

    @Test fun firstEntryIsOldestByTimestamp() {
        val first = Stats.firstEntry(listOf(
            entryAt(LocalDate.of(2024, 5, 10), Formats.CAN),
            entryAt(LocalDate.of(2024, 1, 1), Formats.CAN),
            entryAt(LocalDate.of(2024, 9, 1), Formats.CAN)
        ))
        assertEquals(LocalDate.of(2024, 1, 1), first?.date())
    }

    @Test fun weekBucketsStartOnMondayAndSumQuantity() {
        // today = Sunday 2024-01-07; its Monday-week starts 2024-01-01 (Monday).
        val today = LocalDate.of(2024, 1, 7)
        val buckets = Stats.weekBuckets(
            listOf(entryAt(LocalDate.of(2024, 1, 3), Formats.CAN, qty = 2)), 3, today
        )
        assertEquals(3, buckets.size)
        assertEquals(LocalDate.of(2023, 12, 18), buckets[0].date) // two Mondays before
        assertEquals(LocalDate.of(2024, 1, 1), buckets[2].date)
        assertEquals(2, buckets[2].count) // Wednesday lands in this week's bucket
        assertEquals(0, buckets[0].count)
    }

    @Test fun monthBucketsSpanYearBoundary() {
        // 12 months ending in January 2024 reach back to February 2023.
        val buckets = Stats.monthBuckets(
            listOf(
                entryAt(LocalDate.of(2023, 2, 1), Formats.CAN),
                entryAt(LocalDate.of(2023, 12, 25), Formats.CAN, qty = 3),
                entryAt(LocalDate.of(2024, 1, 10), Formats.CAN)
            ), 12, LocalDate.of(2024, 1, 15)
        )
        assertEquals(12, buckets.size)
        assertEquals(LocalDate.of(2023, 2, 1), buckets[0].date)
        assertEquals(1, buckets[0].count)
        assertEquals(LocalDate.of(2023, 12, 1), buckets[10].date)
        assertEquals(3, buckets[10].count)
        assertEquals(LocalDate.of(2024, 1, 1), buckets[11].date)
        assertEquals(1, buckets[11].count)
    }

    @Test fun bucketHelpersSumQuantity() {
        val day = LocalDate.of(2024, 3, 10)
        val entries = listOf(
            entryAt(day, Formats.CAN, qty = 3),
            entryAt(day, Formats.FOUNTAIN, qty = 2),
            entryAt(day.minusDays(2), Formats.CAN)
        )
        val daily = Stats.dailyCounts(entries, 14, day)
        assertEquals(5, daily.last().count)          // both of today's entries
        assertEquals(1, daily[11].count)             // two days ago (2024 is a leap year: start = Feb 26)
        assertEquals(6, Stats.weekBuckets(entries, 13, day).sumOf { it.count })
        assertEquals(6, Stats.monthBuckets(entries, 12, day).sumOf { it.count })
    }

    @Test fun totalOzUsesDefaultWhenSizeOzZero() {
        // 0.0 sizeOz means "use the format default" (see Models.kt).
        assertEquals(40.0, Stats.totalOz(listOf(
            entryAt(LocalDate.of(2024, 3, 1), Formats.CAN, qty = 2, sizeOz = 0.0),
            entryAt(LocalDate.of(2024, 3, 1), Formats.FOUNTAIN, sizeOz = 0.0)
        )), 0.001)
        assertEquals(24.0, Stats.totalOz(listOf(
            entryAt(LocalDate.of(2024, 3, 1), Formats.BOTTLE_12OZ, qty = 2, sizeOz = 0.0)
        )), 0.001)
        // An explicit sizeOz wins over the default.
        assertEquals(24.0, Stats.totalOz(listOf(
            entryAt(LocalDate.of(2024, 3, 1), Formats.CAN, qty = 2, sizeOz = 12.0)
        )), 0.001)
    }

    @Test fun topPlacesTakesTopFiveAndBundlesOther() {
        val entries = listOf(
            entryAt(LocalDate.of(2024, 1, 1), Formats.CAN).copy(location = "Work", quantity = 5),
            entryAt(LocalDate.of(2024, 1, 2), Formats.CAN).copy(location = "Home", quantity = 4),
            entryAt(LocalDate.of(2024, 1, 3), Formats.CAN).copy(location = "Sonic", quantity = 3),
            entryAt(LocalDate.of(2024, 1, 4), Formats.CAN).copy(location = "Deli", quantity = 2),
            entryAt(LocalDate.of(2024, 1, 5), Formats.CAN).copy(location = "Work", quantity = 1),
            entryAt(LocalDate.of(2024, 1, 6), Formats.CAN).copy(location = "Gas station", quantity = 2),
            entryAt(LocalDate.of(2024, 1, 7), Formats.CAN).copy(location = "Airport", quantity = 1),
            entryAt(LocalDate.of(2024, 1, 8), Formats.CAN).copy(location = "   ", quantity = 9) // blank ignored
        )
        val rows = Stats.topPlaces(entries)
        assertEquals("Work" to 6, rows[0])
        assertEquals("Home" to 4, rows[1])
        assertEquals("Sonic" to 3, rows[2])
        assertEquals("Deli" to 2, rows[3])
        assertEquals("Gas station" to 2, rows[4])
        // "Other" = Airport 1 (sum of the rest, blanks excluded)
        assertEquals(6, rows.size)
        assertEquals("Other" to 1, rows.last())
    }

    @Test fun topPlacesNoOtherWhenFew() {
        val entries = listOf(
            entryAt(LocalDate.of(2024, 1, 1), Formats.CAN).copy(location = "Work", quantity = 2)
        )
        assertEquals(listOf("Work" to 2), Stats.topPlaces(entries))
    }
}
