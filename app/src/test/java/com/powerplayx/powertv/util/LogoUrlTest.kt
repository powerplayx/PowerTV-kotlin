package com.powerplayx.powertv.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogoUrlTest {
    @Test
    fun blankValuesResolveToNull() {
        assertNull(LogoUrl.resolve(null))
        assertNull(LogoUrl.resolve("   "))
    }

    @Test
    fun serverRelativePathsUseTheCatalogBaseUrl() {
        assertEquals(
            "https://powerplayx.com/PowerTV/channels/123.png",
            LogoUrl.resolve("channels/123.png"),
        )
        assertEquals(
            "https://play.example/PowerTV/channels/123.png",
            LogoUrl.resolve("channels/123.png", "https://play.example/PowerTV/"),
        )
    }

    @Test
    fun absolutePathsAndAbsoluteUrlsArePreserved() {
        assertEquals(
            "https://powerplayx.com/PowerTV/channels/7.png",
            LogoUrl.resolve("/PowerTV/channels/7.png"),
        )
        assertEquals(
            "https://cdn.example/logo.png?v=2",
            LogoUrl.resolve("https://cdn.example/logo.png?v=2"),
        )
        assertEquals("https://cdn.example/a.png", LogoUrl.resolve("//cdn.example/a.png"))
    }

    @Test
    fun catalogRelativeVariantsAreHandled() {
        assertEquals(
            "https://powerplayx.com/PowerTV/channels/9.png",
            LogoUrl.resolve("PowerTV/channels/9.png"),
        )
        assertEquals(
            "https://powerplayx.com/PowerTV/channels/9.png",
            LogoUrl.resolve("./channels/9.png"),
        )
    }

    @Test
    fun spacesAndUnsupportedSchemesAreHandled() {
        assertEquals(
            "https://powerplayx.com/PowerTV/channels/a%20b.png",
            LogoUrl.resolve("channels/a b.png"),
        )
        assertNull(LogoUrl.resolve("javascript:alert(1)"))
        assertNull(LogoUrl.resolve("data:image/png;base64,abc"))
    }
}
