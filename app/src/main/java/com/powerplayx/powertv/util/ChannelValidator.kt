package com.powerplayx.powertv.util

import com.powerplayx.powertv.data.ChannelDraft

enum class ChannelField {
    NAME,
    STREAM_URL,
    LOGO,
}

/**
 * Pure validation shared by the editor UI and the ViewModel.
 *
 * Existing legacy rows are allowed to keep a non-HTTP URL or an empty stream
 * URL until the user changes that field. This keeps metadata-only edits (for
 * example, renaming a YouTube-only channel) possible without silently
 * breaking the imported record.
 */
object ChannelValidator {
    private val httpUrl = Regex("^https?://[^\\s/?#]+(?:[/?#][^\\s]*)?$", RegexOption.IGNORE_CASE)

    fun validate(
        draft: ChannelDraft,
        isNew: Boolean,
        originalUrl: String = "",
    ): Map<ChannelField, String> {
        val errors = LinkedHashMap<ChannelField, String>()
        val name = draft.name.trim()
        when {
            name.isEmpty() -> errors[ChannelField.NAME] = "Channel name is required."
            name.length > 120 -> errors[ChannelField.NAME] = "Keep the name to 120 characters or fewer."
        }

        val url = draft.url.trim()
        when {
            url.isEmpty() && (isNew || originalUrl.isNotBlank()) ->
                errors[ChannelField.STREAM_URL] = "A stream URL is required."
            url.isNotEmpty() && !httpUrl.matches(url) && url != originalUrl.trim() ->
                errors[ChannelField.STREAM_URL] = "Enter a valid http:// or https:// stream URL."
        }

        val logo = draft.logo.trim()
        if (logo.isNotEmpty()) {
            val valid = when {
                httpUrl.matches(logo) -> true
                logo.startsWith("//") -> false
                logo.length > 2048 -> false
                logo.any { it.isWhitespace() || it.isISOControl() } -> false
                else -> !logo.startsWith("data:", ignoreCase = true) &&
                    !logo.startsWith("javascript:", ignoreCase = true) &&
                    !logo.contains("://")
            }
            if (!valid) {
                errors[ChannelField.LOGO] =
                    "Enter an https:// image URL or a server-relative path such as channels/123.png."
            }
        }
        return errors
    }
}
