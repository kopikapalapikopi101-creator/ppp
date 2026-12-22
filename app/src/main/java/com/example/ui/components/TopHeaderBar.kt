package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ConnectionState
import com.example.model.SignalQuality
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBluePadPalette

@Composable
fun TopHeaderBar(
    connectionState: ConnectionState,
    onConnectionClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onConfigClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current

    val statusText: String
    val statusColor: Color
    val deviceLabel: String
    val latencyText: String
    val signalQuality: SignalQuality
    val btIcon = when (connectionState) {
        is ConnectionState.Connected -> Icons.Filled.BluetoothConnected
        is ConnectionState.Connecting, is ConnectionState.Reconnecting -> Icons.Filled.Bluetooth
        is ConnectionState.Disconnected, is ConnectionState.Error -> Icons.Filled.BluetoothDisabled
    }

    when (connectionState) {
        is ConnectionState.Connected -> {
            statusText = "Connected"
            statusColor = palette.statusConnected
            deviceLabel = connectionState.deviceName
            latencyText = connectionState.rttMs?.let { "${it}ms" } ?: "--ms"
            signalQuality = connectionState.signalQuality
        }
        is ConnectionState.Connecting -> {
            statusText = "Connecting..."
            statusColor = palette.statusConnecting
            deviceLabel = connectionState.deviceName
            latencyText = "--ms"
            signalQuality = SignalQuality.NONE
        }
        is ConnectionState.Reconnecting -> {
            statusText = "Retry #${connectionState.attempt}"
            statusColor = palette.statusConnecting
            deviceLabel = connectionState.deviceName
            latencyText = "--ms"
            signalQuality = SignalQuality.NONE
        }
        is ConnectionState.Error -> {
            statusText = "Link Error"
            statusColor = palette.statusDisconnected
            deviceLabel = connectionState.deviceName ?: "Tap to pair"
            latencyText = "--ms"
            signalQuality = SignalQuality.NONE
        }
        ConnectionState.Disconnected -> {
            statusText = "Disconnected"
            statusColor = palette.textSecondary
            deviceLabel = "No Laptop"
            latencyText = "--ms"
            signalQuality = SignalQuality.NONE
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: BluePad Logo + Subtitle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1.15f, fill = false)
        ) {
            BluePadEmblem(
                accent = palette.accent,
                accentBright = palette.accentBright,
                size = 38.dp,
                glow = true
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "Blue",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            color = palette.textPrimary
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "Pad",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            color = palette.accentBright
                        ),
                        maxLines = 1
                    )
                }
                Text(
                    text = "Wireless PC Controller",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 9.5.sp,
                        color = palette.textSecondary,
                        letterSpacing = 0.2.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        HeaderDivider(palette.divider)

        // Middle-Left: Bluetooth connection status + Laptop name
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onConnectionClick)
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("header_bluetooth_status"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = btIcon,
                contentDescription = "Bluetooth status",
                tint = if (connectionState is ConnectionState.Connected) palette.accentBright else palette.accent.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(6.dp))
            Column {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    ),
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Laptop,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = deviceLabel,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 9.5.sp,
                            color = palette.textSecondary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        HeaderDivider(palette.divider)

        // Middle-Right: Signal bars & RTT Latency
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .testTag("header_latency_indicator")
        ) {
            SignalBars(
                bars = signalQuality.bars,
                activeColor = when (signalQuality) {
                    SignalQuality.EXCELLENT, SignalQuality.GOOD -> palette.statusConnected
                    SignalQuality.FAIR -> palette.statusConnecting
                    SignalQuality.WEAK -> palette.statusDisconnected
                    SignalQuality.NONE -> palette.textSecondary.copy(alpha = 0.45f)
                },
                inactiveColor = palette.divider
            )
            Spacer(Modifier.width(7.dp))
            Column {
                Text(
                    text = latencyText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (connectionState is ConnectionState.Connected) statusColor else palette.textSecondary
                    ),
                    maxLines = 1
                )
                Text(
                    text = signalQuality.label,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 9.5.sp,
                        color = if (connectionState is ConnectionState.Connected) statusColor.copy(alpha = 0.9f) else palette.textSecondary
                    ),
                    maxLines = 1
                )
            }
        }

        HeaderDivider(palette.divider)

        // Right: Settings, Controller Config, More Options (48dp touch targets!)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            HeaderCircleButton(
                contentDescription = "Settings",
                highlighted = false,
                testTag = "header_settings_button",
                onClick = onSettingsClick
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
            HeaderCircleButton(
                contentDescription = "Controller configuration",
                highlighted = true,
                testTag = "header_config_button",
                onClick = onConfigClick
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.SportsEsports,
                        contentDescription = "Controller configuration",
                        tint = palette.accentBright,
                        modifier = Modifier.size(19.dp)
                    )
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = palette.textPrimary,
                        modifier = Modifier
                            .size(9.dp)
                            .align(Alignment.BottomEnd)
                    )
                }
            }
            HeaderCircleButton(
                contentDescription = "More options",
                highlighted = false,
                testTag = "header_more_button",
                onClick = onMoreClick
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreHoriz,
                    contentDescription = "More options",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun HeaderDivider(color: Color) {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(26.dp)
            .background(color.copy(alpha = 0.7f))
    )
}

@Composable
private fun HeaderCircleButton(
    contentDescription: String,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalBluePadPalette.current
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    if (highlighted) {
                        Brush.radialGradient(
                            colors = listOf(palette.accent.copy(alpha = 0.35f), palette.bodyDarkTop)
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(palette.bodyDarkTop.copy(alpha = 0.9f), palette.cockpitBgTop)
                        )
                    }
                )
                .border(
                    width = if (highlighted) 1.5.dp else 1.dp,
                    color = if (highlighted) palette.accentBright.copy(alpha = 0.9f) else palette.divider,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}

@Composable
private fun SignalBars(
    bars: Int,
    activeColor: Color,
    inactiveColor: Color
) {
    Canvas(modifier = Modifier.size(width = 20.dp, height = 16.dp)) {
        val barCount = 4
        val gap = size.width * 0.1f
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val hFrac = (i + 1) / barCount.toFloat()
            val barH = size.height * (0.30f + 0.70f * hFrac)
            val color = if (i < bars) activeColor else inactiveColor.copy(alpha = 0.55f)
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}
