package dev.dickey.drpepper.data

import java.time.LocalDate

/** First-run sample so Stats shows something. Deterministic offsets from today. */
object SampleData {
    fun drafts(today: LocalDate = LocalDate.now()): List<EntryDraft> {
        fun d(daysAgo: Int, loc: String, fmt: String, varn: String, rating: Int, qty: Int = 1, price: Int = 0, notes: String = "") =
            EntryDraft(today.minusDays(daysAgo.toLong()), loc, fmt, varn, 0.0, qty, rating, price, notes)
        return listOf(
            d(0, "Home", Formats.CAN, Variants.ORIGINAL, 5, price = 199),
            d(0, "Home", Formats.CAN, Variants.ORIGINAL, 5),
            d(1, "Sonic", Formats.FOUNTAIN, Variants.ORIGINAL, 5),
            d(2, "Kroger", Formats.BOTTLE_2L, Variants.ORIGINAL, 4, price = 299),
            d(3, "Work", Formats.CAN, Variants.ZERO, 3),
            d(4, "Sonic", Formats.FOUNTAIN, Variants.DIET, 4),
            d(5, "Home", Formats.CAN, Variants.ORIGINAL, 5, qty = 2),
            d(6, "Walmart", Formats.BOTTLE_20OZ, Variants.ORIGINAL, 4, price = 149),
            d(8, "Sonic", Formats.FOUNTAIN, Variants.ORIGINAL, 5),
            d(9, "Home", Formats.CAN, Variants.CREAMY, 4),
            d(11, "Kroger", Formats.BOTTLE_12OZ, Variants.ORIGINAL, 4, price = 249),
            d(13, "Work", Formats.CAN, Variants.ZERO, 3),
            d(15, "Home", Formats.CAN, Variants.ORIGINAL, 5),
            d(18, "Sonic", Formats.FOUNTAIN, Variants.ORIGINAL, 4),
            d(21, "Walmart", Formats.BOTTLE_2L, Variants.DIET, 3, price = 279),
            d(25, "Home", Formats.CAN, Variants.ORIGINAL, 5),
            d(29, "Diner", Formats.FOUNTAIN, Variants.CHERRY, 4)
        )
    }
}

object Exporter {
    fun toJson(entries: List<PepperEntry>): String {
        val sb = StringBuilder("[\n")
        entries.forEachIndexed { i, e ->
            sb.append("  {\"date\":\"${e.date()}\",\"location\":${q(e.location)},\"format\":${q(e.format)},")
            sb.append("\"variant\":${q(e.variant)},\"sizeOz\":${e.sizeOz},\"quantity\":${e.quantity},")
            sb.append("\"rating\":${e.rating},\"priceCents\":${e.priceCents},\"notes\":${q(e.notes)}}")
            if (i < entries.lastIndex) sb.append(",")
            sb.append("\n")
        }
        return sb.append("]").toString()
    }

    fun toCsv(entries: List<PepperEntry>): String {
        val sb = StringBuilder("date,location,format,variant,sizeOz,quantity,rating,priceCents,notes\n")
        for (e in entries) {
            sb.append(listOf(e.date().toString(), e.location, e.format, e.variant, e.sizeOz.toString(),
                e.quantity.toString(), e.rating.toString(), e.priceCents.toString(), e.notes)
                .joinToString(",") { csv(it) }).append("\n")
        }
        return sb.toString()
    }

    private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    private fun csv(s: String) = if (s.contains(',') || s.contains('"') || s.contains('\n')) "\"" + s.replace("\"", "\"\"") + "\"" else s
}