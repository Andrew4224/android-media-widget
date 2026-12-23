package de.andrew4224.mediawidget.media

/** What the selection needs from a media session; [handle] is the framework object behind it. */
internal data class Session<T>(val packageName: String, val isPlaying: Boolean, val handle: T)

/** The user's choices that steer which session is shown. */
internal data class SelectionSettings(
    val ignored: Set<String> = emptySet(),
    val favorites: Set<String> = emptySet(),
    val lastFavorite: String? = null,
    val selected: String? = null,
    /** Player order from the settings; players missing from it come last. */
    val order: List<String> = emptyList(),
    val lastActive: String? = null,
)

internal data class Selection<T>(
    val session: Session<T>?,
    /** Allowed players with a session in switch order, see [switchOrder]. */
    val players: List<String>,
    /** The player that plays now and should become [SelectionSettings.lastActive], if any. */
    val playing: String?,
    val isIgnoredPlayerConnected: Boolean,
    /** False once the player picked in the widget has no allowed session anymore. */
    val keepSelected: Boolean,
) {
    val playerCount: Int get() = players.size
    val canSwitch: Boolean get() = playerCount > 1
    val position: Int get() = players.indexOf(session?.packageName) + 1
}

/**
 * Picks the session to show: the player picked in the widget first, then a playing favorite, then
 * the favorite that played last or comes first in the order, then any playing session, then the
 * most recently active one.
 */
internal fun <T> selectSession(
    sessions: List<Session<T>>,
    settings: SelectionSettings
): Session<T>? =
    sessions.firstOrNull { it.packageName == settings.selected }
        ?: sessions.firstOrNull { it.isPlaying && it.packageName in settings.favorites }
        ?: favoriteOrder(settings.favorites, settings.lastFavorite, settings.order)
            .firstNotNullOfOrNull { favorite -> sessions.firstOrNull { it.packageName == favorite } }
        ?: sessions.firstOrNull { it.isPlaying }
        // NOTE: The framework orders active sessions by priority and recent activity,
        // so the first entry is treated as the "last active" session.
        ?: sessions.firstOrNull()

internal fun <T> chooseSession(
    sessions: List<Session<T>>,
    settings: SelectionSettings
): Selection<T> {
    val allowed = sessions.filter { it.packageName !in settings.ignored }
    val playingSessions = allowed.filter { it.isPlaying }
    // NOTE: The last active player keeps its place while it plays, so switching between two
    // playing players still reaches all others.
    val playing =
        settings.lastActive?.takeIf { last -> playingSessions.any { it.packageName == last } }
            ?: selectSession(playingSessions, settings)?.packageName
    val lastActive = playing
        ?: settings.lastActive?.takeIf { last -> allowed.any { it.packageName == last } }
        ?: allowed.firstOrNull()?.packageName
    return Selection(
        session = selectSession(allowed, settings),
        players = switchOrder(allowed.map { it.packageName }, settings.order, lastActive),
        playing = playing,
        isIgnoredPlayerConnected = allowed.size < sessions.size,
        keepSelected = settings.selected == null || allowed.any { it.packageName == settings.selected },
    )
}

/** Without a session to show: the remembered track, unless its player has been turned off since. */
internal fun fallbackState(
    remembered: MediaState.Active?,
    selection: Selection<*>,
    ignored: Set<String>
): MediaState =
    remembered
        ?.takeIf { it.packageName !in ignored }
        ?.copy(isIgnoredPlayerConnected = selection.isIgnoredPlayerConnected)
        ?: MediaState.NoSession

/** The last active player first, then the others in [order]; players missing from it by name. */
internal fun switchOrder(
    packageNames: List<String>,
    order: List<String>,
    lastActive: String?
): List<String> {
    val rank = order.withIndex().associate { it.value to it.index }
    return packageNames.distinct().sortedWith(
        compareBy<String> { it != lastActive }.thenBy { rank[it] ?: Int.MAX_VALUE }.thenBy { it }
    )
}

/** Favorites by preference: the one that played last, then the chosen order. */
internal fun favoriteOrder(
    favorites: Set<String>,
    lastFavorite: String?,
    order: List<String>
): List<String> = switchOrder(favorites.toList(), order, lastFavorite)

/** The player after [current] in [players], or null if there is nothing to switch to. */
internal fun nextPlayer(players: List<String>, current: String?): String? {
    if (players.size < 2) return null
    return players[(players.indexOf(current) + 1) % players.size]
}
