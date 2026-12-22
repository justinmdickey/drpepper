package dev.dickey.drpepper.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.ZoneId

/** Format keys stored in the DB. Labels are for display only. */
object Formats {
    const val CAN = "can"
    const val FOUNTAIN = "fountain"
    const val BOTTLE = "bottle"
    const val BOTTLE_12OZ = "bottle_12oz"
    const val BOTTLE_20OZ = "bottle_20oz"
    const val BOTTLE_2L = "bottle_2l"
    const val OTHER = "other"

    val all = listOf(CAN, FOUNTAIN, BOTTLE, BOTTLE_12OZ, BOTTLE_20OZ, BOTTLE_2L, OTHER)

    fun label(key: String): String = when (key) {
        CAN -> "Can"
        FOUNTAIN -> "Fountain"
        BOTTLE -> "Bottle"
        BOTTLE_12OZ -> "Bottle 12 oz"
        BOTTLE_20OZ -> "Bottle 20 oz"
        BOTTLE_2L -> "Bottle 2 L"
        else -> "Other"
    }

    /** Default ounces for a format, used for the total-oz stat when sizeOz is unset. */
    fun defaultOz(key: String): Double = when (key) {
        CAN, BOTTLE_12OZ -> 12.0
        FOUNTAIN -> 16.0
        BOTTLE_20OZ -> 20.0
        BOTTLE_2L -> 67.6
        else -> 12.0
    }
}

object Variants {
    const val ORIGINAL = "Original"
    const val DIET = "Diet"
    const val ZERO = "Zero Sugar"
    const val CREAMY = "Creamy"
    const val CHERRY = "Cherry"
    const val OTHER = "Other"
    val all = listOf(ORIGINAL, DIET, ZERO, CREAMY, CHERRY, OTHER)
}

@Entity(tableName = "entries")
data class PepperEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Epoch millis of when it was drunk. */
    val timestamp: Long,
    val location: String = "",
    val format: String = Formats.CAN,
    val variant: String = Variants.ORIGINAL,
    /** Ounces, if known. 0 means use the format default. */
    val sizeOz: Double = 0.0,
    val quantity: Int = 1,
    /** 0 = unrated, else 1..5. */
    val rating: Int = 0,
    /** Price in cents, 0 = unknown. */
    val priceCents: Int = 0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun date(): LocalDate = java.time.Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
}

/** A parsed-but-not-saved entry, from the log form or an import. */
data class EntryDraft(
    val date: LocalDate,
    val location: String = "",
    val format: String = Formats.CAN,
    val variant: String = Variants.ORIGINAL,
    val sizeOz: Double = 0.0,
    val quantity: Int = 1,
    val rating: Int = 0,
    val priceCents: Int = 0,
    val notes: String = ""
) {
    fun toEntry(atMillis: Long = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()): PepperEntry =
        PepperEntry(
            timestamp = atMillis,
            location = location.trim(),
            format = format,
            variant = variant,
            sizeOz = sizeOz,
            quantity = quantity.coerceAtLeast(1),
            rating = rating.coerceIn(0, 5),
            priceCents = priceCents.coerceAtLeast(0),
            notes = notes.trim()
        )
}