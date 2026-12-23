package de.andrew4224.mediawidget.stats

/** Which players are recorded in the statistics. */
enum class StatsMode { OFF, FAVORITES, ENABLED, ALL }

internal fun isRecorded(
    mode: StatsMode,
    packageName: String,
    favorites: Set<String>,
    ignored: Set<String>
): Boolean = when (mode) {
    StatsMode.OFF -> false
    StatsMode.FAVORITES -> packageName in favorites
    StatsMode.ENABLED -> packageName !in ignored
    StatsMode.ALL -> true
}

/** A player that plays right now; title and artist are only kept for favorites. */
internal data class Playing(val packageName: String, val title: String?, val artist: String?)

internal interface PlayStore {
    fun insert(packageName: String, start: Long, end: Long, title: String?, artist: String?): Long
    fun setEnd(id: Long, end: Long)
}

/** Turns snapshots of the playing players into play records with a start and an end. */
internal class StatsTracker(private val store: PlayStore) {

    private data class Open(val id: Long, val playing: Playing)

    private val open = mutableMapOf<String, Open>()

    fun update(now: Long, playing: List<Playing>) {
        val current = playing.associateBy { it.packageName }
        open.values.removeAll { record ->
            val ended = current[record.playing.packageName] != record.playing
            if (ended) store.setEnd(record.id, now)
            ended
        }
        current.values.forEach { player ->
            val record = open[player.packageName]
            if (record != null) {
                store.setEnd(record.id, now)
            } else {
                val id = store.insert(player.packageName, now, now, player.title, player.artist)
                open[player.packageName] = Open(id, player)
            }
        }
    }

    /** Forgets the open records, e.g. after they were deleted. */
    fun reset() = open.clear()
}
