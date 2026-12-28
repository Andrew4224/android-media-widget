package de.andrew4224.mediawidget

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import de.andrew4224.mediawidget.media.MediaSessions.SPOTIFY_PACKAGE
import de.andrew4224.mediawidget.media.favoriteOrder
import de.andrew4224.mediawidget.stats.StatsMode

/** User preferences from the settings screen. */
object AppSettings {

    private const val PREFS = "settings"
    private const val KEY_PROGRESS_INTERVAL = "progress_interval"
    private const val KEY_KNOWN_PLAYERS = "known_players"
    private const val KEY_IGNORED_PLAYERS = "ignored_players"
    private const val KEY_FAVORITE_PLAYER = "favorite_player"
    private const val KEY_FAVORITE_PLAYERS = "favorite_players"
    private const val KEY_LAST_FAVORITE_PLAYER = "last_favorite_player"
    private const val KEY_SELECTED_PLAYER = "selected_player"
    private const val KEY_PLAYER_ORDER = "player_order"
    private const val KEY_LAST_ACTIVE_PLAYER = "last_active_player"
    private const val KEY_OPEN_PLAYER_AFTER = "open_player_after"
    private const val KEY_RETRY_DURATION = "retry_duration"
    private const val KEY_RETRY_INTERVAL = "retry_interval"
    private const val KEY_OPEN_PLAYER_IF_NOT_STARTED = "open_player_if_not_started"
    private const val KEY_COVER_COLORS = "cover_colors"
    private const val KEY_BACKGROUND_OPACITY = "background_opacity"
    private const val KEY_CORNER_RADIUS = "corner_radius"
    private const val KEY_TEXT_SIZE = "text_size"
    private const val KEY_OWN_COLOR = "own_color"
    private const val KEY_STATS_MODE = "stats_mode"
    private const val KEY_STATS_RETENTION = "stats_retention"
    private const val KEY_STATS_BACKUP = "stats_backup"

    /** Selectable progress update intervals in seconds; 0 turns the progress off. */
    val PROGRESS_INTERVALS = listOf(0, 1, 2, 3, 5, 10)
    const val DEFAULT_PROGRESS_INTERVAL = 5

    /** Seconds after a play tap until the player is opened if it still does not play; 0 turns it off. */
    val OPEN_PLAYER_DELAYS = listOf(0, 2, 4, 6, 8, 10)
    const val DEFAULT_OPEN_PLAYER_AFTER = 4

    /** Seconds the widget keeps asking the player to play after a tap; never shorter than the longest open delay. */
    val RETRY_DURATIONS = listOf(10, 15, 20, 30, 45, 60)
    const val DEFAULT_RETRY_DURATION = 15

    /** Seconds between two requests to play while the widget keeps trying. */
    val RETRY_INTERVALS = listOf(1, 2, 3, 4, 5)
    const val DEFAULT_RETRY_INTERVAL = 2

    /** Days statistics are kept; 0 keeps them forever. */
    val STATS_RETENTIONS = listOf(30, 90, 180, 365, 730, 0)
    const val DEFAULT_STATS_RETENTION = 365

    fun statsMode(context: Context): StatsMode =
        prefs(context).getString(KEY_STATS_MODE, null)
            ?.let { name -> StatsMode.entries.firstOrNull { it.name == name } }
            ?: StatsMode.OFF

    fun setStatsMode(context: Context, mode: StatsMode) =
        prefs(context).edit { putString(KEY_STATS_MODE, mode.name) }

    fun statsRetention(context: Context): Int =
        prefs(context).getInt(KEY_STATS_RETENTION, DEFAULT_STATS_RETENTION)

    fun setStatsRetention(context: Context, days: Int) =
        prefs(context).edit { putInt(KEY_STATS_RETENTION, days) }

    /** Whether the statistics are part of Android's backup; change it only through StatsRecorder. */
    fun statsBackup(context: Context): Boolean = prefs(context).getBoolean(KEY_STATS_BACKUP, false)

    fun setStatsBackup(context: Context, enabled: Boolean) =
        prefs(context).edit(commit = true) { putBoolean(KEY_STATS_BACKUP, enabled) }

    fun progressInterval(context: Context): Int =
        prefs(context).getInt(KEY_PROGRESS_INTERVAL, DEFAULT_PROGRESS_INTERVAL)

    fun setProgressInterval(context: Context, seconds: Int) =
        prefs(context).edit { putInt(KEY_PROGRESS_INTERVAL, seconds) }

    /** Version 0.4 stored an on/off switch instead, so "off" there becomes 0 here. */
    fun openPlayerAfter(context: Context): Int {
        val prefs = prefs(context)
        val default = if (prefs.getBoolean(
                KEY_OPEN_PLAYER_IF_NOT_STARTED,
                true
            )
        ) DEFAULT_OPEN_PLAYER_AFTER else 0
        return prefs.getInt(KEY_OPEN_PLAYER_AFTER, default)
    }

    fun setOpenPlayerAfter(context: Context, seconds: Int) =
        prefs(context).edit { putInt(KEY_OPEN_PLAYER_AFTER, seconds) }

    /** Whether the widget takes its background color from the cover instead of the system colors. */
    fun coverColors(context: Context): Boolean = prefs(context).getBoolean(KEY_COVER_COLORS, true)

    fun setCoverColors(context: Context, enabled: Boolean) =
        prefs(context).edit { putBoolean(KEY_COVER_COLORS, enabled) }

    /** Selectable background opacities in percent. */
    val BACKGROUND_OPACITIES = listOf(100, 80, 60, 40, 20, 0)
    const val DEFAULT_BACKGROUND_OPACITY = 100

    fun backgroundOpacity(context: Context): Int =
        prefs(context).getInt(KEY_BACKGROUND_OPACITY, DEFAULT_BACKGROUND_OPACITY)

    fun setBackgroundOpacity(context: Context, percent: Int) =
        prefs(context).edit { putInt(KEY_BACKGROUND_OPACITY, percent) }

    /** Selectable corner radii of the widget in dp. */
    val CORNER_RADII = listOf(0, 8, 16, 24, 32)
    const val DEFAULT_CORNER_RADIUS = 16

    fun cornerRadius(context: Context): Int =
        prefs(context).getInt(KEY_CORNER_RADIUS, DEFAULT_CORNER_RADIUS)

    fun setCornerRadius(context: Context, dp: Int) =
        prefs(context).edit { putInt(KEY_CORNER_RADIUS, dp) }

    /** Selectable text sizes of title and artist in percent of the normal size. */
    val TEXT_SIZES = listOf(85, 100, 115, 130)
    const val DEFAULT_TEXT_SIZE = 100

    fun textSize(context: Context): Int = prefs(context).getInt(KEY_TEXT_SIZE, DEFAULT_TEXT_SIZE)

    fun setTextSize(context: Context, percent: Int) =
        prefs(context).edit { putInt(KEY_TEXT_SIZE, percent) }

    /** Selectable own widget colors as ARGB; they replace the system colors. */
    val OWN_COLORS = listOf(
        0xFF1DB954, 0xFF2E7D32, 0xFF00838F, 0xFF1565C0, 0xFF5E35B1,
        0xFFAD1457, 0xFFC62828, 0xFFEF6C00, 0xFFF9A825, 0xFF5D4037,
        0xFF424242, 0xFF121212, 0xFFF5F5F5,
    ).map { it.toInt() }

    /** Null uses the system colors. */
    fun ownColor(context: Context): Int? = prefs(context).let {
        if (it.contains(KEY_OWN_COLOR)) it.getInt(KEY_OWN_COLOR, 0) else null
    }

    fun setOwnColor(context: Context, color: Int?) = prefs(context).edit {
        if (color == null) remove(KEY_OWN_COLOR) else putInt(KEY_OWN_COLOR, color)
    }

    fun retryDuration(context: Context): Int =
        prefs(context).getInt(KEY_RETRY_DURATION, DEFAULT_RETRY_DURATION)

    fun setRetryDuration(context: Context, seconds: Int) =
        prefs(context).edit { putInt(KEY_RETRY_DURATION, seconds) }

    fun retryInterval(context: Context): Int =
        prefs(context).getInt(KEY_RETRY_INTERVAL, DEFAULT_RETRY_INTERVAL)

    fun setRetryInterval(context: Context, seconds: Int) =
        prefs(context).edit { putInt(KEY_RETRY_INTERVAL, seconds) }

    fun knownPlayers(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_KNOWN_PLAYERS, null).orEmpty()

    @Synchronized
    fun addKnownPlayers(context: Context, packageNames: Collection<String>) {
        val known = knownPlayers(context)
        if (known.containsAll(packageNames)) return
        val order = playerOrder(context)
        prefs(context).edit {
            putStringSet(KEY_KNOWN_PLAYERS, known + packageNames)
            putString(
                KEY_PLAYER_ORDER,
                (order + packageNames).distinct().joinToString(ORDER_SEPARATOR)
            )
        }
    }

    /** Known players in the order chosen in the settings; players from before the order existed come last, by name. */
    fun playerOrder(context: Context): List<String> {
        val stored = prefs(context).getString(KEY_PLAYER_ORDER, null)
            ?.split(ORDER_SEPARATOR)?.filter { it.isNotEmpty() }.orEmpty()
        return stored + (knownPlayers(context) - stored.toSet()).sorted()
    }

    fun setPlayerOrder(context: Context, packageNames: List<String>) =
        prefs(context).edit {
            putString(
                KEY_PLAYER_ORDER,
                packageNames.joinToString(ORDER_SEPARATOR)
            )
        }

    /** The player that played last; it comes first when switching players in the widget. */
    fun lastActivePlayer(context: Context): String? =
        prefs(context).getString(KEY_LAST_ACTIVE_PLAYER, null)

    fun setLastActivePlayer(context: Context, packageName: String) =
        prefs(context).edit { putString(KEY_LAST_ACTIVE_PLAYER, packageName) }

    fun ignoredPlayers(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_IGNORED_PLAYERS, null).orEmpty()

    /** Turning off a favorite also removes it from the favorites. */
    @Synchronized
    fun setPlayerIgnored(context: Context, packageName: String, ignored: Boolean) {
        val current = ignoredPlayers(context)
        val favorites = favoritePlayers(context)
        prefs(context).edit {
            putStringSet(
                KEY_IGNORED_PLAYERS,
                if (ignored) current + packageName else current - packageName
            )
            if (ignored && packageName in favorites) {
                putStringSet(KEY_FAVORITE_PLAYERS, favorites - packageName)
            }
        }
    }

    /** Spotify until the user picks others; version 0.5 stored a single favorite, an empty string for none. */
    fun favoritePlayers(context: Context): Set<String> {
        val prefs = prefs(context)
        prefs.getStringSet(KEY_FAVORITE_PLAYERS, null)?.let { return it.toSet() }
        return setOfNotNull(
            prefs.getString(KEY_FAVORITE_PLAYER, SPOTIFY_PACKAGE)?.takeIf { it.isNotEmpty() }
        )
    }

    @Synchronized
    fun setFavorite(context: Context, packageName: String, favorite: Boolean) {
        val favorites = favoritePlayers(context)
        prefs(context).edit {
            putStringSet(
                KEY_FAVORITE_PLAYERS,
                if (favorite) favorites + packageName else favorites - packageName
            )
        }
    }

    /** The favorite that played last; it wins among favorites that do not play. */
    fun lastFavoritePlayer(context: Context): String? =
        prefs(context).getString(KEY_LAST_FAVORITE_PLAYER, null)

    fun setLastFavoritePlayer(context: Context, packageName: String) =
        prefs(context).edit { putString(KEY_LAST_FAVORITE_PLAYER, packageName) }

    /** The favorite a tap on "Nothing is playing" opens. */
    fun preferredFavorite(context: Context): String? =
        favoriteOrder(favoritePlayers(context), lastFavoritePlayer(context), playerOrder(context))
            .firstOrNull()

    /** Forgotten players show up again as soon as they create a media session. */
    @Synchronized
    fun forgetPlayers(context: Context, packageNames: Collection<String>) {
        if (packageNames.isEmpty()) return
        val favorites = favoritePlayers(context)
        val selected = selectedPlayer(context)
        val order = playerOrder(context)
        prefs(context).edit {
            putString(
                KEY_PLAYER_ORDER,
                (order - packageNames.toSet()).joinToString(ORDER_SEPARATOR)
            )
            if (lastActivePlayer(context) in packageNames) remove(KEY_LAST_ACTIVE_PLAYER)
            putStringSet(KEY_KNOWN_PLAYERS, knownPlayers(context) - packageNames.toSet())
            putStringSet(KEY_IGNORED_PLAYERS, ignoredPlayers(context) - packageNames.toSet())
            if (favorites.any { it in packageNames }) {
                putStringSet(KEY_FAVORITE_PLAYERS, favorites - packageNames.toSet())
            }
            if (lastFavoritePlayer(context) in packageNames) remove(KEY_LAST_FAVORITE_PLAYER)
            if (selected in packageNames) remove(KEY_SELECTED_PLAYER)
        }
    }

    /** Player picked with the switch button in the widget; it wins as long as it has a session. */
    fun selectedPlayer(context: Context): String? =
        prefs(context).getString(KEY_SELECTED_PLAYER, null)

    fun setSelectedPlayer(context: Context, packageName: String?) =
        prefs(context).edit { putString(KEY_SELECTED_PLAYER, packageName) }

    fun registerListener(
        context: Context,
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) =
        prefs(context).registerOnSharedPreferenceChangeListener(listener)

    fun unregisterListener(
        context: Context,
        listener: SharedPreferences.OnSharedPreferenceChangeListener
    ) =
        prefs(context).unregisterOnSharedPreferenceChangeListener(listener)

    private const val ORDER_SEPARATOR = ","

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
