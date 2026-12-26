package com.powerplayx.powertv.util

import com.powerplayx.powertv.data.CountryOption
import java.util.Locale

/**
 * Converts an ISO country code from the location/geocoder stack into a code
 * that exists in the bundled PowerTV catalogue. The catalogue uses "UK" for
 * most British channels, so the ISO "GB" from Android is mapped to "UK" when
 * that catalogue entry is available.
 */
object CountryCodeResolver {
    fun resolve(isoCode: String?, availableCountries: List<CountryOption>): String? {
        val normalized = isoCode?.trim()?.uppercase(Locale.ROOT) ?: return null
        if (normalized.length != 2) return null
        val mapped = if (normalized == "GB" && availableCountries.any { it.code == "UK" }) "UK" else normalized
        return availableCountries.firstOrNull { it.code.equals(mapped, ignoreCase = true) }?.code
    }
}
