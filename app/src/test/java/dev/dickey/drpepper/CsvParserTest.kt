package dev.dickey.drpepper

import dev.dickey.drpepper.data.CsvParser
import dev.dickey.drpepper.data.Formats
import dev.dickey.drpepper.data.PepperEntry
import dev.dickey.drpepper.data.Variants
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CsvParserTest {
    private val header = "date,location,format,variant,sizeOz,quantity,rating,priceCents,notes\n"

    @Test fun parsesExportedRow() {
        val r = CsvParser.parse(header + "2026-12-22,Sonic,fountain,Original,16.0,1,5,0,iced\n")
        assertEquals(1, r.drafts.size)
        assertEquals(Formats.FOUNTAIN, r.drafts[0].format)
        assertEquals(5, r.drafts[0].rating)
        assertEquals(0, r.duplicates)
    }

    @Test fun quotedCommasAndQuotesSurvive() {
        val r = CsvParser.parse(header + "2026-12-22,\"Sonic, drive-thru\",can,Original,12.0,2,4,399,\"said \"\"hi\"\"\"\n")
        assertEquals(1, r.drafts.size)
        assertEquals("Sonic, drive-thru", r.drafts[0].location)
        assertEquals("said \"hi\"", r.drafts[0].notes)
        assertEquals(2, r.drafts[0].quantity)
    }

    @Test fun duplicatesAgainstExistingAndWithinFileAreSkipped() {
        val existing = PepperEntry(
            timestamp = LocalDate.of(2026, 12, 22).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            location = "Sonic", format = Formats.FOUNTAIN, variant = Variants.ORIGINAL, rating = 5
        )
        val row = "2026-12-22,Sonic,fountain,Original,0.0,1,5,0,\n"
        val r = CsvParser.parse(header + row + row, listOf(existing))
        assertEquals(0, r.drafts.size)
        assertEquals(2, r.duplicates)
    }

    @Test fun badDateCountsAsSkipped() {
        val r = CsvParser.parse(header + "not-a-date,Sonic,can,Original,12.0,1,5,0,\n")
        assertEquals(0, r.drafts.size)
        assertEquals(1, r.skipped)
    }

    @Test fun importedRowsSurviveSelectionFilter() {
        val csv = header + "2026-01-01,A,can,Original,0.0,1,0,0,\n2026-01-02,B,fountain,Original,0.0,1,0,0,\n"
        val r = CsvParser.parse(csv)
        assertEquals(2, r.drafts.size)
        val selected = listOf(true, false)
        val chosen = r.drafts.filterIndexed { i, _ -> selected[i] }
        assertEquals(1, chosen.size)
        assertEquals("A", chosen[0].location)
    }

    @Test fun unknownFormatAndVariantFallBackSafely() {
        val r = CsvParser.parse(header + "2026-12-22,Home,glass,Spicy,0.0,1,0,0,\n")
        assertEquals(Formats.CAN, r.drafts[0].format)
        assertEquals(Variants.ORIGINAL, r.drafts[0].variant)
    }
}