package de.andrew4224.mediawidget.media

import android.os.SystemClock
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.media.StartingPlayback.start

/**
 * Remembers a play tap until a player actually plays, so the widget can show a spinner meanwhile,
 * and which player did not start within the timeout, so the widget can offer to open it instead.
 */
object StartingPlayback {

    /** How long the current play tap is retried, set with each [start]. */
    @Volatile
    var timeoutMs = AppSettings.DEFAULT_RETRY_DURATION * 1_000L
        private set

    @Volatile
    private var since: Long? = null

    @Volatile
    private var startingPackage: String? = null

    @Volatile
    private var failedPackage: String? = null

    fun start(timeoutMs: Long) {
        this.timeoutMs = timeoutMs
        since = SystemClock.elapsedRealtime()
        failedPackage = null
    }

    fun stop() {
        since = null
        startingPackage = null
    }

    fun apply(state: MediaState): MediaState {
        if (state !is MediaState.Active) return state
        if (state.isPlaying && !state.isStarting) {
            stop()
            if (failedPackage == state.packageName) failedPackage = null
        }
        if (isActive()) {
            startingPackage = state.packageName
            return state.copy(isStarting = true)
        }
        return state.copy(isPlayFailed = failedPackage == state.packageName)
    }

    private fun isActive(): Boolean {
        val start = since ?: return false
        if (SystemClock.elapsedRealtime() - start <= timeoutMs) return true
        failedPackage = startingPackage
        stop()
        return false
    }
}
