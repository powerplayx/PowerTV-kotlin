package com.powerplayx.powertv.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * The 44k-row channel catalogue ships in assets. On first launch it is copied
 * into the app's private database directory so it can be edited on the device.
 * Later app updates keep the existing private copy (and therefore the user's
 * changes and favourites).
 */
class ChannelDatabase(private val context: Context) {

    @Volatile
    private var instance: SQLiteDatabase? = null

    fun open(): SQLiteDatabase {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: openOrSeed().also { instance = it }
        }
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
