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

    @Test fun totalOzUsesDefaultWhenSizeOzZero() {
        // 0.0 sizeOz means "use the format default" (see Models.kt).
        assertEquals(40.0, Stats.totalOz(listOf(
            entryAt(LocalDate.of(2024, 3, 1), Formats.CAN, qty = 2, sizeOz = 0.0),
            entryAt(LocalDate.of(2024, 3, 1), Formats.FOUNTAIN, sizeOz = 0.0)
        )), 0.001)
        assertEquals(28.0, Stats.totalOz(listOf(
            entryAt(LocalDate.of(2024, 3, 1), Formats.BOTTLE_12OZ, qty = 2, sizeOz = 0.0)
        )), 0.001)
        // An explicit sizeOz wins over the default.
        assertEquals(24.0, Stats.totalOz(listOf(
            entryAt(LocalDate.of(2024, 3, 1), Formats.CAN, qty = 2, sizeOz = 12.0)
        )), 0.001)
    }
}