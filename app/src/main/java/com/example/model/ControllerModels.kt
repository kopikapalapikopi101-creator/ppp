package com.example.model

import com.example.protocol.BluePadProtocol
import com.example.ui.theme.ControllerTheme

enum class ControllerMode(val label: String) {
    GAMEPAD("Gamepad Mode"),
    MOUSE("Mouse Mode"),
    KEYBOARD("Keyboard Mode")
}

enum class ResponseCurve(val label: String, val description: String) {
    LINEAR("Linear", "Direct 1:1 response"),
    PRECISION("Precision", "Finer aim near center"),
    AGGRESSIVE("Aggressive", "Faster turn ramp-up")
}

enum class LogicalButton(
    val displayName: String,
    val defaultXboxLabel: String,
    val bitFlag: Int
) {
    TRIANGLE("Triangle", "Y", BluePadProtocol.BTN_Y_TRIANGLE),
    SQUARE("Square", "X", BluePadProtocol.BTN_X_SQUARE),
    CIRCLE("Circle", "B", BluePadProtocol.BTN_B_CIRCLE),
    CROSS("Cross", "A", BluePadProtocol.BTN_A_CROSS),
    L1("L1", "LB", BluePadProtocol.BTN_L1_LB),
    R1("R1", "RB", BluePadProtocol.BTN_R1_RB),
    SELECT("Select", "Back", BluePadProtocol.BTN_SELECT_BACK),
    START("Start", "Menu", BluePadProtocol.BTN_START_MENU),
    L3("L3", "LS Click", BluePadProtocol.BTN_L3),
    R3("R3", "RS Click", BluePadProtocol.BTN_R3),
    DPAD_UP("D-Pad Up", "Up", BluePadProtocol.BTN_DPAD_UP),
    DPAD_DOWN("D-Pad Down", "Down", BluePadProtocol.BTN_DPAD_DOWN),
    DPAD_LEFT("D-Pad Left", "Left", BluePadProtocol.BTN_DPAD_LEFT),
    DPAD_RIGHT("D-Pad Right", "Right", BluePadProtocol.BTN_DPAD_RIGHT),
    BLUEPAD_CENTER("BluePad", "Quick Menu", BluePadProtocol.BTN_GUIDE_BLUEPAD),
    TOUCHPAD_CLICK("Touchpad", "Pad Click", BluePadProtocol.BTN_TOUCHPAD_CLICK);

    companion object {
        val defaultMap: Map<LogicalButton, Int> = entries.associateWith { it.bitFlag }
        val remappableOutputs: List<Pair<String, Int>> = listOf(
            "A (Cross)" to BluePadProtocol.BTN_A_CROSS,
            "B (Circle)" to BluePadProtocol.BTN_B_CIRCLE,
            "X (Square)" to BluePadProtocol.BTN_X_SQUARE,
            "Y (Triangle)" to BluePadProtocol.BTN_Y_TRIANGLE,
            "LB (L1)" to BluePadProtocol.BTN_L1_LB,
            "RB (R1)" to BluePadProtocol.BTN_R1_RB,
            "Back (Select)" to BluePadProtocol.BTN_SELECT_BACK,
            "Menu (Start)" to BluePadProtocol.BTN_START_MENU,
            "LS Click (L3)" to BluePadProtocol.BTN_L3,
            "RS Click (R3)" to BluePadProtocol.BTN_R3,
            "Guide" to BluePadProtocol.BTN_GUIDE_BLUEPAD,
            "Pad Click" to BluePadProtocol.BTN_TOUCHPAD_CLICK,
            "D-Pad Up" to BluePadProtocol.BTN_DPAD_UP,
            "D-Pad Down" to BluePadProtocol.BTN_DPAD_DOWN,
            "D-Pad Left" to BluePadProtocol.BTN_DPAD_LEFT,
            "D-Pad Right" to BluePadProtocol.BTN_DPAD_RIGHT
        )

        fun outputLabel(flag: Int): String =
            remappableOutputs.firstOrNull { it.second == flag }?.first ?: "Unmapped"
    }
}

enum class TouchpadGesture(val label: String) {
    SINGLE_TAP("Single Tap"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press"),
    TWO_FINGER_TAP("Two-Finger Tap"),
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right")
}

enum class TouchpadAction(val label: String) {
    TOUCHPAD_CLICK("Gamepad Pad Click"),
    MOUSE_LEFT_CLICK("Mouse Left Click"),
    MOUSE_RIGHT_CLICK("Mouse Right Click"),
    MOUSE_DOUBLE_CLICK("Mouse Double Click"),
    GUIDE_BUTTON("Send Guide / BluePad"),
    SELECT_BUTTON("Send Select / Back"),
    START_BUTTON("Send Start / Menu"),
    MEDIA_PLAY_PAUSE("Media / Space"),
    DISABLED("Disabled")
}

enum class CenterButtonAction(val label: String) {
    QUICK_MENU("Open Quick Menu"),
    SEND_GUIDE("Send Guide Button"),
    TOGGLE_MOUSE("Switch to Mouse Mode"),
    RELEASE_ALL("Emergency Release All")
}

data class KeyboardShortcut(
    val id: String,
    val label: String,
    val modifiers: Int,
    val hidUsageCode: Int
) {
    companion object {
        val defaults: List<KeyboardShortcut> = listOf(
            KeyboardShortcut("alt_tab", "Alt+Tab", BluePadProtocol.MOD_ALT, BluePadProtocol.Hid.TAB),
            KeyboardShortcut("task_mgr", "Ctrl+Shft+Esc", BluePadProtocol.MOD_CTRL or BluePadProtocol.MOD_SHIFT, BluePadProtocol.Hid.ESCAPE),
            KeyboardShortcut("copy", "Ctrl+C", BluePadProtocol.MOD_CTRL, BluePadProtocol.Hid.C),
            KeyboardShortcut("paste", "Ctrl+V", BluePadProtocol.MOD_CTRL, BluePadProtocol.Hid.V),
            KeyboardShortcut("win_d", "Win+D", BluePadProtocol.MOD_META, BluePadProtocol.Hid.D),
            KeyboardShortcut("screenshot", "Alt+F4", BluePadProtocol.MOD_ALT, BluePadProtocol.Hid.F4)
        )
    }
}

data class AppSettings(
    // General
    val theme: ControllerTheme = ControllerTheme.GLACIER_BLUE,
    val lockLandscape: Boolean = true,
    val fullscreenMode: Boolean = true,
    val gamepadFullscreen: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = false,
    val keepScreenAwake: Boolean = true,

    // Joystick
    val leftStickSensitivity: Float = 1.0f,
    val rightStickSensitivity: Float = 1.0f,
    val stickDeadZone: Float = 0.08f,
    val invertLeftX: Boolean = false,
    val invertLeftY: Boolean = false,
    val invertRightX: Boolean = false,
    val invertRightY: Boolean = false,
    val responseCurve: ResponseCurve = ResponseCurve.PRECISION,

    // Trigger
    val l2Sensitivity: Float = 1.0f,
    val r2Sensitivity: Float = 1.0f,
    val triggerDeadZone: Float = 0.05f,
    val triggerTapForFull: Boolean = true,

    // Button
    val buttonMapping: Map<LogicalButton, Int> = LogicalButton.defaultMap,
    val buttonScale: Float = 1.0f,
    val buttonSpacing: Float = 1.28f,
    val buttonOpacity: Float = 1.0f,
    val buttonVibration: Boolean = true,

    // Touchpad & Center
    val touchpadActions: Map<TouchpadGesture, TouchpadAction> = defaultTouchpadActions,
    val centerButtonAction: CenterButtonAction = CenterButtonAction.QUICK_MENU,

    // Mouse
    val mouseSensitivity: Float = 1.25f,
    val mouseAcceleration: Float = 1.15f,

    // Keyboard
    val customShortcuts: List<KeyboardShortcut> = KeyboardShortcut.defaults,

    // Bluetooth & Advanced
    val lastDeviceAddress: String? = null,
    val lastDeviceName: String? = null,
    val autoReconnect: Boolean = true,
    val updateRateHz: Int = 60,
    val activeProfileName: String = "Default"
) {
    companion object {
        val defaultTouchpadActions: Map<TouchpadGesture, TouchpadAction> = mapOf(
            TouchpadGesture.SINGLE_TAP to TouchpadAction.MOUSE_LEFT_CLICK,
            TouchpadGesture.DOUBLE_TAP to TouchpadAction.MOUSE_DOUBLE_CLICK,
            TouchpadGesture.LONG_PRESS to TouchpadAction.MOUSE_RIGHT_CLICK,
            TouchpadGesture.TWO_FINGER_TAP to TouchpadAction.MOUSE_RIGHT_CLICK,
            TouchpadGesture.SWIPE_UP to TouchpadAction.TOUCHPAD_CLICK,
            TouchpadGesture.SWIPE_DOWN to TouchpadAction.SELECT_BUTTON,
            TouchpadGesture.SWIPE_LEFT to TouchpadAction.START_BUTTON,
            TouchpadGesture.SWIPE_RIGHT to TouchpadAction.GUIDE_BUTTON
        )
    }
}

data class ControllerProfile(
    val name: String,
    val leftStickSensitivity: Float,
    val rightStickSensitivity: Float,
    val stickDeadZone: Float,
    val responseCurve: ResponseCurve,
    val l2Sensitivity: Float,
    val r2Sensitivity: Float,
    val triggerDeadZone: Float,
    val triggerTapForFull: Boolean,
    val buttonScale: Float,
    val buttonSpacing: Float = 1.28f,
    val buttonOpacity: Float,
    val updateRateHz: Int,
    val theme: ControllerTheme
) {
    companion object {
        val builtInPresets: List<ControllerProfile> = listOf(
            ControllerProfile(
                name = "Default",
                leftStickSensitivity = 1.0f,
                rightStickSensitivity = 1.0f,
                stickDeadZone = 0.08f,
                responseCurve = ResponseCurve.PRECISION,
                l2Sensitivity = 1.0f,
                r2Sensitivity = 1.0f,
                triggerDeadZone = 0.05f,
                triggerTapForFull = true,
                buttonScale = 1.0f,
                buttonSpacing = 1.28f,
                buttonOpacity = 1.0f,
                updateRateHz = 60,
                theme = ControllerTheme.GLACIER_BLUE
            ),
            ControllerProfile(
                name = "FPS Pro",
                leftStickSensitivity = 1.15f,
                rightStickSensitivity = 1.45f,
                stickDeadZone = 0.05f,
                responseCurve = ResponseCurve.AGGRESSIVE,
                l2Sensitivity = 1.3f,
                r2Sensitivity = 1.4f,
                triggerDeadZone = 0.02f,
                triggerTapForFull = true,
                buttonScale = 1.05f,
                buttonSpacing = 1.35f,
                buttonOpacity = 0.96f,
                updateRateHz = 120,
                theme = ControllerTheme.CRIMSON_PULSE
            ),
            ControllerProfile(
                name = "Racing",
                leftStickSensitivity = 0.9f,
                rightStickSensitivity = 0.85f,
                stickDeadZone = 0.04f,
                responseCurve = ResponseCurve.PRECISION,
                l2Sensitivity = 1.0f,
                r2Sensitivity = 1.0f,
                triggerDeadZone = 0.03f,
                triggerTapForFull = false,
                buttonScale = 0.95f,
                buttonSpacing = 1.28f,
                buttonOpacity = 0.95f,
                updateRateHz = 90,
                theme = ControllerTheme.CYBER_EMERALD
            )
        )
    }
}

data class PairedDeviceInfo(
    val name: String,
    val address: String,
    val isComputerLike: Boolean
)

enum class SignalQuality(val label: String, val bars: Int) {
    NONE("No Link", 0),
    EXCELLENT("Low Latency", 4),
    GOOD("Good Link", 3),
    FAIR("Fair Link", 2),
    WEAK("High Latency", 1)
}

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data class Connecting(val deviceName: String, val address: String) : ConnectionState
    data class Reconnecting(val deviceName: String, val address: String, val attempt: Int) : ConnectionState
    data class Connected(
        val deviceName: String,
        val address: String,
        val rttMs: Int?,
        val receiverProtocolVersion: Int?
    ) : ConnectionState {
        val signalQuality: SignalQuality
            get() = when {
                rttMs == null -> SignalQuality.GOOD
                rttMs <= 25 -> SignalQuality.EXCELLENT
                rttMs <= 55 -> SignalQuality.GOOD
                rttMs <= 100 -> SignalQuality.FAIR
                else -> SignalQuality.WEAK
            }
    }
    data class Error(val message: String, val deviceName: String? = null) : ConnectionState
}

data class DiagnosticEvent(
    val timestampLabel: String,
    val message: String,
    val isError: Boolean = false
)

data class DiagnosticsSnapshot(
    val txPackets: Long = 0L,
    val rxPackets: Long = 0L,
    val txRateHz: Int = 0,
    val reconnectCount: Int = 0,
    val lastError: String? = null,
    val lastRttMs: Int? = null,
    val remoteVersion: Int? = null,
    val events: List<DiagnosticEvent> = emptyList()
)

data class GamepadLiveState(
    val leftStickRawX: Float = 0f,
    val leftStickRawY: Float = 0f,
    val rightStickRawX: Float = 0f,
    val rightStickRawY: Float = 0f,
    val l2Raw: Float = 0f,
    val r2Raw: Float = 0f,
    val l2Processed: Float = 0f,
    val r2Processed: Float = 0f,
    val pressedButtons: Set<LogicalButton> = emptySet(),
    val activeModifiers: Int = 0,
    val activeHidKeys: Set<Int> = emptySet(),
    val lastTouchGestureLabel: String = "Ready",
    val lastSentSummary: String = "Idle"
)
