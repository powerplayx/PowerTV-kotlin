package com.powerplayx.powertv.update

import java.util.Locale

data class UpdateVersion(
    val major: Int,
    val minor: Int,
    val patch: Int = 0,
) : Comparable<UpdateVersion> {
    override fun compareTo(other: UpdateVersion): Int =
        compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

    companion object {
        fun parse(raw: String?): UpdateVersion? {
            val value = raw
                ?.trim()
                ?.removePrefix("v")
                ?.substringBefore('-')
                ?.substringBefore('+')
                ?: return null
            val parts = value.split('.')
            if (parts.size !in 2..3) return null
            val numbers = parts.map { it.toIntOrNull() ?: return null }
            if (numbers.any { it < 0 }) return null
            return UpdateVersion(numbers[0], numbers[1], numbers.getOrElse(2) { 0 })
        }
    }
}

data class UpdateRelease(
    val tagName: String,
    val version: UpdateVersion,
    val versionName: String,
    val notes: String?,
    val apkName: String,
    val apkUrl: String,
    val apkSizeBytes: Long?,
    val sha256: String?,
    val checksumUrl: String?,
) {
    fun isNewerThan(currentVersion: String): Boolean {
        val current = UpdateVersion.parse(currentVersion) ?: return false
        return version > current
    }
}

enum class UpdateStage {
    IDLE,
    AVAILABLE,
    DOWNLOADING,
    READY,
    FAILED,
}

data class UpdateUiState(
    val stage: UpdateStage = UpdateStage.IDLE,
    val release: UpdateRelease? = null,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long? = null,
    val downloadedPath: String? = null,
    val installRequested: Boolean = false,
    val errorMessage: String? = null,
) {
    val visible: Boolean
        get() = stage != UpdateStage.IDLE && release != null
}

fun formatUpdateBytes(bytes: Long?): String? {
    if (bytes == null || bytes <= 0L) return null
    return when {
        bytes >= 1_000_000L -> String.format(Locale.US, "%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000L -> String.format(Locale.US, "%.0f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }
}
