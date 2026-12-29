package com.powerplayx.powertv.data

data class Channel(
    val id: String,
    val name: String,
    val url: String,
    val logo: String,
    val logoRemote: String,
    val cat: String,
    val catName: String,
    val country: String,
    val countryName: String,
    val flag: String,
    val lang: String,
    val group: String,
    val hd: Boolean,
    val source: String,
    val streamUrls: List<String> = emptyList(),
    val youtubeUrls: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val isAudioOnly: Boolean = false,
)

data class ChannelDraft(
    val id: String? = null,
    val name: String = "",
    val url: String = "",
    val logo: String = "",
    val cat: String = "general",
    val country: String = "UNSORTED",
    val lang: String = "",
    val group: String = "",
    val hd: Boolean = false,
)

fun Channel.toDraft(): ChannelDraft = ChannelDraft(
    id = id,
    name = name,
    url = url,
    logo = logo,
    cat = cat.ifBlank { "general" },
    country = country.ifBlank { "UNSORTED" },
    lang = lang,
    group = group,
    hd = hd,
)

fun emptyChannelDraft(): ChannelDraft = ChannelDraft()

data class CategoryFacet(
    val key: String,
    val label: String,
    val count: Int,
)

data class CountryFacet(
    val code: String,
    val name: String,
    val flag: String,
    val count: Int,
)

data class CategoryOption(
    val key: String,
    val label: String,
)

data class CountryOption(
    val code: String,
    val name: String,
    val flag: String,
)

enum class ChannelKind(val label: String) {
    TV("TV"),
    RADIO("Radio"),
}

data class ChannelFilter(
    val query: String = "",
    val category: String? = null,
    val country: String? = null,
    val mediaKind: ChannelKind? = null,
    val favoritesOnly: Boolean = false,
    val youtubeOnly: Boolean = false,
    val initial: String? = null,
)

enum class SortOrder(val label: String) {
    AZ("A–Z"),
    ZA("Z–A"),
}

data class ChannelPage(
    val channels: List<Channel>,
    val total: Int,
)

data class Facets(
    val categories: List<CategoryFacet>,
    val countries: List<CountryFacet>,
    val favoriteCount: Int,
    val allKindsCount: Int,
    val tvCount: Int,
    val radioCount: Int,
)

data class CatalogOptions(
    val categories: List<CategoryOption>,
    val countries: List<CountryOption>,
)
