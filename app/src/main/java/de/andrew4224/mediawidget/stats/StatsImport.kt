package de.andrew4224.mediawidget.stats

import java.time.OffsetDateTime

/** Reads a file written by [exportRecords]; the format is detected from its content. */
internal fun parseExport(text: String): List<PlayRecord> {
    val content = text.removePrefix("\uFEFF").trimStart()
    val rows = if (content.startsWith("[")) JsonReader(content).readRows() else readCsv(content)
    return rows.map { row ->
        PlayRecord(
            packageName = requireNotNull(row["package"]?.takeIf { it.isNotBlank() }),
            start = parseTime(requireNotNull(row["start"])),
            end = parseTime(requireNotNull(row["end"])),
            title = row["title"]?.takeIf { it.isNotEmpty() },
            artist = row["artist"]?.takeIf { it.isNotEmpty() },
        )
    }
}

/**
 * The records not stored yet and not older than [cutoff]. The export drops milliseconds, so a play
 * counts as stored when one of the same player started in the same second.
 */
internal fun importable(
    records: List<PlayRecord>,
    stored: Set<Pair<String, Long>>,
    cutoff: Long,
): List<PlayRecord> =
    records.filter { it.end > it.start && it.end >= cutoff }
        .distinctBy { importKey(it.packageName, it.start) }
        .filter { importKey(it.packageName, it.start) !in stored }

internal fun importKey(packageName: String, start: Long) =
    packageName to Math.floorDiv(start, 1_000L)

private fun parseTime(value: String): Long =
    OffsetDateTime.parse(value.trim()).toInstant().toEpochMilli()

private fun readCsv(text: String): List<Map<String, String>> {
    val lines = csvRecords(text).filter { line -> line.any { it.isNotEmpty() } }
    if (lines.isEmpty()) return emptyList()
    val header = lines.first().map { it.trim() }
    return lines.drop(1).map { fields -> header.zip(fields).toMap() }
}

private fun csvRecords(text: String): List<List<String>> {
    val records = mutableListOf<List<String>>()
    var fields = mutableListOf<String>()
    val field = StringBuilder()
    var quoted = false
    var index = 0
    while (index < text.length) {
        val char = text[index]
        when {
            quoted && char == '"' && text.getOrNull(index + 1) == '"' -> {
                field.append('"')
                index++
            }

            char == '"' -> quoted = !quoted
            quoted -> field.append(char)
            char == ',' -> {
                fields.add(field.toString())
                field.clear()
            }

            char == '\n' || char == '\r' -> {
                if (char == '\r' && text.getOrNull(index + 1) == '\n') index++
                fields.add(field.toString())
                field.clear()
                records.add(fields)
                fields = mutableListOf()
            }

            else -> field.append(char)
        }
        index++
    }
    if (field.isNotEmpty() || fields.isNotEmpty()) {
        fields.add(field.toString())
        records.add(fields)
    }
    return records
}

/** Just enough JSON for an array of flat objects with strings, numbers and null. */
private class JsonReader(private val text: String) {
    private var index = 0

    fun readRows(): List<Map<String, String?>> {
        val rows = mutableListOf<Map<String, String?>>()
        expect('[')
        if (peek() == ']') return rows.also { index++ }
        while (true) {
            rows.add(readObject())
            when (next()) {
                ',' -> continue
                ']' -> return rows
                else -> error("Expected , or ] at $index")
            }
        }
    }

    private fun readObject(): Map<String, String?> {
        val row = mutableMapOf<String, String?>()
        expect('{')
        if (peek() == '}') return row.also { index++ }
        while (true) {
            val key = readString()
            expect(':')
            row[key] = readValue()
            when (next()) {
                ',' -> continue
                '}' -> return row
                else -> error("Expected , or } at $index")
            }
        }
    }

    private fun readValue(): String? = when (peek()) {
        '"' -> readString()
        'n' -> null.also { expectWord("null") }
        else -> {
            val start = index
            while (index < text.length && text[index] !in ",}] \t\r\n") index++
            text.substring(start, index)
        }
    }

    private fun readString(): String {
        expect('"')
        val result = StringBuilder()
        while (true) {
            val char = text[index++]
            when (char) {
                '"' -> return result.toString()
                '\\' -> when (val escaped = text[index++]) {
                    'n' -> result.append('\n')
                    'r' -> result.append('\r')
                    't' -> result.append('\t')
                    'b' -> result.append('\b')
                    'f' -> result.append('\u000C')
                    'u' -> {
                        result.append(text.substring(index, index + 4).toInt(16).toChar())
                        index += 4
                    }

                    else -> result.append(escaped)
                }

                else -> result.append(char)
            }
        }
    }

    private fun expectWord(word: String) {
        skipWhitespace()
        check(text.startsWith(word, index)) { "Expected $word at $index" }
        index += word.length
    }

    private fun expect(char: Char) = check(next() == char) { "Expected $char at $index" }

    private fun next(): Char {
        skipWhitespace()
        return text[index++]
    }

    private fun peek(): Char {
        skipWhitespace()
        return text[index]
    }

    private fun skipWhitespace() {
        while (index < text.length && text[index].isWhitespace()) index++
    }
}
