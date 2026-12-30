package com.powerplayx.powertv.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerplayx.powertv.ui.UiMessage
import com.powerplayx.powertv.ui.theme.PowerAccent
import com.powerplayx.powertv.ui.theme.PowerBg
import com.powerplayx.powertv.ui.theme.PowerBorder
import com.powerplayx.powertv.ui.theme.PowerDanger
import com.powerplayx.powertv.ui.theme.PowerDim
import com.powerplayx.powertv.ui.theme.PowerGold
import com.powerplayx.powertv.ui.theme.PowerMuted
import com.powerplayx.powertv.ui.theme.PowerOnAccent
import com.powerplayx.powertv.ui.theme.PowerSurface
import com.powerplayx.powertv.ui.theme.PowerSurfaceRaised
import com.powerplayx.powertv.ui.theme.PowerText
import kotlinx.coroutines.delay

enum class ActionButtonStyle {
    PRIMARY,
    SECONDARY,
    GHOST,
    DANGER,
}

@Composable
fun PowerLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    version: String? = null,
) {
    val markSize = if (compact) 36.dp else 44.dp
    Row(
        modifier = modifier.semantics { contentDescription = "PowerTV" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(markSize)
                .clip(RoundedCornerShape(if (compact) 11.dp else 14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(PowerAccent, Color(0xFF2B9FD0)),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Tv,
                contentDescription = null,
                tint = Color(0xFF031820),
                modifier = Modifier.size(if (compact) 23.dp else 28.dp),
            )
        }
        Spacer(Modifier.width(if (compact) 8.dp else 11.dp))
        Column {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Power",
                    color = PowerText,
                    fontSize = if (compact) 21.sp else 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                )
                Text(
                    text = "TV",
                    color = PowerAccent,
                    fontSize = if (compact) 21.sp else 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                )
            }
            if (!compact) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "LIVE TELEVISION GUIDE",
                        color = PowerDim,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp,
                    )
                    if (!version.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "v$version",
                            color = PowerAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                    }
                }
            } else if (!version.isNullOrBlank()) {
                Text(
                    text = "v$version",
                    color = PowerAccent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                )
            }
        }
    }
}

@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: ActionButtonStyle = ActionButtonStyle.SECONDARY,
    enabled: Boolean = true,
    compact: Boolean = false,
    focusRequester: FocusRequester? = null,
    onFocusedChanged: ((Boolean) -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val background = when (style) {
        ActionButtonStyle.PRIMARY -> if (focused) Color(0xFF8BF8EE) else PowerAccent
        ActionButtonStyle.SECONDARY -> if (focused) Color(0xFF1B3B50) else PowerSurfaceRaised
        ActionButtonStyle.GHOST -> if (focused) Color(0xFF172D40) else Color.Transparent
        ActionButtonStyle.DANGER -> if (focused) Color(0xFF612532) else Color(0xFF361921)
    }
    val foreground = when (style) {
        ActionButtonStyle.PRIMARY -> PowerOnAccent
        ActionButtonStyle.SECONDARY, ActionButtonStyle.GHOST -> PowerText
        ActionButtonStyle.DANGER -> Color(0xFFFFC2C7)
    }
    val borderColor = when {
        !enabled -> PowerBorder.copy(alpha = 0.4f)
        focused -> if (style == ActionButtonStyle.PRIMARY) Color.White else PowerAccent
        style == ActionButtonStyle.DANGER -> Color(0xFF6B303A)
        style == ActionButtonStyle.GHOST -> Color.Transparent
        else -> PowerBorder
    }
    Row(
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                onFocusedChanged?.invoke(it.isFocused)
            }
            .graphicsLayer {
                val scale = if (focused && enabled) 1.035f else 1f
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(background)
            .border(if (focused) 2.dp else 1.dp, borderColor, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (compact) 13.dp else 17.dp, vertical = if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp),
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(
            text = text,
            color = foreground,
            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun TvIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = PowerText,
    enabled: Boolean = true,
    background: Color = Color(0xFF102235),
    focusRequester: FocusRequester? = null,
    onFocusedChanged: ((Boolean) -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                onFocusedChanged?.invoke(it.isFocused)
            }
            .graphicsLayer {
                val scale = if (focused && enabled) 1.08f else 1f
                scaleX = scale
                scaleY = scale
            }
            .size(size)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(if (focused) Color(0xFF1D3D52) else background)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) PowerAccent else PowerBorder,
                shape = CircleShape,
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) PowerAccent else tint,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun PillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)
    val background = when {
        selected && focused -> Color(0xFF8BF8EE)
        selected -> Color(0xFF123C45)
        focused -> Color(0xFF183147)
        else -> Color(0xFF0D1B2A)
    }
    val foreground = when {
        selected && focused -> PowerOnAccent
        selected -> PowerAccent
        else -> PowerText
    }
    val borderColor = when {
        focused -> PowerAccent
        selected -> Color(0xFF2B6972)
        else -> PowerBorder
    }
    Row(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .graphicsLayer {
                scaleX = if (focused) 1.035f else 1f
                scaleY = if (focused) 1.035f else 1f
            }
            .clip(shape)
            .background(background)
            .border(if (focused) 2.dp else 1.dp, borderColor, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (selected) PowerGold else PowerMuted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = foreground,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun LabelBadge(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = PowerAccent,
    foreground: Color = PowerOnAccent,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = foreground,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
fun LoadingState(
    text: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            color = PowerAccent,
            strokeWidth = 3.dp,
            modifier = Modifier.size(38.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = text,
            color = PowerMuted,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .clip(CircleShape)
                .background(PowerSurface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PowerAccent,
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            color = PowerText,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            color = PowerMuted,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(0.9f),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(22.dp))
            ActionButton(
                text = actionLabel,
                onClick = onAction,
                icon = actionIcon,
                style = ActionButtonStyle.PRIMARY,
            )
        }
    }
}

@Composable
fun MessagePill(
    message: UiMessage?,
    onDismiss: (Long) -> Unit,
) {
    if (message == null) return
    LaunchedEffect(message.id) {
        delay(2800)
        onDismiss(message.id)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFF163142),
        contentColor = PowerText,
        border = androidx.compose.foundation.BorderStroke(1.dp, PowerAccent.copy(alpha = 0.5f)),
        shadowElevation = 12.dp,
    ) {
        Text(
            text = message.text,
            modifier = Modifier
                .padding(horizontal = 22.dp, vertical = 11.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = PowerText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PowerDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(PowerBorder.copy(alpha = 0.65f)),
    )
}

@Composable
fun ErrorIcon(icon: ImageVector, modifier: Modifier = Modifier) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = PowerDanger,
        modifier = modifier,
    )
}
