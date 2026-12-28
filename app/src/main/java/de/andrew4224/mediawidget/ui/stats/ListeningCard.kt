package de.andrew4224.mediawidget.ui.stats

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.stats.StatsMode
import de.andrew4224.mediawidget.stats.StatsPeriod
import de.andrew4224.mediawidget.ui.common.ChoicePills
import de.andrew4224.mediawidget.ui.common.IconBadge
import de.andrew4224.mediawidget.ui.common.Section
import de.andrew4224.mediawidget.ui.common.SectionDivider
import de.andrew4224.mediawidget.ui.common.SettingsButton
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.typography
import de.andrew4224.mediawidget.ui.players.AppIcon
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt
import java.time.format.TextStyle as DateTextStyle

/**
 * The listening time of the chosen period: the total with its trend, three key figures, the bar
 * chart and the share of each player, or of the tapped bar.
 */
@Composable
internal fun ListeningCard(
    state: StatsUiState,
    selectedBar: Int?,
    onSelectBar: (Int) -> Unit,
    onPeriodChange: (StatsPeriod) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Section(stringResource(R.string.stats_listening_title)) {
        PeriodPicker(state, onPeriodChange, onPrevious, onNext)
        if (!state.hasData) {
            EmptyState(state.mode == StatsMode.OFF, onOpenSettings)
            return@Section
        }
        Column(modifier = Modifier.animateContentSize()) {
            Total(state)
            Spacer(Modifier.height(16.dp))
            KeyFigures(state)
            Spacer(Modifier.height(20.dp))
            StackedBarChart(state, selectedBar, onSelectBar)
            Spacer(Modifier.height(16.dp))
            SectionDivider()
            Spacer(Modifier.height(16.dp))
            AnimatedContent(targetState = selectedBar, label = "breakdown") { index ->
                val bar = index?.let { state.bars.getOrNull(it) }
                if (bar == null) {
                    Breakdown(
                        title = stringResource(R.string.stats_players_title),
                        apps = state.apps,
                        totalMillis = state.totalMillis,
                        hint = stringResource(R.string.stats_bar_hint),
                    )
                } else {
                    val barTotal = bar.values.sum()
                    Breakdown(
                        title = stringResource(
                            R.string.stats_bar_title,
                            barTitle(state.period, state.start, checkNotNull(index)),
                            formatDuration(barTotal),
                        ),
                        apps = state.apps.mapNotNull { app ->
                            bar[app.packageName]?.let {
                                app.copy(
                                    millis = it
                                )
                            }
                        },
                        totalMillis = barTotal,
                        hint = null,
                    )
                }
            }
        }
    }
}

internal val StatsPeriod.label: Int
    get() = when (this) {
        StatsPeriod.DAY -> R.string.stats_period_day
        StatsPeriod.WEEK -> R.string.stats_period_week
        StatsPeriod.MONTH -> R.string.stats_period_month
        StatsPeriod.YEAR -> R.string.stats_period_year
    }

/** The four periods as pills, then arrows to go back and forth. */
@Composable
internal fun PeriodPicker(
    state: StatsUiState,
    onPeriodChange: (StatsPeriod) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    ChoicePills(StatsPeriod.entries, state.period, onPeriodChange) { stringResource(it.label) }
    PeriodNavigation(state, onPrevious, onNext)
}

@Composable
private fun PeriodNavigation(state: StatsUiState, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colorScheme.surfaceContainerHigh)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = onPrevious, enabled = state.canGoBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.cd_previous_period),
            )
        }
        Text(
            periodTitle(state.period, state.start, state.offset),
            style = typography.titleSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(onClick = onNext, enabled = state.canGoForward) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward),
                contentDescription = stringResource(R.string.cd_next_period),
            )
        }
    }
}

@Composable
private fun EmptyState(isOff: Boolean, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(R.drawable.ic_bar_chart, size = 64.dp)
        Text(
            stringResource(if (isOff) R.string.stats_off_hint else R.string.stats_nothing_recorded),
            style = typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (isOff) SettingsButton(stringResource(R.string.stats_settings_open), onOpenSettings)
    }
}

/** The total in large type, with the trend against the period before as a small badge. */
@Composable
private fun Total(state: StatsUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.stats_listened),
            style = typography.labelLarge,
            color = colorScheme.onSurfaceVariant,
        )
        Text(formatDuration(state.totalMillis), style = typography.displaySmall)
        state.previousMillis?.let { previous ->
            val difference = state.totalMillis - previous
            val (icon, container, content) = when {
                difference > TREND_THRESHOLD_MS -> Triple(
                    R.drawable.ic_trending_up,
                    colorScheme.primaryContainer,
                    colorScheme.onPrimaryContainer
                )

                difference < -TREND_THRESHOLD_MS -> Triple(
                    R.drawable.ic_trending_down,
                    colorScheme.surfaceContainerHighest,
                    colorScheme.onSurface
                )

                else -> Triple(
                    R.drawable.ic_trending_flat,
                    colorScheme.surfaceContainerHighest,
                    colorScheme.onSurface
                )
            }
            Row(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(container)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(comparison(state, previous), style = typography.labelLarge, color = content)
            }
        }
    }
}

private const val TREND_THRESHOLD_MS = 60_000L

/** How many bars of the period have passed; later ones would only pull averages down. */
private fun elapsedBars(state: StatsUiState): Int {
    val count = state.bars.size
    if (state.offset < 0 || count == 0) return count
    val today = LocalDate.now()
    val elapsed = when (state.period) {
        StatsPeriod.DAY -> LocalTime.now().hour + 1
        StatsPeriod.WEEK, StatsPeriod.MONTH -> ChronoUnit.DAYS.between(state.start, today)
            .toInt() + 1

        StatsPeriod.YEAR -> today.monthValue
    }
    return elapsed.coerceIn(1, count)
}

/** Average per hour, day or month, how many of them had music, and the busiest one. */
@Composable
private fun KeyFigures(state: StatsUiState) {
    val elapsed = elapsedBars(state)
    val totals = state.bars.map { it.values.sum() }
    val active = totals.take(elapsed).count { it > 0 }
    val busiest = totals.indices.maxByOrNull { totals[it] }?.takeIf { totals[it] > 0 }
    val (averageLabel, activeLabel) = when (state.period) {
        StatsPeriod.DAY -> R.string.stats_kpi_per_hour to R.string.stats_kpi_active_hours
        StatsPeriod.WEEK, StatsPeriod.MONTH -> R.string.stats_kpi_per_day to R.string.stats_kpi_active_days
        StatsPeriod.YEAR -> R.string.stats_kpi_per_month to R.string.stats_kpi_active_months
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KeyFigure(
            stringResource(averageLabel),
            formatDuration(state.totalMillis / elapsed.coerceAtLeast(1)),
            Modifier.weight(1f),
        )
        KeyFigure(
            stringResource(activeLabel),
            stringResource(R.string.stats_kpi_of, active, elapsed),
            Modifier.weight(1f),
        )
        KeyFigure(
            stringResource(R.string.stats_kpi_busiest),
            busiest?.let { shortBarName(state.period, state.start, it) } ?: "–",
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun KeyFigure(label: String, value: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Text(
            label,
            style = typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(value, style = typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun shortBarName(period: StatsPeriod, start: LocalDate, index: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    return when (period) {
        StatsPeriod.DAY -> DateTimeFormatter.ofPattern("H:00", locale)
            .format(LocalTime.of(index, 0))

        StatsPeriod.WEEK -> start.plusDays(index.toLong()).dayOfWeek.getDisplayName(
            DateTextStyle.FULL,
            locale
        )

        StatsPeriod.MONTH -> DateTimeFormatter.ofPattern("d MMM", locale)
            .format(start.plusDays(index.toLong()))

        StatsPeriod.YEAR -> start.plusMonths(index.toLong()).month.getDisplayName(
            DateTextStyle.FULL,
            locale
        )
    }
}

private fun barLabels(
    period: StatsPeriod,
    start: LocalDate,
    count: Int,
    locale: Locale
): List<String> =
    List(count) { index ->
        when (period) {
            StatsPeriod.DAY -> if (index % 6 == 0) index.toString() else ""
            StatsPeriod.WEEK -> start.plusDays(index.toLong()).dayOfWeek
                .getDisplayName(DateTextStyle.SHORT, locale)

            StatsPeriod.MONTH -> if (index % 7 == 0) (index + 1).toString() else ""
            StatsPeriod.YEAR -> start.plusMonths(index.toLong()).month
                .getDisplayName(DateTextStyle.NARROW, locale)
        }
    }

/**
 * Bars stacked by player with rounded tops, a dashed line for the average and a label above the
 * tapped bar.
 */
@Composable
private fun StackedBarChart(state: StatsUiState, selected: Int?, onSelect: (Int) -> Unit) {
    val measurer = rememberTextMeasurer()
    val labelStyle = typography.labelSmall.copy(color = colorScheme.onSurfaceVariant)
    val valueStyle = typography.labelMedium.copy(color = colorScheme.onPrimary)
    val gridColor = colorScheme.outlineVariant.copy(alpha = 0.6f)
    val averageColor = colorScheme.primary
    val bubbleColor = colorScheme.primary
    val labels =
        barLabels(state.period, state.start, state.bars.size, LocalConfiguration.current.locales[0])
    val colors = state.apps.associate { it.packageName to Color(it.color) }
    val totals = state.bars.map { it.values.sum() }
    val max = totals.maxOrNull() ?: 0L
    val elapsed = elapsedBars(state)
    val average = if (elapsed > 0) totals.take(elapsed).sum() / elapsed else 0L
    val maxLabel = if (max > 0) formatDuration(max) else ""
    val averageLabel = stringResource(R.string.stats_chart_average, formatDuration(average))
    val selectedLabel = selected?.let { totals.getOrNull(it) }?.let { formatDuration(it) }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .barTaps(state.bars.size, onSelect),
    ) {
        val top = 28.dp.toPx()
        val labelHeight = 18.dp.toPx()
        val chartHeight = size.height - labelHeight - top
        val bottom = top + chartHeight
        val slot = size.width / state.bars.size.coerceAtLeast(1)
        val barWidth = (slot * 0.62f).coerceAtMost(28.dp.toPx())
        val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
        drawLine(gridColor, Offset(0f, top), Offset(size.width, top), pathEffect = dash)
        drawLine(gridColor, Offset(0f, bottom), Offset(size.width, bottom))
        if (maxLabel.isNotEmpty()) {
            drawText(
                measurer.measure(maxLabel, labelStyle),
                topLeft = Offset(0f, top - 18.dp.toPx())
            )
        }
        if (max > 0) {
            state.bars.forEachIndexed { index, bar ->
                if (totals[index] <= 0) return@forEachIndexed
                val x = index * slot + (slot - barWidth) / 2
                val height = totals[index].toFloat() / max * chartHeight
                val radius = CornerRadius((barWidth / 3).coerceAtMost(height))
                val shape = Path().apply {
                    addRoundRect(
                        RoundRect(
                            Rect(x, bottom - height, x + barWidth, bottom),
                            topLeft = radius,
                            topRight = radius,
                        ),
                    )
                }
                val dimmed = selected != null && selected != index
                clipPath(shape) {
                    var barTop = bottom
                    state.apps.forEach { app ->
                        val millis = bar[app.packageName] ?: return@forEach
                        val part = millis.toFloat() / max * chartHeight
                        barTop -= part
                        val color = colors.getValue(app.packageName)
                        drawRect(
                            if (dimmed) color.copy(alpha = UNSELECTED_ALPHA) else color,
                            Offset(x, barTop),
                            Size(barWidth, part)
                        )
                    }
                }
            }
            if (average > 0) {
                val y = bottom - average.toFloat() / max * chartHeight
                drawLine(
                    averageColor,
                    Offset(0f, y),
                    Offset(size.width, y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = dash
                )
                val layout = measurer.measure(averageLabel, labelStyle.copy(color = averageColor))
                drawText(
                    layout,
                    topLeft = Offset(
                        size.width - layout.size.width,
                        (y - layout.size.height - 2.dp.toPx()).coerceAtLeast(0f)
                    ),
                )
            }
        }
        state.bars.indices.forEach { index ->
            val label = labels[index]
            if (label.isNotEmpty()) {
                val layout = measurer.measure(label, labelStyle)
                val center = index * slot + slot / 2
                val left = (center - layout.size.width / 2)
                    .coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
                drawText(layout, topLeft = Offset(left, bottom + 2.dp.toPx()))
            }
        }
        if (selected != null && selectedLabel != null && max > 0) {
            val barTop = bottom - totals[selected].toFloat() / max * chartHeight
            val layout = measurer.measure(selectedLabel, valueStyle)
            val padding = 6.dp.toPx()
            val width = layout.size.width + padding * 2
            val height = layout.size.height + padding
            val center = selected * slot + slot / 2
            val left = (center - width / 2).coerceIn(0f, size.width - width)
            val bubbleTop = (barTop - height - 4.dp.toPx()).coerceAtLeast(0f)
            drawRoundRect(
                bubbleColor,
                Offset(left, bubbleTop),
                Size(width, height),
                CornerRadius(height / 2)
            )
            drawText(layout, topLeft = Offset(left + padding, bubbleTop + padding / 2))
        }
    }
}

/** A bar of all players side by side, then one row per player. */
@Composable
private fun Breakdown(title: String, apps: List<AppShare>, totalMillis: Long, hint: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = typography.titleSmall)
        if (apps.isEmpty() || totalMillis <= 0) {
            Text(
                stringResource(R.string.stats_no_data),
                style = typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
            return@Column
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            apps.forEach { app ->
                Box(
                    modifier = Modifier
                        .weight(app.millis.toFloat().coerceAtLeast(1f))
                        .fillMaxHeight()
                        .background(Color(app.color)),
                )
            }
        }
        apps.forEach { AppRow(it, totalMillis) }
        if (hint != null) {
            Text(hint, style = typography.bodySmall, color = colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AppRow(app: AppShare, totalMillis: Long) {
    val share = (app.millis * 100f / totalMillis.coerceAtLeast(1)).roundToInt()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box {
            AppIcon(app.packageName, 36.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(colorScheme.surfaceContainer)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color(app.color)),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                app.label,
                style = typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                formatDuration(app.millis),
                style = typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
        Text(
            stringResource(R.string.settings_percent, share),
            style = typography.labelLarge,
            color = colorScheme.onSecondaryContainer,
            modifier = Modifier
                .clip(CircleShape)
                .background(colorScheme.secondaryContainer)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
