package de.andrew4224.mediawidget.stats

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class StatsPeriod { DAY, WEEK, MONTH, YEAR }

data class PlayRecord(
    val packageName: String,
    val start: Long,
    val end: Long,
    val title: String? = null,
    val artist: String? = null,
)

data class Ranked(val name: String, val detail: String?, val millis: Long)

data class PeriodSummary(
    val totalMillis: Long,
    /** Listening time per player, longest first. */
    val apps: List<Pair<String, Long>>,
    val artists: List<Ranked>,
    val titles: List<Ranked>,
)

/** First day of the period [offset] periods away from the one containing [today]. */
internal fun periodStart(
    period: StatsPeriod,
    today: LocalDate,
    offset: Int,
    firstDayOfWeek: DayOfWeek
): LocalDate = when (period) {
    StatsPeriod.DAY -> today.plusDays(offset.toLong())
    StatsPeriod.WEEK -> today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        .plusWeeks(offset.toLong())

    StatsPeriod.MONTH -> today.withDayOfMonth(1).plusMonths(offset.toLong())
    StatsPeriod.YEAR -> today.withDayOfYear(1).plusYears(offset.toLong())
}

/** Bar boundaries as epoch millis: hours of a day, days of a week or month, months of a year. */
internal fun bucketBounds(period: StatsPeriod, start: LocalDate, zone: ZoneId): List<Long> {
    fun millis(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()
    return when (period) {
        StatsPeriod.DAY -> (0 until 24).map {
            start.atTime(it, 0).atZone(zone).toInstant().toEpochMilli()
        } + millis(start.plusDays(1))

        StatsPeriod.WEEK -> (0..7).map { millis(start.plusDays(it.toLong())) }
        StatsPeriod.MONTH -> (0..start.lengthOfMonth()).map { millis(start.plusDays(it.toLong())) }
        StatsPeriod.YEAR -> (0..12).map { millis(start.plusMonths(it.toLong())) }
    }
}

private fun PlayRecord.overlap(from: Long, to: Long): Long =
    (minOf(end, to) - maxOf(start, from)).coerceAtLeast(0)

/** Listening time per player in each bar between consecutive [bounds]. */
internal fun bucketTotals(records: List<PlayRecord>, bounds: List<Long>): List<Map<String, Long>> =
    bounds.zipWithNext { from, to ->
        records.groupBy { it.packageName }
            .mapValues { (_, list) -> list.sumOf { it.overlap(from, to) } }
            .filterValues { it > 0 }
    }

/** Single artists of "A, B, A": each one counts once. */
internal fun splitArtists(artist: String?): List<String> =
    artist.orEmpty().split(ARTIST_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

/** Totals of the period; artists and titles are complete lists, most played first. */
internal fun summarize(records: List<PlayRecord>, from: Long, to: Long): PeriodSummary {
    val clipped = records.map { it to it.overlap(from, to) }.filter { it.second > 0 }
    val apps = clipped.groupBy({ it.first.packageName }, { it.second })
        .mapValues { it.value.sum() }
        .toList()
        .sortedByDescending { it.second }
    val artists =
        clipped.flatMap { (record, millis) -> splitArtists(record.artist).map { it to millis } }
            .groupBy({ it.first }, { it.second })
            .map { (artist, times) -> Ranked(artist, null, times.sum()) }
            .sortedByDescending { it.millis }
    val titles = clipped.filter { !it.first.title.isNullOrBlank() }
        .groupBy({ it.first.title!! to it.first.artist }, { it.second })
        .map { (track, times) -> Ranked(track.first, track.second, times.sum()) }
        .sortedByDescending { it.millis }
    return PeriodSummary(apps.sumOf { it.second }, apps, artists, titles)
}

private const val ARTIST_SEPARATOR = ", "
