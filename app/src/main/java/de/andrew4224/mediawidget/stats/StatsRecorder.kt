package de.andrew4224.mediawidget.stats

import android.content.Context
import android.media.session.PlaybackState.STATE_PLAYING
import de.andrew4224.mediawidget.AppSettings
import de.andrew4224.mediawidget.media.MediaSessions
import de.andrew4224.mediawidget.media.MediaSessions.artist
import de.andrew4224.mediawidget.media.MediaSessions.title
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds

/** Records who plays when, driven by the session callbacks of [de.andrew4224.mediawidget.media.MediaListenerService]. */
object StatsRecorder {

    private const val DEBOUNCE_MS = 500L
    private val CLEANUP_INTERVAL_MS = TimeUnit.HOURS.toMillis(12)

    private val dispatcher = Dispatchers.IO.limitedParallelism(1)
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private var pending: Job? = null
    private var tracker: StatsTracker? = null
    private var lastCleanup = 0L

    /** Called on every play, pause and track change; bursts are coalesced. */
    fun update(context: Context) {
        val appContext = context.applicationContext
        synchronized(this) {
            pending?.cancel()
            pending = scope.launch {
                delay(DEBOUNCE_MS.milliseconds)
                record(appContext)
            }
        }
    }

    suspend fun applyRetention(context: Context) = withContext(dispatcher) {
        deleteOld(context.applicationContext, System.currentTimeMillis())
    }

    /** Reads the statistics after recording the song playing now. */
    internal suspend fun <T> read(context: Context, block: (StatsDatabase) -> T): T =
        withContext(dispatcher) {
            record(context.applicationContext)
            block(StatsDatabase.get(context))
        }

    suspend fun setBackup(context: Context, enabled: Boolean): Boolean = withContext(dispatcher) {
        tracker = null
        StatsDatabase.setBackup(context.applicationContext, enabled)
    }

    /** Adds the plays of an exported file that are not stored yet; returns how many were added. */
    internal suspend fun import(context: Context, records: List<PlayRecord>): Int =
        withContext(dispatcher) {
            val database = StatsDatabase.get(context)
            val days = AppSettings.statsRetention(context)
            val cutoff = if (days > 0) {
                System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days.toLong())
            } else {
                Long.MIN_VALUE
            }
            val added = importable(records, database.importKeys(), cutoff)
            database.insertAll(added)
            added.size
        }

    suspend fun clear(context: Context) = withContext(dispatcher) {
        StatsDatabase.get(context).deleteAll()
        tracker?.reset()
    }

    private fun record(context: Context) {
        val mode = AppSettings.statsMode(context)
        val favorites = AppSettings.favoritePlayers(context)
        val ignored = AppSettings.ignoredPlayers(context)
        val playing = if (mode == StatsMode.OFF) {
            emptyList()
        } else {
            MediaSessions.allActiveControllers(context)
                .filter { it.playbackState?.state == STATE_PLAYING }
                .filter { isRecorded(mode, it.packageName, favorites, ignored) }
                .distinctBy { it.packageName }
                .map {
                    val favorite = it.packageName in favorites
                    Playing(
                        it.packageName,
                        title = if (favorite) it.title() else null,
                        artist = if (favorite) it.artist() else null,
                    )
                }
        }
        val now = System.currentTimeMillis()
        val tracker = tracker ?: StatsTracker(StatsDatabase.get(context)).also { tracker = it }
        tracker.update(now, playing)
        if (now - lastCleanup > CLEANUP_INTERVAL_MS) deleteOld(context, now)
    }

    private fun deleteOld(context: Context, now: Long) {
        lastCleanup = now
        val days = AppSettings.statsRetention(context)
        if (days > 0) StatsDatabase.get(context)
            .deleteBefore(now - TimeUnit.DAYS.toMillis(days.toLong()))
    }
}
