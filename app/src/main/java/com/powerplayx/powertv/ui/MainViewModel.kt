package com.powerplayx.powertv.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.powerplayx.powertv.data.CategoryFacet
import com.powerplayx.powertv.data.CategoryOption
import com.powerplayx.powertv.data.Channel
import com.powerplayx.powertv.data.ChannelDraft
import com.powerplayx.powertv.data.ChannelFilter
import com.powerplayx.powertv.data.ChannelKind
import com.powerplayx.powertv.data.ChannelRepository
import com.powerplayx.powertv.data.CountryFacet
import com.powerplayx.powertv.data.CountryOption
import com.powerplayx.powertv.data.SortOrder
import com.powerplayx.powertv.data.emptyChannelDraft
import com.powerplayx.powertv.data.toDraft
import com.powerplayx.powertv.location.LocationCountryDetector
import com.powerplayx.powertv.util.ChannelValidator
import com.powerplayx.powertv.util.CountryCodeResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUi(
    val channel: Channel,
    val filter: ChannelFilter,
    val sort: SortOrder,
    val isZapping: Boolean = false,
)

data class EditorUi(
    val channelId: String?,
    val initial: ChannelDraft,
    val isNew: Boolean,
)

sealed interface HomeDialog {
    data object Search : HomeDialog
    data object Country : HomeDialog
    data class Menu(val channel: Channel) : HomeDialog
    data class Delete(val channel: Channel) : HomeDialog
}

data class UiMessage(
    val id: Long,
    val text: String,
)

data class MainUiState(
    val initialized: Boolean = false,
    val initError: String? = null,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val filter: ChannelFilter = ChannelFilter(),
    val sort: SortOrder = SortOrder.AZ,
    val channels: List<Channel> = emptyList(),
    val total: Int = 0,
    val hasMore: Boolean = false,
    val categoryFacets: List<CategoryFacet> = emptyList(),
    val countryFacets: List<CountryFacet> = emptyList(),
    val favoriteCount: Int = 0,
    val allKindsCount: Int = 0,
    val tvCount: Int = 0,
    val radioCount: Int = 0,
    val allCategories: List<CategoryOption> = emptyList(),
    val allCountries: List<CountryOption> = emptyList(),
    val player: PlayerUi? = null,
    val editor: EditorUi? = null,
    val editorBusy: Boolean = false,
    val message: UiMessage? = null,
    val filterRevision: Int = 0,
    val locationPermissionRequestPending: Boolean = false,
    val guideFocusChannelId: String? = null,
)

enum class MainScreen {
    HOME,
    PLAYER,
    EDITOR,
}

val MainUiState.screen: MainScreen
    get() = when {
        editor != null -> MainScreen.EDITOR
        player != null -> MainScreen.PLAYER
        else -> MainScreen.HOME
    }

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ChannelRepository(application)
    private val _state = MutableStateFlow(MainUiState())
    val state: StateFlow<MainUiState> = _state.asStateFlow()
    private val locationDetector = LocationCountryDetector(application)
    private val locationPrefs = application.getSharedPreferences(LOCATION_PREFS, Context.MODE_PRIVATE)

    private var generation = 0
    private var messageCounter = 0L
    private var searchJob: Job? = null
    private var reloadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var locationDetectionJob: Job? = null
    private var startupLocationChecked = false

    init {
        viewModelScope.launch { initialize() }
    }

    private suspend fun initialize() {
        _state.update { it.copy(loading = true, initError = null) }
        try {
            val (options, favoriteTotal) = withContext(Dispatchers.IO) {
                repository.ensureReady()
                repository.loadOptions() to repository.countFavorites()
            }
            _state.update {
                it.copy(
                    initialized = true,
                    allCategories = options.categories,
                    allCountries = options.countries,
                )
            }
            reload()
            startLocationCountryFlow(favoriteTotal)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _state.update {
                it.copy(
                    initialized = false,
                    loading = false,
                    initError = friendly(error),
                )
            }
        }
    }

    fun retryInitialize() {
        if (_state.value.initialized) reload() else viewModelScope.launch { initialize() }
    }

    fun refresh() = reload()

    /**
     * When the guide starts with no favourites, use the device's country to
     * pre-filter the catalogue. Permission is requested once; a denial (or
     * missing/disabled location services) simply leaves the guide unfiltered.
     */
    private fun startLocationCountryFlow(favoriteTotal: Int) {
        if (startupLocationChecked) return
        startupLocationChecked = true
        if (favoriteTotal > 0 || !locationDetector.isLocationAvailable()) return

        when {
            locationDetector.hasPermission() -> detectAndApplyCountry()
            !locationPrefs.getBoolean(KEY_LOCATION_PERMISSION_ASKED, false) -> {
                locationPrefs.edit().putBoolean(KEY_LOCATION_PERMISSION_ASKED, true).apply()
                _state.update { it.copy(locationPermissionRequestPending = true) }
            }
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        val wasPending = _state.value.locationPermissionRequestPending
        _state.update { it.copy(locationPermissionRequestPending = false) }
        if (granted && wasPending) detectAndApplyCountry()
    }

    private fun detectAndApplyCountry() {
        if (locationDetectionJob?.isActive == true) return
        locationDetectionJob = viewModelScope.launch {
            val isoCode = withContext(Dispatchers.IO) { locationDetector.detectCountryIso() } ?: return@launch
            val snapshot = _state.value
            val countryCode = CountryCodeResolver.resolve(isoCode, snapshot.allCountries) ?: return@launch

            // Never override a filter choice/favourite that the user made while
            // the permission prompt or location lookup was in progress.
            if (snapshot.filter != ChannelFilter() || snapshot.player != null || snapshot.editor != null) {
                return@launch
            }
            val favoritesNow = withContext(Dispatchers.IO) { repository.countFavorites() }
            if (favoritesNow > 0) return@launch

            val countryName = snapshot.allCountries.firstOrNull { it.code == countryCode }?.name ?: countryCode
            val locationMessage = message("Showing channels for $countryName — detected from your location")
            _state.update {
                it.copy(
                    filter = it.filter.copy(country = countryCode),
                    message = locationMessage,
                )
            }
            reload()
        }
    }

    private fun reload(cancelSearch: Boolean = true) {
        if (!_state.value.initialized) return
        val nextGeneration = ++generation
        reloadJob?.cancel()
        loadMoreJob?.cancel()
        if (cancelSearch) searchJob?.cancel()
        val snapshot = _state.value
        val filter = snapshot.filter
        val sort = snapshot.sort
        _state.update {
            it.copy(
                loading = true,
                loadingMore = false,
                channels = emptyList(),
                total = 0,
                hasMore = false,
                filterRevision = it.filterRevision + 1,
            )
        }
        reloadJob = viewModelScope.launch {
            try {
                val (page, facets) = withContext(Dispatchers.IO) {
                    repository.loadPage(filter, sort, PAGE_SIZE, 0) to repository.loadFacets(filter)
                }
                if (nextGeneration != generation) return@launch
                _state.update { current ->
                    if (nextGeneration != generation) {
                        current
                    } else {
                        current.copy(
                            loading = false,
                            channels = page.channels,
                            total = page.total,
                            hasMore = page.total > page.channels.size,
                            categoryFacets = facets.categories,
                            countryFacets = facets.countries,
                            favoriteCount = facets.favoriteCount,
                            allKindsCount = facets.allKindsCount,
                            tvCount = facets.tvCount,
                            radioCount = facets.radioCount,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (nextGeneration != generation) return@launch
                val message = message("Could not load channels: ${friendly(error)}")
                _state.update {
                    it.copy(
                        loading = false,
                        channels = emptyList(),
                        total = 0,
                        hasMore = false,
                        message = message,
                    )
                }
            }
        }
    }

    fun loadMore() {
        val snapshot = _state.value
        if (!snapshot.initialized || snapshot.loading || snapshot.loadingMore || !snapshot.hasMore) return
        val nextGeneration = generation
        val filter = snapshot.filter
        val sort = snapshot.sort
        val offset = snapshot.channels.size
        _state.update { it.copy(loadingMore = true) }
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            try {
                val page = withContext(Dispatchers.IO) {
                    repository.loadPage(filter, sort, PAGE_SIZE, offset)
                }
                if (nextGeneration != generation) return@launch
                _state.update { current ->
                    if (nextGeneration != generation) {
                        current
                    } else {
                        val seen = current.channels.mapTo(HashSet()) { it.id }
                        val merged = current.channels + page.channels.filter { it.id !in seen }
                        current.copy(
                            channels = merged,
                            total = page.total,
                            hasMore = merged.size < page.total,
                            loadingMore = false,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (nextGeneration != generation) return@launch
                val message = message("Could not load more channels.")
                _state.update { it.copy(loadingMore = false, message = message) }
            }
        }
    }

    fun onQueryChange(query: String) {
        if (_state.value.filter.query == query) return
        _state.update { it.copy(filter = it.filter.copy(query = query)) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(QUERY_DEBOUNCE_MS)
            reload(cancelSearch = false)
        }
    }

    fun selectAllCategories() {
        val filter = _state.value.filter
        if (filter.category == null && !filter.favoritesOnly) return
        _state.update {
            it.copy(filter = it.filter.copy(category = null, favoritesOnly = false))
        }
        reload()
    }

    fun selectCategory(key: String) {
        if (_state.value.filter.category == key) return
        _state.update { it.copy(filter = it.filter.copy(category = key)) }
        reload()
    }

    fun toggleFavorites() {
        _state.update {
            it.copy(filter = it.filter.copy(favoritesOnly = !it.filter.favoritesOnly))
        }
        reload()
    }

    fun selectCountry(code: String?) {
        if (_state.value.filter.country == code) return
        _state.update { it.copy(filter = it.filter.copy(country = code)) }
        reload()
    }

    fun selectMediaKind(kind: ChannelKind?) {
        if (_state.value.filter.mediaKind == kind) return
        _state.update { it.copy(filter = it.filter.copy(mediaKind = kind)) }
        reload()
    }

    fun clearFilters() {
        if (_state.value.filter == ChannelFilter()) return
        _state.update { it.copy(filter = ChannelFilter()) }
        reload()
    }

    fun toggleSort() {
        _state.update {
            it.copy(sort = if (it.sort == SortOrder.AZ) SortOrder.ZA else SortOrder.AZ)
        }
        reload()
    }

    fun dismissMessage(id: Long) {
        _state.update {
            if (it.message?.id == id) it.copy(message = null) else it
        }
    }

    fun openAddChannel() {
        _state.update {
            if (it.editorBusy) it else it.copy(
                editor = EditorUi(
                    channelId = null,
                    initial = emptyChannelDraft(),
                    isNew = true,
                ),
            )
        }
    }

    fun openEditChannel(channelId: String) {
        if (_state.value.editorBusy) return
        val fromList = _state.value.channels.firstOrNull { it.id == channelId }
        if (fromList != null) {
            _state.update {
                it.copy(
                    editor = EditorUi(
                        channelId = channelId,
                        initial = fromList.toDraft(),
                        isNew = false,
                    ),
                )
            }
            return
        }
        viewModelScope.launch {
            try {
                val channel = withContext(Dispatchers.IO) { repository.getChannel(channelId) }
                if (channel != null) {
                    _state.update {
                        it.copy(
                            editor = EditorUi(
                                channelId = channelId,
                                initial = channel.toDraft(),
                                isNew = false,
                            ),
                        )
                    }
                } else {
                    val message = message("This channel no longer exists.")
                    _state.update { it.copy(message = message) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val message = message("Could not open this channel: ${friendly(error)}")
                _state.update { it.copy(message = message) }
            }
        }
    }

    fun closeEditor() {
        if (_state.value.editorBusy) return
        _state.update { it.copy(editor = null, editorBusy = false) }
    }

    fun saveChannel(draft: ChannelDraft) {
        val snapshot = _state.value
        val editor = snapshot.editor ?: return
        if (snapshot.editorBusy) return
        val errors = ChannelValidator.validate(
            draft = draft,
            isNew = editor.isNew,
            originalUrl = editor.initial.url,
        )
        if (errors.isNotEmpty()) {
            val message = message(errors.values.first())
            _state.update { it.copy(message = message) }
            return
        }
        _state.update { it.copy(editorBusy = true) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (editor.isNew) {
                        repository.insertChannel(draft)
                    } else {
                        repository.updateChannel(draft)
                    }
                }
                val savedName = draft.name.trim().ifEmpty { "Channel" }
                val success = message(if (editor.isNew) "Added “$savedName”" else "Saved “$savedName”")
                _state.update {
                    it.copy(
                        editor = null,
                        editorBusy = false,
                        filter = if (editor.isNew) ChannelFilter() else it.filter,
                        message = success,
                    )
                }
                reload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val message = message("Could not save channel: ${friendly(error)}")
                _state.update { it.copy(editorBusy = false, message = message) }
            }
        }
    }

    fun deleteChannel(channelId: String) {
        val snapshot = _state.value
        if (snapshot.editorBusy) return
        val name = snapshot.channels.firstOrNull { it.id == channelId }?.name
            ?: snapshot.editor?.initial?.name
            ?: "Channel"
        _state.update { it.copy(editorBusy = true) }
        viewModelScope.launch {
            try {
                val deleted = withContext(Dispatchers.IO) { repository.deleteChannel(channelId) }
                val message = message(if (deleted) "Removed “$name”" else "This channel was already removed.")
                _state.update {
                    it.copy(
                        editor = null,
                        editorBusy = false,
                        message = message,
                        player = if (it.player?.channel?.id == channelId) null else it.player,
                    )
                }
                reload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val message = message("Could not remove this channel: ${friendly(error)}")
                _state.update { it.copy(editorBusy = false, message = message) }
            }
        }
    }

    fun openPlayer(channel: Channel) {
        _state.update {
            it.copy(
                player = PlayerUi(channel = channel, filter = it.filter, sort = it.sort),
                guideFocusChannelId = null,
            )
        }
    }

    fun closePlayer() {
        val targetId = _state.value.player?.channel?.id
        _state.update {
            it.copy(
                player = null,
                guideFocusChannelId = targetId,
            )
        }
    }

    fun consumeGuideFocusRequest(channelId: String) {
        _state.update {
            if (it.guideFocusChannelId == channelId) it.copy(guideFocusChannelId = null) else it
        }
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch {
            try {
                val nowFavorite = withContext(Dispatchers.IO) { repository.toggleFavorite(channelId) }
                val label = if (nowFavorite) "Added to favorites" else "Removed from favorites"
                val message = message(label)
                _state.update { current ->
                    val player = current.player
                    val updatedPlayer = if (player?.channel?.id == channelId) {
                        player.copy(channel = player.channel.copy(isFavorite = nowFavorite))
                    } else {
                        player
                    }
                    if (current.filter.favoritesOnly) {
                        current.copy(player = updatedPlayer, message = message)
                    } else {
                        val updatedChannels = current.channels.map {
                            if (it.id == channelId) it.copy(isFavorite = nowFavorite) else it
                        }
                        current.copy(
                            channels = updatedChannels,
                            player = updatedPlayer,
                            favoriteCount = (current.favoriteCount + if (nowFavorite) 1 else -1).coerceAtLeast(0),
                            message = message,
                        )
                    }
                }
                if (_state.value.filter.favoritesOnly) reload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val message = message("Could not update favorites: ${friendly(error)}")
                _state.update { it.copy(message = message) }
            }
        }
    }

    fun zapPlayer(direction: Int) {
        if (direction != 1 && direction != -1) return
        val current = _state.value.player ?: return
        if (current.isZapping) return
        val originId = current.channel.id
        val edgeMessage = if (direction > 0) "End of this guide list" else "Start of this guide list"
        _state.update { state ->
            val player = state.player
            if (player?.channel?.id == originId) state.copy(player = player.copy(isZapping = true)) else state
        }
        viewModelScope.launch {
            try {
                val neighbor = withContext(Dispatchers.IO) {
                    repository.adjacentChannel(current.channel, current.filter, current.sort, direction)
                }
                if (neighbor != null) {
                    _state.update { state ->
                        val player = state.player
                        if (player?.channel?.id == originId) {
                            state.copy(player = player.copy(channel = neighbor, isZapping = false))
                        } else {
                            state
                        }
                    }
                } else {
                    val message = message(edgeMessage)
                    _state.update { state ->
                        val player = state.player
                        if (player?.channel?.id == originId) {
                            state.copy(
                                player = player.copy(isZapping = false),
                                message = message,
                            )
                        } else {
                            state
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val message = message("Could not change channel.")
                _state.update { state ->
                    val player = state.player
                    if (player?.channel?.id == originId) {
                        state.copy(player = player.copy(isZapping = false), message = message)
                    } else {
                        state
                    }
                }
            }
        }
    }

    private fun message(text: String): UiMessage = UiMessage(++messageCounter, text)

    private fun friendly(error: Throwable): String {
        val text = error.localizedMessage?.trim().orEmpty().ifEmpty { error.javaClass.simpleName }
        return text.take(180)
    }

    companion object {
        private const val PAGE_SIZE = 60
        private const val QUERY_DEBOUNCE_MS = 280L
        private const val LOCATION_PREFS = "power_tv_location"
        private const val KEY_LOCATION_PERMISSION_ASKED = "permission_asked"
    }
}
