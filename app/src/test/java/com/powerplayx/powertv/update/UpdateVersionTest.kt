package com.powerplayx.powertv.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    @Test
    fun parsesReleaseTagsAndComparesThem() {
        assertEquals(UpdateVersion(2, 92, 0), UpdateVersion.parse("v2.92"))
        assertEquals(UpdateVersion(2, 92, 0), UpdateVersion.parse("2.92"))
        assertEquals(UpdateVersion(3, 0, 0), UpdateVersion.parse("v3.00"))
        assertEquals(UpdateVersion(2, 92, 1), UpdateVersion.parse("v2.92.1"))
        assertNull(UpdateVersion.parse("latest"))
        assertNull(UpdateVersion.parse("v2"))
        assertTrue(UpdateVersion.parse("2.92")!! > UpdateVersion.parse("2.91")!!)
        assertTrue(UpdateVersion.parse("3.00")!! > UpdateVersion.parse("2.99")!!)
    }

    @Test
    fun onlyNewerReleasesAreOffered() {
        val release = UpdateRelease(
            tagName = "v2.92",
            version = UpdateVersion(2, 92),
            versionName = "2.92",
            notes = null,
            apkName = "PowerTV-kotlin-2.92.apk",
            apkUrl = "https://example.com/PowerTV-kotlin-2.92.apk",
            apkSizeBytes = 1L,
            sha256 = "a".repeat(64),
            checksumUrl = null,
        )
        assertTrue(release.isNewerThan("2.91"))
        assertFalse(release.isNewerThan("2.92"))
        assertFalse(release.isNewerThan("3.00"))
        assertFalse(release.isNewerThan("not-a-version"))
    }

    @Test
    fun formatsDownloadSizes() {
        assertEquals("18.8 MB", formatUpdateBytes(18_785_912L))
        assertEquals("1.5 MB", formatUpdateBytes(1_500_000L))
        assertEquals("90 B", formatUpdateBytes(90L))
        assertNull(formatUpdateBytes(null))
    }
}
