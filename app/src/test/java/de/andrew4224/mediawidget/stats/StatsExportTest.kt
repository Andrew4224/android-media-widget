package de.andrew4224.mediawidget.stats

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsExportTest {

    private val zone = ZoneId.of("Europe/Berlin")
    private val start =
        LocalDate.of(2026, 12, 23).atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
    private val records = listOf(
        PlayRecord("com.player", start, start + 185_000, "Hello, \"World\"", "Artist"),
        PlayRecord("com.player", start + 200_000, start + 260_000),
    )

    @Test
    fun `csv quotes fields with commas and quotes`() {
        val lines = exportRecords(records, ExportFormat.CSV, { "Player" }, zone)
            .removePrefix("\uFEFF").split("\r\n")
        assertEquals("package,player,start,end,seconds,title,artist", lines[0])
        assertEquals(
            "com.player,Player,2026-12-23T18:00:00+01:00,2026-12-23T18:03:05+01:00,185," +
                    "\"Hello, \"\"World\"\"\",Artist",
            lines[1],
        )
        assertEquals(
            "com.player,Player,2026-12-23T18:03:20+01:00,2026-12-23T18:04:20+01:00,60,,",
            lines[2]
        )
    }

    @Test
    fun `json escapes strings and writes null for missing values`() {
        val json = exportRecords(records, ExportFormat.JSON, { "Player" }, zone)
        assertEquals(
            "[\n" +
                    "  {\"package\": \"com.player\", \"player\": \"Player\", " +
                    "\"start\": \"2026-12-23T18:00:00+01:00\", \"end\": \"2026-12-23T18:03:05+01:00\", " +
                    "\"seconds\": 185, \"title\": \"Hello, \\\"World\\\"\", \"artist\": \"Artist\"},\n" +
                    "  {\"package\": \"com.player\", \"player\": \"Player\", " +
                    "\"start\": \"2026-12-23T18:03:20+01:00\", \"end\": \"2026-12-23T18:04:20+01:00\", " +
                    "\"seconds\": 60, \"title\": null, \"artist\": null}\n" +
                    "]\n",
            json,
        )
    }
}
