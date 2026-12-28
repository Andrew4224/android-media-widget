package de.andrew4224.mediawidget.widget

import android.content.Context
import android.graphics.drawable.Icon
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.media.MediaListenerService
import de.andrew4224.mediawidget.media.MediaRepository
import de.andrew4224.mediawidget.media.MediaState
import de.andrew4224.mediawidget.ui.MainActivity

/** Glance previews in Android Studio cannot show the embedded track layout, so they get plain text. */
private val LocalScrollingTitle = staticCompositionLocalOf { false }

/** Factor for the text size of title and artist. */
private val LocalTextScale = staticCompositionLocalOf { 1f }

class MediaWidget : GlanceAppWidget() {

    // NOTE: Exact instead of Responsive, because the cover is sized to the real widget height
    // and the buttons stretch over the remaining area.
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // Re-read on every (re)start so the widget is correct even after process death.
        MediaListenerService.ensureConnected(context)
        MediaRepository.refresh(context)
        WidgetStyle.refresh(context)
        provideContent {
            val state by MediaRepository.state.collectAsState()
            val style by WidgetStyle.current.collectAsState()
            CompositionLocalProvider(LocalScrollingTitle provides true) {
                WidgetTheme(
                    coverColor = (state as? MediaState.Active)?.coverColor ?: style.ownColor
                ) {
                    WidgetContent(state, style)
                }
            }
        }
    }

    companion object {
        /** Below this width the cover is hidden. */
        private val MIN_WIDTH_FOR_INFO = 200.dp

        /** Below this width messages are shown as an icon and only play/pause is offered. */
        private val MIN_WIDTH_FOR_MESSAGE_TEXT = 100.dp

        /** Narrow widgets below this height show only the three buttons. */
        private val MIN_HEIGHT_FOR_NARROW_INFO = 96.dp

        /** Below this height the buttons sit next to the text instead of below it. */
        private val MIN_HEIGHT_FOR_STACKED = 72.dp

        /** Below the text the buttons get at least this much height, else the text shares one line. */
        private val MIN_BUTTONS_HEIGHT = 36.dp

        /** Taller buttons only look stretched; the rest of the room is left around them. */
        private val MAX_BUTTONS_HEIGHT = 64.dp

        /** Flat widgets drop the cover rather than squeezing the buttons below this width. */
        private val MIN_FLAT_BUTTONS_WIDTH = 96.dp

        // Heights of title and artist at text size 100 %, measured from the 16 sp and 14 sp lines.
        private val ONE_LINE_HEIGHT = 22.dp
        private val TWO_LINES_HEIGHT = 41.dp
        private val PADDING = 6.dp

        /** Room kept for title and buttons next to the cover. */
        private val MIN_WIDTH_BESIDE_COVER = 140.dp
        private val TALL_BUTTONS_HEIGHT = 56.dp
        private val MIN_TALL_COVER_SIZE = 48.dp

        /** Extra player buttons are only shown as far as this much room stays for the title. */
        private val MIN_TITLE_WIDTH = 80.dp
        private val SMALL_BUTTON_SIZE = 28.dp

        @Composable
        internal fun WidgetContent(state: MediaState, style: WidgetStyle = WidgetStyle()) =
            CompositionLocalProvider(LocalTextScale provides style.textSizePercent / 100f) {
                WidgetFrame(state, style)
            }

        @Composable
        private fun WidgetFrame(state: MediaState, style: WidgetStyle) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .appWidgetBackground()
                    .cornerRadius(style.cornerRadiusDp.dp)
                    .background(widgetBackground(style.opacityPercent)),
            ) {
                val active = state as? MediaState.Active
                val progress = active?.progress
                if (progress != null) {
                    Box(
                        GlanceModifier.width(LocalSize.current.width * progress).fillMaxHeight()
                            .background(progressOverlay(active?.coverColor ?: style.ownColor))
                    ) {}
                }
                Box(
                    modifier = GlanceModifier.fillMaxSize().padding(PADDING),
                    contentAlignment = Alignment.Center
                ) {
                    Content(state)
                }
            }
        }

        @Composable
        private fun Content(state: MediaState) {
            when (state) {
                MediaState.NoAccess -> Message(
                    text = stringResource(R.string.widget_grant_access),
                    icon = R.drawable.ic_lock,
                    onClick = actionStartActivity<MainActivity>(),
                )

                MediaState.NoSession -> Message(
                    text = stringResource(R.string.widget_nothing_playing),
                    icon = R.drawable.ic_help,
                    onClick = openPlayer(packageName = null),
                )

                is MediaState.Active -> Player(state)
            }
        }

        @Composable
        private fun Message(text: String, icon: Int, onClick: Action) {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(onClick),
                contentAlignment = Alignment.Center,
            ) {
                if (LocalSize.current.width < MIN_WIDTH_FOR_MESSAGE_TEXT) {
                    Image(
                        provider = ImageProvider(icon),
                        contentDescription = text,
                        colorFilter = ColorFilter.tint(onPrimaryContainer),
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.fillMaxSize().padding(12.dp),
                    )
                } else {
                    Text(
                        text = text,
                        maxLines = 2,
                        style = TextStyle(
                            color = onPrimaryContainer,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        ),
                    )
                }
            }
        }

        /** Height of [TrackInfo]: its text, or the row of small buttons beside it if that is taller. */
        private fun trackHeight(singleLine: Boolean, scale: Float, hasSmallButtons: Boolean): Dp =
            maxOf(
                (if (singleLine) ONE_LINE_HEIGHT else TWO_LINES_HEIGHT) * scale,
                if (hasSmallButtons) SMALL_BUTTON_SIZE else 0.dp,
            )

        @Composable
        private fun Player(state: MediaState.Active) {
            val size = LocalSize.current
            val open = openPlayer(state.packageName)
            val scale = LocalTextScale.current
            val smallButtons = state.actions.isNotEmpty() || state.canSwitchPlayer
            val innerHeight = (size.height - PADDING * 2).coerceAtLeast(24.dp)
            val innerWidth = (size.width - PADDING * 2).coerceAtLeast(24.dp)
            val tallCover = minOf(
                innerWidth,
                innerHeight - trackHeight(false, scale, smallButtons) - TALL_BUTTONS_HEIGHT - 16.dp,
            )
            if (size.width < MIN_WIDTH_FOR_INFO) {
                when {
                    size.width >= MIN_WIDTH_FOR_MESSAGE_TEXT && tallCover >= MIN_TALL_COVER_SIZE ->
                        TallPlayer(state, open, innerWidth, tallCover)

                    size.height < MIN_HEIGHT_FOR_NARROW_INFO * scale ->
                        Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Buttons(
                                state,
                                GlanceModifier.fillMaxWidth()
                                    .height(minOf(innerHeight, MAX_BUTTONS_HEIGHT)),
                            )
                        }

                    else -> StackedInfo(
                        state,
                        open,
                        innerWidth,
                        innerHeight,
                        GlanceModifier.fillMaxSize()
                    )
                }
                return
            }
            // Whichever layout gives the bigger cover wins.
            val sideCover = minOf(innerHeight, innerWidth - 8.dp - MIN_WIDTH_BESIDE_COVER)
            if (tallCover > sideCover) {
                TallPlayer(state, open, innerWidth, tallCover)
                return
            }
            if (size.height < MIN_HEIGHT_FOR_STACKED) {
                FlatPlayer(state, open, innerWidth, innerHeight, sideCover.coerceAtLeast(24.dp))
                return
            }
            val cover = sideCover.coerceAtLeast(24.dp)
            Row(modifier = GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                // Square cover, flush left; as tall as the widget unless that leaves too little room beside it.
                Cover(state, open, cover)
                StackedInfo(
                    state,
                    open,
                    innerWidth - cover - 8.dp,
                    innerHeight,
                    GlanceModifier.defaultWeight().fillMaxHeight().padding(start = 8.dp),
                )
            }
        }

        /**
         * Title and artist above the buttons, both centered in the height. Two lines are used as long
         * as the buttons keep [MIN_BUTTONS_HEIGHT]; the buttons never grow beyond [MAX_BUTTONS_HEIGHT].
         */
        @Composable
        private fun StackedInfo(
            state: MediaState.Active,
            open: Action,
            width: Dp,
            innerHeight: Dp,
            modifier: GlanceModifier,
        ) {
            val scale = LocalTextScale.current
            val smallButtons = state.actions.isNotEmpty() || state.canSwitchPlayer
            val twoLines =
                innerHeight - trackHeight(false, scale, smallButtons) - 4.dp >= MIN_BUTTONS_HEIGHT
            val buttonsHeight = (innerHeight - trackHeight(!twoLines, scale, smallButtons) - 4.dp)
                .coerceIn(24.dp, MAX_BUTTONS_HEIGHT)
            Column(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
                TrackInfo(state, open, singleLine = !twoLines, width = width)
                Spacer(GlanceModifier.height(4.dp))
                Buttons(state, GlanceModifier.fillMaxWidth().height(buttonsHeight))
            }
        }

        /**
         * Very flat widget: cover, text and buttons in one row. The text keeps [MIN_TITLE_WIDTH];
         * if the buttons would get narrower than [MIN_FLAT_BUTTONS_WIDTH], the cover goes instead.
         */
        @Composable
        private fun FlatPlayer(
            state: MediaState.Active,
            open: Action,
            innerWidth: Dp,
            innerHeight: Dp,
            coverSize: Dp,
        ) {
            val textRoom = MIN_TITLE_WIDTH + 16.dp
            val cover = coverSize.takeIf { innerWidth - it - textRoom >= MIN_FLAT_BUTTONS_WIDTH }
            val buttonsWidth = minOf(innerHeight * 3, innerWidth - (cover ?: 0.dp) - textRoom)
                .coerceAtLeast(MIN_FLAT_BUTTONS_WIDTH)
            val singleLine = innerHeight < trackHeight(false, LocalTextScale.current, false)
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (cover != null) Cover(state, open, cover)
                Box(modifier = GlanceModifier.defaultWeight().padding(horizontal = 8.dp)) {
                    TrackInfo(
                        state,
                        open,
                        singleLine = singleLine,
                        width = innerWidth - (cover ?: 0.dp) - buttonsWidth - 16.dp,
                    )
                }
                Buttons(state, GlanceModifier.width(buttonsWidth).fillMaxHeight())
            }
        }

        /** Cover on top, then title and buttons, for widgets too tall to put the cover beside them. */
        @Composable
        private fun TallPlayer(
            state: MediaState.Active,
            open: Action,
            innerWidth: Dp,
            coverSize: Dp
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (coverSize >= MIN_TALL_COVER_SIZE) {
                    Cover(state, open, coverSize)
                    Spacer(GlanceModifier.height(8.dp))
                }
                TrackInfo(state, open, singleLine = false, width = innerWidth)
                Spacer(GlanceModifier.height(8.dp))
                Buttons(state, GlanceModifier.fillMaxWidth().height(TALL_BUTTONS_HEIGHT))
            }
        }

        /** The cover inside [size], inset so that its shadow fits around it. */
        @Composable
        private fun Cover(state: MediaState.Active, open: Action, size: Dp) {
            Box(modifier = GlanceModifier.size(size).clickable(open)) {
                Image(
                    provider = ImageProvider(R.drawable.widget_cover_shadow),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.fillMaxSize(),
                )
                Box(
                    modifier = GlanceModifier.fillMaxSize()
                        .padding(start = 4.dp, top = 3.dp, end = 4.dp, bottom = 5.dp),
                ) {
                    CoverImage(state, size)
                }
            }
        }

        @Composable
        private fun CoverImage(state: MediaState.Active, size: Dp) {
            val description = stringResource(R.string.cd_cover)
            Box(
                modifier = GlanceModifier.fillMaxSize().cornerRadius(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (state.cover != null) {
                    Image(
                        provider = ImageProvider(state.cover),
                        contentDescription = description,
                        contentScale = ContentScale.Crop,
                        modifier = GlanceModifier.fillMaxSize(),
                    )
                } else {
                    Image(
                        provider = ImageProvider(R.drawable.ic_music_note),
                        contentDescription = description,
                        colorFilter = ColorFilter.tint(onPrimaryContainer),
                        modifier = GlanceModifier.fillMaxSize().background(DarkenOverlay)
                            .padding(size / 4),
                    )
                }
            }
        }

        @Composable
        private fun TrackInfo(
            state: MediaState.Active,
            open: Action,
            singleLine: Boolean,
            width: Dp
        ) {
            val title = state.title ?: stringResource(R.string.widget_unknown_title)
            val artist = state.artist?.takeIf { it.isNotBlank() }
            val textColor = if (state.isTitleStale) onPrimaryContainerFaded else onPrimaryContainer
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = GlanceModifier.defaultWeight().clickable(open)) {
                    TrackText(title, artist, singleLine, textColor)
                }
                val switchWidth = if (state.canSwitchPlayer) SMALL_BUTTON_SIZE else 0.dp
                val maxActions =
                    ((width - MIN_TITLE_WIDTH - switchWidth) / SMALL_BUTTON_SIZE).toInt()
                state.actions.take(maxActions.coerceAtLeast(0)).forEach { action ->
                    SmallButton(
                        icon = ImageProvider(
                            Icon.createWithResource(
                                state.packageName,
                                action.icon
                            )
                        ),
                        description = action.name,
                        onClick = actionRunCallback<PlaybackAction>(
                            actionParametersOf(
                                PlaybackAction.COMMAND to PlaybackAction.CUSTOM_ACTION,
                                PlaybackAction.ACTION to action.id,
                            ),
                        ),
                    )
                }
                if (state.canSwitchPlayer) {
                    SmallButton(
                        icon = ImageProvider(R.drawable.ic_swap_horiz),
                        description = stringResource(R.string.cd_switch_player),
                        onClick = playback(PlaybackAction.SWITCH_PLAYER),
                        badge = "${state.playerPosition}/${state.playerCount}",
                    )
                }
            }
        }

        /**
         * Title and artist as a classic layout, because Glance's Text cannot scroll. A too long title
         * scrolls; only one view can have focus, so the artist stays.
         */
        @Composable
        private fun TrackText(
            title: String,
            artist: String?,
            singleLine: Boolean,
            color: ColorProvider
        ) {
            if (!LocalScrollingTitle.current) {
                PlainTrackText(title, artist, singleLine, color)
                return
            }
            val context = LocalContext.current
            val layout =
                if (singleLine) R.layout.widget_track_one_line else R.layout.widget_track_two_lines
            val argb = color.getColor(context).toArgb()
            val scale = LocalTextScale.current
            val views = RemoteViews(context.packageName, layout).apply {
                setTextViewTextSize(
                    R.id.track_title,
                    TypedValue.COMPLEX_UNIT_SP,
                    TITLE_SIZE * scale
                )
                setTextViewTextSize(
                    R.id.track_artist,
                    TypedValue.COMPLEX_UNIT_SP,
                    (if (singleLine) TITLE_SIZE else ARTIST_SIZE) * scale,
                )
                setTextViewText(R.id.track_title, title)
                setTextColor(R.id.track_title, argb)
                setTextColor(R.id.track_artist, argb)
                if (artist == null) {
                    setViewVisibility(R.id.track_artist, View.GONE)
                } else {
                    setTextViewText(
                        R.id.track_artist,
                        if (singleLine) context.getString(
                            R.string.widget_artist_after_title,
                            artist
                        ) else artist,
                    )
                }
            }
            AndroidRemoteViews(views, GlanceModifier.fillMaxWidth())
        }

        @Composable
        private fun PlainTrackText(
            title: String,
            artist: String?,
            singleLine: Boolean,
            color: ColorProvider
        ) {
            if (singleLine) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        maxLines = 1,
                        style = titleStyle(color),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    if (artist != null) {
                        Text(
                            text = stringResource(R.string.widget_artist_after_title, artist),
                            maxLines = 1,
                            style = titleStyle(color),
                            modifier = GlanceModifier.padding(start = 4.dp),
                        )
                    }
                }
            } else {
                Column {
                    Text(text = title, maxLines = 1, style = titleStyle(color))
                    if (artist != null) {
                        Text(
                            text = artist,
                            maxLines = 1,
                            style = TextStyle(
                                color = color,
                                fontSize = (ARTIST_SIZE * LocalTextScale.current).sp
                            )
                        )
                    }
                }
            }
        }

        @Composable
        private fun titleStyle(color: ColorProvider) = TextStyle(
            color = color,
            fontSize = (TITLE_SIZE * LocalTextScale.current).sp,
            fontWeight = FontWeight.Medium,
        )

        private const val TITLE_SIZE = 16f
        private const val ARTIST_SIZE = 14f

        /** The controls share [modifier]'s area equally; icons scale with it. */
        @Composable
        private fun Buttons(state: MediaState.Active, modifier: GlanceModifier) {
            val onlyPlay = LocalSize.current.width < MIN_WIDTH_FOR_MESSAGE_TEXT
            Row(
                modifier = modifier.cornerRadius(12.dp).background(DarkenOverlay).padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val opensPlayer = state.isIgnoredPlayerConnected || state.isPlayFailed
                val open = openPlayer(state.packageName, play = true)
                val playAction = if (opensPlayer) open else playback(PlaybackAction.PLAY_PAUSE)
                fun skip(command: String) =
                    if (opensPlayer && !state.isPlaying) open else playback(command)
                if (!onlyPlay) {
                    ControlButton(
                        R.drawable.ic_skip_previous,
                        R.string.cd_previous,
                        skip(PlaybackAction.PREVIOUS)
                    )
                }
                when {
                    state.isStarting -> LoadingButton(playAction)

                    opensPlayer -> ControlButton(
                        R.drawable.ic_open_in_new,
                        R.string.cd_open_and_play,
                        playAction,
                    )

                    state.isPlaying -> ControlButton(
                        R.drawable.ic_pause,
                        R.string.cd_pause,
                        playAction
                    )

                    else -> ControlButton(R.drawable.ic_play, R.string.cd_play, playAction)
                }
                if (!onlyPlay) {
                    ControlButton(
                        R.drawable.ic_skip_next,
                        R.string.cd_next,
                        skip(PlaybackAction.NEXT)
                    )
                }
            }
        }

        @Composable
        private fun RowScope.ControlButton(icon: Int, description: Int, onClick: Action) {
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .padding(2.dp)
                    .cornerRadius(10.dp)
                    .clickable(onClick),
                contentAlignment = Alignment.Center,
            ) {
                ButtonFrame()
                Image(
                    provider = ImageProvider(icon),
                    contentDescription = stringResource(description),
                    colorFilter = ColorFilter.tint(onPrimaryContainer),
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize().padding(4.dp),
                )
            }
        }

        @Composable
        private fun RowScope.LoadingButton(onClick: Action) {
            val description = stringResource(R.string.cd_starting)
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .padding(2.dp)
                    .cornerRadius(10.dp)
                    .clickable(onClick)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                ButtonFrame()
                CircularProgressIndicator(
                    color = onPrimaryContainer,
                    modifier = GlanceModifier.fillMaxSize().padding(8.dp),
                )
            }
        }

        @Composable
        private fun SmallButton(
            icon: ImageProvider,
            description: String,
            onClick: Action,
            badge: String? = null
        ) {
            Box(
                modifier = GlanceModifier
                    .size(SMALL_BUTTON_SIZE)
                    .padding(1.dp)
                    .cornerRadius(10.dp)
                    .clickable(onClick),
                contentAlignment = Alignment.Center,
            ) {
                ButtonFrame()
                Image(
                    provider = icon,
                    contentDescription = description,
                    colorFilter = ColorFilter.tint(onPrimaryContainer),
                    modifier = GlanceModifier.fillMaxSize().padding(4.dp),
                )
                if (badge != null) {
                    Box(
                        modifier = GlanceModifier.fillMaxSize().padding(end = 3.dp),
                        contentAlignment = Alignment.TopEnd,
                    ) {
                        Text(
                            text = badge,
                            style = TextStyle(
                                color = onPrimaryContainer,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }
            }
        }

        @Composable
        private fun ButtonFrame() {
            Image(
                provider = ImageProvider(buttonFrame),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxSize(),
            )
        }

        private fun playback(command: String): Action =
            actionRunCallback<PlaybackAction>(actionParametersOf(PlaybackAction.COMMAND to command))

        private fun openPlayer(packageName: String?, play: Boolean = false): Action =
            if (packageName == null) {
                actionStartActivity<LaunchPlayerActivity>()
            } else {
                actionStartActivity<LaunchPlayerActivity>(
                    actionParametersOf(
                        LaunchPlayerActivity.PACKAGE to packageName,
                        LaunchPlayerActivity.PLAY to play
                    ),
                )
            }
    }
}
