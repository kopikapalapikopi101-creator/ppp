package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ConnectionState
import com.example.model.ControllerMode
import com.example.ui.components.BottomModeDock
import com.example.ui.components.TopHeaderBar
import com.example.ui.screens.BluetoothPickerDialog
import com.example.ui.screens.ConfigMonitorDialog
import com.example.ui.screens.GamepadScreen
import com.example.ui.screens.KeyboardModeScreen
import com.example.ui.screens.MouseModeScreen
import com.example.ui.screens.QuickMenuDialog
import com.example.ui.screens.SettingsOverlay
import com.example.ui.theme.BluePadTheme
import com.example.ui.theme.LocalBluePadPalette
import com.example.viewmodel.ControllerViewModel
import com.example.viewmodel.SettingsTab

class MainActivity : ComponentActivity() {

    private val viewModel: ControllerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.settings.keepScreenAwake) {
                if (uiState.settings.keepScreenAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(uiState.settings.lockLandscape) {
                requestedOrientation = if (uiState.settings.lockLandscape) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            val inGamepadFullscreen =
                uiState.mode == ControllerMode.GAMEPAD && uiState.settings.gamepadFullscreen
            val shouldHideSystemBars = uiState.settings.fullscreenMode || inGamepadFullscreen

            LaunchedEffect(shouldHideSystemBars) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (shouldHideSystemBars) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.scanPairedDevices()
            }

            BluePadTheme(controllerTheme = uiState.settings.theme) {
                BluePadRoot(
                    viewModel = viewModel,
                    onRequestBluetoothPermissions = {
                        val perms = viewModel.bluetoothManager.requiredPermissions()
                        if (perms.isNotEmpty()) {
                            permissionLauncher.launch(perms)
                        } else {
                            viewModel.scanPairedDevices()
                        }
                    }
                )
            }
        }
    }

    override fun onPause() {
        // Safety rule: release all held buttons/keys/triggers when app leaves foreground
        viewModel.releaseAllInputs(sendFrame = true)
        super.onPause()
    }
}

@Composable
private fun BluePadRoot(
    viewModel: ControllerViewModel,
    onRequestBluetoothPermissions: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalBluePadPalette.current
    val isConnected = uiState.connectionState is ConnectionState.Connected
    val isActiveLink = uiState.connectionState is ConnectionState.Connected ||
        uiState.connectionState is ConnectionState.Connecting ||
        uiState.connectionState is ConnectionState.Reconnecting
    val inGamepadFullscreen =
        uiState.mode == ControllerMode.GAMEPAD && uiState.settings.gamepadFullscreen

    BackHandler(enabled = inGamepadFullscreen && !uiState.showSettings && !uiState.showQuickMenu && !uiState.showConfigOverlay && !uiState.showBluetoothPicker) {
        viewModel.setGamepadFullscreen(false)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.cockpitBgTop)
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Status Header (hidden in dedicated Gamepad Fullscreen mode)
            if (!inGamepadFullscreen) {
                TopHeaderBar(
                    connectionState = uiState.connectionState,
                    onConnectionClick = { viewModel.openBluetoothPicker() },
                    onSettingsClick = { viewModel.openSettings(SettingsTab.GENERAL) },
                    onConfigClick = { viewModel.openConfigOverlay() },
                    onMoreClick = { viewModel.openQuickMenu() }
                )
            }

            // Main Interactive Deck (Gamepad / Mouse / Keyboard)
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = uiState.mode,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(130)) },
                    label = "mode_switch"
                ) { mode ->
                    when (mode) {
                        ControllerMode.GAMEPAD -> GamepadScreen(
                            isConnected = isConnected,
                            settings = uiState.settings,
                            liveInput = uiState.liveInput,
                            isFullscreen = inGamepadFullscreen,
                            onEnterFullscreen = { viewModel.setGamepadFullscreen(true) },
                            onExitFullscreen = { viewModel.setGamepadFullscreen(false) },
                            onLeftStickChange = viewModel::setLeftStick,
                            onRightStickChange = viewModel::setRightStick,
                            onL2Change = viewModel::setL2,
                            onR2Change = viewModel::setR2,
                            onButtonState = viewModel::setButtonPressed,
                            onCenterButtonClick = viewModel::onCenterButtonPressed,
                            onTouchpadMove = viewModel::onTouchpadMove,
                            onTouchpadGesture = viewModel::onTouchpadGesture
                        )

                        ControllerMode.MOUSE -> MouseModeScreen(
                            settings = uiState.settings,
                            onMouseMove = viewModel::onMouseMove,
                            onMouseScroll = viewModel::onMouseScroll,
                            onMouseButton = viewModel::setMouseButton,
                            onMouseDoubleClick = { viewModel.pulseMouseButton(com.example.protocol.BluePadProtocol.MOUSE_DOUBLE_CLICK_PULSE) },
                            onSensitivityChange = { v -> viewModel.updateSettings { it.copy(mouseSensitivity = v) } },
                            onAccelerationChange = { v -> viewModel.updateSettings { it.copy(mouseAcceleration = v) } }
                        )

                        ControllerMode.KEYBOARD -> KeyboardModeScreen(
                            activeModifiers = uiState.liveInput.activeModifiers,
                            shortcuts = uiState.settings.customShortcuts,
                            onToggleModifier = viewModel::toggleModifier,
                            onKeyChange = viewModel::setHidKey,
                            onTriggerShortcut = viewModel::sendShortcut,
                            onAddShortcut = viewModel::addShortcut,
                            onRemoveShortcut = viewModel::removeShortcut,
                            onReleaseAll = { viewModel.releaseAllInputs(sendFrame = true) }
                        )
                    }
                }
            }

            // Bottom Mode Navigation Dock (hidden in dedicated Gamepad Fullscreen mode)
            if (!inGamepadFullscreen) {
                BottomModeDock(
                    selectedMode = uiState.mode,
                    connectionState = uiState.connectionState,
                    onSelectMode = viewModel::setMode,
                    onConnectOrDisconnect = {
                        if (isActiveLink) {
                            viewModel.disconnectBluetooth()
                        } else {
                            viewModel.openBluetoothPicker()
                        }
                    }
                )
            }
        }

        // Transient status toast banner
        AnimatedVisibility(
            visible = uiState.statusBanner != null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
        ) {
            uiState.statusBanner?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.bodyDarkTop.copy(alpha = 0.96f))
                        .border(1.dp, palette.accentBright, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(msg, style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }

        // Overlays & Dialogs
        if (uiState.showSettings) {
            SettingsOverlay(
                selectedTab = uiState.settingsTab,
                settings = uiState.settings,
                profiles = uiState.profiles,
                connectionState = uiState.connectionState,
                pairedDevices = uiState.pairedDevices,
                diagnostics = uiState.diagnostics,
                bluetoothEnabled = uiState.bluetoothEnabled,
                bluetoothSupported = uiState.bluetoothSupported,
                hasBluetoothPermission = uiState.hasBluetoothPermission,
                onSelectTab = viewModel::selectSettingsTab,
                onUpdateSettings = viewModel::updateSettings,
                onResetButtonMapping = viewModel::resetButtonMapping,
                onRequestBluetoothPermission = onRequestBluetoothPermissions,
                onScanPairedDevices = viewModel::scanPairedDevices,
                onConnectDevice = viewModel::connectToDevice,
                onReconnectLast = viewModel::reconnectLastDevice,
                onDisconnect = viewModel::disconnectBluetooth,
                onClearDiagnostics = viewModel::clearDiagnostics,
                onApplyProfile = viewModel::applyProfile,
                onSaveProfile = viewModel::saveCustomProfile,
                onDeleteProfile = viewModel::deleteProfile,
                onRestoreDefaults = viewModel::restoreDefaultConfiguration,
                onClose = viewModel::closeSettings
            )
        }

        if (uiState.showQuickMenu) {
            QuickMenuDialog(
                connectionState = uiState.connectionState,
                profiles = uiState.profiles,
                activeProfileName = uiState.settings.activeProfileName,
                onApplyProfile = viewModel::applyProfile,
                onReleaseAll = { viewModel.releaseAllInputs(sendFrame = true) },
                onOpenBluetooth = { viewModel.openBluetoothPicker() },
                onOpenSettings = { viewModel.openSettings(SettingsTab.GENERAL) },
                onDisconnect = viewModel::disconnectBluetooth,
                onDismiss = viewModel::closeQuickMenu
            )
        }

        if (uiState.showConfigOverlay) {
            ConfigMonitorDialog(
                settings = uiState.settings,
                liveInput = uiState.liveInput,
                onOpenButtonMapping = { viewModel.openSettings(SettingsTab.BUTTON) },
                onOpenJoystickTuning = { viewModel.openSettings(SettingsTab.JOYSTICK) },
                onDismiss = viewModel::closeConfigOverlay
            )
        }

        if (uiState.showBluetoothPicker) {
            BluetoothPickerDialog(
                pairedDevices = uiState.pairedDevices,
                bluetoothSupported = uiState.bluetoothSupported,
                bluetoothEnabled = uiState.bluetoothEnabled,
                hasPermission = uiState.hasBluetoothPermission,
                onRequestPermission = onRequestBluetoothPermissions,
                onScan = viewModel::scanPairedDevices,
                onSelectDevice = viewModel::connectToDevice,
                onDismiss = viewModel::closeBluetoothPicker
            )
        }
    }
}
