package dev.dickey.drpepper.data

import java.time.LocalDate

data class CsvImportResult(
    val drafts: List<EntryDraft>,
    /** Rows that matched an existing entry and were left out. */
    val duplicates: Int,
    /** Rows that could not be parsed. */
    val skipped: Int
)

/**
 * Reads the exact format Exporter.toCsv writes:
 * date,location,format,variant,sizeOz,quantity,rating,priceCents,notes
 * Header is optional. Duplicates (same date, location, format, variant, quantity,
 * rating, price and notes) against existing entries or earlier rows in the same
 * file are dropped, never re-saved.
 */
object CsvParser {

    fun parse(csv: String, existing: List<PepperEntry> = emptyList()): CsvImportResult {
        val seen = existing.map { it.dedupKey() }.toMutableSet()
        val drafts = mutableListOf<EntryDraft>()
        var duplicates = 0
        var skipped = 0
        for (line in splitLines(csv)) {
            val fields = splitRow(line)
            if (fields.isEmpty() || fields.all { it.isBlank() }) continue
            if (fields[0].equals("date", ignoreCase = true)) continue // header
            val draft = runCatching { toDraft(fields) }.getOrNull()
            if (draft == null) { skipped++; continue }
            if (!seen.add(draft.dedupKey())) { duplicates++; continue }
            drafts.add(draft)
        }
        return CsvImportResult(drafts, duplicates, skipped)
    }

    private fun toDraft(f: List<String>): EntryDraft {
        if (f.size < 4) throw IllegalArgumentException("too few columns")
        val date = LocalDate.parse(f[0].trim())
        val format = Formats.all.firstOrNull { it.equals(f[2].trim(), ignoreCase = true) } ?: Formats.CAN
        val variant = Variants.all.firstOrNull { it.equals(f[3].trim(), ignoreCase = true) } ?: Variants.ORIGINAL
        return EntryDraft(
            date = date,
            location = f.getOrNull(1).orEmpty(),
            format = format,
            variant = variant,
            sizeOz = f.getOrNull(4)?.toDoubleOrNull() ?: 0.0,
            quantity = (f.getOrNull(5)?.toIntOrNull() ?: 1).coerceIn(1, 99),
            rating = (f.getOrNull(6)?.toIntOrNull() ?: 0).coerceIn(0, 5),
            priceCents = (f.getOrNull(7)?.toIntOrNull() ?: 0).coerceAtLeast(0),
            notes = f.getOrNull(8).orEmpty()
        )
    }

    private fun PepperEntry.dedupKey(): String =
        "${date()}|${location.trim().lowercase()}|${format.lowercase()}|${variant.lowercase()}|$quantity|$rating|$priceCents|${notes.trim().lowercase()}"

    private fun EntryDraft.dedupKey(): String =
        "$date|${location.trim().lowercase()}|${format.lowercase()}|${variant.lowercase()}|$quantity|$rating|$priceCents|${notes.trim().lowercase()}"

    /** Split on newlines that are not inside quotes. */
    fun splitLines(csv: String): List<String> {
        val lines = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        for (c in csv) {
            when {
                c == '"' -> { inQuotes = !inQuotes; sb.append(c) }
                (c == '\n' || c == '\r') && !inQuotes -> {
                    if (sb.isNotEmpty()) { lines.add(sb.toString()); sb.clear() }
                }
                else -> sb.append(c)
            }
        }
        if (sb.isNotEmpty()) lines.add(sb.toString())
        return lines
    }

    /** One RFC-4180-ish row: quoted fields, doubled quotes, commas inside quotes. */
    fun splitRow(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                inQuotes && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> { out.add(sb.toString()); sb.clear() }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }
}