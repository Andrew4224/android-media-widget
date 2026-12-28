package de.andrew4224.mediawidget.stats

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsImportTest {

    private val zone = ZoneId.of("Europe/Berlin")
    private val start =
        LocalDate.of(2026, 12, 23).atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
    private val records = listOf(
        PlayRecord("com.player", start, start + 185_000, "Hello, \"World\"\nÄ", "A, B"),
        PlayRecord("com.other", start + 200_000, start + 260_000),
    )

    @Test
    fun `csv and json exports are read back`() {
        ExportFormat.entries.forEach { format ->
            val text = exportRecords(records, format, { "Player" }, zone)
            assertEquals(records, parseExport(text))
        }
    }

    @Test
    fun `stored, duplicate, empty and too old plays are skipped`() {
        val stored = setOf(importKey("com.player", start + 400))
        val records = records + listOf(
            PlayRecord("com.other", start + 200_500, start + 260_000),
            PlayRecord("com.other", start + 300_000, start + 300_000),
            PlayRecord("com.other", 1_000, 2_000),
        )
        assertEquals(
            listOf(PlayRecord("com.other", start + 200_000, start + 260_000)),
            importable(records, stored, cutoff = start),
        )
    }

    @Test(expected = Exception::class)
    fun `other files are rejected`() {
        parseExport("name,value\nfoo,bar\n")
    }
}
