package de.andrew4224.mediawidget.stats

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class StatsAggregationTest {

    private val zone = ZoneId.of("Europe/Berlin")
    private val today = LocalDate.of(2026, 12, 23)
    private val hour = TimeUnit.HOURS.toMillis(1)

    @Test
    fun `periods go back from the current one`() {
        assertEquals(
            LocalDate.of(2026, 12, 21),
            periodStart(StatsPeriod.DAY, today, -2, DayOfWeek.MONDAY)
        )
        assertEquals(
            LocalDate.of(2026, 12, 14),
            periodStart(StatsPeriod.WEEK, today, -1, DayOfWeek.MONDAY)
        )
        assertEquals(
            LocalDate.of(2026, 12, 20),
            periodStart(StatsPeriod.WEEK, today, 0, DayOfWeek.SUNDAY)
        )
        assertEquals(
            LocalDate.of(2026, 11, 1),
            periodStart(StatsPeriod.MONTH, today, -1, DayOfWeek.MONDAY)
        )
        assertEquals(
            LocalDate.of(2025, 1, 1),
            periodStart(StatsPeriod.YEAR, today, -1, DayOfWeek.MONDAY)
        )
    }

    @Test
    fun `each period has the right number of bars`() {
        assertEquals(25, bucketBounds(StatsPeriod.DAY, today, zone).size)
        assertEquals(8, bucketBounds(StatsPeriod.WEEK, today, zone).size)
        assertEquals(29, bucketBounds(StatsPeriod.MONTH, LocalDate.of(2026, 2, 1), zone).size)
        assertEquals(13, bucketBounds(StatsPeriod.YEAR, LocalDate.of(2026, 1, 1), zone).size)
    }

    @Test
    fun `a record spanning two hours is split between their bars`() {
        val bounds = bucketBounds(StatsPeriod.DAY, today, zone)
        val record = PlayRecord(SPOTIFY, bounds[10] + hour / 2, bounds[11] + hour / 4)

        val bars = bucketTotals(listOf(record), bounds)

        assertEquals(mapOf(SPOTIFY to hour / 2), bars[10])
        assertEquals(mapOf(SPOTIFY to hour / 4), bars[11])
        assertEquals(emptyMap<String, Long>(), bars[12])
    }

    @Test
    fun `summary only counts the time inside the period`() {
        val records = listOf(
            PlayRecord(SPOTIFY, -hour, hour, "Song", "Artist"),
            PlayRecord(PODCASTS, 0, 3 * hour),
            PlayRecord(SPOTIFY, 2 * hour, 3 * hour, "Other", "Artist"),
        )

        val summary = summarize(records, 0, 4 * hour)

        assertEquals(5 * hour, summary.totalMillis)
        assertEquals(listOf(PODCASTS to 3 * hour, SPOTIFY to 2 * hour), summary.apps)
        assertEquals(listOf(Ranked("Artist", null, 2 * hour)), summary.artists)
        assertEquals(
            listOf(Ranked("Song", "Artist", hour), Ranked("Other", "Artist", hour)),
            summary.titles,
        )
    }

    @Test
    fun `artists separated by comma count each, but only once per record`() {
        val records = listOf(
            PlayRecord(SPOTIFY, 0, hour, "Duet", "A, B, A"),
            PlayRecord(SPOTIFY, hour, 3 * hour, "Solo", "B"),
        )

        val summary = summarize(records, 0, 4 * hour)

        assertEquals(
            listOf(Ranked("B", null, 3 * hour), Ranked("A", null, hour)),
            summary.artists,
        )
        assertEquals(Ranked("Duet", "A, B, A", hour), summary.titles[1])
    }

    private companion object {
        const val PODCASTS = "com.example.podcasts"
        const val SPOTIFY = "com.spotify.music"
    }
}
