package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bluetooth.BluetoothControllerManager
import com.example.data.SettingsRepository
import com.example.feedback.FeedbackEngine
import com.example.model.AppSettings
import com.example.model.CenterButtonAction
import com.example.model.ConnectionState
import com.example.model.ControllerMode
import com.example.model.ControllerProfile
import com.example.model.DiagnosticsSnapshot
import com.example.model.GamepadLiveState
import com.example.model.InputMath
import com.example.model.KeyboardShortcut
import com.example.model.LogicalButton
import com.example.model.PairedDeviceInfo
import com.example.model.TouchpadAction
import com.example.model.TouchpadGesture
import com.example.protocol.BluePadProtocol
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class SettingsTab(val label: String) {
    GENERAL("General"),
    JOYSTICK("Joystick"),
    TRIGGER("Trigger"),
    BUTTON("Button"),
    BLUETOOTH("Bluetooth"),
    ADVANCED("Advanced")
}

data class ControllerUiState(
    val mode: ControllerMode = ControllerMode.GAMEPAD,
    val settings: AppSettings = AppSettings(),
    val profiles: List<ControllerProfile> = ControllerProfile.builtInPresets,
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val pairedDevices: List<PairedDeviceInfo> = emptyList(),
    val diagnostics: DiagnosticsSnapshot = DiagnosticsSnapshot(),
    val liveInput: GamepadLiveState = GamepadLiveState(),
    val showSettings: Boolean = false,
    val settingsTab: SettingsTab = SettingsTab.GENERAL,
    val showQuickMenu: Boolean = false,
    val showConfigOverlay: Boolean = false,
    val showBluetoothPicker: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val bluetoothSupported: Boolean = true,
    val hasBluetoothPermission: Boolean = false,
    val statusBanner: String? = null
)

class ControllerViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    val bluetoothManager = BluetoothControllerManager(application)
    private val feedbackEngine = FeedbackEngine(application)

    private val _uiState = MutableStateFlow(
        ControllerUiState(
            bluetoothSupported = bluetoothManager.isBluetoothSupported(),
            bluetoothEnabled = bluetoothManager.isBluetoothEnabled(),
            hasBluetoothPermission = bluetoothManager.hasConnectPermission()
        )
    )
    val uiState: StateFlow<ControllerUiState> = _uiState.asStateFlow()

    @Volatile
    private var lastPackedGamepadKey: Long = 0L

    @Volatile
    private var lastL2R2Key: Int = 0

    @Volatile
    private var dirtyGamepad: Boolean = false

    private var activeMouseButtonsMask: Int = 0
    private val urgentDispatchSignal = Channel<Unit>(capacity = Channel.CONFLATED)

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { loaded ->
                _uiState.update { it.copy(settings = loaded) }
            }
        }
        viewModelScope.launch {
            settingsRepository.savedProfilesFlow.collect { loadedProfiles ->
                _uiState.update { it.copy(profiles = loadedProfiles) }
            }
        }
        viewModelScope.launch {
            bluetoothManager.connectionState.collect { conn ->
                _uiState.update { it.copy(connectionState = conn) }
            }
        }
        viewModelScope.launch {
            bluetoothManager.pairedDevices.collect { devices ->
                _uiState.update { it.copy(pairedDevices = devices) }
            }
        }
        viewModelScope.launch {
            bluetoothManager.diagnostics.collect { diag ->
                _uiState.update { it.copy(diagnostics = diag) }
            }
        }

        startGamepadDispatchLoop()
    }

    private fun startGamepadDispatchLoop() {
        viewModelScope.launch {
            while (isActive) {
                val settings = _uiState.value.settings
                val hz = settings.updateRateHz.coerceIn(30, 120)
                val intervalMs = (1000L / hz).coerceAtLeast(8L)

                if (bluetoothManager.isConnected() && _uiState.value.mode == ControllerMode.GAMEPAD) {
                    val live = _uiState.value.liveInput
                    val (lxF, lyF) = InputMath.processStick(
                        rawX = live.leftStickRawX,
                        rawY = live.leftStickRawY,
                        deadZone = settings.stickDeadZone,
                        sensitivity = settings.leftStickSensitivity,
                        curve = settings.responseCurve,
                        invertX = settings.invertLeftX,
                        invertY = settings.invertLeftY
                    )
                    val (rxF, ryF) = InputMath.processStick(
                        rawX = live.rightStickRawX,
                        rawY = live.rightStickRawY,
                        deadZone = settings.stickDeadZone,
                        sensitivity = settings.rightStickSensitivity,
                        curve = settings.responseCurve,
                        invertX = settings.invertRightX,
                        invertY = settings.invertRightY
                    )
                    val lx = InputMath.axisToInt16(lxF)
                    val ly = InputMath.axisToInt16(lyF)
                    val rx = InputMath.axisToInt16(rxF)
                    val ry = InputMath.axisToInt16(ryF)
                    val l2 = InputMath.triggerToUint8(live.l2Processed)
                    val r2 = InputMath.triggerToUint8(live.r2Processed)
                    val mask = computeButtonMask(live.pressedButtons, settings.buttonMapping)

                    val packed = ((mask.toLong() and 0xFFFFL) shl 48) or
                        ((lx.toLong() and 0xFFFFL) shl 32) or
                        ((ly.toLong() and 0xFFFFL) shl 16) or
                        (rx.toLong() and 0xFFFFL)
                    val packed2 = ((ry.toInt() and 0xFFFF) shl 16) or (l2 shl 8) or r2

                    if (dirtyGamepad || packed != lastPackedGamepadKey || packed2 != lastL2R2Key) {
                        lastPackedGamepadKey = packed
                        lastL2R2Key = packed2
                        dirtyGamepad = false
                        val frame = BluePadProtocol.encodeGamepadState(
                            seq = bluetoothManager.nextSeq(),
                            buttonsMask = mask,
                            leftX = lx,
                            leftY = ly,
                            rightX = rx,
                            rightY = ry,
                            l2 = l2,
                            r2 = r2
                        )
                        bluetoothManager.sendFrame(frame)
                    }
                }
                withTimeoutOrNull(intervalMs) {
                    urgentDispatchSignal.receive()
                }
            }
        }
    }

    private fun computeButtonMask(
        pressed: Set<LogicalButton>,
        mapping: Map<LogicalButton, Int>
    ): Int = computeGamepadButtonMask(pressed, mapping)

    companion object {
        /** Computes the packed uint16 Xbox-compatible button bitmask from pressed logical buttons. */
        fun computeGamepadButtonMask(
            pressed: Set<LogicalButton>,
            mapping: Map<LogicalButton, Int>
        ): Int {
            var mask = 0
            pressed.forEach { logical ->
                mask = mask or (mapping[logical] ?: logical.bitFlag)
            }
            return mask
        }
    }

    // --- Mode & Overlay Controls ---

    fun setMode(mode: ControllerMode) {
        if (_uiState.value.mode == mode) return
        val settings = _uiState.value.settings
        feedbackEngine.lightTick(settings.vibrationEnabled, settings.soundEffectsEnabled)
        releaseAllInputs(sendFrame = true)
        _uiState.update { it.copy(mode = mode) }
    }

    fun setGamepadFullscreen(enabled: Boolean) {
        if (_uiState.value.settings.gamepadFullscreen == enabled) return
        val s = _uiState.value.settings
        feedbackEngine.lightTick(s.vibrationEnabled, s.soundEffectsEnabled)
        // Preserve active Bluetooth link and controller state across fullscreen transitions
        updateSettings { it.copy(gamepadFullscreen = enabled) }
    }

    fun toggleGamepadFullscreen() {
        setGamepadFullscreen(!_uiState.value.settings.gamepadFullscreen)
    }

    fun openSettings(tab: SettingsTab = SettingsTab.GENERAL) {
        refreshBluetoothEnvironment()
        if (tab == SettingsTab.BLUETOOTH && bluetoothManager.hasConnectPermission()) {
            bluetoothManager.refreshPairedDevices()
        }
        _uiState.update { it.copy(showSettings = true, settingsTab = tab, showQuickMenu = false, showConfigOverlay = false) }
    }

    fun selectSettingsTab(tab: SettingsTab) {
        if (tab == SettingsTab.BLUETOOTH && bluetoothManager.hasConnectPermission()) {
            bluetoothManager.refreshPairedDevices()
        }
        _uiState.update { it.copy(settingsTab = tab) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(showSettings = false) }
    }

    fun openConfigOverlay() {
        _uiState.update { it.copy(showConfigOverlay = true, showQuickMenu = false) }
    }

    fun closeConfigOverlay() {
        _uiState.update { it.copy(showConfigOverlay = false) }
    }

    fun openQuickMenu() {
        _uiState.update { it.copy(showQuickMenu = true, showConfigOverlay = false) }
    }

    fun closeQuickMenu() {
        _uiState.update { it.copy(showQuickMenu = false) }
    }

    fun openBluetoothPicker() {
        refreshBluetoothEnvironment()
        if (bluetoothManager.hasConnectPermission() && bluetoothManager.isBluetoothEnabled()) {
            bluetoothManager.refreshPairedDevices()
        }
        _uiState.update { it.copy(showBluetoothPicker = true, showQuickMenu = false) }
    }

    fun closeBluetoothPicker() {
        _uiState.update { it.copy(showBluetoothPicker = false) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun showTransientBanner(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
        viewModelScope.launch {
            delay(2600L)
            if (_uiState.value.statusBanner == message) {
                _uiState.update { it.copy(statusBanner = null) }
            }
        }
    }

    // --- Gamepad Inputs ---

    fun setLeftStick(rawX: Float, rawY: Float) {
        dirtyGamepad = true
        _uiState.update {
            it.copy(
                liveInput = it.liveInput.copy(
                    leftStickRawX = rawX.coerceIn(-1f, 1f),
                    leftStickRawY = rawY.coerceIn(-1f, 1f)
                )
            )
        }
    }

    fun setRightStick(rawX: Float, rawY: Float) {
        dirtyGamepad = true
        _uiState.update {
            it.copy(
                liveInput = it.liveInput.copy(
                    rightStickRawX = rawX.coerceIn(-1f, 1f),
                    rightStickRawY = rawY.coerceIn(-1f, 1f)
                )
            )
        }
    }

    fun setL2(rawPressure: Float, triggerFeedback: Boolean = false) {
        val settings = _uiState.value.settings
        val processed = InputMath.processTrigger(rawPressure, settings.triggerDeadZone, settings.l2Sensitivity)
        if (triggerFeedback && rawPressure > 0.1f) {
            feedbackEngine.lightTick(settings.vibrationEnabled && settings.buttonVibration, settings.soundEffectsEnabled)
        }
        dirtyGamepad = true
        _uiState.update {
            it.copy(
                liveInput = it.liveInput.copy(
                    l2Raw = rawPressure.coerceIn(0f, 1f),
                    l2Processed = processed
                )
            )
        }
        if (rawPressure <= 0.001f) {
            urgentDispatchSignal.trySend(Unit)
        }
    }

    fun setR2(rawPressure: Float, triggerFeedback: Boolean = false) {
        val settings = _uiState.value.settings
        val processed = InputMath.processTrigger(rawPressure, settings.triggerDeadZone, settings.r2Sensitivity)
        if (triggerFeedback && rawPressure > 0.1f) {
            feedbackEngine.lightTick(settings.vibrationEnabled && settings.buttonVibration, settings.soundEffectsEnabled)
        }
        dirtyGamepad = true
        _uiState.update {
            it.copy(
                liveInput = it.liveInput.copy(
                    r2Raw = rawPressure.coerceIn(0f, 1f),
                    r2Processed = processed
                )
            )
        }
        if (rawPressure <= 0.001f) {
            urgentDispatchSignal.trySend(Unit)
        }
    }

    fun setButtonPressed(button: LogicalButton, pressed: Boolean) {
        val settings = _uiState.value.settings
        val current = _uiState.value.liveInput.pressedButtons
        val alreadyPressed = button in current
        if (pressed == alreadyPressed) return

        if (pressed) {
            feedbackEngine.buttonDown(
                vibrationEnabled = settings.vibrationEnabled,
                buttonVibration = settings.buttonVibration,
                soundEnabled = settings.soundEffectsEnabled
            )
        }
        dirtyGamepad = true
        _uiState.update {
            val next = if (pressed) current + button else current - button
            it.copy(
                liveInput = it.liveInput.copy(
                    pressedButtons = next,
                    lastSentSummary = if (pressed) "${button.displayName} → ${LogicalButton.outputLabel(settings.buttonMapping[button] ?: button.bitFlag)}" else it.liveInput.lastSentSummary
                )
            )
        }
        // Wake dispatch loop immediately on discrete button edge (no polling lag)
        urgentDispatchSignal.trySend(Unit)
    }

    fun onCenterButtonPressed() {
        val settings = _uiState.value.settings
        feedbackEngine.buttonDown(settings.vibrationEnabled, settings.buttonVibration, settings.soundEffectsEnabled)
        when (settings.centerButtonAction) {
            CenterButtonAction.QUICK_MENU -> openQuickMenu()
            CenterButtonAction.SEND_GUIDE -> pulseGamepadButton(LogicalButton.BLUEPAD_CENTER)
            CenterButtonAction.TOGGLE_MOUSE -> {
                val nextMode = if (_uiState.value.mode == ControllerMode.MOUSE) ControllerMode.GAMEPAD else ControllerMode.MOUSE
                setMode(nextMode)
            }
            CenterButtonAction.RELEASE_ALL -> {
                releaseAllInputs(sendFrame = true)
                showTransientBanner("All controller inputs released")
            }
        }
    }

    private fun pulseGamepadButton(button: LogicalButton) {
        viewModelScope.launch {
            setButtonPressed(button, true)
            delay(85L)
            setButtonPressed(button, false)
        }
    }

    // --- Touchpad ---

    fun onTouchpadMove(dx: Float, dy: Float, fingerCount: Int) {
        if (!bluetoothManager.isConnected()) return
        val s = _uiState.value.settings
        val sx = InputMath.processMouseDelta(dx, s.mouseSensitivity, s.mouseAcceleration)
        val sy = InputMath.processMouseDelta(dy, s.mouseSensitivity, s.mouseAcceleration)
        if (sx.toInt() != 0 || sy.toInt() != 0) {
            bluetoothManager.sendFrame(
                BluePadProtocol.encodeTouchpadEvent(
                    seq = bluetoothManager.nextSeq(),
                    gestureCode = BluePadProtocol.TOUCH_MOVE,
                    xOrDx = sx,
                    yOrDy = sy,
                    fingerCount = fingerCount
                )
            )
        }
    }

    fun onTouchpadGesture(gesture: TouchpadGesture) {
        val settings = _uiState.value.settings
        val action = settings.touchpadActions[gesture] ?: TouchpadAction.DISABLED
        feedbackEngine.lightTick(settings.vibrationEnabled, settings.soundEffectsEnabled)
        _uiState.update {
            it.copy(
                liveInput = it.liveInput.copy(
                    lastTouchGestureLabel = "${gesture.label} • ${action.label}"
                )
            )
        }

        val code = when (gesture) {
            TouchpadGesture.SINGLE_TAP -> BluePadProtocol.TOUCH_SINGLE_TAP
            TouchpadGesture.DOUBLE_TAP -> BluePadProtocol.TOUCH_DOUBLE_TAP
            TouchpadGesture.LONG_PRESS -> BluePadProtocol.TOUCH_LONG_PRESS
            TouchpadGesture.TWO_FINGER_TAP -> BluePadProtocol.TOUCH_TWO_FINGER_TAP
            TouchpadGesture.SWIPE_UP -> BluePadProtocol.TOUCH_SWIPE_UP
            TouchpadGesture.SWIPE_DOWN -> BluePadProtocol.TOUCH_SWIPE_DOWN
            TouchpadGesture.SWIPE_LEFT -> BluePadProtocol.TOUCH_SWIPE_LEFT
            TouchpadGesture.SWIPE_RIGHT -> BluePadProtocol.TOUCH_SWIPE_RIGHT
        }
        if (bluetoothManager.isConnected()) {
            bluetoothManager.sendFrame(
                BluePadProtocol.encodeTouchpadEvent(bluetoothManager.nextSeq(), code, 0, 0, if (gesture == TouchpadGesture.TWO_FINGER_TAP) 2 else 1)
            )
        }

        when (action) {
            TouchpadAction.TOUCHPAD_CLICK -> pulseGamepadButton(LogicalButton.TOUCHPAD_CLICK)
            TouchpadAction.MOUSE_LEFT_CLICK -> pulseMouseButton(BluePadProtocol.MOUSE_LEFT)
            TouchpadAction.MOUSE_RIGHT_CLICK -> pulseMouseButton(BluePadProtocol.MOUSE_RIGHT)
            TouchpadAction.MOUSE_DOUBLE_CLICK -> pulseMouseButton(BluePadProtocol.MOUSE_DOUBLE_CLICK_PULSE)
            TouchpadAction.GUIDE_BUTTON -> pulseGamepadButton(LogicalButton.BLUEPAD_CENTER)
            TouchpadAction.SELECT_BUTTON -> pulseGamepadButton(LogicalButton.SELECT)
            TouchpadAction.START_BUTTON -> pulseGamepadButton(LogicalButton.START)
            TouchpadAction.MEDIA_PLAY_PAUSE -> sendShortcut(0, BluePadProtocol.Hid.SPACE, "Space")
            TouchpadAction.DISABLED -> Unit
        }
    }

    // --- Mouse Mode ---

    fun onMouseMove(dx: Float, dy: Float) {
        val s = _uiState.value.settings
        val sx = InputMath.processMouseDelta(dx, s.mouseSensitivity, s.mouseAcceleration)
        val sy = InputMath.processMouseDelta(dy, s.mouseSensitivity, s.mouseAcceleration)
        if (sx.toInt() != 0 || sy.toInt() != 0) {
            bluetoothManager.sendFrame(
                BluePadProtocol.encodeMouseEvent(
                    seq = bluetoothManager.nextSeq(),
                    deltaX = sx,
                    deltaY = sy,
                    scrollY = 0,
                    scrollX = 0,
                    buttonMask = activeMouseButtonsMask
                )
            )
        }
    }

    fun onMouseScroll(scrollY: Int, scrollX: Int = 0) {
        val sy = scrollY.coerceIn(-127, 127).toByte()
        val sx = scrollX.coerceIn(-127, 127).toByte()
        if (sy.toInt() == 0 && sx.toInt() == 0) return
        bluetoothManager.sendFrame(
            BluePadProtocol.encodeMouseEvent(
                seq = bluetoothManager.nextSeq(),
                deltaX = 0,
                deltaY = 0,
                scrollY = sy,
                scrollX = sx,
                buttonMask = activeMouseButtonsMask
            )
        )
    }

    fun setMouseButton(maskFlag: Int, pressed: Boolean) {
        val s = _uiState.value.settings
        if (pressed) feedbackEngine.buttonDown(s.vibrationEnabled, s.buttonVibration, s.soundEffectsEnabled)
        activeMouseButtonsMask = if (pressed) activeMouseButtonsMask or maskFlag else activeMouseButtonsMask and maskFlag.inv()
        bluetoothManager.sendFrame(
            BluePadProtocol.encodeMouseEvent(
                seq = bluetoothManager.nextSeq(),
                deltaX = 0,
                deltaY = 0,
                scrollY = 0,
                scrollX = 0,
                buttonMask = activeMouseButtonsMask
            )
        )
    }

    fun pulseMouseButton(maskFlag: Int) {
        val s = _uiState.value.settings
        feedbackEngine.lightTick(s.vibrationEnabled, s.soundEffectsEnabled)
        viewModelScope.launch {
            bluetoothManager.sendFrame(
                BluePadProtocol.encodeMouseEvent(bluetoothManager.nextSeq(), 0, 0, 0, 0, activeMouseButtonsMask or maskFlag)
            )
            delay(45L)
            bluetoothManager.sendFrame(
                BluePadProtocol.encodeMouseEvent(bluetoothManager.nextSeq(), 0, 0, 0, 0, activeMouseButtonsMask)
            )
        }
    }

    // --- Keyboard Mode ---

    fun toggleModifier(modBit: Int) {
        val s = _uiState.value.settings
        feedbackEngine.lightTick(s.vibrationEnabled, s.soundEffectsEnabled)
        _uiState.update { state ->
            val current = state.liveInput.activeModifiers
            val next = if ((current and modBit) != 0) current and modBit.inv() else current or modBit
            state.copy(liveInput = state.liveInput.copy(activeModifiers = next))
        }
    }

    fun setHidKey(hidCode: Int, pressed: Boolean, label: String = "") {
        val s = _uiState.value.settings
        val mods = _uiState.value.liveInput.activeModifiers
        if (pressed) {
            feedbackEngine.buttonDown(s.vibrationEnabled, s.buttonVibration, s.soundEffectsEnabled)
        }
        _uiState.update { state ->
            val keys = state.liveInput.activeHidKeys
            val next = if (pressed) keys + hidCode else keys - hidCode
            state.copy(
                liveInput = state.liveInput.copy(
                    activeHidKeys = next,
                    lastSentSummary = if (pressed && label.isNotEmpty()) "KEY $label" else state.liveInput.lastSentSummary
                )
            )
        }
        bluetoothManager.sendFrame(
            BluePadProtocol.encodeKeyboardEvent(
                seq = bluetoothManager.nextSeq(),
                action = if (pressed) BluePadProtocol.KEY_ACTION_DOWN else BluePadProtocol.KEY_ACTION_UP,
                modifiers = mods,
                hidUsageCode = hidCode
            )
        )
    }

    fun sendShortcut(modifiers: Int, hidCode: Int, label: String) {
        val s = _uiState.value.settings
        feedbackEngine.buttonDown(s.vibrationEnabled, s.buttonVibration, s.soundEffectsEnabled)
        _uiState.update { it.copy(liveInput = it.liveInput.copy(lastSentSummary = "SHORTCUT $label")) }
        viewModelScope.launch {
            bluetoothManager.sendFrame(
                BluePadProtocol.encodeKeyboardEvent(bluetoothManager.nextSeq(), BluePadProtocol.KEY_ACTION_DOWN, modifiers, hidCode)
            )
            delay(55L)
            bluetoothManager.sendFrame(
                BluePadProtocol.encodeKeyboardEvent(bluetoothManager.nextSeq(), BluePadProtocol.KEY_ACTION_UP, modifiers, hidCode)
            )
        }
    }

    fun sendShortcut(shortcut: KeyboardShortcut) {
        sendShortcut(shortcut.modifiers, shortcut.hidUsageCode, shortcut.label)
    }

    fun releaseAllInputs(sendFrame: Boolean = true) {
        activeMouseButtonsMask = 0
        dirtyGamepad = true
        lastPackedGamepadKey = 0L
        lastL2R2Key = 0
        _uiState.update {
            it.copy(
                liveInput = GamepadLiveState(lastTouchGestureLabel = it.liveInput.lastTouchGestureLabel, lastSentSummary = "Released All")
            )
        }
        if (sendFrame) {
            bluetoothManager.sendReleaseAll()
        }
    }

    // --- Bluetooth Actions ---

    fun refreshBluetoothEnvironment() {
        _uiState.update {
            it.copy(
                bluetoothSupported = bluetoothManager.isBluetoothSupported(),
                bluetoothEnabled = bluetoothManager.isBluetoothEnabled(),
                hasBluetoothPermission = bluetoothManager.hasConnectPermission()
            )
        }
    }

    fun scanPairedDevices() {
        refreshBluetoothEnvironment()
        bluetoothManager.refreshPairedDevices()
    }

    fun connectToDevice(device: PairedDeviceInfo) {
        val updated = _uiState.value.settings.copy(
            lastDeviceAddress = device.address,
            lastDeviceName = device.name
        )
        updateSettings(updated)
        _uiState.update { it.copy(showBluetoothPicker = false) }
        bluetoothManager.connect(device.address, device.name, updated.autoReconnect)
    }

    fun reconnectLastDevice() {
        val s = _uiState.value.settings
        val addr = s.lastDeviceAddress
        val name = s.lastDeviceName
        if (addr != null && name != null) {
            bluetoothManager.connect(addr, name, s.autoReconnect)
        } else {
            openBluetoothPicker()
        }
    }

    fun disconnectBluetooth() {
        releaseAllInputs(sendFrame = true)
        bluetoothManager.disconnect()
    }

    fun clearDiagnostics() {
        bluetoothManager.clearDiagnosticsLog()
    }

    // --- Settings & Profiles ---

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        updateSettings(transform(_uiState.value.settings))
    }

    fun updateSettings(newSettings: AppSettings) {
        _uiState.update { it.copy(settings = newSettings) }
        viewModelScope.launch {
            settingsRepository.saveSettings(newSettings)
        }
    }

    fun resetButtonMapping() {
        updateSettings { it.copy(buttonMapping = LogicalButton.defaultMap) }
        showTransientBanner("Button mapping reset to Xbox defaults")
    }

    fun applyProfile(profile: ControllerProfile) {
        updateSettings { s ->
            s.copy(
                activeProfileName = profile.name,
                leftStickSensitivity = profile.leftStickSensitivity,
                rightStickSensitivity = profile.rightStickSensitivity,
                stickDeadZone = profile.stickDeadZone,
                responseCurve = profile.responseCurve,
                l2Sensitivity = profile.l2Sensitivity,
                r2Sensitivity = profile.r2Sensitivity,
                triggerDeadZone = profile.triggerDeadZone,
                triggerTapForFull = profile.triggerTapForFull,
                buttonScale = profile.buttonScale,
                buttonSpacing = profile.buttonSpacing,
                buttonOpacity = profile.buttonOpacity,
                updateRateHz = profile.updateRateHz,
                theme = profile.theme
            )
        }
        showTransientBanner("Loaded profile: ${profile.name}")
    }

    fun saveCustomProfile(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val s = _uiState.value.settings
        val profile = ControllerProfile(
            name = trimmed,
            leftStickSensitivity = s.leftStickSensitivity,
            rightStickSensitivity = s.rightStickSensitivity,
            stickDeadZone = s.stickDeadZone,
            responseCurve = s.responseCurve,
            l2Sensitivity = s.l2Sensitivity,
            r2Sensitivity = s.r2Sensitivity,
            triggerDeadZone = s.triggerDeadZone,
            triggerTapForFull = s.triggerTapForFull,
            buttonScale = s.buttonScale,
            buttonSpacing = s.buttonSpacing,
            buttonOpacity = s.buttonOpacity,
            updateRateHz = s.updateRateHz,
            theme = s.theme
        )
        val updatedList = _uiState.value.profiles.filterNot { it.name.equals(trimmed, ignoreCase = true) } + profile
        _uiState.update { it.copy(profiles = updatedList, settings = s.copy(activeProfileName = trimmed)) }
        viewModelScope.launch {
            settingsRepository.saveProfiles(updatedList)
            settingsRepository.saveSettings(s.copy(activeProfileName = trimmed))
        }
        showTransientBanner("Saved profile: $trimmed")
    }

    fun deleteProfile(profileName: String) {
        if (ControllerProfile.builtInPresets.any { it.name == profileName }) return
        val updatedList = _uiState.value.profiles.filterNot { it.name == profileName }
        _uiState.update { it.copy(profiles = updatedList) }
        viewModelScope.launch {
            settingsRepository.saveProfiles(updatedList)
        }
    }

    fun restoreDefaultConfiguration() {
        viewModelScope.launch {
            settingsRepository.restoreDefaults()
            showTransientBanner("All settings restored to factory defaults")
        }
    }

    fun addShortcut(label: String, modifiers: Int, hidCode: Int) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        val newShortcut = KeyboardShortcut(
            id = "custom_${System.currentTimeMillis()}",
            label = clean,
            modifiers = modifiers,
            hidUsageCode = hidCode
        )
        updateSettings { it.copy(customShortcuts = it.customShortcuts + newShortcut) }
    }

    fun removeShortcut(id: String) {
        updateSettings { s -> s.copy(customShortcuts = s.customShortcuts.filterNot { it.id == id }) }
    }

    override fun onCleared() {
        bluetoothManager.release()
        super.onCleared()
    }
}
