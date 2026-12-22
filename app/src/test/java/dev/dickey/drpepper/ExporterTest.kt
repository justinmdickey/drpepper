package dev.dickey.drpepper

import dev.dickey.drpepper.data.Exporter
import dev.dickey.drpepper.data.PepperEntry
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ExporterTest {
    private val entry = PepperEntry(
        timestamp = LocalDate.of(2026, 12, 22).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        location = "Sonic, drive-thru", format = "fountain", variant = "Original", rating = 5, notes = "said \"hi\""
    )

    @Test fun csvEscapesCommasAndQuotes() {
        val csv = Exporter.toCsv(listOf(entry))
        assertTrue(csv.contains("\"Sonic, drive-thru\""))
        assertTrue(csv.contains("\"said \"\"hi\"\"\""))
    }

    @Test fun jsonEscapesQuotes() {
        assertTrue(Exporter.toJson(listOf(entry)).contains("\\\"hi\\\""))
    }
}