package com.powerplayx.powertv.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * SQLite-backed catalogue. Every method blocks; the ViewModel calls these on
 * Dispatchers.IO. Pages are loaded on demand from the bundled 44,614 rows.
 */
class ChannelRepository(context: Context) {
    private val database = ChannelDatabase(context.applicationContext)
    private val db: SQLiteDatabase get() = database.open()
    private val filesDir = context.applicationContext.filesDir
    private val initialized = AtomicBoolean(false)

    @Synchronized
    fun ensureReady() {
        if (initialized.compareAndSet(false, true)) {
            db.rawQuery("SELECT COUNT(*) FROM channels", null).use { cursor ->
                if (!cursor.moveToFirst() || cursor.getInt(0) <= 0) {
                    initialized.set(false)
                    throw IllegalStateException("The bundled channel catalogue is empty.")
                }
            }
        }
    }

    @Synchronized
    fun syncCatalogue(source: File): ChannelSyncResult {
        val result = database.replaceCatalogue(source)
        initialized.set(true)
        return result
    }

    @Synchronized
    fun loadOptions(): CatalogOptions {
        val categories = ArrayList<CategoryOption>()
        db.rawQuery(
            "SELECT key, COALESCE(label, key) AS label FROM categories ORDER BY label COLLATE NOCASE ASC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                categories += CategoryOption(cursor.getString(0), cursor.getString(1))
            }
        }

        val countries = ArrayList<CountryOption>()
        db.rawQuery(
            "SELECT code, COALESCE(name, code) AS name, COALESCE(flag, '') AS flag " +
                "FROM countries ORDER BY name COLLATE NOCASE ASC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                countries += CountryOption(cursor.getString(0), cursor.getString(1), cursor.getString(2))
            }
        }
        return CatalogOptions(categories, countries)
    }

    @Synchronized
    fun loadPage(filter: ChannelFilter, sort: SortOrder, limit: Int, offset: Int): ChannelPage {
        val where = ChannelFilterSql.where(filter)
        val whereSql = if (where.sql.isEmpty()) "" else "WHERE ${where.sql}"
        val channels = ArrayList<Channel>(limit.coerceAtLeast(0))
        val args = (where.args + listOf(limit.toString(), offset.toString())).toTypedArray()
        db.rawQuery(
            "SELECT $CHANNEL_COLUMNS $FROM $whereSql ORDER BY ${ChannelFilterSql.orderBy(sort)} LIMIT ? OFFSET ?",
            args,
        ).use { cursor ->
            while (cursor.moveToNext()) channels += cursor.readChannel()
        }
        return ChannelPage(channels, countChannels(filter))
    }

    /**
     * Zero-based position of a channel in the filtered, sorted guide, or null
     * when it is not part of that view. Used to switch to the page containing
     * the just-played channel.
     */
    @Synchronized
    fun indexOfChannelInFilter(
        filter: ChannelFilter,
        sort: SortOrder,
        channelId: String,
    ): Int? {
        val target = getChannel(channelId) ?: return null
        val filterClause = ChannelFilterSql.where(filter)
        val matchSql = if (filterClause.sql.isEmpty()) {
            "c.id = ?"
        } else {
            "${filterClause.sql} AND c.id = ?"
        }
        val matches = db.rawQuery(
            "SELECT COUNT(*) $FROM WHERE $matchSql",
            (filterClause.args + channelId).toTypedArray(),
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
        if (matches == 0) return null
        val beforeDirection = if (sort == SortOrder.AZ) -1 else 1
        val before = ChannelFilterSql.boundary(
            filter,
            sort,
            target.name,
            target.id,
            beforeDirection,
        )
        return db.rawQuery(
            "SELECT COUNT(*) $FROM WHERE ${before.sql}",
            before.args.toTypedArray(),
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    @Synchronized
    fun countChannels(filter: ChannelFilter): Int {
        val where = ChannelFilterSql.where(filter)
        val whereSql = if (where.sql.isEmpty()) "" else "WHERE ${where.sql}"
        db.rawQuery(
            "SELECT COUNT(*) $FROM $whereSql",
            where.args.toTypedArray(),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    @Synchronized
    fun countFavorites(): Int {
        db.rawQuery("SELECT COUNT(*) FROM favorites", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    @Synchronized
    fun loadFacets(filter: ChannelFilter): Facets {
        val categories = ArrayList<CategoryFacet>()
        val categoryWhere = ChannelFilterSql.where(filter.copy(category = null))
        val categoryWhereSql = if (categoryWhere.sql.isEmpty()) "" else "WHERE ${categoryWhere.sql}"
        db.rawQuery(
            """
            SELECT c.cat, COALESCE(cat.label, c.cat_name, c.cat) AS label, COUNT(*) AS n
            $FROM
            LEFT JOIN categories cat ON cat.key = c.cat
            $categoryWhereSql
            GROUP BY c.cat
            ORDER BY label COLLATE NOCASE ASC
            """.trimIndent(),
            categoryWhere.args.toTypedArray(),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val key = cursor.getString(0) ?: ""
                categories += CategoryFacet(
                    key = key,
                    label = cursor.getString(1) ?: key,
                    count = cursor.getInt(2),
                )
            }
        }

        val countries = ArrayList<CountryFacet>()
        val countryWhere = ChannelFilterSql.where(filter.copy(country = null))
        val countryWhereSql = if (countryWhere.sql.isEmpty()) "" else "WHERE ${countryWhere.sql}"
        db.rawQuery(
            """
            SELECT c.country,
                   COALESCE(MAX(ct.name), MAX(c.country_name), c.country) AS name,
                   COALESCE(MAX(ct.flag), MAX(c.flag), '') AS flag,
                   COUNT(*) AS n
            $FROM
            LEFT JOIN countries ct ON ct.code = c.country
            $countryWhereSql
            GROUP BY c.country
            ORDER BY name COLLATE NOCASE ASC
            """.trimIndent(),
            countryWhere.args.toTypedArray(),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val code = cursor.getString(0) ?: ""
                countries += CountryFacet(
                    code = code,
                    name = cursor.getString(1) ?: code,
                    flag = cursor.getString(2) ?: "",
                    count = cursor.getInt(3),
                )
            }
        }

        val favoriteCount = countChannels(filter.copy(category = null, favoritesOnly = true))
        // Counts for the TV / Radio chips keep the other active filters
        // (search, category, country, favourites) but ignore the current type.
        val kindBase = filter.copy(mediaKind = null)
        val allKindsCount = countChannels(kindBase)
        val tvCount = countChannels(kindBase.copy(mediaKind = ChannelKind.TV))
        val radioCount = countChannels(kindBase.copy(mediaKind = ChannelKind.RADIO))
        return Facets(categories, countries, favoriteCount, allKindsCount, tvCount, radioCount)
    }

    @Synchronized
    fun getChannel(id: String): Channel? {
        db.rawQuery("SELECT $CHANNEL_COLUMNS $FROM WHERE c.id = ?", arrayOf(id)).use { cursor ->
            return if (cursor.moveToFirst()) cursor.readChannel() else null
        }
    }

    /**
     * Returns the neighbouring channel in the same filtered, sorted guide.
     * Uses a keyset boundary so it works for the full 44k catalogue without
     * keeping every row in memory.
     */
    @Synchronized
    fun adjacentChannel(
        current: Channel,
        filter: ChannelFilter,
        sort: SortOrder,
        direction: Int,
    ): Channel? {
        val boundary = ChannelFilterSql.boundary(filter, sort, current.name, current.id, direction)
        db.rawQuery(
            "SELECT $CHANNEL_COLUMNS $FROM WHERE (${boundary.sql}) " +
                "ORDER BY ${ChannelFilterSql.orderBy(sort, reverse = direction < 0)} LIMIT 1",
            boundary.args.toTypedArray(),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.readChannel() else null
        }
    }

    @Synchronized
    fun toggleFavorite(channelId: String): Boolean {
        val sqlite = db
        sqlite.beginTransaction()
        try {
            val channelExists = DatabaseUtils.queryNumEntries(
                sqlite,
                "channels",
                "id = ?",
                arrayOf(channelId),
            ) > 0
            if (!channelExists) throw IllegalArgumentException("This channel no longer exists.")
            val isFavorite = DatabaseUtils.queryNumEntries(
                sqlite,
                "favorites",
                "channel_id = ?",
                arrayOf(channelId),
            ) > 0
            if (isFavorite) {
                sqlite.delete("favorites", "channel_id = ?", arrayOf(channelId))
            } else {
                val values = ContentValues().apply {
                    put("channel_id", channelId)
                    put("created_at", System.currentTimeMillis() / 1000L)
                }
                sqlite.insertOrThrow("favorites", null, values)
            }
            sqlite.setTransactionSuccessful()
            return !isFavorite
        } finally {
            sqlite.endTransaction()
        }
    }

    @Synchronized
    fun insertChannel(draft: ChannelDraft): String {
        val sqlite = db
        val id = "local-${UUID.randomUUID()}"
        val values = editableValues(sqlite, draft, existing = null).apply {
            put("id", id)
            put("source", "in-app")
            put("logo_source", "in-app")
            put("is_geo_blocked", 0)
            put("worldstv_nsfw", 0)
        }
        val rowId = sqlite.insertOrThrow("channels", null, values)
        if (rowId == -1L) throw IllegalStateException("The channel could not be saved.")
        return id
    }

    @Synchronized
    fun updateChannel(draft: ChannelDraft) {
        val id = requireNotNull(draft.id) { "Missing channel id." }
        val sqlite = db
        val existing = getChannel(id) ?: throw IllegalArgumentException("This channel no longer exists.")
        val values = editableValues(sqlite, draft, existing)
        val rows = sqlite.update("channels", values, "id = ?", arrayOf(id))
        if (rows != 1) throw IllegalStateException("The channel could not be updated.")
    }

    /**
     * Saves a user-confirmed player-screen capture into the app's private
     * files directory and uses it as the channel's local image.
     */
    @Synchronized
    fun saveCapturedChannelImage(channelId: String, bitmap: Bitmap): Channel {
        val existing = getChannel(channelId) ?: throw IllegalArgumentException("This channel no longer exists.")
        val directory = File(filesDir, CAPTURE_DIR).apply { mkdirs() }
        val prefix = captureFilePrefix(channelId)
        val file = File(directory, "$prefix-${System.currentTimeMillis()}.jpg")
        val localLogo = "$CAPTURE_DIR/${file.name}"
        var saved = false
        try {
            FileOutputStream(file).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 88, output)) {
                    throw IllegalStateException("The screen capture could not be encoded.")
                }
            }
            val values = ContentValues().apply {
                put("logo", localLogo)
                put("logo_remote", "")
            }
            val rows = db.update("channels", values, "id = ?", arrayOf(channelId))
            if (rows != 1) throw IllegalStateException("The channel image could not be updated.")
            saved = true
        } finally {
            if (!saved) file.delete()
        }
        directory.listFiles()?.forEach { old ->
            if (old.name.startsWith("$prefix-") && old.name != file.name) old.delete()
        }
        return getChannel(channelId) ?: existing.copy(logo = localLogo, logoRemote = "")
    }

    private fun captureFilePrefix(channelId: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(channelId.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { byte ->
            (byte.toInt() and 0xFF).toString(16).padStart(2, '0')
        }
    }

    @Synchronized
    fun deleteChannel(channelId: String): Boolean {
        val sqlite = db
        sqlite.beginTransaction()
        try {
            sqlite.delete("favorites", "channel_id = ?", arrayOf(channelId))
            val rows = sqlite.delete("channels", "id = ?", arrayOf(channelId))
            sqlite.setTransactionSuccessful()
            return rows > 0
        } finally {
            sqlite.endTransaction()
        }
    }

    private fun editableValues(
        db: SQLiteDatabase,
        draft: ChannelDraft,
        existing: Channel?,
    ): ContentValues {
        val name = draft.name.trim()
        val logo = draft.logo.trim()
        val logoRemote = when {
            existing == null -> if (isHttpUrl(logo)) logo else ""
            logo == existing.logo -> existing.logoRemote
            isHttpUrl(logo) -> logo
            else -> ""
        }
        val categoryKey = draft.cat.trim().ifEmpty { "general" }
        val categoryLabel = lookupLabel(db, "categories", "key", "label", categoryKey) ?: categoryKey
        val countryCode = draft.country.trim().ifEmpty { "UNSORTED" }
        val country = lookupCountry(db, countryCode)

        return ContentValues().apply {
            put("name", name)
            put("url", draft.url.trim())
            put("logo", logo)
            put("logo_remote", logoRemote)
            put("cat", categoryKey)
            put("cat_name", categoryLabel)
            put("country", countryCode)
            put("country_name", country.first)
            put("flag", country.second)
            put("lang", draft.lang.trim())
            put("group_name", draft.group.trim())
            put("hd", if (draft.hd) 1 else 0)
            if (existing != null && draft.url.trim() != existing.url.trim()) {
                // The editable URL is the only source the user can see. Once
                // it changes, imported direct and YouTube fallbacks belong to
                // the old stream and must not take priority during playback.
                put("stream_urls", "")
                put("youtube_url", "")
                put("youtube_urls", "")
            }
        }
    }

    private fun lookupLabel(
        db: SQLiteDatabase,
        table: String,
        keyColumn: String,
        valueColumn: String,
        key: String,
    ): String? {
        db.rawQuery("SELECT $valueColumn FROM $table WHERE $keyColumn = ? LIMIT 1", arrayOf(key)).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun lookupCountry(db: SQLiteDatabase, code: String): Pair<String, String> {
        db.rawQuery(
            "SELECT COALESCE(name, code), COALESCE(flag, '') FROM countries WHERE code = ? LIMIT 1",
            arrayOf(code),
        ).use { cursor ->
            if (cursor.moveToFirst()) return cursor.getString(0) to cursor.getString(1)
        }
        return if (code == "UNSORTED") "Unsorted" to "🌐" else code to flagEmoji(code)
    }

    private fun flagEmoji(code: String): String {
        if (code.length != 2 || code.any { it !in 'A'..'Z' }) return "🌐"
        val first = 0x1F1E6 + (code[0] - 'A')
        val second = 0x1F1E6 + (code[1] - 'A')
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }

    private fun isHttpUrl(value: String): Boolean =
        value.startsWith("http://", ignoreCase = true) || value.startsWith("https://", ignoreCase = true)

    private fun Cursor.readChannel(): Channel = Channel(
        id = getString(0) ?: "",
        name = getString(1) ?: "",
        url = getString(2) ?: "",
        logo = getString(3) ?: "",
        logoRemote = getString(4) ?: "",
        cat = getString(5) ?: "",
        catName = getString(6) ?: "",
        country = getString(7) ?: "",
        countryName = getString(8) ?: "",
        flag = getString(9) ?: "",
        lang = getString(10) ?: "",
        group = getString(11) ?: "",
        hd = getInt(12) != 0,
        source = getString(13) ?: "",
        streamUrls = splitPipe(getString(14)),
        youtubeUrls = splitPipe(getString(15)),
        isFavorite = getInt(16) != 0,
        isAudioOnly = getInt(17) != 0,
    )

    private fun splitPipe(value: String?): List<String> =
        value.orEmpty().split('|').map { it.trim() }.filter { it.isNotEmpty() }

    companion object {
        private const val FROM = "FROM channels c LEFT JOIN favorites f ON f.channel_id = c.id"
        private const val CAPTURE_DIR = "local-captures"

        private const val CHANNEL_COLUMNS =
            "c.id, c.name, COALESCE(c.url, '') AS url, COALESCE(c.logo, '') AS logo, " +
                "COALESCE(c.logo_remote, '') AS logo_remote, COALESCE(c.cat, '') AS cat, " +
                "COALESCE(c.cat_name, '') AS cat_name, COALESCE(c.country, '') AS country, " +
                "COALESCE(c.country_name, '') AS country_name, COALESCE(c.flag, '') AS flag, " +
                "COALESCE(c.lang, '') AS lang, COALESCE(c.group_name, '') AS group_name, " +
                "c.hd AS hd, COALESCE(c.source, '') AS source, " +
                "COALESCE(c.stream_urls, '') AS stream_urls, " +
                "COALESCE(c.youtube_urls, '') AS youtube_urls, " +
                "CASE WHEN f.channel_id IS NULL THEN 0 ELSE 1 END AS is_favorite, " +
                "CASE WHEN COALESCE(c.famelack_kind, '') = 'radio' OR COALESCE(c.cat, '') = 'radio' " +
                "THEN 1 ELSE 0 END AS is_audio_only"
    }
}
