package com.powerplayx.powertv.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ChannelRepositoryTest {
    private lateinit var context: Context
    private lateinit var repository: ChannelRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(ChannelDatabase.DB_NAME)
        repository = ChannelRepository(context)
        repository.ensureReady()
    }

    @After
    fun tearDown() {
        context.deleteDatabase(ChannelDatabase.DB_NAME)
    }

    @Test
    fun catalogueCrudAndNavigationWorkOnAndroidSqlite() {
        val options = repository.loadOptions()
        assertEquals(20, options.categories.size)
        assertEquals(233, options.countries.size)

        // Paged guide, sorted A-Z, without loading all 44k rows.
        val firstPage = repository.loadPage(ChannelFilter(), SortOrder.AZ, 100, 0)
        val secondPage = repository.loadPage(ChannelFilter(), SortOrder.AZ, 100, 100)
        assertEquals(44_614, firstPage.total)
        assertEquals(100, firstPage.channels.size)
        assertEquals(100, secondPage.channels.size)
        assertTrue(firstPage.channels.map { it.id }.toSet().intersect(secondPage.channels.map { it.id }.toSet()).isEmpty())
        assertTrue(
            firstPage.channels.zipWithNext().all { (a, b) ->
                a.name.lowercase() < b.name.lowercase() ||
                    (a.name.lowercase() == b.name.lowercase() && a.id < b.id)
            },
        )
        val youtube = repository.loadPage(ChannelFilter(youtubeOnly = true), SortOrder.AZ, 100, 0)
        assertEquals(4_329, youtube.total)
        assertEquals(100, youtube.channels.size)
        assertTrue(youtube.channels.all { it.youtubeUrls.isNotEmpty() })

        // Search, category and country filters with facet counts.
        val news = repository.loadPage(ChannelFilter(category = "news"), SortOrder.AZ, 100, 0)
        assertEquals(46, news.total)
        assertTrue(news.channels.all { it.cat == "news" })
        val us = repository.loadPage(ChannelFilter(country = "US"), SortOrder.AZ, 30, 0)
        assertEquals(8_325, us.total)
        assertTrue(us.channels.all { it.country == "US" })
        val usSecondPage = repository.loadPage(ChannelFilter(country = "US"), SortOrder.AZ, 100, 100)
        assertEquals(100, usSecondPage.channels.size)
        assertEquals(
            100,
            repository.indexOfChannelInFilter(
                ChannelFilter(country = "US"),
                SortOrder.AZ,
                usSecondPage.channels.first().id,
            ),
        )
        assertNull(
            repository.indexOfChannelInFilter(
                ChannelFilter(country = "TH"),
                SortOrder.AZ,
                usSecondPage.channels.first().id,
            ),
        )
        val bbc = repository.loadPage(ChannelFilter(query = "BBC"), SortOrder.AZ, 100, 0)
        assertTrue(bbc.total > 0)
        assertTrue(bbc.channels.all { it.name.contains("bbc", ignoreCase = true) })
        val noneFavorites = repository.loadPage(ChannelFilter(favoritesOnly = true), SortOrder.AZ, 30, 0)
        assertEquals(0, noneFavorites.total)

        // TV / Radio split: explicit radio metadata plus the manual Radio category.
        val tvOnly = repository.loadPage(ChannelFilter(mediaKind = ChannelKind.TV), SortOrder.AZ, 30, 0)
        val radioOnly = repository.loadPage(ChannelFilter(mediaKind = ChannelKind.RADIO), SortOrder.AZ, 30, 0)
        assertEquals(18_015, tvOnly.total)
        assertEquals(26_599, radioOnly.total)
        assertEquals(44_614, tvOnly.total + radioOnly.total)
        assertTrue(radioOnly.channels.all { it.isAudioOnly })
        assertTrue(tvOnly.channels.none { it.isAudioOnly })
        val manualRadio = repository.loadPage(ChannelFilter(query = "Cool Farenheit"), SortOrder.AZ, 10, 0)
        assertEquals(1, manualRadio.total)
        assertTrue(manualRadio.channels.single().isAudioOnly)
        val thai = repository.loadPage(ChannelFilter(country = "TH"), SortOrder.AZ, 30, 0)
        assertEquals(191, thai.total)
        assertEquals(
            155,
            repository.loadPage(
                ChannelFilter(country = "TH", mediaKind = ChannelKind.TV),
                SortOrder.AZ,
                30,
                0,
            ).total,
        )
        assertEquals(
            36,
            repository.loadPage(
                ChannelFilter(country = "TH", mediaKind = ChannelKind.RADIO),
                SortOrder.AZ,
                30,
                0,
            ).total,
        )

        val facets = repository.loadFacets(ChannelFilter())
        assertEquals(44_614, facets.categories.sumOf { it.count })
        assertEquals(44_614, facets.countries.sumOf { it.count })
        assertEquals(0, facets.favoriteCount)
        assertEquals(44_614, facets.allKindsCount)
        assertEquals(18_015, facets.tvCount)
        assertEquals(26_599, facets.radioCount)
        val filteredFacets = repository.loadFacets(ChannelFilter(category = "news", country = "US"))
        assertTrue(filteredFacets.categories.isNotEmpty())
        assertTrue(filteredFacets.countries.all { it.count > 0 })
        val thaiFacets = repository.loadFacets(ChannelFilter(country = "TH"))
        assertEquals(191, thaiFacets.allKindsCount)
        assertEquals(155, thaiFacets.tvCount)
        assertEquals(36, thaiFacets.radioCount)
        val radioFacets = repository.loadFacets(ChannelFilter(mediaKind = ChannelKind.RADIO))
        assertEquals(26_599, radioFacets.categories.sumOf { it.count })
        assertEquals(14, radioFacets.categories.firstOrNull { it.key == "radio" }?.count)

        // Favorites are persisted and reflected by joins.
        val favorite = firstPage.channels.first()
        assertFalse(favorite.isFavorite)
        assertEquals(0, repository.countFavorites())
        assertTrue(repository.toggleFavorite(favorite.id))
        assertEquals(1, repository.countFavorites())
        assertTrue(repository.getChannel(favorite.id)!!.isFavorite)
        assertEquals(1, repository.loadPage(ChannelFilter(favoritesOnly = true), SortOrder.AZ, 30, 0).total)
        assertEquals(1, repository.loadFacets(ChannelFilter()).favoriteCount)
        assertFalse(repository.toggleFavorite(favorite.id))
        assertEquals(0, repository.countFavorites())
        assertEquals(0, repository.loadPage(ChannelFilter(favoritesOnly = true), SortOrder.AZ, 30, 0).total)

        // Neighbour navigation uses the same filter and sort as the guide.
        val azFirst = firstPage.channels[0]
        val azSecond = firstPage.channels[1]
        assertNull(repository.adjacentChannel(azFirst, ChannelFilter(), SortOrder.AZ, -1))
        assertEquals(
            azSecond.id,
            repository.adjacentChannel(azFirst, ChannelFilter(), SortOrder.AZ, 1)?.id,
        )
        assertEquals(
            azFirst.id,
            repository.adjacentChannel(azSecond, ChannelFilter(), SortOrder.AZ, -1)?.id,
        )
        val zaFirst = repository.loadPage(ChannelFilter(), SortOrder.ZA, 2, 0).channels
        assertNull(repository.adjacentChannel(zaFirst[0], ChannelFilter(), SortOrder.ZA, -1))
        assertEquals(
            zaFirst[1].id,
            repository.adjacentChannel(zaFirst[0], ChannelFilter(), SortOrder.ZA, 1)?.id,
        )
        assertEquals(
            zaFirst[0].id,
            repository.adjacentChannel(zaFirst[1], ChannelFilter(), SortOrder.ZA, -1)?.id,
        )

        // The editable URL supersedes imported fallbacks. A name-only edit
        // keeps them; a URL change clears the old source's hidden lists.
        val seeded = repository.getChannel("famelack-fgt71QAXBWF0xr")
        assertNotNull(seeded)
        assertTrue(seeded!!.streamUrls.isNotEmpty())
        repository.updateChannel(seeded.toDraft().copy(name = "13 Siam Thai Renamed"))
        val renamed = repository.getChannel(seeded.id)!!
        assertEquals("13 Siam Thai Renamed", renamed.name)
        assertEquals(seeded.streamUrls, renamed.streamUrls)
        repository.updateChannel(
            renamed.toDraft().copy(url = "https://youtu.be/0o0HeD840_U?si=test"),
        )
        val editedUrl = repository.getChannel(seeded.id)!!
        assertEquals("https://youtu.be/0o0HeD840_U?si=test", editedUrl.url)
        assertTrue(editedUrl.streamUrls.isEmpty())
        assertTrue(editedUrl.youtubeUrls.isEmpty())

        // Add -> edit -> favorite -> delete through the same repository the UI uses.
        val draft = ChannelDraft(
            name = "RoboTest TV",
            url = "https://example.com/robotest.m3u8",
            logo = "channels/0.png",
            cat = "news",
            country = "US",
            lang = "English",
            group = "Test Group",
            hd = true,
        )
        val id = repository.insertChannel(draft)
        assertTrue(id.startsWith("local-"))
        val added = repository.getChannel(id)
        assertNotNull(added)
        assertEquals("RoboTest TV", added!!.name)
        assertEquals("News", added.catName)
        assertEquals("United States", added.countryName)
        assertEquals("🇺🇸", added.flag)
        assertTrue(added.hd)
        assertEquals(1, repository.loadPage(ChannelFilter(query = "RoboTest"), SortOrder.AZ, 30, 0).total)
        assertEquals(44_615, repository.loadPage(ChannelFilter(), SortOrder.AZ, 30, 0).total)

        assertTrue(repository.toggleFavorite(id))
        assertTrue(repository.getChannel(id)!!.isFavorite)
        assertEquals(1, repository.loadPage(ChannelFilter(favoritesOnly = true), SortOrder.AZ, 30, 0).total)

        repository.updateChannel(
            added.toDraft().copy(
                name = "RoboTest TV Updated",
                logo = "https://cdn.example/robotest.png",
                cat = "sports",
                country = "GB",
                hd = false,
            ),
        )
        val updated = repository.getChannel(id)!!
        assertEquals("RoboTest TV Updated", updated.name)
        assertEquals("Sports", updated.catName)
        assertEquals("United Kingdom", updated.countryName)
        assertEquals("https://cdn.example/robotest.png", updated.logo)
        assertEquals("https://cdn.example/robotest.png", updated.logoRemote)
        assertFalse(updated.hd)
        assertTrue(updated.isFavorite)

        assertTrue(repository.deleteChannel(id))
        assertNull(repository.getChannel(id))
        assertEquals(44_614, repository.loadPage(ChannelFilter(), SortOrder.AZ, 30, 0).total)
        assertEquals(0, repository.loadPage(ChannelFilter(favoritesOnly = true), SortOrder.AZ, 30, 0).total)
        assertFalse(repository.deleteChannel(id))
    }

    @Test
    fun syncCatalogueReplacesServerRowsAndKeepsFavoritesAndLocalChannels() {
        val source = File(context.cacheDir, "sync-source.sqlite")
        context.assets.open(ChannelDatabase.ASSET_NAME).use { input ->
            source.outputStream().use { output -> input.copyTo(output) }
        }
        val updatedUrl = "https://example.com/synced-channel.m3u8"
        SQLiteDatabase.openDatabase(
            source.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
        ).use { incoming ->
            incoming.execSQL(
                "UPDATE channels SET url = ? WHERE id = ?",
                arrayOf(updatedUrl, "568"),
            )
        }

        val seed = repository.getChannel("0")!!
        assertTrue(repository.toggleFavorite(seed.id))
        val localId = repository.insertChannel(
            ChannelDraft(
                name = "Local Sync TV",
                url = "https://example.com/local-sync.m3u8",
                logo = "",
                cat = "news",
                country = "US",
                lang = "English",
                group = "",
                hd = false,
            ),
        )
        assertTrue(repository.toggleFavorite(localId))
        assertEquals(44_615, repository.loadPage(ChannelFilter(), SortOrder.AZ, 1, 0).total)

        val result = repository.syncCatalogue(source)
        assertEquals(44_614, result.channelCount)
        assertEquals(2, result.preservedFavorites)
        assertEquals(1, result.preservedLocalChannels)
        assertEquals(updatedUrl, repository.getChannel("568")!!.url)
        assertEquals(44_615, repository.loadPage(ChannelFilter(), SortOrder.AZ, 1, 0).total)
        assertTrue(repository.getChannel("0")!!.isFavorite)
        assertTrue(repository.getChannel(localId)!!.isFavorite)
        assertEquals("Local Sync TV", repository.getChannel(localId)!!.name)

        val invalid = File(context.cacheDir, "not-a-database.sqlite").apply {
            writeText("not a sqlite database")
        }
        assertThrows(Exception::class.java) { repository.syncCatalogue(invalid) }
        assertEquals(updatedUrl, repository.getChannel("568")!!.url)
        assertEquals(44_615, repository.loadPage(ChannelFilter(), SortOrder.AZ, 1, 0).total)
        source.delete()
        invalid.delete()
    }

    @Test
    fun capturedScreenIsStoredLocallyAndReplacesTheChannelLogo() {
        val original = repository.loadPage(ChannelFilter(), SortOrder.AZ, 10, 0).channels.first()
        val bitmap = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888).apply {
            eraseColor(0xFF336699.toInt())
        }
        val updated = repository.saveCapturedChannelImage(original.id, bitmap)
        assertTrue(updated.logo.startsWith("local-captures/"))
        assertEquals("", updated.logoRemote)
        val firstFile = File(context.filesDir, updated.logo)
        assertTrue(firstFile.isFile)
        assertTrue(firstFile.length() > 0)
        assertEquals(updated.logo, repository.getChannel(original.id)!!.logo)

        val second = repository.saveCapturedChannelImage(original.id, bitmap)
        assertTrue(second.logo != updated.logo)
        assertFalse(firstFile.exists())
        assertTrue(File(context.filesDir, second.logo).isFile)

        repository.updateChannel(second.toDraft().copy(name = "Captured Image Channel"))
        val renamed = repository.getChannel(original.id)!!
        assertEquals("Captured Image Channel", renamed.name)
        assertEquals(second.logo, renamed.logo)
        bitmap.recycle()
    }
}
