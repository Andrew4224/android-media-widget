package de.andrew4224.mediawidget.media

import android.graphics.Bitmap
import androidx.palette.graphics.Palette

/** Dominant color of a cover; the last result is reused because the same cover is read on every refresh. */
object CoverColor {

    private var lastCover: Bitmap? = null
    private var lastColor: Int? = null

    @Synchronized
    fun of(cover: Bitmap): Int? {
        val last = lastCover
        if (last != null && (last === cover || last.sameAs(cover))) return lastColor
        val color = Palette.from(cover).generate().dominantSwatch?.rgb
        lastCover = cover
        lastColor = color
        return color
    }
}
