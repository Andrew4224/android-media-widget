package de.andrew4224.mediawidget.media

import android.content.Context
import android.content.Intent
import android.media.session.MediaController
import android.media.session.PlaybackState.STATE_PLAYING
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.media.MediaSessions.isPlaying
import de.andrew4224.mediawidget.widget.LaunchPlayerActivity

/** Asks a player to play once it has a session and keeps asking until it actually plays. */
object PendingPlay {

    private const val TAG = "PendingPlay"

    private data class Request(val packageName: String, val time: Long, val retryMs: Long)

    private val handler = Handler(Looper.getMainLooper())

    @Volatile
    private var request: Request? = null

    @Volatile
    private var retry: Runnable? = null

    @Volatile
    private var openPlayer: Runnable? = null

    fun request(context: Context, packageName: String, openIfStuck: Boolean = true) {
        cancel()
        val pending = Request(
            packageName,
            SystemClock.elapsedRealtime(),
            AppSettings.retryInterval(context) * 1_000L,
        )
        request = pending
        val openAfter = AppSettings.openPlayerAfter(context)
        if (openIfStuck && openAfter > 0) {
            val appContext = context.applicationContext
            openPlayer = Runnable { openPlayerIfStuck(appContext, pending) }
                .also { handler.postDelayed(it, openAfter * 1_000L) }
        }
    }

    fun cancel() {
        request = null
        retry?.let(handler::removeCallbacks)
        retry = null
        openPlayer?.let(handler::removeCallbacks)
        openPlayer = null
    }

    fun startIfReady(controllers: List<MediaController>) {
        val pending = request ?: return
        val controller = controllers.firstOrNull { it.packageName == pending.packageName } ?: return
        handler.post { play(pending, controller) }
    }

    private fun play(pending: Request, controller: MediaController) {
        if (request !== pending) return
        retry?.let(handler::removeCallbacks)
        if (SystemClock.elapsedRealtime() - pending.time > StartingPlayback.timeoutMs ||
            controller.playbackState?.state == STATE_PLAYING
        ) {
            cancel()
            return
        }
        if (!controller.isPlaying()) controller.transportControls.play()
        retry =
            Runnable { play(pending, controller) }.also { handler.postDelayed(it, pending.retryMs) }
    }

    private fun openPlayerIfStuck(context: Context, pending: Request) {
        openPlayer = null
        if (request !== pending) return
        val playing = MediaSessions.activeControllers(context).any {
            it.packageName == pending.packageName && it.playbackState?.state == STATE_PLAYING
        }
        if (playing) return
        Log.i(TAG, "${pending.packageName} did not start playing, opening it")
        try {
            context.startActivity(
                Intent(context, LaunchPlayerActivity::class.java)
                    .putExtra(LaunchPlayerActivity.PACKAGE.name, pending.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: RuntimeException) {
            Log.w(TAG, "Could not open ${pending.packageName}", e)
        }
    }
}
