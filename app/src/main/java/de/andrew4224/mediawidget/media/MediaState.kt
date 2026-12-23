package de.andrew4224.mediawidget.media

import android.graphics.Bitmap

/** Everything the widget needs to render. */
sealed interface MediaState {
    /** Notification access has not been granted, so sessions cannot be read. */
    data object NoAccess : MediaState

    /** Access granted, but no player exposes a media session and no track was remembered yet. */
    data object NoSession : MediaState

    data class Active(
        val packageName: String,
        val title: String?,
        val artist: String?,
        val cover: Bitmap?,
        val isPlaying: Boolean,
        /** Play was tapped or the player is buffering, but it does not play yet. */
        val isStarting: Boolean = false,
        val isRemembered: Boolean = false,
        /** The player has no title right now, so [title] is the previous one. */
        val isTitleStale: Boolean = false,
        /** A turned-off player holds the media keys, so play has to open [packageName] instead. */
        val isIgnoredPlayerConnected: Boolean = false,
        /** The last play tap did not start [packageName] within the timeout, so play opens it instead. */
        val isPlayFailed: Boolean = false,
        /** Allowed players with a session; with more than one the widget offers to switch. */
        val playerCount: Int = 0,
        /** Place of [packageName] among them, starting at 1, or 0 if unknown. */
        val playerPosition: Int = 0,
        val progress: Float? = null,
        /** Widget background taken from [cover], or null for the system colors. */
        val coverColor: Int? = null,
        /** Extra buttons of the player chosen in the settings that the player offers right now. */
        val actions: List<PlayerAction> = emptyList(),
    ) : MediaState {
        val canSwitchPlayer: Boolean get() = playerCount > 1
    }
}
