package dev.dickey.drpepper.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DayCount(val date: LocalDate, val count: Int)

object Stats {
    fun total(entries: List<PepperEntry>): Int = entries.sumOf { it.quantity }

    fun byFormat(entries: List<PepperEntry>): List<Pair<String, Int>> =
        entries.groupingBy { it.format }.fold(0) { acc, e -> acc + e.quantity }
            .entries.sortedByDescending { it.value }.map { it.key to it.value }

    fun byVariant(entries: List<PepperEntry>): List<Pair<String, Int>> =
        entries.groupingBy { it.variant }.fold(0) { acc, e -> acc + e.quantity }
            .entries.sortedByDescending { it.value }.map { it.key to it.value }

    fun byLocation(entries: List<PepperEntry>): List<Pair<String, Int>> =
        entries.filter { it.location.isNotBlank() }
            .groupingBy { it.location.trim() }.fold(0) { acc, e -> acc + e.quantity }
            .entries.sortedByDescending { it.value }.take(8).map { it.key to it.value }

    /** Top [n] locations by drinks (quantity); the rest are bundled into an "Other" row. */
    fun topPlaces(entries: List<PepperEntry>, n: Int = 5): List<Pair<String, Int>> {
        val ranked = entries.filter { it.location.isNotBlank() }
            .groupingBy { it.location.trim() }.fold(0) { acc, e -> acc + e.quantity }
            .entries.sortedByDescending { it.value }.map { it.key to it.value }
        if (ranked.size <= n) return ranked
        val other = ranked.drop(n).sumOf { it.second }
        return ranked.take(n) + ("Other" to other)
    }

    fun ratingDistribution(entries: List<PepperEntry>): List<Pair<Int, Int>> =
        (1..5).map { star -> star to entries.count { it.rating == star } }

    fun averageRating(entries: List<PepperEntry>): Double {
        val rated = entries.filter { it.rating > 0 }
        return if (rated.isEmpty()) 0.0 else rated.map { it.rating }.average()
    }

    fun totalOz(entries: List<PepperEntry>): Double =
        entries.sumOf { (if (it.sizeOz > 0) it.sizeOz else Formats.defaultOz(it.format)) * it.quantity }

    /** One row per day, oldest to newest, zero-filled. */
    fun lastNDays(entries: List<PepperEntry>, days: Int, today: LocalDate = LocalDate.now()): List<DayCount> {
        val start = today.minusDays((days - 1).toLong())
        val perDay = entries.groupingBy { it.date() }.fold(0) { acc, e -> acc + e.quantity }
        return (0 until days).map { offset ->
            val d = start.plusDays(offset.toLong())
            DayCount(d, perDay[d] ?: 0)
        }
    }

    /** Daily quantity counts, zero-filled oldest-to-newest. Used by the adaptive bar chart. */
    fun dailyCounts(entries: List<PepperEntry>, days: Int, today: LocalDate = LocalDate.now()): List<DayCount> =
        lastNDays(entries, days, today)

    /** Monday-start date of the week containing [date]. */
    fun weekStart(date: LocalDate): LocalDate = date.minusDays((date.dayOfWeek.value - 1).toLong())

    /** Monday-start week buckets, [weeks] of them oldest-to-newest; newest starts on this week's Monday. */
    fun weekBuckets(entries: List<PepperEntry>, weeks: Int, today: LocalDate = LocalDate.now()): List<DayCount> {
        val start = weekStart(today).minusWeeks((weeks - 1).toLong())
        val perWeek = entries.groupingBy { weekStart(it.date()) }.fold(0) { acc, e -> acc + e.quantity }
        return (0 until weeks).map { w ->
            val monday = start.plusWeeks(w.toLong())
            DayCount(monday, perWeek[monday] ?: 0)
        }
    }

    /** Calendar-month buckets, [months] of them oldest-to-newest; each date is the first of the month. */
    fun monthBuckets(entries: List<PepperEntry>, months: Int, today: LocalDate = LocalDate.now()): List<DayCount> {
        val start = today.withDayOfMonth(1).minusMonths((months - 1).toLong())
        val perMonth = entries.groupingBy { it.date().withDayOfMonth(1) }.fold(0) { acc, e -> acc + e.quantity }
        return (0 until months).map { m ->
            val first = start.plusMonths(m.toLong())
            DayCount(first, perMonth[first] ?: 0)
        }
    }

    /** Counts Mon..Sun across all entries (quantity). */
    fun byDayOfWeek(entries: List<PepperEntry>): List<Int> {
        val counts = IntArray(7)
        for (e in entries) counts[e.date().dayOfWeek.value - 1] += e.quantity
        return counts.toList()
    }

    /** Average drinks per active day over the last `days` days. */
    fun perDay(entries: List<PepperEntry>, days: Int, today: LocalDate = LocalDate.now()): Double {
        if (days <= 0) return 0.0
        val start = today.minusDays((days - 1).toLong())
        return entries.filter { !it.date().isBefore(start) }.sumOf { it.quantity }.toDouble() / days
    }

    fun thisWeek(entries: List<PepperEntry>, today: LocalDate = LocalDate.now()): Int =
        entries.filter { !it.date().isBefore(today.minusDays(6)) }.sumOf { it.quantity }

    /** Consecutive days ending today (or yesterday, if today has none yet) with at least one entry. */
    fun currentStreak(entries: List<PepperEntry>, today: LocalDate = LocalDate.now()): Int {
        val days = entries.map { it.date() }.toSet()
        var cursor = if (today in days) today else today.minusDays(1)
        if (cursor !in days) return 0
        var streak = 0
        while (cursor in days) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun thisMonth(entries: List<PepperEntry>, today: LocalDate = LocalDate.now()): Int =
        entries.filter { it.date().year == today.year && it.date().monthValue == today.monthValue }
            .sumOf { it.quantity }

    /** Oldest entry, for the "first sip" card. */
    fun firstEntry(entries: List<PepperEntry>): PepperEntry? = entries.minByOrNull { it.timestamp }

    fun favoriteFormat(entries: List<PepperEntry>): String? =
        byFormat(entries).firstOrNull()?.let { Formats.label(it.first) }

    fun favoriteLocation(entries: List<PepperEntry>): String? =
        byLocation(entries).firstOrNull()?.first

    fun daysSinceFirst(entries: List<PepperEntry>): Long? {
        if (entries.isEmpty()) return null
        return ChronoUnit.DAYS.between(entries.minOf { it.date() }, LocalDate.now()) + 1
    }
}