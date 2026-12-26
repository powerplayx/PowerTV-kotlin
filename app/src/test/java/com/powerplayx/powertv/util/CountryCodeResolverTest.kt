package com.powerplayx.powertv.util

import com.powerplayx.powertv.data.CountryOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountryCodeResolverTest {
    private val countries = listOf(
        CountryOption("US", "United States", "🇺🇸"),
        CountryOption("TH", "Thailand", "🇹🇭"),
        CountryOption("UK", "United Kingdom", "🇬🇧"),
        CountryOption("GB", "United Kingdom", "🇬🇧"),
    )

    @Test
    fun findsTheCatalogueCodeCaseInsensitively() {
        assertEquals("TH", CountryCodeResolver.resolve("th", countries))
        assertEquals("US", CountryCodeResolver.resolve(" US ", countries))
    }

    @Test
    fun mapsIsoGbToTheCataloguesPreferredUkEntry() {
        assertEquals("UK", CountryCodeResolver.resolve("GB", countries))
        assertEquals("UK", CountryCodeResolver.resolve("GB", countries.filter { it.code != "GB" }))
    }

    @Test
    fun fallsBackToGbWhenUkIsNotInTheCatalogue() {
        val withoutUk = countries.filter { it.code != "UK" }
        assertEquals("GB", CountryCodeResolver.resolve("GB", withoutUk))
    }

    @Test
    fun rejectsUnknownOrMissingCodes() {
        assertNull(CountryCodeResolver.resolve(null, countries))
        assertNull(CountryCodeResolver.resolve("", countries))
        assertNull(CountryCodeResolver.resolve("ZZ", countries))
        assertNull(CountryCodeResolver.resolve("THA", countries))
    }
}
