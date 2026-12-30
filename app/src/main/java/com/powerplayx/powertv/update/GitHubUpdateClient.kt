package com.powerplayx.powertv.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Reads the latest published PowerTV release from GitHub. The release JSON is
 * parsed separately so asset selection and checksum handling can be tested
 * without making a network request.
 */
object GitHubUpdateClient {
    internal const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/powerplayx/PowerTV-kotlin/releases/latest"

    private val sha256Pattern = Regex("^[0-9a-f]{64}$")

    suspend fun latestRelease(): UpdateRelease? = withContext(Dispatchers.IO) {
        val json = fetchText(LATEST_RELEASE_URL, "application/vnd.github+json") ?: return@withContext null
        val release = parseRelease(json) ?: return@withContext null
        if (release.sha256 != null) return@withContext release
        val checksum = release.checksumUrl
            ?.let { fetchText(it, "text/plain") }
            ?.let(::parseChecksum)
            ?: return@withContext null
        release.copy(sha256 = checksum)
    }

    internal fun parseRelease(json: String): UpdateRelease? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        if (root.optBoolean("draft", false) || root.optBoolean("prerelease", false)) return null
        val tagName = root.optString("tag_name").trim()
        val version = UpdateVersion.parse(tagName) ?: return null
        val assets = root.optJSONArray("assets") ?: return null
        val expectedApk = "PowerTV-kotlin-${tagName.removePrefix("v")}.apk"

        var exactApk: JSONObject? = null
        var fallbackApk: JSONObject? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name").trim()
            if (name.equals(expectedApk, ignoreCase = true)) exactApk = asset
            if (fallbackApk == null && name.endsWith(".apk", ignoreCase = true)) {
                fallbackApk = asset
            }
        }
        val apk = exactApk ?: fallbackApk ?: return null
        val apkName = apk.optString("name").trim()
        if (apkName.isBlank() ||
            apkName.contains('/') ||
            apkName.contains('\\') ||
            apkName.contains("..")
        ) {
            return null
        }
        val apkUrl = apk.optString("browser_download_url").trim()
        if (!apkUrl.startsWith("https://")) return null

        var checksumUrl: String? = null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            if (asset.optString("name").trim() == "$apkName.sha256") {
                checksumUrl = asset.optString("browser_download_url")
                    .trim()
                    .takeIf { it.startsWith("https://") }
                break
            }
        }

        val digest = apk.optString("digest")
            .trim()
            .removePrefix("sha256:")
            .lowercase(Locale.US)
            .takeIf(::isSha256)

        return UpdateRelease(
            tagName = tagName,
            version = version,
            versionName = tagName.removePrefix("v"),
            notes = root.optString("body").trim().takeIf { it.isNotEmpty() },
            apkName = apkName,
            apkUrl = apkUrl,
            apkSizeBytes = apk.optLong("size").takeIf { it > 0L },
            sha256 = digest,
            checksumUrl = checksumUrl,
        )
    }

    internal fun parseChecksum(text: String): String? {
        val token = text.trim()
            .lineSequence()
            .firstOrNull()
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.firstOrNull()
            ?.lowercase(Locale.US)
            ?: return null
        return token.takeIf(::isSha256)
    }

    private fun isSha256(value: String): Boolean = sha256Pattern.matches(value)

    private fun fetchText(url: String, accept: String): String? {
        val connection = runCatching { URL(url).openConnection() as HttpURLConnection }
            .getOrNull() ?: return null
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", accept)
            connection.setRequestProperty("User-Agent", "PowerTV-Android-Update")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val builder = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    if (builder.length + count > 2_000_000) return null
                    builder.append(buffer, 0, count)
                }
                builder.toString()
            }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
