package de.andrew4224.mediawidget.widget

import android.content.Context
import android.util.Log
import android.view.KeyEvent.KEYCODE_MEDIA_NEXT
import android.view.KeyEvent.KEYCODE_MEDIA_PLAY
import android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import de.andrew4224.mediawidget.media.MediaListenerService
import de.andrew4224.mediawidget.media.MediaRepository
import de.andrew4224.mediawidget.media.MediaSessions
import de.andrew4224.mediawidget.media.MediaSessions.isPlaying
import de.andrew4224.mediawidget.media.MediaState
import de.andrew4224.mediawidget.media.PendingPlay
import de.andrew4224.mediawidget.media.StartingPlayback

/** Handles the widget buttons; previous and next also start playback like play when nothing plays. */
class PlaybackAction : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) =
        send(context, parameters[COMMAND], parameters[ACTION])

    companion object {
        private const val TAG = "PlaybackAction"
        val COMMAND = ActionParameters.Key<String>("command")
        val ACTION = ActionParameters.Key<String>("action")
        const val PREVIOUS = "previous"
        const val PLAY_PAUSE = "play_pause"
        const val NEXT = "next"
        const val SWITCH_PLAYER = "switch_player"
        const val CUSTOM_ACTION = "custom_action"

        /** Runs a widget button [command]; the app's own controls use it as well. */
        fun send(context: Context, command: String?, action: String? = null) {
            MediaListenerService.ensureConnected(context)

            val shownPackage = (MediaRepository.state.value as? MediaState.Active)?.packageName
            if (command == SWITCH_PLAYER) {
                MediaSessions.switchPlayer(context, shownPackage)
                MediaRepository.refreshAndUpdateWidgets(context)
                return
            }
            if (command == CUSTOM_ACTION) {
                action?.let {
                    MediaSessions.find(context, shownPackage)?.transportControls?.sendCustomAction(
                        it,
                        null
                    )
                }
                MediaRepository.refreshAndUpdateWidgets(context)
                return
            }
            val controller = MediaSessions.find(context, shownPackage)
            when {
                controller != null -> {
                    val controls = controller.transportControls
                    val playing = controller.isPlaying()
                    when (command) {
                        PREVIOUS -> controls.skipToPrevious()
                        NEXT -> controls.skipToNext()
                        PLAY_PAUSE -> if (playing) {
                            StartingPlayback.stop()
                            PendingPlay.cancel()
                            controls.pause()
                        }
                    }
                    if (!playing) {
                        MediaRepository.startPlayback(context)
                        PendingPlay.request(context, controller.packageName)
                        PendingPlay.startIfReady(listOf(controller))
                    }
                }

                MediaSessions.hasIgnoredSession(context) ->
                    Log.i(
                        TAG,
                        "Only ignored players have a session, dropping command $command"
                    )

                else -> {
                    Log.i(TAG, "No media session for command $command, sending media key")
                    val keyCode = when (command) {
                        PREVIOUS -> KEYCODE_MEDIA_PREVIOUS
                        NEXT -> KEYCODE_MEDIA_NEXT
                        else -> KEYCODE_MEDIA_PLAY
                    }
                    MediaRepository.startPlayback(context)
                    shownPackage?.let { PendingPlay.request(context, it) }
                    MediaSessions.dispatchMediaKey(context, keyCode)
                }
            }
            MediaRepository.refreshAndUpdateWidgets(context)
        }
    }
}
