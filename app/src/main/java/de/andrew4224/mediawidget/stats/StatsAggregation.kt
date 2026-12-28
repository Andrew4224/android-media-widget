package de.andrew4224.mediawidget.stats

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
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

/** Splits the listening time between [from] and [to] at every [nextBoundary] and hands each piece to [add]. */
private inline fun distribute(
    records: List<PlayRecord>,
    from: Long,
    to: Long,
    zone: ZoneId,
    nextBoundary: (ZonedDateTime) -> ZonedDateTime,
    add: (ZonedDateTime, Long) -> Unit,
) {
    records.forEach { record ->
        var start = maxOf(record.start, from)
        val end = minOf(record.end, to)
        while (start < end) {
            val time = Instant.ofEpochMilli(start).atZone(zone)
            val boundary = nextBoundary(time).toInstant().toEpochMilli().coerceIn(start + 1, end)
            add(time, boundary - start)
            start = boundary
        }
    }
}

/** Listening time for each hour of the day (index 0 to 23), summed over all days. */
internal fun hourTotals(records: List<PlayRecord>, from: Long, to: Long, zone: ZoneId): List<Long> {
    val totals = LongArray(24)
    distribute(
        records,
        from,
        to,
        zone,
        { it.truncatedTo(ChronoUnit.HOURS).plusHours(1) }) { time, millis ->
        totals[time.hour] += millis
    }
    return totals.toList()
}

/**
 * Average listening time per day of the week between the days [first] and [last], both included,
 * so a weekday that occurs more often does not look busier.
 */
internal fun weekdayAverages(
    records: List<PlayRecord>,
    first: LocalDate,
    last: LocalDate,
    zone: ZoneId,
): Map<DayOfWeek, Long> {
    val from = first.atStartOfDay(zone).toInstant().toEpochMilli()
    val to = last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val totals = mutableMapOf<DayOfWeek, Long>()
    distribute(
        records,
        from,
        to,
        zone,
        { it.toLocalDate().plusDays(1).atStartOfDay(zone) }) { time, millis ->
        totals.merge(time.dayOfWeek, millis, Long::plus)
    }
    val days = mutableMapOf<DayOfWeek, Int>()
    var day = first
    while (!day.isAfter(last)) {
        days.merge(day.dayOfWeek, 1, Int::plus)
        day = day.plusDays(1)
    }
    return DayOfWeek.entries.associateWith { (totals[it] ?: 0L) / (days[it] ?: 1) }
}

/**
 * Days in a row with at least [MIN_STREAK_DAY_MS] of listening, counted back from the last entry
 * of [daily] (today). A today without listening yet does not break the streak.
 */
internal fun listeningStreak(daily: List<Long>): Int {
    val days =
        if (daily.lastOrNull()?.let { it < MIN_STREAK_DAY_MS } == true) daily.dropLast(1) else daily
    return days.asReversed().takeWhile { it >= MIN_STREAK_DAY_MS }.size
}

private const val MIN_STREAK_DAY_MS = 60_000L

/** Artists of the period that do not appear in any [earlier] artist field. */
internal fun newArtists(artists: List<Ranked>, earlier: Collection<String>): List<Ranked> {
    val known = earlier.flatMap(::splitArtists).toSet()
    return artists.filter { it.name !in known }
}

/** Titles of the period that were not played with the same artist before. */
internal fun newTitles(titles: List<Ranked>, earlier: Set<Pair<String, String?>>): List<Ranked> =
    titles.filter { (it.name to it.detail) !in earlier }

private const val ARTIST_SEPARATOR = ", "
