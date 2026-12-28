package de.andrew4224.mediawidget.ui.players

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import de.andrew4224.mediawidget.R

/** App and player button icons of the players page, kept in memory while the app is running. */
object AppIcons {

    private const val MAX_ICONS = 64

    private val cache = LruCache<String, ImageBitmap>(MAX_ICONS)

    fun get(context: Context, packageName: String, sizePx: Int): ImageBitmap? {
        val key = "$packageName:$sizePx"
        cache.get(key)?.let { return it }
        return runCatching {
            context.packageManager.getApplicationIcon(packageName).toBitmap(sizePx, sizePx)
                .asImageBitmap()
        }.getOrNull()?.also { cache.put(key, it) }
    }

    fun resource(context: Context, packageName: String, resId: Int, sizePx: Int): ImageBitmap? {
        val key = "$packageName#$resId:$sizePx"
        cache.get(key)?.let { return it }
        return runCatching {
            context.packageManager.getResourcesForApplication(packageName)
                .getDrawable(resId, null).toBitmap(sizePx, sizePx).asImageBitmap()
        }.getOrNull()?.also { cache.put(key, it) }
    }
}

/** The launcher icon of a player, or a note if it has none. */
@Composable
internal fun AppIcon(packageName: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val icon = remember(packageName, sizePx) { AppIcons.get(context, packageName, sizePx) }
    if (icon != null) {
        Image(bitmap = icon, contentDescription = null, modifier = modifier.size(size))
    } else {
        Icon(
            painter = painterResource(R.drawable.ic_music_note),
            contentDescription = null,
            modifier = modifier.size(size),
        )
    }
}
