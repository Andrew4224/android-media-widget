package de.andrew4224.mediawidget.ui.common

import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES.S
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
internal fun AppTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = when {
        SDK_INT >= S -> {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colors, content = content)
}

// In light mode the cards are slightly grey instead of pure white, with a darker page behind them.
internal val pageBackground: Color
    @Composable get() = if (isSystemInDarkTheme()) colorScheme.surfaceContainer else colorScheme.surfaceContainerHigh

internal val cardBackground: Color
    @Composable get() = if (isSystemInDarkTheme()) colorScheme.surfaceContainerLowest else colorScheme.surfaceContainerLow

internal val typography: Typography
    @Composable get() = MaterialTheme.typography

internal val colorScheme: ColorScheme
    @Composable get() = MaterialTheme.colorScheme
