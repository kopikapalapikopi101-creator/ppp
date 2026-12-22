package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.model.ConnectionState
import com.example.model.ControllerProfile
import com.example.model.GamepadLiveState
import com.example.model.PairedDeviceInfo
import com.example.protocol.BluePadProtocol
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBluePadPalette

@Composable
fun QuickMenuDialog(
    connectionState: ConnectionState,
    profiles: List<ControllerProfile>,
    activeProfileName: String,
    onApplyProfile: (ControllerProfile) -> Unit,
    onReleaseAll: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onOpenSettings: () -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBluePadPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cockpitBgBottom,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("BluePad Quick Menu", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = palette.textSecondary)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Switch Profile", style = MaterialTheme.typography.labelMedium, color = palette.accentBright)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    profiles.take(3).forEach { profile ->
                        val active = profile.name == activeProfileName
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) palette.accent.copy(alpha = 0.28f) else palette.bodyDarkTop)
                                .border(1.dp, if (active) palette.accentBright else palette.divider, RoundedCornerShape(10.dp))
                                .clickable {
                                    onApplyProfile(profile)
                                    onDismiss()
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(profile.name, style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onReleaseAll(); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Release All", fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Settings", fontSize = 11.sp)
                    }
                }
                if (connectionState is ConnectionState.Connected) {
                    Button(onClick = { onDisconnect(); onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Disconnect Laptop")
                    }
                } else {
                    Button(onClick = onOpenBluetooth, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pair / Connect PC")
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun ConfigMonitorDialog(
    settings: AppSettings,
    liveInput: GamepadLiveState,
    onOpenButtonMapping: () -> Unit,
    onOpenJoystickTuning: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBluePadPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cockpitBgBottom,
        title = { Text("Controller Live Telemetry", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Profile: ${settings.activeProfileName} • Rate: ${settings.updateRateHz} Hz • Curve: ${settings.responseCurve.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentBright
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TelemetryBox(
                        "LEFT STICK",
                        "X:${String.format("%.2f", liveInput.leftStickRawX)}\nY:${String.format("%.2f", liveInput.leftStickRawY)}",
                        Modifier.weight(1f)
                    )
                    TelemetryBox(
                        "RIGHT STICK",
                        "X:${String.format("%.2f", liveInput.rightStickRawX)}\nY:${String.format("%.2f", liveInput.rightStickRawY)}",
                        Modifier.weight(1f)
                    )
                    TelemetryBox(
                        "TRIGGERS",
                        "L2:${(liveInput.l2Processed * 100).toInt()}%\nR2:${(liveInput.r2Processed * 100).toInt()}%",
                        Modifier.weight(1f)
                    )
                }
                Text(
                    "Last Action: ${liveInput.lastSentSummary}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = palette.textSecondary)
                )
                Text(
                    "Binary Protocol v1 • UUID: ${BluePadProtocol.SERVICE_UUID_STRING}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = palette.textSecondary)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onOpenButtonMapping) { Text("Remap Buttons") }
        },
        confirmButton = {
            TextButton(onClick = onOpenJoystickTuning) { Text("Tune Sticks") }
        }
    )
}

@Composable
private fun TelemetryBox(title: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalBluePadPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.bodyDarkTop)
            .border(1.dp, palette.divider, RoundedCornerShape(10.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, color = palette.textSecondary))
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = palette.accentBright))
    }
}

@Composable
fun BluetoothPickerDialog(
    pairedDevices: List<PairedDeviceInfo>,
    bluetoothSupported: Boolean,
    bluetoothEnabled: Boolean,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onScan: () -> Unit,
    onSelectDevice: (PairedDeviceInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalBluePadPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cockpitBgBottom,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bluetooth, contentDescription = null, tint = palette.accentBright)
                Spacer(Modifier.width(8.dp))
                Text("Select Windows Laptop", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "BluePad uses Bluetooth Classic RFCOMM. Pair your Windows PC first in Android Bluetooth settings, then start BluePad Receiver on your PC.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                when {
                    !bluetoothSupported -> Text("Bluetooth hardware is not available on this device.", color = palette.statusConnecting, style = MaterialTheme.typography.bodyMedium)
                    !hasPermission -> Button(onClick = onRequestPermission, modifier = Modifier.testTag("picker_grant_bt_btn")) {
                        Text("Allow Bluetooth Access")
                    }
                    !bluetoothEnabled -> Text("Please turn on Bluetooth to list paired PCs.", color = palette.statusConnecting, style = MaterialTheme.typography.bodyMedium)
                    pairedDevices.isEmpty() -> {
                        Text("No paired devices found yet.", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = onScan) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Refresh Paired Devices")
                        }
                    }
                    else -> {
                        pairedDevices.forEach { dev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.bodyDarkTop)
                                    .border(1.dp, if (dev.isComputerLike) palette.accent else palette.divider, RoundedCornerShape(12.dp))
                                    .clickable { onSelectDevice(dev) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Laptop, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(dev.name, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                                    Text(dev.address, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (hasPermission && bluetoothEnabled && pairedDevices.isNotEmpty()) {
                TextButton(onClick = onScan) { Text("Refresh") }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
