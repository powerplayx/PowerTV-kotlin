package com.powerplayx.powertv.update

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GitHubUpdateClientTest {
    private val sha = "a".repeat(64)

    @Test
    fun parsesLatestReleaseAndPrefersTheExactApkAsset() {
        val json = """
            {
              "tag_name": "v2.93",
              "draft": false,
              "prerelease": false,
              "body": "## PowerTV 2.93\n\n- Faster update checks",
              "assets": [
                {
                  "name": "PowerTV-debug.apk",
                  "size": 1,
                  "browser_download_url": "https://github.com/powerplayx/PowerTV-kotlin/releases/download/v2.93/PowerTV-debug.apk"
                },
                {
                  "name": "PowerTV-kotlin-2.93.apk",
                  "size": 18790000,
                  "browser_download_url": "https://github.com/powerplayx/PowerTV-kotlin/releases/download/v2.93/PowerTV-kotlin-2.93.apk",
                  "digest": "sha256:$sha"
                },
                {
                  "name": "PowerTV-kotlin-2.93.apk.sha256",
                  "size": 90,
                  "browser_download_url": "https://github.com/powerplayx/PowerTV-kotlin/releases/download/v2.93/PowerTV-kotlin-2.93.apk.sha256"
                }
              ]
            }
        """.trimIndent()

        val release = GitHubUpdateClient.parseRelease(json)

        assertNotNull(release)
        assertEquals("v2.93", release!!.tagName)
        assertEquals(UpdateVersion(2, 93), release.version)
        assertEquals("2.93", release.versionName)
        assertEquals("PowerTV-kotlin-2.93.apk", release.apkName)
        assertEquals(18_790_000L, release.apkSizeBytes)
        assertEquals(sha, release.sha256)
        assertTrue(release.apkUrl.startsWith("https://github.com/"))
        assertTrue(release.checksumUrl!!.endsWith("PowerTV-kotlin-2.93.apk.sha256"))
        assertTrue(release.notes!!.contains("Faster update checks"))
    }

    @Test
    fun fallsBackToAnotherApkAndReadsTheSidecarChecksum() {
        val json = releaseJson(
            apkName = "PowerTV-preview.apk",
            apkUrl = "https://example.com/PowerTV-preview.apk",
            digest = null,
            includeApk = true,
        )

        val release = GitHubUpdateClient.parseRelease(json)

        assertNotNull(release)
        assertEquals("PowerTV-preview.apk", release!!.apkName)
        assertNull(release.sha256)
        assertTrue(release.checksumUrl!!.endsWith("PowerTV-preview.apk.sha256"))
        assertEquals(sha, GitHubUpdateClient.parseChecksum("$sha  PowerTV-preview.apk\n"))
        assertNull(GitHubUpdateClient.parseChecksum("not-a-checksum"))
    }

    @Test
    fun rejectsDraftsPrereleasesBadTagsAndInsecureOrMissingAssets() {
        assertNull(GitHubUpdateClient.parseRelease(releaseJson(draft = true)))
        assertNull(GitHubUpdateClient.parseRelease(releaseJson(prerelease = true)))
        assertNull(GitHubUpdateClient.parseRelease(releaseJson(tag = "nightly")))
        assertNull(GitHubUpdateClient.parseRelease(releaseJson(includeApk = false)))
        assertNull(
            GitHubUpdateClient.parseRelease(
                releaseJson(apkUrl = "http://example.com/PowerTV-kotlin-2.93.apk"),
            ),
        )
    }

    private fun releaseJson(
        tag: String = "v2.93",
        draft: Boolean = false,
        prerelease: Boolean = false,
        apkName: String = "PowerTV-kotlin-2.93.apk",
        apkUrl: String = "https://example.com/PowerTV-kotlin-2.93.apk",
        digest: String? = sha,
        includeApk: Boolean = true,
    ): String {
        val assets = JSONArray()
        if (includeApk) {
            val apk = JSONObject()
                .put("name", apkName)
                .put("size", 18_790_000L)
                .put("browser_download_url", apkUrl)
            if (digest != null) apk.put("digest", "sha256:$digest")
            assets.put(apk)
        }
        assets.put(
            JSONObject()
                .put("name", "$apkName.sha256")
                .put("size", 90L)
                .put("browser_download_url", "https://example.com/$apkName.sha256"),
        )
        return JSONObject()
            .put("tag_name", tag)
            .put("draft", draft)
            .put("prerelease", prerelease)
            .put("body", "## PowerTV 2.93\n\n- Faster updates")
            .put("assets", assets)
            .toString()
    }
}
