package com.powerplayx.powertv.data

internal data class SqlClause(
    val sql: String,
    val args: List<String>,
)

/**
 * Pure SQL builders, kept separate from Android's SQLite classes so the
 * filters, escaping and keyset pagination can be unit tested on the JVM.
 */
internal object ChannelFilterSql {
    fun where(filter: ChannelFilter): SqlClause {
        val parts = ArrayList<String>()
        val args = ArrayList<String>()
        val query = filter.query.trim()
        if (query.isNotEmpty()) {
            parts += "c.name LIKE ? ESCAPE '\\'"
            args += "%${escapeLike(query)}%"
        }
        if (filter.category != null) {
            parts += "c.cat = ?"
            args += filter.category
        }
        if (filter.country != null) {
            parts += "c.country = ?"
            args += filter.country
        }
        val initial = filter.initial?.trim()?.uppercase().orEmpty()
        if (initial == "#") {
            parts += "UPPER(SUBSTR(TRIM(c.name), 1, 1)) NOT BETWEEN 'A' AND 'Z'"
        } else if (initial.length == 1 && initial[0] in 'A'..'Z') {
            parts += "UPPER(SUBSTR(TRIM(c.name), 1, 1)) = ?"
            args += initial
        }
        when (filter.mediaKind) {
            ChannelKind.RADIO ->
                parts += "(COALESCE(c.famelack_kind, '') = 'radio' OR COALESCE(c.cat, '') = 'radio')"

            ChannelKind.TV ->
                parts += "NOT (COALESCE(c.famelack_kind, '') = 'radio' OR COALESCE(c.cat, '') = 'radio')"

            null -> Unit
        }
        if (filter.favoritesOnly) {
            parts += "f.channel_id IS NOT NULL"
        }
        if (filter.youtubeOnly) {
            // YouTube is the primary playback path when the editable URL or
            // one of its extra URLs is YouTube, or when the imported YouTube
            // embed list exists without any direct URL in front of it.
            parts += "(${youtubeUrlPredicate("c.url")} OR " +
                "${youtubeUrlPredicate("c.stream_urls")} OR (" +
                "${youtubeUrlPredicate("c.youtube_urls")} AND " +
                "TRIM(COALESCE(c.url, '')) = '' AND TRIM(COALESCE(c.stream_urls, '')) = ''))"
        }
        return SqlClause(parts.joinToString(" AND "), args)
    }

    private fun youtubeUrlPredicate(column: String): String =
        "(LOWER(COALESCE($column, '')) LIKE '%youtube.com/%' OR " +
            "LOWER(COALESCE($column, '')) LIKE '%youtube-nocookie.com/%' OR " +
            "LOWER(COALESCE($column, '')) LIKE '%youtu.be/%')"

    fun escapeLike(value: String): String = value
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")

    fun orderBy(sort: SortOrder, reverse: Boolean = false): String {
        val descending = (sort == SortOrder.ZA) xor reverse
        val direction = if (descending) "DESC" else "ASC"
        return "c.name COLLATE NOCASE $direction, c.id $direction"
    }

    /**
     * Keyset boundary for the next/previous row in the current sorted view.
     * [direction] is +1 for the next channel and -1 for the previous one.
     */
    fun boundary(
        filter: ChannelFilter,
        sort: SortOrder,
        currentName: String,
        currentId: String,
        direction: Int,
    ): SqlClause {
        require(direction == 1 || direction == -1) { "direction must be +1 or -1" }
        val base = where(filter)
        val greater = (sort == SortOrder.AZ && direction > 0) || (sort == SortOrder.ZA && direction < 0)
        val operator = if (greater) ">" else "<"
        val boundarySql =
            "(c.name COLLATE NOCASE $operator ? OR (c.name COLLATE NOCASE = ? AND c.id $operator ?))"
        val sql = if (base.sql.isBlank()) boundarySql else "${base.sql} AND $boundarySql"
        return SqlClause(sql, base.args + listOf(currentName, currentName, currentId))
    }
}
