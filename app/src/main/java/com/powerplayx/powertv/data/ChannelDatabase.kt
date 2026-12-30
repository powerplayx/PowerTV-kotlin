package com.powerplayx.powertv.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.IOException

data class ChannelSyncResult(
    val channelCount: Int,
    val preservedFavorites: Int,
    val preservedLocalChannels: Int,
)

/**
 * The 44k-row channel catalogue ships in assets. On first launch it is copied
 * into the app's private database directory so it can be edited on the device.
 * Later app updates keep the existing private copy (and therefore the user's
 * changes and favourites); Sync Channels can replace it with a validated
 * download while retaining locally added channels and favourites.
 */
class ChannelDatabase(private val context: Context) {

    @Volatile
    private var instance: SQLiteDatabase? = null

    @Synchronized
    fun open(): SQLiteDatabase {
        instance?.let { return it }
        return openOrSeed().also { instance = it }
    }

    @Synchronized
    fun close() {
        instance?.close()
        instance = null
    }

    /**
     * Validates [source], replaces the working database atomically, then
     * restores locally added channels and favourites that still exist.
     */
    @Synchronized
    fun replaceCatalogue(source: File): ChannelSyncResult {
        val channelCount = validateCatalogue(source)
        val appContext = context.applicationContext
        val current = runCatching { open() }.getOrNull()
        val oldFavorites = current
            ?.let { db -> runCatching { readFavorites(db) }.getOrDefault(emptyList()) }
            .orEmpty()
        val localRows = current
            ?.let { db -> runCatching { readLocalChannels(db) }.getOrDefault(emptyList()) }
            .orEmpty()
        close()

        val target = appContext.getDatabasePath(DB_NAME)
        val parent = target.parentFile ?: throw IOException("The app database directory is unavailable.")
        parent.mkdirs()
        val incoming = File(parent, "$DB_NAME.incoming")
        val backup = File(parent, "$DB_NAME.backup")
        incoming.delete()
        backup.delete()
        try {
            source.copyTo(incoming, overwrite = true)
            if (target.exists() && !target.renameTo(backup)) {
                throw IOException("Could not move the previous channel database.")
            }
            if (!incoming.renameTo(target)) {
                throw IOException("Could not install the new channel database.")
            }
        } catch (error: Throwable) {
            incoming.delete()
            if (!target.exists() && backup.exists()) backup.renameTo(target)
            throw error
        }

        val db = try {
            open()
        } catch (error: Throwable) {
            target.delete()
            if (backup.exists()) backup.renameTo(target)
            throw error
        }
        val newColumns = tableColumns(db, "channels")
        var preservedFavorites = 0
        var preservedLocalChannels = 0
        db.beginTransaction()
        try {
            for (row in localRows) {
                val values = ContentValues()
                for ((column, value) in row) {
                    if (column !in newColumns) continue
                    when (value) {
                        null -> values.putNull(column)
                        is ByteArray -> values.put(column, value)
                        is Long -> values.put(column, value)
                        is Double -> values.put(column, value)
                        else -> values.put(column, value.toString())
                    }
                }
                if (values.size() > 0) {
                    val rowId = db.insertWithOnConflict(
                        "channels",
                        null,
                        values,
                        SQLiteDatabase.CONFLICT_IGNORE,
                    )
                    if (rowId != -1L) preservedLocalChannels++
                }
            }
            for ((id, createdAt) in oldFavorites) {
                val exists = DatabaseUtils.queryNumEntries(
                    db,
                    "channels",
                    "id = ?",
                    arrayOf(id),
                ) > 0
                if (!exists) continue
                val values = ContentValues().apply {
                    put("channel_id", id)
                    put("created_at", createdAt)
                }
                val rowId = db.insertWithOnConflict(
                    "favorites",
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE,
                )
                if (rowId != -1L) preservedFavorites++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        backup.delete()
        return ChannelSyncResult(channelCount, preservedFavorites, preservedLocalChannels)
    }

    private fun validateCatalogue(source: File): Int {
        if (!source.isFile || source.length() < 16L) {
            throw IOException("The downloaded channel database is missing or empty.")
        }
        val header = ByteArray(16)
        source.inputStream().use { input ->
            if (input.read(header) != header.size) {
                throw IOException("The downloaded channel database is truncated.")
            }
        }
        if (String(header, Charsets.US_ASCII) != "SQLite format 3\u0000") {
            throw IOException("The downloaded file is not an SQLite channel database.")
        }
        val db = try {
            SQLiteDatabase.openDatabase(
                source.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
            )
        } catch (error: Exception) {
            throw IOException("The downloaded channel database could not be opened.", error)
        }
        return try {
            val tables = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table'",
                null,
            ).use { cursor ->
                val names = HashSet<String>()
                while (cursor.moveToNext()) cursor.getString(0)?.let(names::add)
                names
            }
            val missingTables = listOf("channels", "categories", "countries")
                .filterNot(tables::contains)
            if (missingTables.isNotEmpty()) {
                throw IOException(
                    "The downloaded channel database is missing tables: ${missingTables.joinToString()}.",
                )
            }
            val channelColumns = tableColumns(db, "channels")
            val missingColumns = listOf(
                "id",
                "name",
                "url",
                "logo",
                "logo_remote",
                "cat",
                "cat_name",
                "country",
                "country_name",
                "flag",
                "lang",
                "group_name",
                "hd",
                "source",
                "stream_urls",
                "youtube_urls",
            ).filterNot(channelColumns::contains)
            if (missingColumns.isNotEmpty()) {
                throw IOException(
                    "The downloaded channel database is missing columns: ${missingColumns.joinToString()}.",
                )
            }
            val categoryColumns = tableColumns(db, "categories")
            if (!listOf("key", "label").all(categoryColumns::contains)) {
                throw IOException("The downloaded channel database has an invalid categories table.")
            }
            val countryColumns = tableColumns(db, "countries")
            if (!listOf("code", "name", "flag").all(countryColumns::contains)) {
                throw IOException("The downloaded channel database has an invalid countries table.")
            }
            val count = db.rawQuery("SELECT COUNT(*) FROM channels", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
            if (count <= 0) throw IOException("The downloaded channel database has no channels.")
            count
        } finally {
            db.close()
        }
    }

    private fun tableColumns(db: SQLiteDatabase, table: String): Set<String> =
        db.rawQuery("PRAGMA table_info(\"$table\")", null).use { cursor ->
            val names = HashSet<String>()
            while (cursor.moveToNext()) cursor.getString(1)?.let(names::add)
            names
        }

    private fun readFavorites(db: SQLiteDatabase): List<Pair<String, Long>> {
        val rows = ArrayList<Pair<String, Long>>()
        db.rawQuery("SELECT channel_id, created_at FROM favorites", null).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                rows += id to cursor.getLong(1)
            }
        }
        return rows
    }

    private fun readLocalChannels(db: SQLiteDatabase): List<Map<String, Any?>> {
        val rows = ArrayList<Map<String, Any?>>()
        db.rawQuery("SELECT * FROM channels WHERE COALESCE(source, '') = 'in-app'", null).use { cursor ->
            while (cursor.moveToNext()) {
                val row = LinkedHashMap<String, Any?>()
                for (index in 0 until cursor.columnCount) {
                    val column = cursor.getColumnName(index)
                    row[column] = when (cursor.getType(index)) {
                        Cursor.FIELD_TYPE_NULL -> null
                        Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                        Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index)
                        Cursor.FIELD_TYPE_BLOB -> cursor.getBlob(index)
                        else -> cursor.getString(index)
                    }
                }
                rows += row
            }
        }
        return rows
    }

    private fun openOrSeed(): SQLiteDatabase {
        val appContext = context.applicationContext
        val target = appContext.getDatabasePath(DB_NAME)
        if (!target.exists() || target.length() == 0L) {
            seed(appContext, target)
        }
        val db = SQLiteDatabase.openDatabase(
            target.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS favorites (
                channel_id TEXT PRIMARY KEY,
                created_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        return db
    }

    private fun seed(context: Context, target: File) {
        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, "$DB_NAME.seed.tmp")
        if (temp.exists()) temp.delete()
        context.assets.open(ASSET_NAME).use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        }
        if (target.exists() && !target.delete()) {
            temp.delete()
            throw IllegalStateException("Could not replace the old channel catalogue.")
        }
        if (!temp.renameTo(target)) {
            try {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            } catch (error: Exception) {
                temp.delete()
                target.delete()
                throw error
            }
        }
    }

    companion object {
        const val ASSET_NAME = "powertv-channels.sqlite"
        const val DB_NAME = "powertv.db"
    }
}
