package com.powerplayx.powertv.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.powerplayx.powertv.BuildConfig
import com.powerplayx.powertv.data.CategoryFacet
import com.powerplayx.powertv.data.CategoryOption
import com.powerplayx.powertv.data.Channel
import com.powerplayx.powertv.data.ChannelDraft
import com.powerplayx.powertv.data.ChannelFilter
import com.powerplayx.powertv.data.ChannelKind
import com.powerplayx.powertv.data.ChannelRepository
import com.powerplayx.powertv.data.ChannelSyncClient
import com.powerplayx.powertv.data.CountryFacet
import com.powerplayx.powertv.data.CountryOption
import com.powerplayx.powertv.data.SortOrder
import com.powerplayx.powertv.data.emptyChannelDraft
import com.powerplayx.powertv.data.toDraft
import com.powerplayx.powertv.location.LocationCountryDetector
import com.powerplayx.powertv.update.GitHubUpdateClient
import com.powerplayx.powertv.update.UpdateDownloader
import com.powerplayx.powertv.update.UpdateStage
import com.powerplayx.powertv.update.UpdateUiState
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
    data object Category : HomeDialog
    data object Initial : HomeDialog
    data object Exit : HomeDialog
    data object SyncConfirm : HomeDialog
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
    val pageLoading: Boolean = false,
    val page: Int = 0,
    val pageCount: Int = 0,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val filter: ChannelFilter = ChannelFilter(),
    val sort: SortOrder = SortOrder.AZ,
    val channels: List<Channel> = emptyList(),
    val total: Int = 0,
    val categoryFacets: List<CategoryFacet> = emptyList(),
    val countryFacets: List<CountryFacet> = emptyList(),
    val favoriteCount: Int = 0,
    val allKindsCount: Int = 0,
    val tvCount: Int = 0,
    val radioCount: Int = 0,
    val allCategories: List<CategoryOption> = emptyList(),
    val allCountries: List<CountryOption> = emptyList(),
    val player: PlayerUi? = null,
    val channelGuideVisible: Boolean = false,
    val editor: EditorUi? = null,
    val editorBusy: Boolean = false,
    val message: UiMessage? = null,
    val filterRevision: Int = 0,
    val locationPermissionRequestPending: Boolean = false,
    val guideFocusChannelId: String? = null,
    val syncingChannels: Boolean = false,
    val channelSyncProgress: Int? = null,
    val update: UpdateUiState = UpdateUiState(),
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
    private val statePrefs = application.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)

    private var generation = 0
    private var messageCounter = 0L
    private var searchJob: Job? = null
    private var reloadJob: Job? = null
    private var loadMoreJob: Job? = null
    private var locationDetectionJob: Job? = null
    private var updateJob: Job? = null
    private var syncChannelsJob: Job? = null
    private var startupLocationChecked = false
    private var autoPlayedChannelId: String? = null
    private var updateCheckStarted = false

    init {
        viewModelScope.launch { initialize() }
    }

    private suspend fun initialize() {
        _state.update { it.copy(loading = true, initError = null) }
        try {
            val restoredFilter = loadSavedFilter()
            val restoredSort = loadSavedSort()
            val (options, favoriteTotal) = withContext(Dispatchers.IO) {
                repository.ensureReady()
                repository.loadOptions() to repository.countFavorites()
            }
            _state.update {
                it.copy(
                    initialized = true,
                    allCategories = options.categories,
                    allCountries = options.countries,
                    filter = restoredFilter,
                    sort = restoredSort,
                )
            }
            reload()
            startLocationCountryFlow(favoriteTotal)
            autoPlayLastChannelIfAny()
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

    private fun loadSavedFilter(): ChannelFilter = ChannelFilter(
        query = statePrefs.getString(KEY_SEARCH_QUERY, "")
            .orEmpty()
            .takeIf { it.isNotBlank() }
            ?: "",
        category = statePrefs.getString(KEY_FILTER_CATEGORY, null)?.takeIf { it.isNotBlank() },
        country = statePrefs.getString(KEY_FILTER_COUNTRY, null)?.takeIf { it.isNotBlank() },
        mediaKind = statePrefs.getString(KEY_FILTER_MEDIA_KIND, null)?.let { name ->
            runCatching { ChannelKind.valueOf(name) }.getOrNull()
        },
        favoritesOnly = statePrefs.getBoolean(KEY_FILTER_FAVORITES_ONLY, false),
        youtubeOnly = statePrefs.getBoolean(KEY_FILTER_YOUTUBE_ONLY, false),
        initial = normalizeInitial(statePrefs.getString(KEY_FILTER_INITIAL, null)),
    )

    private fun normalizeInitial(value: String?): String? {
        val initial = value?.trim()?.uppercase().orEmpty()
        return if (initial == "#" || (initial.length == 1 && initial[0] in 'A'..'Z')) {
            initial
        } else {
            null
        }
    }

    private fun loadSavedSort(): SortOrder =
        statePrefs.getString(KEY_SORT_ORDER, null)?.let { name ->
            runCatching { SortOrder.valueOf(name) }.getOrNull()
        } ?: SortOrder.AZ

    /**
     * Saves the whole guide view (search + other filters + sort), not just the
     * text, so the next start shows the same result channels in the same order.
     */
    private fun persistGuideState() {
        val snapshot = _state.value
        val filter = snapshot.filter
        statePrefs.edit()
            .putString(KEY_SEARCH_QUERY, filter.query.takeIf { it.isNotBlank() } ?: "")
            .putString(KEY_FILTER_CATEGORY, filter.category)
            .putString(KEY_FILTER_COUNTRY, filter.country)
            .putString(KEY_FILTER_MEDIA_KIND, filter.mediaKind?.name)
            .putBoolean(KEY_FILTER_FAVORITES_ONLY, filter.favoritesOnly)
            .putBoolean(KEY_FILTER_YOUTUBE_ONLY, filter.youtubeOnly)
            .putString(KEY_FILTER_INITIAL, filter.initial)
            .putString(KEY_SORT_ORDER, snapshot.sort.name)
            .apply()
    }

    /**
     * Reopen the channel that was played last time. Runs once per process
     * after the startup guide query/location work has been queued. A deleted
     * saved channel is simply forgotten.
     */
    private fun autoPlayLastChannelIfAny() {
        val lastId = statePrefs.getString(KEY_LAST_PLAYED_CHANNEL_ID, null)
            ?.takeIf { it.isNotBlank() }
            ?: return
        viewModelScope.launch {
            try {
                val channel = withContext(Dispatchers.IO) { repository.getChannel(lastId) }
                if (channel == null) {
                    statePrefs.edit().remove(KEY_LAST_PLAYED_CHANNEL_ID).apply()
                    return@launch
                }
                val current = _state.value
                if (current.initialized && current.player == null && current.editor == null) {
                    autoPlayedChannelId = channel.id
                    openPlayer(channel)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // A missing/corrupt saved channel must never block startup.
            }
        }
    }

    fun retryInitialize() {
        if (_state.value.initialized) reload() else viewModelScope.launch { initialize() }
    }

    fun refresh() = reload()

    fun syncChannels() {
        val snapshot = _state.value
        if (snapshot.syncingChannels || snapshot.editorBusy) return
        syncChannelsJob?.cancel()
        _state.update {
            it.copy(
                syncingChannels = true,
                channelSyncProgress = null,
                message = message("Syncing channels from powerplayx.com…"),
            )
        }
        syncChannelsJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    try {
                        val file = ChannelSyncClient.download(getApplication()) { downloaded, total ->
                            val percent = if (total != null && total > 0L) {
                                ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                            } else {
                                null
                            }
                            _state.update { state ->
                                if (state.syncingChannels) {
                                    state.copy(channelSyncProgress = percent)
                                } else {
                                    state
                                }
                            }
                        }
                        try {
                            repository.syncCatalogue(file)
                        } finally {
                            file.delete()
                        }
                    } finally {
                        ChannelSyncClient.cleanup(getApplication())
                    }
                }
                val options = withContext(Dispatchers.IO) { repository.loadOptions() }
                val kept = buildString {
                    if (result.preservedFavorites > 0) {
                        append(" · ${result.preservedFavorites} favorite(s) kept")
                    }
                    if (result.preservedLocalChannels > 0) {
                        append(" · ${result.preservedLocalChannels} added channel(s) kept")
                    }
                }
                val done = message("Channels synced: ${result.channelCount} channels$kept")
                _state.update { current ->
                    val filter = current.filter
                    val nextFilter = filter.copy(
                        category = filter.category?.takeIf { key ->
                            options.categories.any { it.key == key }
                        },
                        country = filter.country?.takeIf { code ->
                            options.countries.any { it.code == code }
                        },
                    )
                    current.copy(
                        syncingChannels = false,
                        channelSyncProgress = null,
                        allCategories = options.categories,
                        allCountries = options.countries,
                        filter = nextFilter,
                        message = done,
                    )
                }
                persistGuideState()
                reload()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val failed = message("Could not sync channels: ${friendly(error)}")
                _state.update {
                    it.copy(
                        syncingChannels = false,
                        channelSyncProgress = null,
                        message = failed,
                    )
                }
            }
        }
    }

    /**
     * When the guide starts with no favourites, use the device's country to
     * pre-filter the catalogue. Permission is requested once; a denial (or
     * missing/disabled location services) simply leaves the guide unfiltered.
     */
    private fun startLocationCountryFlow(favoriteTotal: Int) {
        if (startupLocationChecked) return
        startupLocationChecked = true
        // A restored search must keep showing exactly those results instead of
        // replacing them with a new country filter.
        if (favoriteTotal > 0 ||
            _state.value.filter != ChannelFilter() ||
            !locationDetector.isLocationAvailable()
        ) {
            return
        }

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
            // the permission prompt or location lookup was in progress. An
            // auto-opened "last played" player is not a user filter choice, so
            // the startup country filter may still be applied behind it.
            val autoPlaying = snapshot.player != null &&
                snapshot.player.channel.id == autoPlayedChannelId
            if (snapshot.filter != ChannelFilter() ||
                snapshot.editor != null ||
                (snapshot.player != null && !autoPlaying)
            ) {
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
            persistGuideState()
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
                pageLoading = false,
                page = 0,
                pageCount = 0,
                hasPrevious = false,
                hasNext = false,
                channels = emptyList(),
                total = 0,
                filterRevision = it.filterRevision + 1,
            )
        }
        reloadJob = viewModelScope.launch {
            try {
                val (page, facets) = withContext(Dispatchers.IO) {
                    repository.loadPage(filter, sort, PAGE_SIZE, 0) to repository.loadFacets(filter)
                }
                if (nextGeneration != generation) return@launch
                val pageCount = pageCountFor(page.total)
                _state.update { current ->
                    if (nextGeneration != generation) {
                        current
                    } else {
                        current.copy(
                            loading = false,
                            channels = page.channels,
                            total = page.total,
                            page = 0,
                            pageCount = pageCount,
                            hasPrevious = false,
                            hasNext = pageCount > 1,
                            pageLoading = false,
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
                        pageLoading = false,
                        page = 0,
                        pageCount = 0,
                        hasPrevious = false,
                        hasNext = false,
                        channels = emptyList(),
                        total = 0,
                        message = message,
                    )
                }
            }
        }
    }

    private fun pageCountFor(total: Int): Int =
        if (total <= 0) 0 else (total + PAGE_SIZE - 1) / PAGE_SIZE

    fun nextPage() {
        val snapshot = _state.value
        if (!snapshot.loading && !snapshot.pageLoading && snapshot.hasNext) {
            loadGuidePage(snapshot.page + 1)
        }
    }

    fun previousPage() {
        val snapshot = _state.value
        if (!snapshot.loading && !snapshot.pageLoading && snapshot.hasPrevious) {
            loadGuidePage(snapshot.page - 1)
        }
    }

    private fun loadGuidePage(targetPage: Int) {
        val snapshot = _state.value
        if (!snapshot.initialized || snapshot.loading || snapshot.pageLoading) return
        if (targetPage < 0 || targetPage >= snapshot.pageCount || targetPage == snapshot.page) return
        val nextGeneration = generation
        val filter = snapshot.filter
        val sort = snapshot.sort
        _state.update { it.copy(pageLoading = true) }
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    repository.loadPage(filter, sort, PAGE_SIZE, targetPage * PAGE_SIZE)
                }
                if (nextGeneration != generation) return@launch
                val pageCount = pageCountFor(loaded.total)
                if (targetPage >= pageCount) {
                    _state.update { it.copy(pageLoading = false) }
                    return@launch
                }
                _state.update { current ->
                    if (nextGeneration != generation) {
                        current
                    } else {
                        current.copy(
                            channels = loaded.channels,
                            total = loaded.total,
                            page = targetPage,
                            pageCount = pageCount,
                            hasPrevious = targetPage > 0,
                            hasNext = targetPage < pageCount - 1,
                            pageLoading = false,
                            filterRevision = current.filterRevision + 1,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (nextGeneration != generation) return@launch
                val message = message("Could not load page ${targetPage + 1}.")
                _state.update { it.copy(pageLoading = false, message = message) }
            }
        }
    }

    /**
     * Loads the page that contains the channel the player just returned from.
     * Used by guide focus restoration when zapping or another play moved the
     * remembered channel off the currently visible 100-row page.
     */
    fun revealGuideChannel(channelId: String) {
        val snapshot = _state.value
        if (!snapshot.initialized || snapshot.loading || snapshot.pageLoading) return
        val nextGeneration = generation
        val filter = snapshot.filter
        val sort = snapshot.sort
        _state.update { it.copy(pageLoading = true) }
        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            try {
                val located = withContext(Dispatchers.IO) {
                    val index = repository.indexOfChannelInFilter(filter, sort, channelId)
                    if (index == null) null to 0 else index to repository.countChannels(filter)
                }
                if (nextGeneration != generation) return@launch
                val index = located.first
                if (index == null) {
                    _state.update { it.copy(pageLoading = false) }
                    return@launch
                }
                val pageCount = pageCountFor(located.second)
                val targetPage = (index / PAGE_SIZE).coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                val loaded = withContext(Dispatchers.IO) {
                    repository.loadPage(filter, sort, PAGE_SIZE, targetPage * PAGE_SIZE)
                }
                if (nextGeneration != generation) return@launch
                val loadedCount = pageCountFor(loaded.total)
                _state.update { current ->
                    if (nextGeneration != generation) {
                        current
                    } else {
                        current.copy(
                            channels = loaded.channels,
                            total = loaded.total,
                            page = targetPage,
                            pageCount = loadedCount,
                            hasPrevious = targetPage > 0,
                            hasNext = targetPage < loadedCount - 1,
                            pageLoading = false,
                            filterRevision = current.filterRevision + 1,
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (nextGeneration != generation) return@launch
                _state.update {
                    it.copy(
                        pageLoading = false,
                        message = message("Could not load the channel's guide page."),
                    )
                }
            }
        }
    }

    fun onQueryChange(query: String) {
        if (_state.value.filter.query == query) return
        _state.update { it.copy(filter = it.filter.copy(query = query)) }
        persistGuideState()
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(QUERY_DEBOUNCE_MS)
            reload(cancelSearch = false)
        }
    }

    fun selectAllCategories() {
        if (_state.value.filter.category == null) return
        _state.update { it.copy(filter = it.filter.copy(category = null)) }
        persistGuideState()
        reload()
    }

    fun selectCategory(key: String) {
        if (_state.value.filter.category == key) return
        _state.update { it.copy(filter = it.filter.copy(category = key)) }
        persistGuideState()
        reload()
    }

    fun toggleFavorites() {
        _state.update {
            it.copy(filter = it.filter.copy(favoritesOnly = !it.filter.favoritesOnly))
        }
        persistGuideState()
        reload()
    }

    fun toggleYouTube() {
        _state.update {
            it.copy(filter = it.filter.copy(youtubeOnly = !it.filter.youtubeOnly))
        }
        persistGuideState()
        reload()
    }

    fun selectCountry(code: String?) {
        if (_state.value.filter.country == code) return
        _state.update { it.copy(filter = it.filter.copy(country = code)) }
        persistGuideState()
        reload()
    }

    fun selectMediaKind(kind: ChannelKind?) {
        if (_state.value.filter.mediaKind == kind) return
        _state.update { it.copy(filter = it.filter.copy(mediaKind = kind)) }
        persistGuideState()
        reload()
    }

    fun selectInitial(initial: String?) {
        val normalized = normalizeInitial(initial)
        if (_state.value.filter.initial == normalized) return
        _state.update { it.copy(filter = it.filter.copy(initial = normalized)) }
        persistGuideState()
        reload()
    }

    fun clearFilters() {
        if (_state.value.filter == ChannelFilter()) return
        _state.update { it.copy(filter = ChannelFilter()) }
        persistGuideState()
        reload()
    }

    fun toggleSort() {
        _state.update {
            it.copy(sort = if (it.sort == SortOrder.AZ) SortOrder.ZA else SortOrder.AZ)
        }
        persistGuideState()
        reload()
    }

    fun dismissMessage(id: Long) {
        _state.update {
            if (it.message?.id == id) it.copy(message = null) else it
        }
    }

    fun dismissVisibleMessage() {
        _state.update { it.copy(message = null) }
    }

    fun checkForUpdates() {
        if (updateCheckStarted) return
        updateCheckStarted = true
        viewModelScope.launch {
            val release = withContext(Dispatchers.IO) {
                runCatching { GitHubUpdateClient.latestRelease() }.getOrNull()
            } ?: return@launch
            if (!release.isNewerThan(BuildConfig.VERSION_NAME)) return@launch
            _state.update { current ->
                if (current.update.stage == UpdateStage.IDLE) {
                    current.copy(
                        update = UpdateUiState(
                            stage = UpdateStage.AVAILABLE,
                            release = release,
                        ),
                    )
                } else {
                    current
                }
            }
        }
    }

    fun downloadUpdate() {
        val current = _state.value.update
        val release = current.release ?: return
        if (current.stage != UpdateStage.AVAILABLE && current.stage != UpdateStage.FAILED) return
        updateJob?.cancel()
        _state.update { state ->
            if (state.update.release?.tagName == release.tagName) {
                state.copy(
                    update = state.update.copy(
                        stage = UpdateStage.DOWNLOADING,
                        downloadedBytes = 0L,
                        totalBytes = release.apkSizeBytes,
                        downloadedPath = null,
                        installRequested = false,
                        errorMessage = null,
                    ),
                )
            } else {
                state
            }
        }
        updateJob = viewModelScope.launch {
            try {
                val file = UpdateDownloader.download(getApplication(), release) { downloaded, total ->
                    _state.update { state ->
                        if (state.update.stage == UpdateStage.DOWNLOADING &&
                            state.update.release?.tagName == release.tagName
                        ) {
                            state.copy(
                                update = state.update.copy(
                                    downloadedBytes = downloaded,
                                    totalBytes = total ?: state.update.totalBytes,
                                ),
                            )
                        } else {
                            state
                        }
                    }
                }
                _state.update { state ->
                    if (state.update.stage == UpdateStage.DOWNLOADING &&
                        state.update.release?.tagName == release.tagName
                    ) {
                        state.copy(
                            update = state.update.copy(
                                stage = UpdateStage.READY,
                                downloadedBytes = file.length(),
                                totalBytes = file.length(),
                                downloadedPath = file.absolutePath,
                                installRequested = true,
                                errorMessage = null,
                            ),
                        )
                    } else {
                        state
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.update { state ->
                    if (state.update.stage == UpdateStage.DOWNLOADING &&
                        state.update.release?.tagName == release.tagName
                    ) {
                        state.copy(
                            update = state.update.copy(
                                stage = UpdateStage.FAILED,
                                downloadedPath = null,
                                installRequested = false,
                                errorMessage = friendly(error),
                            ),
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun dismissUpdate() {
        updateJob?.cancel()
        updateJob = null
        UpdateDownloader.cleanup(getApplication())
        _state.update { it.copy(update = UpdateUiState()) }
    }

    fun requestInstall() {
        val update = _state.value.update
        if (update.stage != UpdateStage.READY || update.downloadedPath == null) return
        _state.update {
            it.copy(update = it.update.copy(installRequested = true, errorMessage = null))
        }
    }

    fun consumeInstallRequest() {
        _state.update {
            it.copy(update = it.update.copy(installRequested = false))
        }
    }

    fun reportInstallError(error: String) {
        _state.update {
            it.copy(update = it.update.copy(errorMessage = error))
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
                if (editor.isNew) persistGuideState()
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
                if (deleted &&
                    statePrefs.getString(KEY_LAST_PLAYED_CHANNEL_ID, null) == channelId
                ) {
                    statePrefs.edit().remove(KEY_LAST_PLAYED_CHANNEL_ID).apply()
                }
                val message = message(if (deleted) "Removed “$name”" else "This channel was already removed.")
                _state.update {
                    it.copy(
                        editor = null,
                        editorBusy = false,
                        message = message,
                        player = if (it.player?.channel?.id == channelId) null else it.player,
                        channelGuideVisible = if (it.player?.channel?.id == channelId) {
                            false
                        } else {
                            it.channelGuideVisible
                        },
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
        statePrefs.edit().putString(KEY_LAST_PLAYED_CHANNEL_ID, channel.id).apply()
        _state.update {
            it.copy(
                player = PlayerUi(channel = channel, filter = it.filter, sort = it.sort),
                channelGuideVisible = false,
                guideFocusChannelId = null,
            )
        }
    }

    fun openChannelGuide() {
        val player = _state.value.player ?: return
        _state.update { state ->
            if (state.player?.channel?.id == player.channel.id) {
                state.copy(
                    channelGuideVisible = true,
                    guideFocusChannelId = player.channel.id,
                )
            } else {
                state
            }
        }
    }

    fun closeChannelGuide() {
        _state.update { state ->
            if (!state.channelGuideVisible && state.guideFocusChannelId == null) {
                state
            } else {
                state.copy(
                    channelGuideVisible = false,
                    guideFocusChannelId = null,
                )
            }
        }
    }

    fun useCapturedChannelImage(channelId: String, bitmap: Bitmap) {
        viewModelScope.launch {
            try {
                val updated = withContext(Dispatchers.IO) {
                    repository.saveCapturedChannelImage(channelId, bitmap)
                }
                _state.update { state ->
                    state.copy(
                        player = state.player?.let { player ->
                            if (player.channel.id == channelId) {
                                player.copy(channel = updated)
                            } else {
                                player
                            }
                        },
                        channels = state.channels.map { channel ->
                            if (channel.id == channelId) updated else channel
                        },
                        message = message("Channel image updated from the TV screen."),
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.update {
                    it.copy(message = message("Could not use this capture: ${friendly(error)}"))
                }
            }
        }
    }

    fun closePlayer() {
        val targetId = _state.value.player?.channel?.id
        _state.update {
            it.copy(
                player = null,
                channelGuideVisible = false,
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
                    var lastPlayedChanged = false
                    _state.update { state ->
                        val player = state.player
                        if (player?.channel?.id == originId) {
                            lastPlayedChanged = true
                            state.copy(player = player.copy(channel = neighbor, isZapping = false))
                        } else {
                            state
                        }
                    }
                    if (lastPlayedChanged) {
                        statePrefs.edit().putString(KEY_LAST_PLAYED_CHANNEL_ID, neighbor.id).apply()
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
        private const val PAGE_SIZE = 100
        private const val QUERY_DEBOUNCE_MS = 280L
        private const val LOCATION_PREFS = "power_tv_location"
        private const val KEY_LOCATION_PERMISSION_ASKED = "permission_asked"
        private const val STATE_PREFS = "power_tv_state"
        private const val KEY_SEARCH_QUERY = "search_query"
        private const val KEY_LAST_PLAYED_CHANNEL_ID = "last_played_channel_id"
        private const val KEY_FILTER_CATEGORY = "filter_category"
        private const val KEY_FILTER_COUNTRY = "filter_country"
        private const val KEY_FILTER_MEDIA_KIND = "filter_media_kind"
        private const val KEY_FILTER_FAVORITES_ONLY = "filter_favorites_only"
        private const val KEY_FILTER_YOUTUBE_ONLY = "filter_youtube_only"
        private const val KEY_FILTER_INITIAL = "filter_initial"
        private const val KEY_SORT_ORDER = "sort_order"
    }
}
