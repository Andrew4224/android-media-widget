package de.andrew4224.mediawidget

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import de.andrew4224.mediawidget.media.MediaSessions.SPOTIFY_PACKAGE

/** User preferences from the settings screen. */
object AppSettings {

    private const val PREFS = "settings"
    private const val KEY_PROGRESS_INTERVAL = "progress_interval"
    private const val KEY_KNOWN_PLAYERS = "known_players"
    private const val KEY_IGNORED_PLAYERS = "ignored_players"
    private const val KEY_FAVORITE_PLAYER = "favorite_player"
    private const val KEY_SELECTED_PLAYER = "selected_player"
    private const val KEY_OPEN_PLAYER_AFTER = "open_player_after"
    private const val KEY_RETRY_DURATION = "retry_duration"
    private const val KEY_RETRY_INTERVAL = "retry_interval"
    private const val KEY_OPEN_PLAYER_IF_NOT_STARTED = "open_player_if_not_started"
    private const val KEY_COVER_COLORS = "cover_colors"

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
        prefs(context).edit { putStringSet(KEY_KNOWN_PLAYERS, known + packageNames) }
    }

    fun ignoredPlayers(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_IGNORED_PLAYERS, null).orEmpty()

    /** Turning off the favorite also clears it. */
    @Synchronized
    fun setPlayerIgnored(context: Context, packageName: String, ignored: Boolean) {
        val current = ignoredPlayers(context)
        prefs(context).edit {
            putStringSet(
                KEY_IGNORED_PLAYERS,
                if (ignored) current + packageName else current - packageName
            )
            if (ignored && packageName == favoritePlayer(context)) putString(
                KEY_FAVORITE_PLAYER,
                ""
            )
        }
    }

    /** Spotify until the user picks another favorite or none (stored as an empty string). */
    fun favoritePlayer(context: Context): String? =
        prefs(context).getString(KEY_FAVORITE_PLAYER, SPOTIFY_PACKAGE)?.takeIf { it.isNotEmpty() }

    fun setFavoritePlayer(context: Context, packageName: String?) =
        prefs(context).edit { putString(KEY_FAVORITE_PLAYER, packageName.orEmpty()) }

    /** Forgotten players show up again as soon as they create a media session. */
    @Synchronized
    fun forgetPlayers(context: Context, packageNames: Collection<String>) {
        if (packageNames.isEmpty()) return
        val favorite = favoritePlayer(context)
        val selected = selectedPlayer(context)
        prefs(context).edit {
            putStringSet(KEY_KNOWN_PLAYERS, knownPlayers(context) - packageNames.toSet())
            putStringSet(KEY_IGNORED_PLAYERS, ignoredPlayers(context) - packageNames.toSet())
            if (favorite in packageNames) putString(KEY_FAVORITE_PLAYER, "")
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

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
