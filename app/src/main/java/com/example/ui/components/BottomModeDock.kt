package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConnectionState
import com.example.model.ControllerMode
import com.example.ui.theme.LocalBluePadPalette

@Composable
fun BottomModeDock(
    selectedMode: ControllerMode,
    connectionState: ConnectionState,
    onSelectMode: (ControllerMode) -> Unit,
    onConnectOrDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current
    val isConnectedOrBusy = connectionState is ConnectionState.Connected ||
        connectionState is ConnectionState.Connecting ||
        connectionState is ConnectionState.Reconnecting

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left/Center Floating Mode Bar
        Row(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            palette.bodyDarkTop.copy(alpha = 0.85f),
                            palette.cockpitBgBottom.copy(alpha = 0.9f),
                            palette.bodyDarkTop.copy(alpha = 0.85f)
                        )
                    )
                )
                .border(1.dp, palette.divider.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                .padding(horizontal = 3.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeDockItem(
                label = "Gamepad Mode",
                icon = Icons.Filled.SportsEsports,
                selected = selectedMode == ControllerMode.GAMEPAD,
                testTag = "mode_gamepad_button",
                onClick = { onSelectMode(ControllerMode.GAMEPAD) },
                modifier = Modifier.weight(1f)
            )
            DockSeparator(palette.divider)
            ModeDockItem(
                label = "Mouse Mode",
                icon = Icons.Filled.Mouse,
                selected = selectedMode == ControllerMode.MOUSE,
                testTag = "mode_mouse_button",
                onClick = { onSelectMode(ControllerMode.MOUSE) },
                modifier = Modifier.weight(1f)
            )
            DockSeparator(palette.divider)
            ModeDockItem(
                label = "Keyboard Mode",
                icon = Icons.Filled.Keyboard,
                selected = selectedMode == ControllerMode.KEYBOARD,
                testTag = "mode_keyboard_button",
                onClick = { onSelectMode(ControllerMode.KEYBOARD) },
                modifier = Modifier.weight(1f)
            )
        }

        // Right Action Pill: Connect PC when disconnected, crimson Disconnect when active
        val actionColor = if (isConnectedOrBusy) palette.statusDisconnected else palette.accent
        val actionLabel = if (isConnectedOrBusy) "Disconnect" else "Connect PC"
        val actionIcon = if (isConnectedOrBusy) Icons.Filled.LinkOff else Icons.Filled.Bluetooth

        Box(
            modifier = Modifier
                .height(48.dp)
                .drawBehind {
                    drawRoundRect(
                        color = actionColor.copy(alpha = 0.25f),
                        cornerRadius = CornerRadius(size.height / 2f)
                    )
                }
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            actionColor.copy(alpha = 0.22f),
                            palette.cockpitBgTop.copy(alpha = 0.85f)
                        )
                    )
                )
                .border(
                    width = 1.6.dp,
                    brush = Brush.horizontalGradient(listOf(actionColor, actionColor.copy(alpha = 0.7f))),
                    shape = RoundedCornerShape(24.dp)
                )
                .clickable(onClick = onConnectOrDisconnect)
                .padding(horizontal = 18.dp)
                .testTag("bottom_disconnect_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = actionLabel,
                    tint = if (isConnectedOrBusy) Color(0xFFFF6B76) else palette.accentBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DockSeparator(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(color.copy(alpha = 0.65f))
    )
}

@Composable
private fun ModeDockItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current
    Box(
        modifier = modifier
            .height(42.dp)
            .drawBehind {
                if (selected) {
                    drawRoundRect(
                        color = palette.accent.copy(alpha = 0.30f),
                        cornerRadius = CornerRadius(size.height / 2f)
                    )
                }
            }
            .clip(RoundedCornerShape(21.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(
                        listOf(
                            palette.accentDeep.copy(alpha = 0.55f),
                            palette.accent.copy(alpha = 0.38f),
                            palette.accentDeep.copy(alpha = 0.55f)
                        )
                    )
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .then(
                if (selected) {
                    Modifier.border(
                        width = 1.5.dp,
                        brush = Brush.horizontalGradient(
                            listOf(palette.accentBright, palette.accent, palette.accentBright)
                        ),
                        shape = RoundedCornerShape(21.dp)
                    )
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else palette.textSecondary
                ),
                maxLines = 1
            )
        }
    }
}
