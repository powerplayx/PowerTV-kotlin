package com.powerplayx.powertv.ui.screens

import android.content.res.Configuration
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerplayx.powertv.data.CategoryOption
import com.powerplayx.powertv.data.ChannelDraft
import com.powerplayx.powertv.data.CountryOption
import com.powerplayx.powertv.ui.MainUiState
import com.powerplayx.powertv.ui.MainViewModel
import com.powerplayx.powertv.ui.components.ActionButton
import com.powerplayx.powertv.ui.components.ActionButtonStyle
import com.powerplayx.powertv.ui.components.ConfirmDialog
import com.powerplayx.powertv.ui.components.PickerDialog
import com.powerplayx.powertv.ui.components.PickerRow
import com.powerplayx.powertv.ui.components.TvIconButton
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerBg
import com.powerplayx.powertv.ui.theme.PowerBorder
import com.powerplayx.powertv.ui.theme.PowerDanger
import com.powerplayx.powertv.ui.theme.PowerDim
import com.powerplayx.powertv.ui.theme.PowerMuted
import com.powerplayx.powertv.ui.theme.PowerSurface
import com.powerplayx.powertv.ui.theme.PowerSurfaceRaised
import com.powerplayx.powertv.ui.theme.PowerText
import com.powerplayx.powertv.util.ChannelField
import com.powerplayx.powertv.util.ChannelValidator
import kotlinx.coroutines.delay

private sealed interface EditorPicker {
    data object Category : EditorPicker
    data object Country : EditorPicker
}

@Composable
fun ChannelEditorScreen(
    state: MainUiState,
    viewModel: MainViewModel,
) {
    val editor = state.editor ?: return
    val compact = LocalConfiguration.current.screenWidthDp < 640
    val isTelevision = (LocalConfiguration.current.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
        Configuration.UI_MODE_TYPE_TELEVISION
    var draft by remember(editor.channelId) { mutableStateOf(editor.initial) }
    var errors by remember(editor.channelId) {
        mutableStateOf<Map<ChannelField, String>>(emptyMap())
    }
    var picker by remember { mutableStateOf<EditorPicker?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val busy = state.editorBusy
    val dirty = draft != editor.initial

    fun updateDraft(updated: ChannelDraft) {
        if (busy) return
        draft = updated
        if (errors.isNotEmpty()) errors = emptyMap()
    }

    fun attemptBack() {
        if (busy) return
        keyboard?.hide()
        if (dirty) confirmDiscard = true else viewModel.closeEditor()
    }

    fun attemptSave() {
        if (busy) return
        val validation = ChannelValidator.validate(
            draft = draft,
            isNew = editor.isNew,
            originalUrl = editor.initial.url,
        )
        errors = validation
        if (validation.isEmpty()) {
            keyboard?.hide()
            focusManager.clearFocus()
            viewModel.saveChannel(draft)
        }
    }

    BackHandler(enabled = true) { attemptBack() }

    LaunchedEffect(editor.channelId) {
        if (isTelevision) {
            delay(160)
            runCatching { nameFocus.requestFocus() }
        }
    }

    val categoryLabel = state.allCategories.firstOrNull { it.key == draft.cat }?.label ?: draft.cat
    val countryOption = state.allCountries.firstOrNull { it.code == draft.country }
    val countryLabel = buildString {
        val flag = countryOption?.flag.orEmpty()
        if (flag.isNotBlank()) append(flag).append("  ")
        append(countryOption?.name ?: draft.country.ifBlank { "Unsorted" })
    }
    val horizontalPadding = if (compact) 16.dp else 38.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PowerBg)
            .safeDrawingPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = if (compact) 12.dp else 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TvIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to guide",
                    onClick = ::attemptBack,
                    size = 44.dp,
                    background = PowerSurface,
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editor.isNew) "Add channel" else "Edit channel",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PowerText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!compact) {
                        Text(
                            text = if (editor.isNew) {
                                "Create a channel in your on-device guide"
                            } else {
                                "Update this channel in your on-device guide"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = PowerMuted,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                ActionButton(
                    text = if (busy) "Saving…" else "Save",
                    icon = Icons.Rounded.Check,
                    onClick = ::attemptSave,
                    style = ActionButtonStyle.PRIMARY,
                    enabled = !busy,
                    compact = compact,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .imePadding(),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = if (compact) 2.dp else 6.dp,
                    bottom = 48.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    FormSectionHeader(
                        title = "Channel details",
                        description = "The information shown on the guide card and in search.",
                    )
                }
                item {
                    FormTextField(
                        value = draft.name,
                        onValueChange = { updateDraft(draft.copy(name = it)) },
                        label = "Channel name *",
                        placeholder = "e.g. Power News HD",
                        error = errors[ChannelField.NAME],
                        enabled = !busy,
                        modifier = Modifier.focusRequester(nameFocus),
                        onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                    )
                }
                item {
                    FormTextField(
                        value = draft.url,
                        onValueChange = { updateDraft(draft.copy(url = it)) },
                        label = "Stream URL *",
                        placeholder = "https://example.com/live.m3u8",
                        error = errors[ChannelField.STREAM_URL],
                        supportingText = "An http:// or https:// HLS/stream URL, or a YouTube video, Shorts, Clip or playlist URL (played with the embedded YouTube fallback).",
                        enabled = !busy,
                        onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                    )
                }
                item {
                    FormTextField(
                        value = draft.logo,
                        onValueChange = { updateDraft(draft.copy(logo = it)) },
                        label = "Logo URL or server path",
                        placeholder = "channels/123.png",
                        error = errors[ChannelField.LOGO],
                        supportingText = "Server-relative paths load from powerplayx.com/PowerTV/. Leave empty to use the YouTube thumbnail for a YouTube video, Clip or playlist. Logos are never bundled in the APK.",
                        enabled = !busy,
                        onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                    )
                }

                item {
                    FormSectionHeader(
                        title = "Guide placement",
                        description = "Choose where this channel sits in the category and country filters.",
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                item {
                    if (compact) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PickerField(
                                label = "Category",
                                value = categoryLabel,
                                onClick = { picker = EditorPicker.Category },
                                enabled = !busy,
                            )
                            PickerField(
                                label = "Country",
                                value = countryLabel,
                                onClick = { picker = EditorPicker.Country },
                                enabled = !busy,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PickerField(
                                label = "Category",
                                value = categoryLabel,
                                onClick = { picker = EditorPicker.Category },
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            )
                            PickerField(
                                label = "Country",
                                value = countryLabel,
                                onClick = { picker = EditorPicker.Country },
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                item {
                    if (compact) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FormTextField(
                                value = draft.lang,
                                onValueChange = { updateDraft(draft.copy(lang = it)) },
                                label = "Language",
                                placeholder = "e.g. English",
                                enabled = !busy,
                                onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                            )
                            FormTextField(
                                value = draft.group,
                                onValueChange = { updateDraft(draft.copy(group = it)) },
                                label = "Group",
                                placeholder = "e.g. News",
                                enabled = !busy,
                                onImeAction = { focusManager.clearFocus() },
                                imeAction = ImeAction.Done,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            FormTextField(
                                value = draft.lang,
                                onValueChange = { updateDraft(draft.copy(lang = it)) },
                                label = "Language",
                                placeholder = "e.g. English",
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                                onImeAction = { focusManager.moveFocus(FocusDirection.Down) },
                            )
                            FormTextField(
                                value = draft.group,
                                onValueChange = { updateDraft(draft.copy(group = it)) },
                                label = "Group",
                                placeholder = "e.g. News",
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                                onImeAction = { focusManager.clearFocus() },
                                imeAction = ImeAction.Done,
                            )
                        }
                    }
                }
                item {
                    HdToggleRow(
                        checked = draft.hd,
                        onToggle = { updateDraft(draft.copy(hd = !draft.hd)) },
                        enabled = !busy,
                    )
                }

                if (!editor.isNew) {
                    item {
                        Column {
                            Text(
                                text = "CHANNEL ID",
                                color = PowerDim,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.3.sp,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = editor.channelId.orEmpty(),
                                color = PowerMuted,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                    item {
                        ActionButton(
                            text = "Delete channel",
                            icon = Icons.Rounded.DeleteOutline,
                            onClick = { confirmDelete = true },
                            style = ActionButtonStyle.DANGER,
                            enabled = !busy,
                        )
                    }
                }
                item {
                    Text(
                        text = "Fields marked * are required. Changes here update the copy of the catalogue on this device; the bundled seed and the server are not modified.",
                        color = PowerDim,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }

    when (picker) {
        EditorPicker.Category -> {
            PickerDialog(
                title = "Category",
                subtitle = "The seed catalogue defines these categories.",
                rows = state.allCategories.map { option ->
                    PickerRow(
                        key = option.key,
                        title = option.label,
                        subtitle = option.key,
                        selected = option.key == draft.cat,
                    )
                },
                searchable = state.allCategories.size > 12,
                searchPlaceholder = "Search categories…",
                onPick = { key ->
                    picker = null
                    updateDraft(draft.copy(cat = key))
                },
                onDismiss = { picker = null },
            )
        }

        EditorPicker.Country -> {
            PickerDialog(
                title = "Country",
                subtitle = "Used by the country filter and shown with the channel metadata.",
                rows = countryRows(state.allCountries, draft.country),
                searchable = true,
                searchPlaceholder = "Search countries or codes…",
                onPick = { code ->
                    picker = null
                    updateDraft(draft.copy(country = code))
                },
                onDismiss = { picker = null },
            )
        }

        null -> Unit
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete channel?",
            message = "“${draft.name.ifBlank { editor.initial.name }}” will be removed from this device's channel catalogue. This cannot be undone.",
            confirmLabel = "Delete",
            busy = busy,
            onConfirm = {
                confirmDelete = false
                keyboard?.hide()
                viewModel.deleteChannel(editor.channelId.orEmpty())
            },
            onDismiss = { confirmDelete = false },
        )
    }

    if (confirmDiscard) {
        ConfirmDialog(
            title = "Discard changes?",
            message = "Your edits to this channel have not been saved.",
            confirmLabel = "Discard",
            dismissLabel = "Keep editing",
            danger = true,
            onConfirm = {
                confirmDiscard = false
                keyboard?.hide()
                viewModel.closeEditor()
            },
            onDismiss = { confirmDiscard = false },
        )
    }
}

private fun countryRows(
    countries: List<CountryOption>,
    selectedCode: String,
): List<PickerRow> = countries.map { option ->
    PickerRow(
        key = option.code,
        title = option.name,
        subtitle = option.code,
        leading = option.flag,
        selected = option.code == selectedCode,
    )
}

@Composable
private fun FormSectionHeader(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = PowerText,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = PowerMuted,
        )
    }
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val helper = error ?: supportingText
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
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
        enabled = enabled,
        singleLine = true,
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(placeholder, color = PowerDim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        } else {
            null
        },
        supportingText = if (helper != null) {
            {
                Text(
                    text = helper,
                    color = if (error != null) PowerDanger else PowerMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            null
        },
        isError = error != null,
        keyboardOptions = KeyboardOptions(
            imeAction = imeAction,
            showKeyboardOnFocus = false,
        ),
        keyboardActions = KeyboardActions(
            onNext = { onImeAction?.invoke() },
            onDone = { onImeAction?.invoke() },
            onGo = { onImeAction?.invoke() },
            onSend = { onImeAction?.invoke() },
            onSearch = { onImeAction?.invoke() },
        ),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PowerAccent,
            unfocusedBorderColor = PowerBorder,
            errorBorderColor = PowerDanger,
            focusedTextColor = PowerText,
            unfocusedTextColor = PowerText,
            focusedLabelColor = PowerAccent,
            unfocusedLabelColor = PowerMuted,
            cursorColor = PowerAccent,
            focusedContainerColor = PowerSurface,
            unfocusedContainerColor = PowerSurface,
            errorContainerColor = PowerSurface,
            focusedSupportingTextColor = PowerMuted,
            unfocusedSupportingTextColor = PowerMuted,
            errorSupportingTextColor = PowerDanger,
        ),
    )
}

@Composable
private fun PickerField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .onFocusChanged { focused = it.isFocused }
            .graphicsLayer {
                scaleX = if (focused && enabled) 1.015f else 1f
                scaleY = if (focused && enabled) 1.015f else 1f
            }
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(if (focused) PowerSurfaceRaised else PowerSurface)
            .border(if (focused) 2.dp else 1.dp, if (focused) PowerAccent else PowerBorder, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (focused) PowerAccent else PowerMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                color = PowerText,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ArrowDropDown,
            contentDescription = "Choose $label",
            tint = if (focused) PowerAccent else PowerDim,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun HdToggleRow(
    checked: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(if (focused) PowerSurfaceRaised else PowerSurface)
            .border(if (focused) 2.dp else 1.dp, if (focused) PowerAccent else PowerBorder, shape)
            .clickable(enabled = enabled, role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "HD channel",
                color = PowerText,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Show an HD badge on this channel's guide card.",
                color = PowerMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = PowerAccent,
                checkmarkColor = Color(0xFF03212A),
                uncheckedColor = PowerMuted,
            ),
        )
    }
}
