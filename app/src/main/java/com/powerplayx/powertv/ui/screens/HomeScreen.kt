package com.powerplayx.powertv.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerplayx.powertv.data.ChannelFilter
import com.powerplayx.powertv.data.ChannelKind
import com.powerplayx.powertv.ui.HomeDialog
import com.powerplayx.powertv.ui.MainUiState
import com.powerplayx.powertv.ui.MainViewModel
import com.powerplayx.powertv.BuildConfig
import com.powerplayx.powertv.ui.components.ActionButton
import com.powerplayx.powertv.ui.components.ActionButtonStyle
import com.powerplayx.powertv.ui.components.ChannelCard
import com.powerplayx.powertv.ui.components.ChannelMenuDialog
import com.powerplayx.powertv.ui.components.ConfirmDialog
import com.powerplayx.powertv.ui.components.EmptyState
import com.powerplayx.powertv.ui.components.LoadingState
import com.powerplayx.powertv.ui.components.PickerDialog
import com.powerplayx.powertv.ui.components.PickerRow
import com.powerplayx.powertv.ui.components.PowerLogo
import com.powerplayx.powertv.ui.components.SearchDialog
import com.powerplayx.powertv.ui.components.TvIconButton
import com.powerplayx.powertv.ui.components.YouTubeBadgeIcon
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerBg
import com.powerplayx.powertv.ui.theme.PowerBorder
import com.powerplayx.powertv.ui.theme.PowerDim
import com.powerplayx.powertv.ui.theme.PowerGold
import com.powerplayx.powertv.ui.theme.PowerMuted
import com.powerplayx.powertv.ui.theme.PowerSurface
import com.powerplayx.powertv.ui.theme.PowerSurfaceRaised
import com.powerplayx.powertv.ui.theme.PowerText

private val YouTubeRed = Color(0xFFFF4D4D)
private const val GUIDE_OVERLAY_ALPHA = 0.78f

@Composable
fun HomeScreen(
    state: MainUiState,
    gridState: LazyGridState,
    viewModel: MainViewModel,
    overlay: Boolean = false,
    onDismissOverlay: (() -> Unit)? = null,
) {
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val narrow = configuration.screenWidthDp < 520
    val short = configuration.screenHeightDp < 520
    // Use the space-saving guide chrome on phones (portrait and landscape) and
    // narrow/short windows; 1280dp tablets and 1080p TV keep the roomy layout.
    val compact = configuration.screenWidthDp < 900 || short
    val syncLabel = when {
        state.syncingChannels -> state.channelSyncProgress
            ?.let { "Syncing $it%…" }
            ?: "Syncing…"
        else -> "Sync Channels"
    }
    var dialog by remember { mutableStateOf<HomeDialog?>(null) }
    var focusedChannelId by remember { mutableStateOf<String?>(null) }
    var autoFocusSettled by remember { mutableStateOf(false) }
    var pendingFocusChannelId by remember { mutableStateOf<String?>(null) }
    var guideFocusLoadAttempts by remember { mutableStateOf(0) }
    val firstVisibleKey = gridState.layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String
    val focusToRequestChannelId = when {
        state.guideFocusChannelId != null -> pendingFocusChannelId
        else -> pendingFocusChannelId ?: firstVisibleKey
    }

    LaunchedEffect(state.guideFocusChannelId) {
        guideFocusLoadAttempts = 0
    }
    LaunchedEffect(
        state.guideFocusChannelId,
        state.channels,
        state.loading,
        state.pageLoading,
        state.page,
    ) {
        val targetId = state.guideFocusChannelId ?: return@LaunchedEffect
        val targetIndex = state.channels.indexOfFirst { it.id == targetId }
        when {
            targetIndex >= 0 -> {
                pendingFocusChannelId = targetId
                autoFocusSettled = false
                gridState.scrollToItem(targetIndex)
                viewModel.consumeGuideFocusRequest(targetId)
            }

            state.loading || state.pageLoading -> Unit

            guideFocusLoadAttempts == 0 -> {
                // The played channel may be on another 100-row page.
                guideFocusLoadAttempts += 1
                viewModel.revealGuideChannel(targetId)
            }

            else -> viewModel.consumeGuideFocusRequest(targetId)
        }
    }

    BackHandler(enabled = dialog == null) {
        if (overlay) {
            onDismissOverlay?.invoke()
        } else {
            dialog = HomeDialog.Exit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (overlay) PowerBg.copy(alpha = GUIDE_OVERLAY_ALPHA) else PowerBg,
            ),
    ) {
        if (overlay) {
            // Keep taps on empty guide areas from reaching the player beneath.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) { detectTapGestures { } },
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(
                    horizontal = if (compact) 16.dp else 38.dp,
                    vertical = when {
                        short -> 8.dp
                        compact -> 12.dp
                        else -> 22.dp
                    },
                ),
        ) {
            if (compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PowerLogo(
                        compact = true,
                        version = BuildConfig.VERSION_NAME,
                        modifier = Modifier.weight(1f),
                    )
                    CompactSearchButton(
                        query = state.filter.query,
                        iconOnly = narrow,
                        onClick = { dialog = HomeDialog.Search },
                    )
                    Spacer(Modifier.width(if (narrow) 6.dp else 8.dp))
                    if (narrow) {
                        TvIconButton(
                            icon = Icons.Rounded.Sync,
                            contentDescription = "Sync Channels",
                            onClick = { dialog = HomeDialog.SyncConfirm },
                            size = 40.dp,
                            enabled = !state.syncingChannels,
                        )
                    } else {
                        ActionButton(
                            text = syncLabel,
                            icon = Icons.Rounded.Sync,
                            onClick = { dialog = HomeDialog.SyncConfirm },
                            style = ActionButtonStyle.SECONDARY,
                            enabled = !state.syncingChannels,
                            compact = true,
                        )
                    }
                    Spacer(Modifier.width(if (narrow) 6.dp else 8.dp))
                    ActionButton(
                        text = "Add",
                        icon = Icons.Rounded.Add,
                        onClick = viewModel::openAddChannel,
                        style = ActionButtonStyle.PRIMARY,
                        compact = true,
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PowerLogo(version = BuildConfig.VERSION_NAME)
                    Spacer(Modifier.width(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live TV, built for the big screen",
                            style = MaterialTheme.typography.titleLarge,
                            color = PowerText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "44,614 channels in your pocket. Logos stay on the server; the guide stays on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PowerMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    ActionButton(
                        text = syncLabel,
                        icon = Icons.Rounded.Sync,
                        onClick = { dialog = HomeDialog.SyncConfirm },
                        style = ActionButtonStyle.SECONDARY,
                        enabled = !state.syncingChannels,
                    )
                    Spacer(Modifier.width(10.dp))
                    ActionButton(
                        text = "Add channel",
                        icon = Icons.Rounded.Add,
                        onClick = viewModel::openAddChannel,
                        style = ActionButtonStyle.PRIMARY,
                    )
                }
            }

            Spacer(Modifier.height(if (compact) 6.dp else 16.dp))
            if (compact) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp),
                ) {
                    item(key = "filter-tv") {
                        GuideIconButton(
                            icon = Icons.Rounded.Tv,
                            description = "TV channels",
                            selected = state.filter.mediaKind == ChannelKind.TV,
                            onClick = {
                                viewModel.selectMediaKind(
                                    if (state.filter.mediaKind == ChannelKind.TV) null else ChannelKind.TV,
                                )
                            },
                            compact = true,
                        )
                    }
                    item(key = "filter-radio") {
                        GuideIconButton(
                            icon = Icons.Rounded.Radio,
                            description = "Radio channels",
                            selected = state.filter.mediaKind == ChannelKind.RADIO,
                            onClick = {
                                viewModel.selectMediaKind(
                                    if (state.filter.mediaKind == ChannelKind.RADIO) null else ChannelKind.RADIO,
                                )
                            },
                            compact = true,
                        )
                    }
                    item(key = "filter-youtube") {
                        GuideIconButton(
                            icon = YouTubeBadgeIcon,
                            description = "YouTube channels",
                            selected = state.filter.youtubeOnly,
                            onClick = viewModel::toggleYouTube,
                            compact = true,
                            selectedTint = YouTubeRed,
                            selectedBackground = Color(0xFF3A1519),
                        )
                    }
                    item(key = "filter-favorite") {
                        GuideIconButton(
                            icon = Icons.Rounded.Star,
                            description = "Favorite channels",
                            selected = state.filter.favoritesOnly,
                            onClick = viewModel::toggleFavorites,
                            compact = true,
                            selectedTint = PowerGold,
                            selectedBackground = Color(0xFF3A2C14),
                        )
                    }
                    item(key = "filter-category") {
                        FilterButton(
                            icon = Icons.Rounded.Category,
                            text = selectedCategoryLabel(state),
                            onClick = { dialog = HomeDialog.Category },
                            modifier = Modifier.width(176.dp),
                            compact = true,
                        )
                    }
                    item(key = "filter-initial") {
                        FilterButton(
                            icon = Icons.Rounded.SortByAlpha,
                            text = selectedInitialLabel(state),
                            onClick = { dialog = HomeDialog.Initial },
                            modifier = Modifier.width(148.dp),
                            compact = true,
                        )
                    }
                    item(key = "filter-country") {
                        FilterButton(
                            icon = Icons.Rounded.Public,
                            text = selectedCountryLabel(state),
                            onClick = { dialog = HomeDialog.Country },
                            modifier = Modifier.width(168.dp),
                            compact = true,
                        )
                    }
                    item(key = "filter-sort") {
                        FilterButton(
                            icon = Icons.Rounded.SwapVert,
                            text = "Sort: ${state.sort.label}",
                            onClick = viewModel::toggleSort,
                            modifier = Modifier.width(140.dp),
                            compact = true,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChannelSearchButton(
                        query = state.filter.query,
                        onClick = { dialog = HomeDialog.Search },
                        modifier = Modifier.weight(1.45f),
                    )
                    Spacer(Modifier.width(12.dp))
                    FilterButton(
                        icon = Icons.Rounded.Category,
                        text = selectedCategoryLabel(state),
                        onClick = { dialog = HomeDialog.Category },
                        modifier = Modifier.weight(0.88f),
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterButton(
                        icon = Icons.Rounded.SortByAlpha,
                        text = selectedInitialLabel(state),
                        onClick = { dialog = HomeDialog.Initial },
                        modifier = Modifier.weight(0.62f),
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterButton(
                        icon = Icons.Rounded.Public,
                        text = selectedCountryLabel(state),
                        onClick = { dialog = HomeDialog.Country },
                        modifier = Modifier.weight(0.88f),
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterButton(
                        icon = Icons.Rounded.SwapVert,
                        text = "Sort: ${state.sort.label}",
                        onClick = viewModel::toggleSort,
                        modifier = Modifier.weight(0.72f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GuideIconButton(
                        icon = Icons.Rounded.Tv,
                        description = "TV channels",
                        selected = state.filter.mediaKind == ChannelKind.TV,
                        onClick = {
                            viewModel.selectMediaKind(
                                if (state.filter.mediaKind == ChannelKind.TV) null else ChannelKind.TV,
                            )
                        },
                    )
                    GuideIconButton(
                        icon = Icons.Rounded.Radio,
                        description = "Radio channels",
                        selected = state.filter.mediaKind == ChannelKind.RADIO,
                        onClick = {
                            viewModel.selectMediaKind(
                                if (state.filter.mediaKind == ChannelKind.RADIO) null else ChannelKind.RADIO,
                            )
                        },
                    )
                    GuideIconButton(
                        icon = YouTubeBadgeIcon,
                        description = "YouTube channels",
                        selected = state.filter.youtubeOnly,
                        onClick = viewModel::toggleYouTube,
                        selectedTint = YouTubeRed,
                        selectedBackground = Color(0xFF3A1519),
                    )
                    GuideIconButton(
                        icon = Icons.Rounded.Star,
                        description = "Favorite channels",
                        selected = state.filter.favoritesOnly,
                        onClick = viewModel::toggleFavorites,
                        selectedTint = PowerGold,
                        selectedBackground = Color(0xFF3A2C14),
                    )
                }
            }

            ResultSummary(
                state = state,
                compact = compact,
                modifier = Modifier.padding(
                    top = if (compact) 6.dp else 12.dp,
                    bottom = if (compact) 4.dp else 10.dp,
                ),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                when {
                    state.loading && state.channels.isEmpty() -> {
                        LoadingState(text = "Loading channels…")
                    }

                    state.channels.isEmpty() -> {
                        EmptyState(
                            icon = Icons.Rounded.SearchOff,
                            title = "No channels found",
                            message = if (state.filter != ChannelFilter()) {
                                "Nothing in this view matches your filters. Try another search or clear them to see the full guide."
                            } else {
                                "The guide is empty."
                            },
                            actionLabel = if (state.filter != ChannelFilter()) "Clear filters" else "Reload",
                            actionIcon = Icons.Rounded.Refresh,
                            onAction = if (state.filter != ChannelFilter()) viewModel::clearFilters else viewModel::refresh,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = if (compact) 148.dp else 186.dp),
                            state = gridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 13.dp),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 13.dp),
                        ) {
                            items(state.channels, key = { it.id }) { channel ->
                                ChannelCard(
                                    channel = channel,
                                    onOpen = { viewModel.openPlayer(channel) },
                                    onMenu = { dialog = HomeDialog.Menu(channel) },
                                    overlay = overlay,
                                    requestFocusOnAttach = !autoFocusSettled && channel.id == focusToRequestChannelId,
                                    onFocusedChanged = { focused ->
                                        if (focused) {
                                            focusedChannelId = channel.id
                                            autoFocusSettled = true
                                        } else if (focusedChannelId == channel.id) {
                                            focusedChannelId = null
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (state.channels.isNotEmpty() && state.pageCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (compact) 2.dp else 6.dp,
                            bottom = if (compact) 2.dp else 0.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    TvIconButton(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous page",
                        onClick = viewModel::previousPage,
                        enabled = state.hasPrevious && !state.pageLoading,
                        size = if (compact) 36.dp else 40.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    if (state.pageLoading) {
                        CircularProgressIndicator(
                            color = PowerAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Text(
                            text = if (narrow) {
                                "${state.page + 1} / ${state.pageCount}  •  100 / page"
                            } else {
                                "Page ${state.page + 1} of ${state.pageCount}  •  100 channels per page"
                            },
                            color = PowerMuted,
                            style = if (compact) {
                                MaterialTheme.typography.labelLarge
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    TvIconButton(
                        icon = Icons.Rounded.ChevronRight,
                        contentDescription = "Next page",
                        onClick = viewModel::nextPage,
                        enabled = state.hasNext && !state.pageLoading,
                        size = if (compact) 36.dp else 40.dp,
                    )
                }
            }

            if (!compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "D-pad: navigate   •   OK: watch   •   ⋮ button: options",
                        color = PowerDim,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Images load from powerplayx.com/PowerTV  •  Edits are saved on this device",
                        color = PowerDim,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        when (val current = dialog) {
            is HomeDialog.Search -> {
                SearchDialog(
                    initialQuery = state.filter.query,
                    onQueryChange = viewModel::onQueryChange,
                    onDismiss = { dialog = null },
                )
            }

            is HomeDialog.Country -> {
                val rows = buildCountryPickerRows(state)
                PickerDialog(
                    title = "Filter by country",
                    subtitle = "Counts follow your current search, category and favorites.",
                    rows = rows,
                    searchable = true,
                    searchPlaceholder = "Search countries…",
                    onPick = { key ->
                        dialog = null
                        viewModel.selectCountry(key.ifEmpty { null })
                    },
                    onDismiss = { dialog = null },
                )
            }

            is HomeDialog.Category -> {
                PickerDialog(
                    title = "Filter by category",
                    subtitle = "Counts follow your current search, type, country and favorites.",
                    rows = buildCategoryPickerRows(state),
                    searchable = true,
                    searchPlaceholder = "Search categories…",
                    onPick = { key ->
                        dialog = null
                        if (key == CATEGORY_ALL_KEY) {
                            viewModel.selectAllCategories()
                        } else {
                            viewModel.selectCategory(key.removePrefix(CATEGORY_KEY_PREFIX))
                        }
                    },
                    onDismiss = { dialog = null },
                )
            }

            is HomeDialog.Initial -> {
                PickerDialog(
                    title = "Filter by first character",
                    subtitle = "Choose the first letter of the channel name. # includes numbers and symbols.",
                    rows = buildInitialPickerRows(state),
                    searchable = true,
                    searchPlaceholder = "Search first letters…",
                    onPick = { key ->
                        dialog = null
                        viewModel.selectInitial(key.ifEmpty { null })
                    },
                    onDismiss = { dialog = null },
                )
            }

            is HomeDialog.SyncConfirm -> {
                ConfirmDialog(
                    title = "Sync Channels?",
                    message = "Download the latest channel catalogue from powerplayx.com/PowerTV/powertv-channels.sqlite and refresh the server channels on this device? Favourites and channels you added locally are kept; edits to server channels are replaced.",
                    confirmLabel = "Sync",
                    onConfirm = {
                        dialog = null
                        viewModel.syncChannels()
                    },
                    onDismiss = { dialog = null },
                    danger = false,
                )
            }

            is HomeDialog.Menu -> {
                ChannelMenuDialog(
                    channel = current.channel,
                    onEdit = {
                        dialog = null
                        viewModel.openEditChannel(current.channel.id)
                    },
                    onToggleFavorite = {
                        dialog = null
                        viewModel.toggleFavorite(current.channel.id)
                    },
                    onDelete = { dialog = HomeDialog.Delete(current.channel) },
                    onDismiss = { dialog = null },
                )
            }

            is HomeDialog.Delete -> {
                ConfirmDialog(
                    title = "Delete channel?",
                    message = "“${current.channel.name}” will be removed from this device's channel catalogue. This cannot be undone.",
                    confirmLabel = "Delete",
                    onConfirm = {
                        dialog = null
                        viewModel.deleteChannel(current.channel.id)
                    },
                    onDismiss = { dialog = null },
                )
            }

            is HomeDialog.Exit -> {
                ConfirmDialog(
                    title = "Exit PowerTV?",
                    message = "Close the app? Your favorites, search, and last played channel are saved on this device.",
                    confirmLabel = "Exit",
                    onConfirm = {
                        dialog = null
                        context.findActivity()?.finish()
                    },
                    onDismiss = { dialog = null },
                )
            }

            null -> Unit
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun ChannelSearchButton(
    query: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(15.dp)
    val hasQuery = query.isNotBlank()
    Row(
        modifier = modifier
            .height(56.dp)
            .onFocusChanged { focused = it.isFocused }
            .graphicsLayer {
                scaleX = if (focused) 1.02f else 1f
                scaleY = if (focused) 1.02f else 1f
            }
            .clip(shape)
            .background(if (focused) PowerSurfaceRaised else PowerSurface)
            .border(if (focused) 2.dp else 1.dp, if (focused) PowerAccent else PowerBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = if (focused || hasQuery) PowerAccent else PowerDim,
            modifier = Modifier.size(21.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (hasQuery) "Search: “${query.trim()}”" else "Search channels by name…",
            color = if (hasQuery) PowerText else PowerDim,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "OK",
            color = if (focused) PowerAccent else PowerDim,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 0.8.sp,
        )
    }
}

@Composable
private fun CompactSearchButton(
    query: String,
    iconOnly: Boolean,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(13.dp)
    val hasQuery = query.isNotBlank()
    val searchLabel = if (hasQuery) "Search: “${query.trim()}”" else "Search"
    Row(
        modifier = Modifier
            .width(if (iconOnly) 40.dp else 196.dp)
            .height(40.dp)
            .onFocusChanged { focused = it.isFocused }
            .graphicsLayer {
                scaleX = if (focused) 1.03f else 1f
                scaleY = if (focused) 1.03f else 1f
            }
            .clip(shape)
            .background(if (focused) PowerSurfaceRaised else PowerSurface)
            .border(if (focused) 2.dp else 1.dp, if (focused) PowerAccent else PowerBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = if (iconOnly) 0.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (iconOnly) Arrangement.Center else Arrangement.Start,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = if (iconOnly) searchLabel else null,
            tint = if (focused || hasQuery) PowerAccent else PowerDim,
            modifier = Modifier.size(19.dp),
        )
        if (!iconOnly) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = searchLabel,
                color = if (hasQuery) PowerText else PowerMuted,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun FilterButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier = modifier
            .height(if (compact) 40.dp else 56.dp)
            .onFocusChanged { focused = it.isFocused }
            .graphicsLayer {
                scaleX = if (focused) 1.025f else 1f
                scaleY = if (focused) 1.025f else 1f
            }
            .clip(shape)
            .background(if (focused) PowerSurfaceRaised else PowerSurface)
            .border(if (focused) 2.dp else 1.dp, if (focused) PowerAccent else PowerBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = if (compact) 11.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (focused) PowerAccent else PowerMuted,
            modifier = Modifier.size(if (compact) 17.dp else 19.dp),
        )
        Spacer(Modifier.width(if (compact) 6.dp else 8.dp))
        Text(
            text = text,
            color = PowerText,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Rounded.ArrowDropDown,
            contentDescription = null,
            tint = PowerDim,
            modifier = Modifier.size(if (compact) 18.dp else 20.dp),
        )
    }
}

@Composable
private fun GuideIconButton(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    selectedTint: Color = PowerAccent,
    selectedBackground: Color = Color(0xFF123C45),
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(if (compact) 13.dp else 14.dp)
    val size = if (compact) 40.dp else 44.dp
    Box(
        modifier = modifier
            .size(size)
            .onFocusChanged { focused = it.isFocused }
            .graphicsLayer {
                val scale = if (focused) 1.04f else 1f
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                when {
                    focused -> PowerSurfaceRaised
                    selected -> selectedBackground
                    else -> PowerSurface
                },
            )
            .border(
                if (focused) 2.dp else 1.dp,
                when {
                    focused -> PowerAccent
                    selected -> selectedTint.copy(alpha = 0.72f)
                    else -> PowerBorder
                },
                shape,
            )
            .semantics { this.contentDescription = description }
            .toggleable(value = selected, role = Role.Button, onValueChange = { onClick() }),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = when {
                focused -> PowerAccent
                selected -> selectedTint
                else -> PowerMuted
            },
            modifier = Modifier.size(if (compact) 19.dp else 21.dp),
        )
    }
}

private const val CATEGORY_ALL_KEY = "all"
private const val CATEGORY_KEY_PREFIX = "category:"

private fun buildCategoryPickerRows(state: MainUiState): List<PickerRow> {
    val counts = state.categoryFacets.associate { it.key to it.count }
    val allCount = state.categoryFacets.sumOf { it.count }
    val selectedCategory = state.filter.category
    return buildList {
        add(
            PickerRow(
                key = CATEGORY_ALL_KEY,
                title = "All categories",
                subtitle = "$allCount channels",
                selected = selectedCategory == null,
            ),
        )
        state.allCategories.forEach { option ->
            add(
                PickerRow(
                    key = "$CATEGORY_KEY_PREFIX${option.key}",
                    title = option.label,
                    subtitle = "${counts[option.key] ?: 0} channels",
                    selected = selectedCategory == option.key,
                ),
            )
        }
    }
}

private fun selectedCategoryLabel(state: MainUiState): String {
    val categoryLabel = state.allCategories.firstOrNull { it.key == state.filter.category }?.label
        ?: state.categoryFacets.firstOrNull { it.key == state.filter.category }?.label
    return categoryLabel ?: "All categories"
}

private fun buildInitialPickerRows(state: MainUiState): List<PickerRow> {
    val selected = state.filter.initial
    return buildList {
        add(
            PickerRow(
                key = "",
                title = "All letters",
                subtitle = "Show every starting character",
                selected = selected == null,
            ),
        )
        add(
            PickerRow(
                key = "#",
                title = "# — numbers & symbols",
                subtitle = "Names that do not start with A–Z",
                selected = selected == "#",
            ),
        )
        for (letter in 'A'..'Z') {
            add(
                PickerRow(
                    key = letter.toString(),
                    title = letter.toString(),
                    subtitle = "Starts with $letter",
                    selected = selected == letter.toString(),
                ),
            )
        }
    }
}

private fun selectedInitialLabel(state: MainUiState): String =
    state.filter.initial?.let { "Letter: $it" } ?: "All letters"

@Composable
private fun ResultSummary(
    state: MainUiState,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val categoryLabel = state.allCategories.firstOrNull { it.key == state.filter.category }?.label
        ?: state.categoryFacets.firstOrNull { it.key == state.filter.category }?.label
    val baseTitle = when {
        state.filter.favoritesOnly && categoryLabel != null -> "Favorites · $categoryLabel"
        state.filter.favoritesOnly -> "Favorites"
        categoryLabel != null -> categoryLabel
        else -> "All channels"
    }
    val kindLabel = state.filter.mediaKind?.label
    val kindTitle = when {
        kindLabel == null -> baseTitle
        baseTitle == "All channels" -> "$kindLabel channels"
        baseTitle.contains(kindLabel, ignoreCase = true) -> baseTitle
        else -> "$baseTitle · $kindLabel"
    }
    val title = when {
        !state.filter.youtubeOnly -> kindTitle
        kindTitle == "All channels" -> "YouTube channels"
        kindTitle.contains("YouTube", ignoreCase = true) -> kindTitle
        else -> "$kindTitle · YouTube"
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
            color = PowerText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(10.dp))
        if (state.loading) {
            CircularProgressIndicator(
                color = PowerAccent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Text(
                text = "•  ${state.total} channels",
                color = PowerMuted,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
        }
        if (!compact) {
            Spacer(Modifier.weight(1f))
            if (state.filter.query.isNotBlank()) {
                Text(
                    text = "Search: “${state.filter.query.trim()}”",
                    color = PowerDim,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun selectedCountryLabel(state: MainUiState): String {
    val code = state.filter.country ?: return "All countries"
    val facet = state.countryFacets.firstOrNull { it.code == code }
    val option = state.allCountries.firstOrNull { it.code == code }
    val label = facet?.name ?: option?.name ?: code
    val flag = facet?.flag ?: option?.flag
    return if (!flag.isNullOrBlank()) "$flag  $label" else label
}

private fun buildCountryPickerRows(state: MainUiState): List<PickerRow> {
    val selected = state.filter.country
    val rows = ArrayList<PickerRow>()
    rows += PickerRow(
        key = "",
        title = "All countries",
        subtitle = "Show every country",
        leading = "🌐",
        selected = selected == null,
    )
    val seen = HashSet<String>()
    for (facet in state.countryFacets) {
        seen += facet.code
        rows += PickerRow(
            key = facet.code,
            title = facet.name,
            subtitle = "${facet.count} channel" + if (facet.count == 1) "" else "s",
            leading = facet.flag,
            selected = selected == facet.code,
        )
    }
    if (selected != null && selected !in seen) {
        val option = state.allCountries.firstOrNull { it.code == selected }
        rows += PickerRow(
            key = selected,
            title = option?.name ?: selected,
            subtitle = "0 channels",
            leading = option?.flag,
            selected = true,
        )
    }
    return rows
}
