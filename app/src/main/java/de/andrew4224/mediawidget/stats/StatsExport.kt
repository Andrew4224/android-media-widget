package de.andrew4224.mediawidget.stats

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

enum class ExportFormat(val mimeType: String, val extension: String) {
    CSV("text/csv", "csv"),
    JSON("application/json", "json"),
}

/** All play records as CSV or JSON, with local times and the names of the players. */
internal fun exportRecords(
    records: List<PlayRecord>,
    format: ExportFormat,
    label: (String) -> String,
    zone: ZoneId,
): String {
    val labels = records.map { it.packageName }.distinct().associateWith(label)
    val rows = records.map { record ->
        listOf(
            record.packageName,
            labels.getValue(record.packageName),
            formatTime(record.start, zone),
            formatTime(record.end, zone),
            (record.end - record.start).coerceAtLeast(0) / 1_000,
            record.title,
            record.artist,
        )
    }
    return when (format) {
        ExportFormat.CSV -> toCsv(rows)
        ExportFormat.JSON -> toJson(rows)
    }
}

private val COLUMNS = listOf("package", "player", "start", "end", "seconds", "title", "artist")

private fun formatTime(millis: Long, zone: ZoneId): String =
    DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
        Instant.ofEpochMilli(millis).atZone(zone).truncatedTo(ChronoUnit.SECONDS),
    )

// The byte order mark lets spreadsheet apps detect UTF-8, so umlauts in titles survive.
private fun toCsv(rows: List<List<Any?>>): String = buildString {
    append('\uFEFF')
    append(COLUMNS.joinToString(",")).append("\r\n")
    rows.forEach { row ->
        append(row.joinToString(",") { value -> csvField(value?.toString().orEmpty()) })
        append("\r\n")
    }
}

private fun csvField(value: String): String =
    if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }

private fun toJson(rows: List<List<Any?>>): String = buildString {
    append("[\n")
    rows.forEachIndexed { index, row ->
        append("  {")
        append(COLUMNS.zip(row).joinToString(", ") { (key, value) ->
            val json = when (value) {
                null -> "null"
                is Number -> value.toString()
                else -> jsonString(value.toString())
            }
            "${jsonString(key)}: $json"
        })
        append(if (index < rows.lastIndex) "},\n" else "}\n")
    }
    append("]\n")
}

private fun jsonString(value: String): String = buildString {
    append('"')
    value.forEach { char ->
        when {
            char == '"' -> append("\\\"")
            char == '\\' -> append("\\\\")
            char == '\n' -> append("\\n")
            char == '\r' -> append("\\r")
            char == '\t' -> append("\\t")
            char < ' ' -> append("\\u%04x".format(char.code))
            else -> append(char)
        }
    }
    append('"')
}
