package de.andrew4224.mediawidget.stats

import android.content.Context
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import java.util.concurrent.ConcurrentHashMap

/** The main color of each player's app icon, for its share of the bars. */
object AppColors {

    private const val ICON_PX = 64
    private const val FALLBACK = 0xFF9E9E9E.toInt()

    private val cache = ConcurrentHashMap<String, Int>()

    fun of(context: Context, packageName: String): Int = cache.getOrPut(packageName) {
        runCatching {
            val icon =
                context.packageManager.getApplicationIcon(packageName).toBitmap(ICON_PX, ICON_PX)
            val palette = Palette.from(icon).generate()
            (palette.vibrantSwatch ?: palette.darkVibrantSwatch ?: palette.dominantSwatch)?.rgb
        }.getOrNull() ?: FALLBACK
    }
}
