@file:Suppress("unused")

package de.andrew4224.mediawidget.widget

import androidx.compose.runtime.Composable
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.media.MediaSessions.SPOTIFY_PACKAGE
import de.andrew4224.mediawidget.media.MediaState

private val previewTrack: MediaState.Active
    @Composable get() = MediaState.Active(
        packageName = SPOTIFY_PACKAGE,
        title = stringResource(R.string.preview_title),
        artist = stringResource(R.string.preview_artist),
        cover = null,
        isPlaying = true,
        progress = 0.4f,
    )

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 100)
@Composable
private fun WidePreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 72)
@Composable
private fun CompactPreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 48)
@Composable
private fun FlatPreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 100)
@Composable
private fun WidePausedWithoutArtistPreview() =
    WidgetTheme { MediaWidget.WidgetContent(previewTrack.copy(artist = null, isPlaying = false)) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 160)
@Composable
private fun NarrowTallPreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 96)
@Composable
private fun NarrowTallMinimumPreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 160)
@Composable
private fun NarrowTallPausedWithoutArtistPreview() =
    WidgetTheme { MediaWidget.WidgetContent(previewTrack.copy(artist = null, isPlaying = false)) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 80)
@Composable
private fun NarrowPreview() =
    WidgetTheme { MediaWidget.WidgetContent(previewTrack.copy(isPlaying = false)) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 64, heightDp = 64)
@Composable
private fun SingleCellPreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 64, heightDp = 160)
@Composable
private fun SingleColumnTallPreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 64)
@Composable
private fun NoAccessPreview() = WidgetTheme { MediaWidget.WidgetContent(MediaState.NoAccess) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 56)
@Composable
private fun NoSessionPreview() = WidgetTheme { MediaWidget.WidgetContent(MediaState.NoSession) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 80)
@Composable
private fun NoAccessNarrowPreview() = WidgetTheme { MediaWidget.WidgetContent(MediaState.NoAccess) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 80)
@Composable
private fun NoSessionNarrowPreview() =
    WidgetTheme { MediaWidget.WidgetContent(MediaState.NoSession) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 64, heightDp = 64)
@Composable
private fun NoAccessSingleCellPreview() =
    WidgetTheme { MediaWidget.WidgetContent(MediaState.NoAccess) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 64, heightDp = 64)
@Composable
private fun NoSessionSingleCellPreview() =
    WidgetTheme { MediaWidget.WidgetContent(MediaState.NoSession) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 100)
@Composable
private fun IgnoredPlayerConnectedPreview() = WidgetTheme {
    MediaWidget.WidgetContent(
        previewTrack.copy(
            isPlaying = false,
            isRemembered = true,
            isIgnoredPlayerConnected = true,
            progress = null
        ),
    )
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 100)
@Composable
private fun SwitchPlayerPreview() =
    WidgetTheme {
        MediaWidget.WidgetContent(
            previewTrack.copy(
                playerCount = 3,
                playerPosition = 2
            )
        )
    }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 100)
@Composable
private fun DarkCoverColorPreview() {
    val track = previewTrack.copy(coverColor = 0xFF5B2333.toInt())
    WidgetTheme(coverColor = track.coverColor) { MediaWidget.WidgetContent(track) }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 100)
@Composable
private fun LightCoverColorPreview() {
    val track = previewTrack.copy(coverColor = 0xFFF2D27A.toInt())
    WidgetTheme(coverColor = track.coverColor) { MediaWidget.WidgetContent(track) }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 200, heightDp = 280)
@Composable
private fun TallPreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 320, heightDp = 380)
@Composable
private fun LargePreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

// Typical cell sizes of Android 12+ launchers in portrait: 73n - 16 dp wide, 118n - 16 dp high.
@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 130, heightDp = 220)
@Composable
private fun TwoByTwoPreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 130, heightDp = 102)
@Composable
private fun TwoByOnePreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 203, heightDp = 57)
@Composable
private fun FlatThreeByOnePreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 276, heightDp = 220)
@Composable
private fun FourByTwoPreview() = WidgetTheme { MediaWidget.WidgetContent(previewTrack) }

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 276, heightDp = 102)
@Composable
private fun LargeTextPreview() =
    WidgetTheme { MediaWidget.WidgetContent(previewTrack, WidgetStyle(textSizePercent = 130)) }
