package de.andrew4224.mediawidget.stats

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import de.andrew4224.mediawidget.AppSettings
import java.io.File

/** Play records of the statistics, kept only on the device. */
internal class StatsDatabase private constructor(context: Context, file: File) :
    SQLiteOpenHelper(context, file.path, null, VERSION), PlayStore {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE ($ID INTEGER PRIMARY KEY AUTOINCREMENT, $PACKAGE TEXT NOT NULL, " +
                    "$START INTEGER NOT NULL, $END INTEGER NOT NULL, $TITLE TEXT, $ARTIST TEXT)"
        )
        db.execSQL("CREATE INDEX ${TABLE}_$START ON $TABLE ($START)")
        db.execSQL("CREATE INDEX ${TABLE}_$END ON $TABLE ($END)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    override fun insert(
        packageName: String,
        start: Long,
        end: Long,
        title: String?,
        artist: String?
    ): Long = writableDatabase.insert(TABLE, null, ContentValues().apply {
        put(PACKAGE, packageName)
        put(START, start)
        put(END, end)
        put(TITLE, title)
        put(ARTIST, artist)
    })

    override fun setEnd(id: Long, end: Long) {
        writableDatabase.update(
            TABLE,
            ContentValues().apply { put(END, end) },
            "$ID = ?",
            arrayOf(id.toString())
        )
    }

    /** Records that overlap the time from [from] to [to]. */
    fun query(from: Long, to: Long): List<PlayRecord> =
        readableDatabase.query(
            TABLE,
            arrayOf(PACKAGE, START, END, TITLE, ARTIST),
            "$END > ? AND $START < ?",
            arrayOf(from.toString(), to.toString()),
            null,
            null,
            START,
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        PlayRecord(
                            packageName = cursor.getString(0),
                            start = cursor.getLong(1),
                            end = cursor.getLong(2),
                            title = cursor.getString(3),
                            artist = cursor.getString(4),
                        ),
                    )
                }
            }
        }

    /** Artist fields of all plays before [time], as recorded, e.g. "A, B". */
    fun artistsBefore(time: Long): Set<String> =
        readableDatabase.rawQuery(
            "SELECT DISTINCT $ARTIST FROM $TABLE WHERE $START < ? AND $END > $START AND $ARTIST IS NOT NULL",
            arrayOf(time.toString()),
        ).use { cursor -> buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) } }

    /** Title and artist of all plays with a title before [time]. */
    fun titlesBefore(time: Long): Set<Pair<String, String?>> =
        readableDatabase.rawQuery(
            "SELECT DISTINCT $TITLE, $ARTIST FROM $TABLE WHERE $START < ? AND $END > $START AND $TITLE IS NOT NULL",
            arrayOf(time.toString()),
        ).use { cursor ->
            buildSet {
                while (cursor.moveToNext()) {
                    add(cursor.getString(0) to (if (cursor.isNull(1)) null else cursor.getString(1)))
                }
            }
        }

    /** The last [limit] different titles with their artist, player and when they were last heard. */
    fun recentTitles(limit: Int): List<PlayRecord> =
        readableDatabase.rawQuery(
            "SELECT $TITLE, $ARTIST, $PACKAGE, MAX($START), MAX($END) FROM $TABLE " +
                    "WHERE $TITLE IS NOT NULL AND $END > $START GROUP BY $TITLE, $ARTIST " +
                    "ORDER BY MAX($END) DESC LIMIT ?",
            arrayOf(limit.toString()),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        PlayRecord(
                            packageName = cursor.getString(2),
                            start = cursor.getLong(3),
                            end = cursor.getLong(4),
                            title = cursor.getString(0),
                            artist = if (cursor.isNull(1)) null else cursor.getString(1),
                        ),
                    )
                }
            }
        }

    /** [importKey] of every stored play. */
    fun importKeys(): Set<Pair<String, Long>> =
        readableDatabase.rawQuery("SELECT $PACKAGE, $START FROM $TABLE", null).use { cursor ->
            buildSet {
                while (cursor.moveToNext()) add(
                    importKey(
                        cursor.getString(0),
                        cursor.getLong(1)
                    )
                )
            }
        }

    fun insertAll(records: List<PlayRecord>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            records.forEach { insert(it.packageName, it.start, it.end, it.title, it.artist) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun earliestStart(): Long? =
        readableDatabase.rawQuery("SELECT MIN($START) FROM $TABLE WHERE $END > $START", null)
            .use { cursor -> if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null }

    fun deleteBefore(time: Long) {
        writableDatabase.delete(TABLE, "$END < ?", arrayOf(time.toString()))
    }

    fun deleteAll() {
        writableDatabase.delete(TABLE, null, null)
    }

    companion object {
        private const val NAME = "stats.db"
        private const val VERSION = 1
        private const val TABLE = "plays"
        private const val ID = "id"
        private const val PACKAGE = "package"
        private const val START = "start_time"
        private const val END = "end_time"
        private const val TITLE = "title"
        private const val ARTIST = "artist"

        @Volatile
        private var instance: StatsDatabase? = null

        fun get(context: Context): StatsDatabase =
            instance ?: synchronized(this) {
                instance ?: StatsDatabase(
                    context.applicationContext,
                    file(context, AppSettings.statsBackup(context))
                ).also { instance = it }
            }

        /**
         * Android never backs up the no_backup folder, so the setting decides where the file lives.
         * Returns false if the file could not be moved; then nothing changes.
         */
        fun setBackup(context: Context, enabled: Boolean): Boolean = synchronized(this) {
            if (AppSettings.statsBackup(context) == enabled) return true
            instance?.close()
            instance = null
            val from = file(context, !enabled)
            val to = file(context, enabled)
            val moved = runCatching {
                to.parentFile?.mkdirs()
                val main = !from.exists() || to.delete().let { from.renameTo(to) }
                if (main) {
                    listOf("-journal", "-wal", "-shm").forEach { suffix ->
                        val source = File(from.path + suffix)
                        val target = File(to.path + suffix)
                        target.delete()
                        if (source.exists() && !source.renameTo(target)) source.delete()
                    }
                }
                main
            }.getOrDefault(false)
            if (moved) AppSettings.setStatsBackup(context, enabled)
            moved
        }

        private fun file(context: Context, backup: Boolean): File =
            if (backup) context.getDatabasePath(NAME) else File(context.noBackupFilesDir, NAME)
    }
}
