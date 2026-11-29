package de.andrew4224.mediawidget.media

import android.os.SystemClock

/**
 * Remembers a play tap until a player actually plays, so the widget can show a spinner meanwhile,
 * and which player did not start within the timeout, so the widget can offer to open it instead.
 */
object StartingPlayback {

    const val TIMEOUT_MS = 15_000L

    @Volatile
    private var since: Long? = null

    @Volatile
    private var startingPackage: String? = null

    @Volatile
    private var failedPackage: String? = null

    fun start() {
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
        if (SystemClock.elapsedRealtime() - start <= TIMEOUT_MS) return true
        failedPackage = startingPackage
        stop()
        return false
    }
}
