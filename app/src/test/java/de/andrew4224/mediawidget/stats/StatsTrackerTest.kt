package de.andrew4224.mediawidget.stats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsTrackerTest {

    private class FakeStore : PlayStore {
        val records = mutableListOf<PlayRecord>()

        override fun insert(
            packageName: String,
            start: Long,
            end: Long,
            title: String?,
            artist: String?
        ): Long {
            records += PlayRecord(packageName, start, end, title, artist)
            return records.lastIndex.toLong()
        }

        override fun setEnd(id: Long, end: Long) {
            records[id.toInt()] = records[id.toInt()].copy(end = end)
        }
    }

    private val store = FakeStore()
    private val tracker = StatsTracker(store)

    @Test
    fun `playing extends the record until the pause`() {
        tracker.update(0, listOf(Playing(SPOTIFY, "Song", "Artist")))
        tracker.update(100, listOf(Playing(SPOTIFY, "Song", "Artist")))
        tracker.update(250, emptyList())
        tracker.update(400, emptyList())

        assertEquals(listOf(PlayRecord(SPOTIFY, 0, 250, "Song", "Artist")), store.records)
    }

    @Test
    fun `a new song starts a new record`() {
        tracker.update(0, listOf(Playing(SPOTIFY, "One", "Artist")))
        tracker.update(180, listOf(Playing(SPOTIFY, "Two", "Artist")))
        tracker.update(300, emptyList())

        assertEquals(
            listOf(
                PlayRecord(SPOTIFY, 0, 180, "One", "Artist"),
                PlayRecord(SPOTIFY, 180, 300, "Two", "Artist"),
            ),
            store.records,
        )
    }

    @Test
    fun `players are tracked independently`() {
        tracker.update(0, listOf(Playing(SPOTIFY, null, null)))
        tracker.update(50, listOf(Playing(SPOTIFY, null, null), Playing(PODCASTS, null, null)))
        tracker.update(80, listOf(Playing(PODCASTS, null, null)))

        assertEquals(
            listOf(PlayRecord(SPOTIFY, 0, 80), PlayRecord(PODCASTS, 50, 80)),
            store.records,
        )
    }

    @Test
    fun `recording follows the chosen mode`() {
        val favorites = setOf(SPOTIFY)
        val ignored = setOf(PODCASTS)

        assertFalse(isRecorded(StatsMode.OFF, SPOTIFY, favorites, ignored))
        assertTrue(isRecorded(StatsMode.FAVORITES, SPOTIFY, favorites, ignored))
        assertFalse(isRecorded(StatsMode.FAVORITES, YOUTUBE, favorites, ignored))
        assertTrue(isRecorded(StatsMode.ENABLED, YOUTUBE, favorites, ignored))
        assertFalse(isRecorded(StatsMode.ENABLED, PODCASTS, favorites, ignored))
        assertTrue(isRecorded(StatsMode.ALL, PODCASTS, favorites, ignored))
    }

    private companion object {
        const val PODCASTS = "com.example.podcasts"
        const val SPOTIFY = "com.spotify.music"
        const val YOUTUBE = "com.google.android.youtube"
    }
}
