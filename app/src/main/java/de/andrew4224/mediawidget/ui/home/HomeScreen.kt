package de.andrew4224.mediawidget.ui.home

import android.graphics.Bitmap
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES.TIRAMISU
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import de.andrew4224.mediawidget.stats.PlayRecord
import de.andrew4224.mediawidget.stats.StatsPeriod
import de.andrew4224.mediawidget.ui.stats.StatsOverview
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.media.MediaSessions
import de.andrew4224.mediawidget.media.MediaSessions.SPOTIFY_PACKAGE
import de.andrew4224.mediawidget.media.MediaState
import de.andrew4224.mediawidget.stats.StatsMode
import de.andrew4224.mediawidget.ui.common.AppCard
import de.andrew4224.mediawidget.ui.common.IconBadge
import de.andrew4224.mediawidget.ui.common.SubPage
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.typography
import de.andrew4224.mediawidget.ui.players.AppIcon
import de.andrew4224.mediawidget.ui.settings.PlayerOption
import de.andrew4224.mediawidget.ui.settings.SettingsUiState
import de.andrew4224.mediawidget.ui.stats.StatsUiState
import de.andrew4224.mediawidget.ui.stats.formatDuration
import de.andrew4224.mediawidget.widget.PlaybackAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalTime

/** The start page: what plays right now, the day in numbers, the widget and the players. */
@Composable
fun HomeScreen(
    media: MediaState,
    settings: SettingsUiState,
    stats: StatsUiState,
    hasFavorite: Boolean,
    canPinWidget: Boolean,
    onCommand: (String) -> Unit,
    onOpenPlayer: (packageName: String?, play: Boolean) -> Unit,
    onGrantAccess: () -> Unit,
    onPinWidget: () -> Unit,
    onOpenStats: (StatsPeriod) -> Unit,
    onOpenPlayers: () -> Unit,
) {
    SubPage(stringResource(greeting())) {
        when (media) {
            MediaState.NoAccess -> AccessCard(onGrantAccess)
            MediaState.NoSession -> NothingPlayingCard(hasFavorite) { onOpenPlayer(null, false) }
            is MediaState.Active -> NowPlayingCard(media, onCommand, onOpenPlayer)
        }
        ListeningOverview(stats, onOpenStats)
        WidgetCard(settings.hasWidget, canPinWidget, onPinWidget)
        val players = settings.players.filter { !it.isIgnored }
        if (players.isNotEmpty()) PlayersRow(players, onOpenPlayer, onOpenPlayers)
    }
}

private fun greeting(): Int = when (LocalTime.now().hour) {
    in 5..11 -> R.string.home_greeting_morning
    in 12..17 -> R.string.home_greeting_afternoon
    in 18..22 -> R.string.home_greeting_evening
    else -> R.string.home_greeting_night
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun NowPlayingCard(
    state: MediaState.Active,
    onCommand: (String) -> Unit,
    onOpenPlayer: (String?, Boolean) -> Unit,
) {
    val context = LocalContext.current
    // The widget only gets a small cover, the app asks the player for the full one.
    val cover by produceState(state.cover, state.packageName, state.title) {
        value = withContext(Dispatchers.Default) {
            runCatching { MediaSessions.largeCover(context, state.packageName) }.getOrNull()
        } ?: state.cover
    }
    val coverColor by produceState<Int?>(state.coverColor, state.cover) {
        value = state.cover?.let { small ->
            withContext(Dispatchers.Default) {
                Palette.from(small).generate().let { it.vibrantSwatch ?: it.dominantSwatch }?.rgb
            }
        } ?: state.coverColor
    }
    val progress by produceState(state.progress, state.packageName, state.isPlaying) {
        while (true) {
            value = runCatching { MediaSessions.currentProgress(context, state.packageName) }
                .getOrNull()
            if (!state.isPlaying) break
            delay(PROGRESS_TICK_MS)
        }
    }
    val accent by animateColorAsState(
        coverColor?.let(::Color) ?: colorScheme.primaryContainer,
        tween(600),
        label = "accent",
    )
    val light = accent.luminance() > 0.5f
    val content = if (light) Color(0xFF15131A) else Color.White
    val bottom = if (light) lerp(accent, Color.White, 0.35f) else lerp(accent, Color.Black, 0.45f)
    val opensPlayer = state.isIgnoredPlayerConnected || state.isPlayFailed

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.verticalGradient(listOf(accent, bottom))),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerChip(state.packageName, content, Modifier.weight(1f))
                if (state.canSwitchPlayer) {
                    Pill(
                        onClick = { onCommand(PlaybackAction.SWITCH_PLAYER) },
                        content = content,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_swap_horiz),
                            contentDescription = stringResource(R.string.cd_switch_player),
                            tint = content,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${state.playerPosition}/${state.playerCount}",
                            style = typography.labelLarge,
                            color = content,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                IconButton(onClick = { onOpenPlayer(state.packageName, false) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_open_in_new),
                        contentDescription = stringResource(R.string.cd_cover),
                        tint = content,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Cover(cover, content)
            Spacer(Modifier.height(24.dp))
            if (state.isRemembered) {
                Text(
                    stringResource(R.string.home_last_played),
                    style = typography.labelLarge,
                    color = content.copy(alpha = 0.7f),
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                state.title ?: stringResource(R.string.widget_unknown_title),
                style = typography.headlineSmall,
                color = content.copy(alpha = if (state.isTitleStale) 0.6f else 1f),
                maxLines = 1,
                modifier = Modifier.basicMarquee(),
            )
            state.artist?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = typography.bodyLarge,
                    color = content.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            progress?.let { value ->
                Spacer(Modifier.height(20.dp))
                LinearProgressIndicator(
                    progress = { value },
                    color = content,
                    trackColor = content.copy(alpha = 0.25f),
                    drawStopIndicator = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                )
            }
            Spacer(Modifier.height(20.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                val skip = { command: String ->
                    if (opensPlayer && !state.isPlaying) {
                        onOpenPlayer(state.packageName, true)
                    } else {
                        onCommand(command)
                    }
                }
                ControlButton(R.drawable.ic_skip_previous, R.string.cd_previous, content) {
                    skip(PlaybackAction.PREVIOUS)
                }
                PlayButton(state, opensPlayer, content, accent) {
                    if (opensPlayer) {
                        onOpenPlayer(state.packageName, true)
                    } else {
                        onCommand(PlaybackAction.PLAY_PAUSE)
                    }
                }
                ControlButton(R.drawable.ic_skip_next, R.string.cd_next, content) {
                    skip(PlaybackAction.NEXT)
                }
            }
        }
    }
}

private const val PROGRESS_TICK_MS = 1_000L

@Composable
private fun Cover(cover: Bitmap?, content: Color) {
    val shape = RoundedCornerShape(28.dp)
    val image = remember(cover) { cover?.asImageBitmap() }
    Box(
        modifier = Modifier
            .fillMaxWidth(0.72f)
            .widthIn(max = 280.dp)
            .aspectRatio(1f)
            .shadow(24.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(content.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_music_note),
                contentDescription = null,
                tint = content.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxSize(0.4f),
            )
        }
    }
}

@Composable
private fun PlayerChip(packageName: String, content: Color, modifier: Modifier) {
    val context = LocalContext.current
    val label = remember(packageName) {
        runCatching {
            context.packageManager.getApplicationLabel(
                context.packageManager.getApplicationInfo(packageName, 0)
            ).toString()
        }.getOrDefault(packageName)
    }
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        AppIcon(packageName, 24.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            style = typography.labelLarge,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Pill(
    onClick: () -> Unit,
    content: Color,
    body: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(content.copy(alpha = 0.15f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        body()
    }
}

@Composable
private fun ControlButton(icon: Int, description: Int, content: Color, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(56.dp)) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(description),
            tint = content,
            modifier = Modifier.size(36.dp),
        )
    }
}

@Composable
private fun PlayButton(
    state: MediaState.Active,
    opensPlayer: Boolean,
    content: Color,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(76.dp)
            .shadow(12.dp, CircleShape)
            .clip(CircleShape)
            .background(content)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            state.isStarting -> CircularProgressIndicator(
                color = accent,
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp),
            )

            else -> {
                val (icon, description) = when {
                    opensPlayer -> R.drawable.ic_open_in_new to R.string.cd_open_and_play
                    state.isPlaying -> R.drawable.ic_pause to R.string.cd_pause
                    else -> R.drawable.ic_play to R.string.cd_play
                }
                Icon(
                    painter = painterResource(icon),
                    contentDescription = stringResource(description),
                    tint = if (accent.luminance() > 0.5f) Color.White else accent,
                    modifier = Modifier.size(38.dp),
                )
            }
        }
    }
}

@Composable
private fun AccessCard(onGrantAccess: () -> Unit) {
    AppCard(color = colorScheme.primaryContainer) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(
                R.drawable.ic_lock,
                container = colorScheme.primary,
                content = colorScheme.onPrimary,
                size = 52.dp
            )
            Text(
                stringResource(R.string.home_access_title),
                style = typography.headlineSmall,
                color = colorScheme.onPrimaryContainer,
            )
            Text(
                stringResource(R.string.settings_access_reason),
                style = typography.bodyMedium,
                color = colorScheme.onPrimaryContainer,
            )
            Button(onClick = onGrantAccess) { Text(stringResource(R.string.home_access_button)) }
        }
    }
}

@Composable
private fun NothingPlayingCard(hasFavorite: Boolean, onOpenFavorite: () -> Unit) {
    AppCard(color = colorScheme.secondaryContainer) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(
                R.drawable.ic_music_note,
                container = colorScheme.secondary,
                content = colorScheme.onSecondary,
                size = 72.dp,
            )
            Text(
                stringResource(R.string.home_nothing_title),
                style = typography.headlineSmall,
                color = colorScheme.onSecondaryContainer,
            )
            Text(
                stringResource(R.string.home_nothing_text),
                style = typography.bodyMedium,
                color = colorScheme.onSecondaryContainer,
                textAlign = TextAlign.Center,
            )
            if (hasFavorite) {
                Button(onClick = onOpenFavorite) { Text(stringResource(R.string.home_nothing_button)) }
            }
        }
    }
}

@Composable
private fun ListeningOverview(stats: StatsUiState, onOpenStats: (StatsPeriod) -> Unit) {
    if (stats.mode == StatsMode.OFF && !stats.hasData) {
        AppCard(onClick = { onOpenStats(StatsPeriod.DAY) }) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(R.drawable.ic_bar_chart)
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.home_stats_off_title),
                        style = typography.titleMedium
                    )
                    Text(
                        stringResource(R.string.home_stats_off_text),
                        style = typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }
    val overview = stats.overview
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TodayTile(overview, Modifier
            .weight(1f)
            .fillMaxHeight()) { onOpenStats(StatsPeriod.DAY) }
        WeekTile(overview, Modifier
            .weight(1f)
            .fillMaxHeight()) { onOpenStats(StatsPeriod.WEEK) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        InsightCard(
            icon = R.drawable.ic_fire,
            label = stringResource(R.string.home_streak_label),
            value = if (overview.streakDays > 0) {
                pluralStringResource(
                    R.plurals.home_streak,
                    overview.streakDays,
                    overview.streakDays
                )
            } else {
                stringResource(R.string.home_streak_none)
            },
            modifier = Modifier.weight(1f),
        ) { onOpenStats(StatsPeriod.MONTH) }
        val locale = LocalConfiguration.current.locales[0]
        InsightCard(
            icon = R.drawable.ic_schedule,
            label = stringResource(R.string.home_peak_label),
            value = overview.peakHour?.let {
                DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
                    .format(LocalTime.of(it, 0))
            } ?: stringResource(R.string.home_peak_none),
            modifier = Modifier.weight(1f),
        ) { onOpenStats(StatsPeriod.MONTH) }
    }
    if (overview.recent.isNotEmpty()) RecentlyPlayed(overview.recent)
}

/** Today's listening time in a ring that fills up to the usual daily amount. */
@Composable
private fun TodayTile(overview: StatsOverview, modifier: Modifier, onClick: () -> Unit) {
    val container = colorScheme.tertiaryContainer
    val content = colorScheme.onTertiaryContainer
    val average = overview.dailyAverageMillis
    val target = if (average == null || average <= 0) null else average
    val fraction by animateFloatAsState(
        target?.let { (overview.todayMillis.toFloat() / it).coerceIn(0f, 1f) } ?: 0f,
        tween(900),
        label = "ring",
    )
    AppCard(modifier = modifier, color = container, onClick = onClick) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.stats_today),
                style = typography.labelLarge,
                color = content.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 10.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        content.copy(alpha = 0.15f),
                        -90f,
                        360f,
                        false,
                        Offset(inset, inset),
                        arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                    if (fraction > 0f) {
                        drawArc(
                            content,
                            -90f,
                            360f * fraction,
                            false,
                            Offset(inset, inset),
                            arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Round),
                        )
                    }
                }
                Text(
                    formatDuration(overview.todayMillis),
                    style = typography.titleMedium,
                    color = content,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                average?.let { stringResource(R.string.home_today_average, formatDuration(it)) }
                    ?: stringResource(R.string.home_today_no_average),
                style = typography.bodySmall,
                color = content.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** This week's time with a small bar for each of the last seven days. */
@Composable
private fun WeekTile(overview: StatsOverview, modifier: Modifier, onClick: () -> Unit) {
    val container = colorScheme.secondaryContainer
    val content = colorScheme.onSecondaryContainer
    val locale = LocalConfiguration.current.locales[0]
    val today = LocalDate.now()
    AppCard(modifier = modifier, color = container, onClick = onClick) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                stringResource(R.string.home_stats_week),
                style = typography.labelLarge,
                color = content.copy(alpha = 0.8f),
            )
            Text(
                formatDuration(overview.weekMillis),
                style = typography.headlineSmall,
                color = content,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(12.dp))
            val max = overview.lastDays.maxOrNull()?.takeIf { it > 0 } ?: 1L
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                overview.lastDays.forEachIndexed { index, millis ->
                    val isToday = index == overview.lastDays.lastIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight((millis.toFloat() / max).coerceIn(0.06f, 1f))
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isToday) content else content.copy(alpha = 0.35f)),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                overview.lastDays.indices.forEach { index ->
                    Text(
                        today.minusDays((overview.lastDays.lastIndex - index).toLong()).dayOfWeek
                            .getDisplayName(TextStyle.NARROW, locale),
                        style = typography.labelSmall,
                        color = content.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                overview.weekTopArtist?.let { stringResource(R.string.home_stats_mostly, it) }
                    ?: " ",
                style = typography.bodySmall,
                color = content.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InsightCard(
    icon: Int,
    label: String,
    value: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    AppCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(label, style = typography.labelMedium, color = colorScheme.onSurfaceVariant)
                Text(value, style = typography.titleSmall, maxLines = 2)
            }
        }
    }
}

/** The last titles of the favorites, to find a song again; a tap copies it. */
@Composable
private fun RecentlyPlayed(recent: List<PlayRecord>) {
    val context = LocalContext.current
    val copied = stringResource(R.string.home_copied)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.home_recent_title),
            style = typography.titleSmall,
            color = colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp),
        )
        AppCard {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                recent.forEach { track ->
                    val text = listOfNotNull(track.title, track.artist).joinToString(" – ")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { copyToClipboard(context, text, copied) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(track.packageName, 28.dp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                track.title.orEmpty(),
                                style = typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            track.artist?.let {
                                Text(
                                    it,
                                    style = typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            DateUtils.getRelativeTimeSpanString(
                                track.end,
                                System.currentTimeMillis(),
                                DateUtils.MINUTE_IN_MILLIS,
                                DateUtils.FORMAT_ABBREV_RELATIVE,
                            ).toString(),
                            style = typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Text(
            stringResource(R.string.home_recent_hint),
            style = typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

// Android 13 and later confirm copying themselves.
private fun copyToClipboard(context: Context, text: String, confirmation: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText(text, text))
    if (SDK_INT < TIRAMISU) Toast.makeText(context, confirmation, Toast.LENGTH_SHORT).show()
}

@Composable
private fun WidgetCard(hasWidget: Boolean, canPin: Boolean, onPin: () -> Unit) {
    AppCard {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (hasWidget) {
                IconBadge(
                    R.drawable.ic_check_circle,
                    container = colorScheme.primary,
                    content = colorScheme.onPrimary
                )
            } else {
                IconBadge(R.drawable.ic_widgets)
            }
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    stringResource(if (hasWidget) R.string.home_widget_placed else R.string.settings_howto_title),
                    style = typography.titleMedium,
                )
                Text(
                    stringResource(if (hasWidget) R.string.home_widget_placed_text else R.string.settings_howto_text),
                    style = typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                if (!hasWidget && canPin) {
                    Spacer(Modifier.height(4.dp))
                    FilledTonalButton(onClick = onPin) { Text(stringResource(R.string.home_widget_add)) }
                }
            }
        }
    }
}

@Composable
private fun PlayersRow(
    players: List<PlayerOption>,
    onOpenPlayer: (String?, Boolean) -> Unit,
    onManage: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.home_players_title),
                style = typography.titleSmall,
                color = colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
            )
            Text(
                stringResource(R.string.home_players_manage),
                style = typography.labelLarge,
                color = colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onManage)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            players.forEach { player ->
                Column(
                    modifier = Modifier
                        .width(76.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenPlayer(player.packageName, false) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        AppIcon(player.packageName, 40.dp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        player.label,
                        style = typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview(name = "Home", showBackground = true)
@Composable
private fun HomeScreenPreview() {
    HomeScreen(
        media = MediaState.Active(
            packageName = SPOTIFY_PACKAGE,
            title = stringResource(R.string.preview_song),
            artist = stringResource(R.string.preview_artist),
            cover = null,
            isPlaying = true,
            progress = 0.4f,
            coverColor = 0xFF5B2333.toInt(),
        ),
        settings = SettingsUiState(
            hasNotificationAccess = true,
            players = listOf(PlayerOption(SPOTIFY_PACKAGE, "Spotify", isIgnored = false)),
        ),
        stats = StatsUiState(mode = StatsMode.FAVORITES, hasData = true),
        hasFavorite = true,
        canPinWidget = true,
        onCommand = {},
        onOpenPlayer = { _, _ -> },
        onGrantAccess = {},
        onPinWidget = {},
        onOpenStats = {},
        onOpenPlayers = {},
    )
}
