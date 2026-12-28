package de.andrew4224.mediawidget.widget

import android.content.Context
import android.content.res.Configuration
import android.content.res.Configuration.UI_MODE_NIGHT_MASK
import android.content.res.Configuration.UI_MODE_NIGHT_NO
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES.S
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.color.ColorProvider
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.glance.unit.ColorProvider as GlanceColorProvider

@Composable
private fun colorRes(@ColorRes id: Int) = Color(LocalContext.current.getColor(id))

/** Used when the device has no dynamic (Material You) colors, i.e. below Android 12. */
@Composable
private fun fallbackColors(): ColorProviders {
    val background = colorRes(R.color.widget_fallback_background)
    val content = colorRes(R.color.widget_fallback_content)
    return ColorProviders(
        light = lightColorScheme(primaryContainer = background, onPrimaryContainer = content),
        dark = darkColorScheme(primaryContainer = background, onPrimaryContainer = content),
    )
}

/** Darkens whatever is behind it, independent of the color scheme. */
internal val DarkenOverlay: GlanceColorProvider
    @Composable get() = fixedColor(colorRes(R.color.widget_buttons_overlay))

@Composable
internal fun progressOverlay(coverColor: Int?): GlanceColorProvider {
    val light = colorRes(R.color.widget_progress_overlay_light)
    val dark = colorRes(R.color.widget_progress_overlay_dark)
    return when {
        coverColor == null -> ColorProvider(day = light, night = dark)
        isLight(coverColor) -> fixedColor(light)
        else -> fixedColor(dark)
    }
}

// ColorProvider(color) is restricted to the Glance library, the day/night variant is public.
private fun fixedColor(color: Color) = ColorProvider(day = color, night = color)

private fun isLight(color: Int) = ColorUtils.calculateLuminance(color) > 0.179

/** The cover color as background with black or white content, whichever contrasts more. */
@Composable
private fun coverColors(coverColor: Int): ColorProviders {
    val background = Color(coverColor)
    val content = colorRes(
        if (isLight(coverColor)) R.color.widget_content_on_light_cover else R.color.widget_content_on_dark_cover,
    )
    return ColorProviders(
        light = lightColorScheme(primaryContainer = background, onPrimaryContainer = content),
        dark = darkColorScheme(primaryContainer = background, onPrimaryContainer = content),
    )
}

/**
 * Widget colors: the cover color if given, else the user's system colors (Material You) where
 * available, otherwise Spotify green.
 * The widget uses primaryContainer as background and onPrimaryContainer for content.
 */
@Composable
internal fun WidgetTheme(coverColor: Int? = null, content: @Composable () -> Unit) {
    val frame = when {
        coverColor != null && isLight(coverColor) -> R.drawable.widget_button_frame_on_light
        coverColor != null -> R.drawable.widget_button_frame_on_dark
        SDK_INT < S -> R.drawable.widget_button_frame_on_light
        else -> R.drawable.widget_button_frame
    }
    CompositionLocalProvider(LocalButtonFrame provides frame) {
        ThemedContent(coverColor, content)
    }
}

@Composable
private fun ThemedContent(coverColor: Int?, content: @Composable () -> Unit) {
    if (coverColor != null) {
        GlanceTheme(colors = coverColors(coverColor), content = content)
    } else if (SDK_INT >= S) {
        GlanceTheme(content = content)
    } else {
        GlanceTheme(colors = fallbackColors(), content = content)
    }
}

/** Widget background. */
internal val primaryContainer: GlanceColorProvider
    @Composable get() = GlanceTheme.colors.primaryContainer

/** Look of the widget chosen in the appearance settings. */
data class WidgetStyle(
    val opacityPercent: Int = AppSettings.DEFAULT_BACKGROUND_OPACITY,
    val cornerRadiusDp: Int = AppSettings.DEFAULT_CORNER_RADIUS,
    val textSizePercent: Int = AppSettings.DEFAULT_TEXT_SIZE,
    /** Replaces the system colors where no cover color applies. */
    val ownColor: Int? = null,
) {
    companion object {
        private val _current = MutableStateFlow(WidgetStyle())
        val current: StateFlow<WidgetStyle> = _current.asStateFlow()

        fun refresh(context: Context) {
            _current.value = WidgetStyle(
                AppSettings.backgroundOpacity(context),
                AppSettings.cornerRadius(context),
                AppSettings.textSize(context),
                AppSettings.ownColor(context),
            )
        }
    }
}

/** [primaryContainer] with the chosen opacity, resolved for day and night separately. */
@Composable
internal fun widgetBackground(opacityPercent: Int): GlanceColorProvider {
    val provider = primaryContainer
    if (opacityPercent >= 100) return provider
    val context = LocalContext.current
    val alpha = opacityPercent / 100f
    return ColorProvider(
        day = provider.getColor(context.withNightMode(false)).copy(alpha = alpha),
        night = provider.getColor(context.withNightMode(true)).copy(alpha = alpha),
    )
}

private fun Context.withNightMode(night: Boolean): Context {
    val configuration = Configuration(resources.configuration)
    configuration.uiMode = (configuration.uiMode and UI_MODE_NIGHT_MASK.inv()) or
            if (night) UI_MODE_NIGHT_YES else UI_MODE_NIGHT_NO
    return createConfigurationContext(configuration)
}

/** Text and icons on [primaryContainer]. */
internal val onPrimaryContainer: GlanceColorProvider
    @Composable get() = GlanceTheme.colors.onPrimaryContainer

/** Glance has no stringResource(); this mirrors the Compose helper. */
@Composable
internal fun stringResource(@StringRes id: Int, vararg formatArgs: Any): String =
    LocalContext.current.getString(id, *formatArgs)

/** [onPrimaryContainer] faded, for a title that may be outdated. */
internal val onPrimaryContainerFaded: GlanceColorProvider
    @Composable get() = fixedColor(
        onPrimaryContainer.getColor(LocalContext.current).copy(alpha = 0.6f)
    )

// Tinting a stroke-only shape fills it completely, so the frames come pre-colored instead.
private val LocalButtonFrame = staticCompositionLocalOf { R.drawable.widget_button_frame }

/** Outline that marks the tap area of each button, dark or light to match the content color. */
internal val buttonFrame: Int
    @Composable get() = LocalButtonFrame.current
