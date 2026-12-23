package dev.dickey.drpepper.data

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

    private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\n", "\\n").replace("\r", "\\r") + "\""
    private fun csv(s: String) = if (s.contains(',') || s.contains('"') || s.contains('\n')) "\"" + s.replace("\"", "\"\"") + "\"" else s
}