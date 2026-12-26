package com.powerplayx.powertv.ui.components

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.powerplayx.powertv.data.Channel
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerBorder
import com.powerplayx.powertv.ui.theme.PowerDanger
import com.powerplayx.powertv.ui.theme.PowerDim
import com.powerplayx.powertv.ui.theme.PowerGold
import com.powerplayx.powertv.ui.theme.PowerMuted
import com.powerplayx.powertv.ui.theme.PowerSurface
import com.powerplayx.powertv.ui.theme.PowerSurfaceRaised
import com.powerplayx.powertv.ui.theme.PowerText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class PickerRow(
    val key: String,
    val title: String,
    val subtitle: String? = null,
    val leading: String? = null,
    val selected: Boolean = false,
)

private val dialogProperties = DialogProperties(usePlatformDefaultWidth = false)

@Composable
fun SearchDialog(
    initialQuery: String,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf(initialQuery) }
    val fieldFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }

    fun close() {
        if (closing) return
        closing = true
        keyboard?.hide()
        focusManager.clearFocus()
        // Keep the dialog window alive briefly so the IME can finish hiding;
        // removing the window in the same frame can leave Gboard on screen
        // above the guide on tablets.
        scope.launch {
            delay(160)
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { fieldFocus.requestFocus() }
        delay(100)
        keyboard?.show()
        delay(180)
        keyboard?.show()
    }

    Dialog(
        onDismissRequest = ::close,
        properties = dialogProperties,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                shape = RoundedCornerShape(24.dp),
                color = PowerSurface,
                contentColor = PowerText,
                border = BorderStroke(1.dp, PowerBorder),
                shadowElevation = 24.dp,
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Search channels",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PowerText,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Type a name. The guide updates as you type.",
                                color = PowerMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        TvIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close search",
                            onClick = ::close,
                            size = 38.dp,
                            background = Color.Transparent,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            onQueryChange(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(fieldFocus)
                            .onPreviewKeyEvent { event ->
                                val code = event.nativeKeyEvent.keyCode
                                if (event.nativeKeyEvent.action == AndroidKeyEvent.ACTION_DOWN &&
                                    (code == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                                        code == AndroidKeyEvent.KEYCODE_ENTER ||
                                        code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER)
                                ) {
                                    keyboard?.show()
                                    true
                                } else {
                                    false
                                }
                            },
                        placeholder = {
                            Text("Search channels by name…", color = PowerDim)
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = PowerDim)
                        },
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                TvIconButton(
                                    icon = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    onClick = {
                                        query = ""
                                        onQueryChange("")
                                        runCatching { fieldFocus.requestFocus() }
                                        keyboard?.show()
                                    },
                                    size = 36.dp,
                                    background = Color.Transparent,
                                )
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = { close() },
                            onDone = { close() },
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PowerAccent,
                            unfocusedBorderColor = PowerBorder,
                            focusedTextColor = PowerText,
                            unfocusedTextColor = PowerText,
                            cursorColor = PowerAccent,
                            focusedContainerColor = Color(0xFF0A1825),
                            unfocusedContainerColor = Color(0xFF0A1825),
                        ),
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ActionButton(
                            text = "Clear",
                            onClick = {
                                query = ""
                                onQueryChange("")
                                runCatching { fieldFocus.requestFocus() }
                            },
                            style = ActionButtonStyle.SECONDARY,
                            enabled = query.isNotEmpty(),
                            compact = true,
                        )
                        Spacer(Modifier.width(10.dp))
                        ActionButton(
                            text = "Done",
                            icon = Icons.Rounded.Check,
                            onClick = ::close,
                            style = ActionButtonStyle.PRIMARY,
                            compact = true,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Keyboard Search/Done applies  •  BACK closes",
                        color = PowerDim,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }
        }
    }
}

@Composable
fun PickerDialog(
    title: String,
    rows: List<PickerRow>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    searchable: Boolean = false,
    searchPlaceholder: String = "Search…",
    emptyText: String = "No matches.",
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(rows, query) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            rows
        } else {
            rows.filter { row ->
                row.title.contains(needle, ignoreCase = true) ||
                    row.subtitle?.contains(needle, ignoreCase = true) == true ||
                    row.leading?.contains(needle, ignoreCase = true) == true
            }
        }
    }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var finishing by remember { mutableStateOf(false) }
    val focusIndex = remember(filtered) {
        filtered.indexOfFirst { it.selected }.let { if (it >= 0) it else 0 }
    }

    LaunchedEffect(filtered, query) {
        if (filtered.isNotEmpty()) {
            runCatching { listState.scrollToItem((focusIndex - 2).coerceAtLeast(0)) }
            delay(90)
            runCatching { focusRequester.requestFocus() }
        }
    }

    fun finish(action: () -> Unit) {
        if (finishing) return
        finishing = true
        keyboard?.hide()
        focusManager.clearFocus()
        scope.launch {
            delay(120)
            action()
        }
    }

    Dialog(onDismissRequest = { finish(onDismiss) }, properties = dialogProperties) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                shape = RoundedCornerShape(24.dp),
                color = PowerSurface,
                contentColor = PowerText,
                border = BorderStroke(1.dp, PowerBorder),
                shadowElevation = 24.dp,
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = PowerText,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = subtitle,
                                    color = PowerMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        TvIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close",
                            onClick = { finish(onDismiss) },
                            size = 38.dp,
                            background = Color.Transparent,
                        )
                    }

                    if (searchable) {
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onPreviewKeyEvent { event ->
                                    val code = event.nativeKeyEvent.keyCode
                                    if (event.nativeKeyEvent.action == AndroidKeyEvent.ACTION_DOWN &&
                                        (code == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                                            code == AndroidKeyEvent.KEYCODE_ENTER ||
                                            code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER)
                                    ) {
                                        keyboard?.show()
                                        true
                                    } else {
                                        false
                                    }
                                },
                            placeholder = { Text(searchPlaceholder, color = PowerDim) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = PowerDim)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(showKeyboardOnFocus = false),
                            shape = RoundedCornerShape(13.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PowerAccent,
                                unfocusedBorderColor = PowerBorder,
                                cursorColor = PowerAccent,
                                focusedTextColor = PowerText,
                                unfocusedTextColor = PowerText,
                                focusedContainerColor = Color(0xFF0A1825),
                                unfocusedContainerColor = Color(0xFF0A1825),
                            ),
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emptyText, color = PowerMuted, style = MaterialTheme.typography.bodyLarge)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 470.dp),
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            itemsIndexed(filtered, key = { _, row -> row.key }) { index, row ->
                                var focused by remember(row.key) { mutableStateOf(false) }
                                val shape = RoundedCornerShape(12.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (index == focusIndex) {
                                                Modifier.focusRequester(focusRequester)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .onFocusChanged { focused = it.isFocused }
                                        .clip(shape)
                                        .background(
                                            when {
                                                focused -> Color(0xFF1C3C51)
                                                row.selected -> Color(0xFF102F39)
                                                else -> Color.Transparent
                                            },
                                        )
                                        .border(
                                            width = if (focused) 2.dp else 1.dp,
                                            color = when {
                                                focused -> PowerAccent
                                                row.selected -> Color(0xFF2A5B65)
                                                else -> Color.Transparent
                                            },
                                            shape = shape,
                                        )
                                        .clickable(role = Role.Button) { finish { onPick(row.key) } }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (!row.leading.isNullOrBlank()) {
                                        Text(row.leading, fontSize = 20.sp)
                                        Spacer(Modifier.width(9.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.title,
                                            color = PowerText,
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (!row.subtitle.isNullOrBlank()) {
                                            Text(
                                                text = row.subtitle,
                                                color = PowerMuted,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (row.selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = PowerAccent,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "D-pad: choose  •  OK: select  •  BACK: close",
                        color = PowerDim,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = "Cancel",
    danger: Boolean = true,
    busy: Boolean = false,
) {
    val confirmFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(100)
        runCatching { confirmFocus.requestFocus() }
    }
    Dialog(onDismissRequest = { if (!busy) onDismiss() }, properties = dialogProperties) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
                shape = RoundedCornerShape(24.dp),
                color = PowerSurface,
                contentColor = PowerText,
                border = BorderStroke(1.dp, if (danger) Color(0xFF6B303A) else PowerBorder),
                shadowElevation = 24.dp,
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = PowerText)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PowerMuted,
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ActionButton(
                            text = dismissLabel,
                            onClick = { if (!busy) onDismiss() },
                            style = ActionButtonStyle.SECONDARY,
                            enabled = !busy,
                            compact = true,
                        )
                        Spacer(Modifier.width(10.dp))
                        ActionButton(
                            text = if (busy) "Working…" else confirmLabel,
                            onClick = { if (!busy) onConfirm() },
                            style = if (danger) ActionButtonStyle.DANGER else ActionButtonStyle.PRIMARY,
                            enabled = !busy,
                            compact = true,
                            focusRequester = confirmFocus,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChannelMenuDialog(
    channel: Channel,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(100)
        runCatching { firstFocus.requestFocus() }
    }
    Dialog(onDismissRequest = onDismiss, properties = dialogProperties) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(22.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 470.dp),
                shape = RoundedCornerShape(24.dp),
                color = PowerSurface,
                contentColor = PowerText,
                border = BorderStroke(1.dp, PowerBorder),
                shadowElevation = 24.dp,
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CHANNEL OPTIONS",
                                color = PowerDim,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = PowerText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TvIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close channel options",
                            onClick = onDismiss,
                            size = 38.dp,
                            background = Color.Transparent,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    ChannelMenuRow(
                        icon = Icons.Rounded.Edit,
                        label = "Edit channel",
                        onClick = onEdit,
                        focusRequester = firstFocus,
                    )
                    Spacer(Modifier.height(7.dp))
                    ChannelMenuRow(
                        icon = if (channel.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        label = if (channel.isFavorite) "Remove from favorites" else "Add to favorites",
                        iconTint = if (channel.isFavorite) PowerGold else PowerMuted,
                        onClick = onToggleFavorite,
                    )
                    Spacer(Modifier.height(7.dp))
                    ChannelMenuRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Delete channel",
                        iconTint = PowerDanger,
                        labelColor = PowerDanger,
                        onClick = onDelete,
                    )
                    Spacer(Modifier.height(14.dp))
                    ActionButton(
                        text = "Close",
                        icon = Icons.Rounded.Close,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        style = ActionButtonStyle.SECONDARY,
                        compact = true,
                    )
                    Spacer(Modifier.height(9.dp))
                    Text(
                        text = "D-pad: choose  •  OK: select  •  Close or BACK closes",
                        color = PowerDim,
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = PowerAccent,
    labelColor: Color = PowerText,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(if (focused) PowerSurfaceRaised else Color.Transparent)
            .border(if (focused) 2.dp else 1.dp, if (focused) PowerAccent else Color.Transparent, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = labelColor,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
