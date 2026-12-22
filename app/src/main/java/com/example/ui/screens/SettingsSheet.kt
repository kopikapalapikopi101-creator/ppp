package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.model.CenterButtonAction
import com.example.model.ConnectionState
import com.example.model.ControllerProfile
import com.example.model.DiagnosticsSnapshot
import com.example.model.LogicalButton
import com.example.model.PairedDeviceInfo
import com.example.model.ResponseCurve
import com.example.model.TouchpadAction
import com.example.model.TouchpadGesture
import com.example.protocol.BluePadProtocol
import com.example.ui.theme.ControllerTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBluePadPalette
import com.example.ui.theme.paletteForTheme
import com.example.viewmodel.SettingsTab

@Composable
fun SettingsOverlay(
    selectedTab: SettingsTab,
    settings: AppSettings,
    profiles: List<ControllerProfile>,
    connectionState: ConnectionState,
    pairedDevices: List<PairedDeviceInfo>,
    diagnostics: DiagnosticsSnapshot,
    bluetoothEnabled: Boolean,
    bluetoothSupported: Boolean,
    hasBluetoothPermission: Boolean,
    onSelectTab: (SettingsTab) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetButtonMapping: () -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onScanPairedDevices: () -> Unit,
    onConnectDevice: (PairedDeviceInfo) -> Unit,
    onReconnectLast: () -> Unit,
    onDisconnect: () -> Unit,
    onClearDiagnostics: () -> Unit,
    onApplyProfile: (ControllerProfile) -> Unit,
    onSaveProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LocalBluePadPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .safeDrawingPadding()
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(palette.cockpitBgBottom)
                .border(1.2.dp, palette.divider, RoundedCornerShape(22.dp))
        ) {
            // Left vertical navigation rail
            Column(
                modifier = Modifier
                    .width(172.dp)
                    .fillMaxHeight()
                    .background(palette.cockpitBgTop)
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = null, tint = palette.accentBright, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Settings", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                HorizontalDivider(color = palette.divider.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 4.dp))

                SettingsTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        SettingsTab.GENERAL -> Icons.Filled.Palette
                        SettingsTab.JOYSTICK -> Icons.Filled.SportsEsports
                        SettingsTab.TRIGGER -> Icons.Filled.Speed
                        SettingsTab.BUTTON -> Icons.Filled.Gamepad
                        SettingsTab.BLUETOOTH -> Icons.Filled.Bluetooth
                        SettingsTab.ADVANCED -> Icons.Filled.Memory
                    }
                    SettingsRailItem(
                        label = tab.label,
                        icon = icon,
                        selected = selectedTab == tab,
                        testTag = "settings_tab_${tab.name.lowercase()}",
                        onClick = { onSelectTab(tab) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(palette.divider.copy(alpha = 0.7f))
            )

            // Right Content Panel
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedTab.label} Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("settings_close_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close settings", tint = palette.textPrimary)
                    }
                }
                HorizontalDivider(color = palette.divider.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 6.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedTab) {
                        SettingsTab.GENERAL -> GeneralSettingsContent(settings, onUpdateSettings)
                        SettingsTab.JOYSTICK -> JoystickSettingsContent(settings, onUpdateSettings)
                        SettingsTab.TRIGGER -> TriggerSettingsContent(settings, onUpdateSettings)
                        SettingsTab.BUTTON -> ButtonSettingsContent(settings, onUpdateSettings, onResetButtonMapping)
                        SettingsTab.BLUETOOTH -> BluetoothSettingsContent(
                            settings = settings,
                            connectionState = connectionState,
                            pairedDevices = pairedDevices,
                            diagnostics = diagnostics,
                            bluetoothEnabled = bluetoothEnabled,
                            bluetoothSupported = bluetoothSupported,
                            hasPermission = hasBluetoothPermission,
                            onUpdateSettings = onUpdateSettings,
                            onRequestPermission = onRequestBluetoothPermission,
                            onScan = onScanPairedDevices,
                            onConnect = onConnectDevice,
                            onReconnectLast = onReconnectLast,
                            onDisconnect = onDisconnect,
                            onClearDiagnostics = onClearDiagnostics
                        )
                        SettingsTab.ADVANCED -> AdvancedSettingsContent(
                            settings = settings,
                            profiles = profiles,
                            onUpdateSettings = onUpdateSettings,
                            onApplyProfile = onApplyProfile,
                            onSaveProfile = onSaveProfile,
                            onDeleteProfile = onDeleteProfile,
                            onRestoreDefaults = onRestoreDefaults
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsRailItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalBluePadPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.24f) else Color.Transparent)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) palette.accentBright.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.accentBright else palette.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(9.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                color = if (selected) Color.White else palette.textSecondary
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun GeneralSettingsContent(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalBluePadPalette.current

    Text("Controller Shell Theme", style = MaterialTheme.typography.titleSmall, color = palette.accentBright)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ControllerTheme.entries.forEach { theme ->
            val p = paletteForTheme(theme)
            val selected = settings.theme == theme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) palette.accent.copy(alpha = 0.2f) else palette.bodyDarkTop)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) p.accentBright else palette.divider,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onUpdateSettings { it.copy(theme = theme) } }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("theme_option_${theme.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(p.shellLight)
                            .border(3.dp, p.accent, CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(theme.displayName, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        Text(theme.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                }
                if (selected) {
                    Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = p.accentBright)
                }
            }
        }
    }

    HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))
    SettingToggleRow("Lock Landscape Orientation", "Keep controller horizontal while playing", settings.lockLandscape) { v ->
        onUpdateSettings { it.copy(lockLandscape = v) }
    }
    SettingToggleRow("Fullscreen Immersive Mode", "Hide Android status and navigation bars", settings.fullscreenMode) { v ->
        onUpdateSettings { it.copy(fullscreenMode = v) }
    }
    SettingToggleRow("Vibration Feedback", "Haptic response on controls and actions", settings.vibrationEnabled) { v ->
        onUpdateSettings { it.copy(vibrationEnabled = v) }
    }
    SettingToggleRow("Sound Effects", "Subtle synthesized mechanical click ticks", settings.soundEffectsEnabled) { v ->
        onUpdateSettings { it.copy(soundEffectsEnabled = v) }
    }
    SettingToggleRow("Keep Screen Awake", "Prevent display timeout during gaming sessions", settings.keepScreenAwake) { v ->
        onUpdateSettings { it.copy(keepScreenAwake = v) }
    }
}

@Composable
private fun JoystickSettingsContent(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    val palette = LocalBluePadPalette.current
    SettingSliderRow("Left Joystick Sensitivity", settings.leftStickSensitivity, 0.4f..2.0f, { String.format("%.2fx", it) }) { v ->
        onUpdateSettings { it.copy(leftStickSensitivity = v) }
    }
    SettingSliderRow("Right Joystick Sensitivity", settings.rightStickSensitivity, 0.4f..2.0f, { String.format("%.2fx", it) }) { v ->
        onUpdateSettings { it.copy(rightStickSensitivity = v) }
    }
    SettingSliderRow("Center Dead Zone", settings.stickDeadZone, 0.0f..0.35f, { "${(it * 100).toInt()}%" }) { v ->
        onUpdateSettings { it.copy(stickDeadZone = v) }
    }

    Text("Response Curve", style = MaterialTheme.typography.titleSmall, color = palette.accentBright)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ResponseCurve.entries.forEach { curve ->
            val selected = settings.responseCurve == curve
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) palette.accent.copy(alpha = 0.25f) else palette.bodyDarkTop)
                    .border(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) palette.accentBright else palette.divider,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onUpdateSettings { it.copy(responseCurve = curve) } }
                    .padding(10.dp)
                    .testTag("curve_${curve.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(curve.label, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    Text(curve.description, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, fontSize = 9.5.sp)
                }
            }
        }
    }

    HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))
    SettingToggleRow("Invert Left Stick X Axis", "Swap left/right movement", settings.invertLeftX) { v ->
        onUpdateSettings { it.copy(invertLeftX = v) }
    }
    SettingToggleRow("Invert Left Stick Y Axis", "Swap up/down movement", settings.invertLeftY) { v ->
        onUpdateSettings { it.copy(invertLeftY = v) }
    }
    SettingToggleRow("Invert Right Stick X Axis", "Swap horizontal camera look", settings.invertRightX) { v ->
        onUpdateSettings { it.copy(invertRightX = v) }
    }
    SettingToggleRow("Invert Right Stick Y Axis", "Flight-stick style vertical camera", settings.invertRightY) { v ->
        onUpdateSettings { it.copy(invertRightY = v) }
    }
}

@Composable
private fun TriggerSettingsContent(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    SettingSliderRow("L2 Sensitivity", settings.l2Sensitivity, 0.4f..2.0f, { String.format("%.2fx", it) }) { v ->
        onUpdateSettings { it.copy(l2Sensitivity = v) }
    }
    SettingSliderRow("R2 Sensitivity", settings.r2Sensitivity, 0.4f..2.0f, { String.format("%.2fx", it) }) { v ->
        onUpdateSettings { it.copy(r2Sensitivity = v) }
    }
    SettingSliderRow("Trigger Dead Zone", settings.triggerDeadZone, 0.0f..0.30f, { "${(it * 100).toInt()}%" }) { v ->
        onUpdateSettings { it.copy(triggerDeadZone = v) }
    }
    SettingToggleRow(
        "Tap-for-100% Trigger Option",
        "Stationary tap fires full pressure; sliding smoothly adjusts 0–100%",
        settings.triggerTapForFull
    ) { v ->
        onUpdateSettings { it.copy(triggerTapForFull = v) }
    }
}

@Composable
private fun ButtonSettingsContent(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onResetButtonMapping: () -> Unit
) {
    val palette = LocalBluePadPalette.current
    SettingSliderRow("Button Size Scale", settings.buttonScale, 0.80f..1.25f, { "${(it * 100).toInt()}%" }) { v ->
        onUpdateSettings { it.copy(buttonScale = v) }
    }
    SettingSliderRow("Action Button Spacing", settings.buttonSpacing, 0.85f..1.65f, { String.format("%.2fx", it) }) { v ->
        onUpdateSettings { it.copy(buttonSpacing = v) }
    }
    SettingSliderRow("Button Opacity", settings.buttonOpacity, 0.55f..1.0f, { "${(it * 100).toInt()}%" }) { v ->
        onUpdateSettings { it.copy(buttonOpacity = v) }
    }
    SettingToggleRow("Button Vibration", "Pulse haptics when pressing buttons & triggers", settings.buttonVibration) { v ->
        onUpdateSettings { it.copy(buttonVibration = v) }
    }

    // Center BluePad button action selector
    var centerMenuExpanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bodyDarkTop)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Central BluePad Button", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Text("Action performed when tapping center logo button", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Box {
            OutlinedButton(onClick = { centerMenuExpanded = true }) {
                Text(settings.centerButtonAction.label, fontSize = 11.sp)
            }
            DropdownMenu(expanded = centerMenuExpanded, onDismissRequest = { centerMenuExpanded = false }) {
                CenterButtonAction.entries.forEach { act ->
                    DropdownMenuItem(
                        text = { Text(act.label) },
                        onClick = {
                            onUpdateSettings { it.copy(centerButtonAction = act) }
                            centerMenuExpanded = false
                        }
                    )
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Xbox-Compatible Button Mapping", style = MaterialTheme.typography.titleSmall, color = palette.accentBright)
        OutlinedButton(
            onClick = onResetButtonMapping,
            modifier = Modifier.testTag("reset_button_mapping")
        ) {
            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Reset Defaults", fontSize = 11.sp)
        }
    }

    val remappable = listOf(
        LogicalButton.TRIANGLE, LogicalButton.SQUARE, LogicalButton.CIRCLE, LogicalButton.CROSS,
        LogicalButton.L1, LogicalButton.R1, LogicalButton.SELECT, LogicalButton.START
    )
    remappable.forEach { btn ->
        var expanded by remember { mutableStateOf(false) }
        val currentFlag = settings.buttonMapping[btn] ?: btn.bitFlag
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.bodyDarkTop)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(btn.displayName, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Box {
                OutlinedButton(onClick = { expanded = true }) {
                    Text(LogicalButton.outputLabel(currentFlag), fontSize = 11.sp, fontFamily = JetBrainsMonoFontFamily)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    LogicalButton.remappableOutputs.forEach { (outLabel, flag) ->
                        DropdownMenuItem(
                            text = { Text(outLabel) },
                            onClick = {
                                onUpdateSettings { s ->
                                    s.copy(buttonMapping = s.buttonMapping + (btn to flag))
                                }
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }

    HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))
    Text("Touchpad Gesture Actions", style = MaterialTheme.typography.titleSmall, color = palette.accentBright)
    TouchpadGesture.entries.forEach { gesture ->
        var expanded by remember { mutableStateOf(false) }
        val currentAction = settings.touchpadActions[gesture] ?: TouchpadAction.DISABLED
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.bodyDarkTop)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(gesture.label, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Box {
                OutlinedButton(onClick = { expanded = true }) {
                    Text(currentAction.label, fontSize = 11.sp)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    TouchpadAction.entries.forEach { act ->
                        DropdownMenuItem(
                            text = { Text(act.label) },
                            onClick = {
                                onUpdateSettings { s ->
                                    s.copy(touchpadActions = s.touchpadActions + (gesture to act))
                                }
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BluetoothSettingsContent(
    settings: AppSettings,
    connectionState: ConnectionState,
    pairedDevices: List<PairedDeviceInfo>,
    diagnostics: DiagnosticsSnapshot,
    bluetoothEnabled: Boolean,
    bluetoothSupported: Boolean,
    hasPermission: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRequestPermission: () -> Unit,
    onScan: () -> Unit,
    onConnect: (PairedDeviceInfo) -> Unit,
    onReconnectLast: () -> Unit,
    onDisconnect: () -> Unit,
    onClearDiagnostics: () -> Unit
) {
    val palette = LocalBluePadPalette.current
    val isConnected = connectionState is ConnectionState.Connected

    // Status Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.bodyDarkTop)
            .border(1.dp, palette.divider, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val statusSummary = when (connectionState) {
            is ConnectionState.Connected -> "Connected to ${connectionState.deviceName} (${connectionState.rttMs?.let { "${it} ms" } ?: "awaiting pong"})"
            is ConnectionState.Connecting -> "Connecting to ${connectionState.deviceName}..."
            is ConnectionState.Reconnecting -> "Reconnecting to ${connectionState.deviceName} (attempt ${connectionState.attempt})..."
            is ConnectionState.Error -> "Error: ${connectionState.message}"
            ConnectionState.Disconnected -> "Disconnected — Ready for RFCOMM link"
        }
        Text(statusSummary, style = MaterialTheme.typography.titleSmall, color = if (isConnected) palette.statusConnected else palette.textPrimary)
        Text(
            text = "RFCOMM UUID: ${BluePadProtocol.SERVICE_UUID_STRING}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, color = palette.accentBright, fontSize = 10.sp)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!hasPermission) {
                Button(onClick = onRequestPermission, modifier = Modifier.testTag("bt_request_permission")) {
                    Text("Grant BT Permission", fontSize = 11.5.sp)
                }
            } else {
                Button(onClick = onScan, modifier = Modifier.testTag("bt_scan_devices")) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan Paired", fontSize = 11.5.sp)
                }
            }
            if (isConnected) {
                OutlinedButton(
                    onClick = onDisconnect,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.statusDisconnected),
                    modifier = Modifier.testTag("bt_disconnect")
                ) {
                    Text("Disconnect", fontSize = 11.5.sp)
                }
            } else if (settings.lastDeviceAddress != null) {
                OutlinedButton(onClick = onReconnectLast, modifier = Modifier.testTag("bt_reconnect")) {
                    Text("Reconnect ${settings.lastDeviceName ?: "Last"}", fontSize = 11.5.sp)
                }
            }
        }
    }

    SettingToggleRow("Auto-Reconnect", "Retry RFCOMM socket up to 3 times if link fails", settings.autoReconnect) { v ->
        onUpdateSettings { it.copy(autoReconnect = v) }
    }

    // Paired Devices List
    Text("Paired Bluetooth Devices", style = MaterialTheme.typography.titleSmall, color = palette.accentBright)
    when {
        !bluetoothSupported -> Text("This device/emulator does not report Bluetooth hardware.", style = MaterialTheme.typography.bodySmall, color = palette.statusConnecting)
        !hasPermission -> Text("Grant Bluetooth Connect permission to list your paired Windows laptops.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        !bluetoothEnabled -> Text("Bluetooth is currently turned off in Android system settings.", style = MaterialTheme.typography.bodySmall, color = palette.statusConnecting)
        pairedDevices.isEmpty() -> Text("No paired devices found. Pair your Windows PC in Android Bluetooth Settings, then tap Scan Paired.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        else -> {
            pairedDevices.forEach { dev ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.bodyDarkTop)
                        .border(1.dp, if (dev.isComputerLike) palette.accent.copy(alpha = 0.6f) else palette.divider, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(dev.name, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        Text(
                            "${dev.address}${if (dev.isComputerLike) " • PC / Laptop" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                    Button(onClick = { onConnect(dev) }) {
                        Text("Connect", fontSize = 11.sp)
                    }
                }
            }
        }
    }

    // Connection Diagnostics
    HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Connection Diagnostics", style = MaterialTheme.typography.titleSmall, color = palette.accentBright)
        OutlinedButton(onClick = onClearDiagnostics) { Text("Clear Log", fontSize = 11.sp) }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DiagnosticChip("TX PKTS", diagnostics.txPackets.toString(), Modifier.weight(1f))
        DiagnosticChip("RX PKTS", diagnostics.rxPackets.toString(), Modifier.weight(1f))
        DiagnosticChip("RATE", "${diagnostics.txRateHz} Hz", Modifier.weight(1f))
        DiagnosticChip("RTT", diagnostics.lastRttMs?.let { "${it} ms" } ?: "--", Modifier.weight(1f))
    }
    if (diagnostics.events.isNotEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.cockpitBgTop)
                .border(1.dp, palette.divider, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            diagnostics.events.take(10).forEach { ev ->
                Text(
                    text = "[${ev.timestampLabel}] ${ev.message}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        color = if (ev.isError) palette.statusDisconnected else palette.textSecondary
                    )
                )
            }
        }
    }
}

@Composable
private fun DiagnosticChip(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalBluePadPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.bodyDarkTop)
            .border(1.dp, palette.divider, RoundedCornerShape(10.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, color = palette.textSecondary))
        Text(value, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily, color = palette.accentBright))
    }
}

@Composable
private fun AdvancedSettingsContent(
    settings: AppSettings,
    profiles: List<ControllerProfile>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onApplyProfile: (ControllerProfile) -> Unit,
    onSaveProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onRestoreDefaults: () -> Unit
) {
    val palette = LocalBluePadPalette.current
    var newProfileName by remember { mutableStateOf("") }

    Text("Input Update Rate", style = MaterialTheme.typography.titleSmall, color = palette.accentBright)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(30, 60, 90, 120).forEach { hz ->
            val selected = settings.updateRateHz == hz
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) palette.accent.copy(alpha = 0.25f) else palette.bodyDarkTop)
                    .border(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) palette.accentBright else palette.divider,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { onUpdateSettings { it.copy(updateRateHz = hz) } }
                    .testTag("hz_$hz"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$hz Hz",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (selected) Color.White else palette.textSecondary
                    )
                )
            }
        }
    }

    HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))
    Text("Controller Profiles & Custom Layouts", style = MaterialTheme.typography.titleSmall, color = palette.accentBright)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = newProfileName,
            onValueChange = { newProfileName = it },
            placeholder = { Text("Save current as profile name...") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = {
                if (newProfileName.isNotBlank()) {
                    onSaveProfile(newProfileName)
                    newProfileName = ""
                }
            },
            modifier = Modifier.testTag("save_profile_button")
        ) {
            Text("Save")
        }
    }

    profiles.forEach { profile ->
        val isActive = settings.activeProfileName == profile.name
        val isBuiltIn = ControllerProfile.builtInPresets.any { it.name == profile.name }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isActive) palette.accent.copy(alpha = 0.2f) else palette.bodyDarkTop)
                .border(1.dp, if (isActive) palette.accentBright else palette.divider, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(profile.name, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Text(
                    "${profile.updateRateHz} Hz • ${profile.responseCurve.label} • DZ ${(profile.stickDeadZone * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { onApplyProfile(profile) }) {
                    Text(if (isActive) "Active" else "Load", fontSize = 11.sp)
                }
                if (!isBuiltIn) {
                    IconButton(onClick = { onDeleteProfile(profile.name) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete profile", tint = palette.statusDisconnected)
                    }
                }
            }
        }
    }

    HorizontalDivider(color = palette.divider.copy(alpha = 0.5f))
    OutlinedButton(
        onClick = onRestoreDefaults,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.statusDisconnected),
        modifier = Modifier.testTag("restore_defaults_button")
    ) {
        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Restore Factory Default Configuration")
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalBluePadPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bodyDarkTop)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.accent,
                uncheckedTrackColor = palette.cockpitBgTop
            )
        )
    }
}

@Composable
private fun SettingSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    formatter: (Float) -> String,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalBluePadPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bodyDarkTop)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            Text(
                formatter(value),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = palette.accentBright
                )
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentBright,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.divider
            )
        )
    }
}
