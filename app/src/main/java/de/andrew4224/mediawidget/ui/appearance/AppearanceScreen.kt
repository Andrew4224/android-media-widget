package de.andrew4224.mediawidget.ui.appearance

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.R
import de.andrew4224.mediawidget.ui.common.HowItWorksCard
import de.andrew4224.mediawidget.ui.common.LabeledChoice
import de.andrew4224.mediawidget.ui.common.Section
import de.andrew4224.mediawidget.ui.common.SectionDivider
import de.andrew4224.mediawidget.ui.common.SubPage
import de.andrew4224.mediawidget.ui.common.SwitchRow
import de.andrew4224.mediawidget.ui.common.colorScheme
import de.andrew4224.mediawidget.ui.common.secondsLabel
import de.andrew4224.mediawidget.ui.common.typography
import de.andrew4224.mediawidget.ui.settings.SettingsUiState
import kotlin.math.roundToInt

@Composable
fun AppearanceScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onCoverColorsChange: (Boolean) -> Unit,
    onBackgroundOpacityChange: (Int) -> Unit,
    onCornerRadiusChange: (Int) -> Unit,
    onTextSizeChange: (Int) -> Unit,
    onOwnColorChange: (Int?) -> Unit,
    onProgressIntervalChange: (Int) -> Unit,
) {
    SubPage(stringResource(R.string.settings_appearance_title), onBack) {
        WidgetPreview(state)
        HowItWorksCard(
            summary = stringResource(R.string.appearance_howto_summary),
            details = listOf(
                R.string.settings_colors_cover_text,
                R.string.settings_own_color_text,
                R.string.settings_opacity_text,
                R.string.settings_corner_radius_text,
                R.string.settings_text_size_text,
                R.string.settings_progress_text,
            ),
        )

        Section(stringResource(R.string.settings_colors_title)) {
            SwitchRow(
                stringResource(R.string.settings_colors_cover),
                state.coverColors,
                onCoverColorsChange
            )
            SectionDivider()
            Text(stringResource(R.string.settings_own_color), style = typography.titleSmall)
            OwnColorChoice(state.ownColor, onOwnColorChange)
        }

        Section(stringResource(R.string.settings_shape_title)) {
            LabeledChoice(
                stringResource(R.string.settings_opacity),
                AppSettings.BACKGROUND_OPACITIES,
                state.backgroundOpacity,
                onBackgroundOpacityChange,
            ) { stringResource(R.string.settings_percent, it) }
            SectionDivider()
            LabeledChoice(
                stringResource(R.string.settings_corner_radius),
                AppSettings.CORNER_RADII,
                state.cornerRadius,
                onCornerRadiusChange,
            ) { stringResource(R.string.settings_dp, it) }
            SectionDivider()
            LabeledChoice(
                stringResource(R.string.settings_text_size),
                AppSettings.TEXT_SIZES,
                state.textSize,
                onTextSizeChange,
            ) { stringResource(textSizeLabel(it)) }
        }

        Section(stringResource(R.string.settings_progress_title)) {
            LabeledChoice(
                stringResource(R.string.settings_progress_interval),
                AppSettings.PROGRESS_INTERVALS,
                state.progressInterval,
                onProgressIntervalChange,
                hint = if (state.progressInterval == 0) {
                    stringResource(R.string.settings_progress_cost_off)
                } else {
                    stringResource(
                        R.string.settings_progress_cost,
                        cpuLoadPercent(state.progressInterval)
                    )
                },
            ) { secondsLabel(it) }
            if (state.backgroundOpacity == 0 && state.progressInterval != 0) {
                Text(
                    stringResource(R.string.settings_progress_invisible),
                    style = typography.bodySmall,
                    color = colorScheme.error,
                )
            }
        }
    }
}

/**
 * A sketch of the widget on a colorful "wallpaper", so opacity, corners, colors and text size can
 * be judged right away. With the cover color it uses an example cover color.
 */
@Composable
private fun WidgetPreview(state: SettingsUiState) {
    val background by animateColorAsState(
        when {
            state.coverColors -> PREVIEW_COVER_COLOR
            state.ownColor != null -> Color(state.ownColor)
            else -> colorScheme.primaryContainer
        },
        label = "previewBackground",
    )
    val content = when {
        !state.coverColors && state.ownColor == null -> colorScheme.onPrimaryContainer
        background.luminance() > 0.179f -> Color.Black
        else -> Color.White
    }
    val opacity by animateFloatAsState(state.backgroundOpacity / 100f, label = "previewOpacity")
    val radius by animateDpAsState(state.cornerRadius.dp, label = "previewRadius")
    val scale = state.textSize / 100f
    val wallpaper = Brush.linearGradient(
        listOf(colorScheme.tertiary, colorScheme.primary, colorScheme.secondary),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(wallpaper)
            .padding(horizontal = 20.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .clip(RoundedCornerShape(radius))
                .background(background.copy(alpha = opacity)),
        ) {
            if (state.progressInterval != 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.4f)
                        .background(
                            if (background.luminance() > 0.179f) Color(0x14000000) else Color(
                                0x1FFFFFFF
                            )
                        ),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1f)
                        .padding(start = 4.dp, top = 3.dp, end = 4.dp, bottom = 5.dp)
                        .shadow(4.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFFE0A96D),
                                    Color(0xFF7A3E5C)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_music_note),
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.appearance_preview_title),
                        color = content,
                        fontSize = (16 * scale).sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                    Text(
                        stringResource(R.string.appearance_preview_artist),
                        color = content,
                        fontSize = (14 * scale).sp,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x29000000))
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        listOf(
                            R.drawable.ic_skip_previous,
                            R.drawable.ic_pause,
                            R.drawable.ic_skip_next
                        )
                            .forEach {
                                Icon(
                                    painter = painterResource(it),
                                    contentDescription = null,
                                    tint = content,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                    }
                }
            }
        }
    }
}

private val PREVIEW_COVER_COLOR = Color(0xFF7A3E5C)

private fun textSizeLabel(percent: Int): Int = when {
    percent < 100 -> R.string.settings_text_small
    percent == 100 -> R.string.settings_text_normal
    percent < 130 -> R.string.settings_text_large
    else -> R.string.settings_text_huge
}

/** The system colors first, then the own colors, in rows of [COLORS_PER_ROW]. */
@Composable
private fun OwnColorChoice(selected: Int?, onSelect: (Int?) -> Unit) {
    val options = listOf(null) + AppSettings.OWN_COLORS
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.chunked(COLORS_PER_ROW).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { color ->
                    val description = if (color == null) {
                        stringResource(R.string.settings_own_color_none)
                    } else {
                        stringResource(R.string.settings_own_color_option, options.indexOf(color))
                    }
                    val isSelected = color == selected
                    val fill = color?.let(::Color) ?: colorScheme.primaryContainer
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(fill)
                            .border(1.dp, colorScheme.outlineVariant, CircleShape)
                            .selectable(isSelected, role = Role.RadioButton) { onSelect(color) }
                            .semantics { contentDescription = description },
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isSelected -> Icon(
                                painter = painterResource(R.drawable.ic_check_circle),
                                contentDescription = null,
                                tint = if (fill.luminance() > 0.5f) Color.Black else Color.White,
                                modifier = Modifier.fillMaxSize(0.55f),
                            )

                            color == null -> Icon(
                                painter = painterResource(R.drawable.ic_palette),
                                contentDescription = null,
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.fillMaxSize(0.5f),
                            )
                        }
                    }
                }
                repeat(COLORS_PER_ROW - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

private const val COLORS_PER_ROW = 7

// Measured on a test device: CPU time of app, launcher and system per widget refresh.
private const val REFRESH_CPU_MS = 156

private fun cpuLoadPercent(intervalSeconds: Int): Int =
    (REFRESH_CPU_MS / (intervalSeconds * 10f)).roundToInt().coerceAtLeast(1)

@Preview(name = "Appearance", showBackground = true)
@Composable
private fun AppearanceScreenPreview() {
    AppearanceScreen(SettingsUiState(), {}, {}, {}, {}, {}, {}, {})
}
