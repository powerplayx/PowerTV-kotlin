package com.powerplayx.powertv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelFilterSqlTest {
    @Test
    fun emptyFilterProducesNoWhereClause() {
        val clause = ChannelFilterSql.where(ChannelFilter())
        assertEquals("", clause.sql)
        assertTrue(clause.args.isEmpty())
    }

    @Test
    fun everySupportedFilterAddsItsPredicateAndArgument() {
        val clause = ChannelFilterSql.where(
            ChannelFilter(
                query = "news",
                category = "news",
                country = "US",
                mediaKind = ChannelKind.TV,
                favoritesOnly = true,
            ),
        )
        assertEquals(
            "c.name LIKE ? ESCAPE '\\' AND c.cat = ? AND c.country = ? AND " +
                "NOT (COALESCE(c.famelack_kind, '') = 'radio' OR COALESCE(c.cat, '') = 'radio') AND " +
                "f.channel_id IS NOT NULL",
            clause.sql,
        )
        assertEquals(listOf("%news%", "news", "US"), clause.args)
    }

    @Test
    fun radioAndTvPredicatesAreMutuallyExclusive() {
        val radio = ChannelFilterSql.where(ChannelFilter(mediaKind = ChannelKind.RADIO))
        assertEquals(
            "(COALESCE(c.famelack_kind, '') = 'radio' OR COALESCE(c.cat, '') = 'radio')",
            radio.sql,
        )
        val tv = ChannelFilterSql.where(ChannelFilter(mediaKind = ChannelKind.TV))
        assertEquals(
            "NOT (COALESCE(c.famelack_kind, '') = 'radio' OR COALESCE(c.cat, '') = 'radio')",
            tv.sql,
        )
        assertTrue(radio.args.isEmpty())
        assertTrue(tv.args.isEmpty())
        assertEquals("", ChannelFilterSql.where(ChannelFilter(mediaKind = null)).sql)
    }

    @Test
    fun firstCharacterFilterHandlesAsciiLettersAndOtherStarts() {
        val letter = ChannelFilterSql.where(ChannelFilter(initial = "a"))
        assertEquals("UPPER(SUBSTR(TRIM(c.name), 1, 1)) = ?", letter.sql)
        assertEquals(listOf("A"), letter.args)

        val other = ChannelFilterSql.where(ChannelFilter(initial = "#"))
        assertEquals(
            "UPPER(SUBSTR(TRIM(c.name), 1, 1)) NOT BETWEEN 'A' AND 'Z'",
            other.sql,
        )
        assertTrue(other.args.isEmpty())
        assertEquals("", ChannelFilterSql.where(ChannelFilter(initial = null)).sql)
    }

    @Test
    fun youtubeFilterMatchesPrimaryYoutubeUrlsOnly() {
        val clause = ChannelFilterSql.where(ChannelFilter(youtubeOnly = true))
        assertTrue(clause.args.isEmpty())
        assertTrue(clause.sql.contains("LOWER(COALESCE(c.url, '')) LIKE '%youtube.com/%'"))
        assertTrue(clause.sql.contains("LOWER(COALESCE(c.stream_urls, '')) LIKE '%youtube-nocookie.com/%'"))
        assertTrue(clause.sql.contains("LOWER(COALESCE(c.youtube_urls, '')) LIKE '%youtu.be/%'"))
        assertTrue(
            clause.sql.contains(
                "TRIM(COALESCE(c.url, '')) = '' AND TRIM(COALESCE(c.stream_urls, '')) = ''",
            ),
        )
        assertEquals("", ChannelFilterSql.where(ChannelFilter(youtubeOnly = false)).sql)
    }

    @Test
    fun likeWildcardsAndBackslashesAreEscaped() {
        assertEquals("50\\%\\_off\\\\", ChannelFilterSql.escapeLike("50%_off\\"))
        val clause = ChannelFilterSql.where(ChannelFilter(query = "50%_off\\"))
        assertEquals(listOf("%50\\%\\_off\\\\%"), clause.args)
    }

    @Test
    fun sortOrderIsStableById() {
        assertEquals("c.name COLLATE NOCASE ASC, c.id ASC", ChannelFilterSql.orderBy(SortOrder.AZ))
        assertEquals("c.name COLLATE NOCASE DESC, c.id DESC", ChannelFilterSql.orderBy(SortOrder.ZA))
        assertEquals("c.name COLLATE NOCASE DESC, c.id DESC", ChannelFilterSql.orderBy(SortOrder.AZ, reverse = true))
        assertEquals("c.name COLLATE NOCASE ASC, c.id ASC", ChannelFilterSql.orderBy(SortOrder.ZA, reverse = true))
    }

    @Test
    fun keysetBoundaryFollowsTheDisplayedSortOrder() {
        val filter = ChannelFilter(query = "tv", category = "news")
        val nextAz = ChannelFilterSql.boundary(filter, SortOrder.AZ, "BBC", "id-2", 1)
        assertTrue(nextAz.sql.contains("c.name COLLATE NOCASE > ?"))
        assertTrue(nextAz.sql.contains("c.id > ?"))
        assertEquals(listOf("%tv%", "news", "BBC", "BBC", "id-2"), nextAz.args)

        val previousAz = ChannelFilterSql.boundary(filter, SortOrder.AZ, "BBC", "id-2", -1)
        assertTrue(previousAz.sql.contains("c.name COLLATE NOCASE < ?"))
        assertTrue(previousAz.sql.contains("c.id < ?"))

        val nextZa = ChannelFilterSql.boundary(filter, SortOrder.ZA, "BBC", "id-2", 1)
        assertTrue(nextZa.sql.contains("c.name COLLATE NOCASE < ?"))
        assertTrue(nextZa.sql.contains("c.id < ?"))

        val previousZa = ChannelFilterSql.boundary(filter, SortOrder.ZA, "BBC", "id-2", -1)
        assertTrue(previousZa.sql.contains("c.name COLLATE NOCASE > ?"))
        assertTrue(previousZa.sql.contains("c.id > ?"))
    }

    @Test
    fun boundaryRejectsAnInvalidDirection() {
        var threw = false
        try {
            ChannelFilterSql.boundary(ChannelFilter(), SortOrder.AZ, "A", "1", 0)
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
        assertFalse(ChannelFilterSql.boundary(ChannelFilter(), SortOrder.AZ, "A", "1", 1).sql.isBlank())
    }
}
