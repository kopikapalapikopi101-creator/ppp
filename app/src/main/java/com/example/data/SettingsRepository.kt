package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.CenterButtonAction
import com.example.model.ControllerProfile
import com.example.model.KeyboardShortcut
import com.example.model.LogicalButton
import com.example.model.ResponseCurve
import com.example.model.TouchpadAction
import com.example.model.TouchpadGesture
import com.example.ui.theme.ControllerTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.bluePadDataStore: DataStore<Preferences> by preferencesDataStore(name = "bluepad_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val LOCK_LANDSCAPE = booleanPreferencesKey("lock_landscape")
        val FULLSCREEN = booleanPreferencesKey("fullscreen")
        val GAMEPAD_FULLSCREEN = booleanPreferencesKey("gamepad_fullscreen")
        val VIBRATION = booleanPreferencesKey("vibration")
        val SOUND_FX = booleanPreferencesKey("sound_fx")
        val KEEP_AWAKE = booleanPreferencesKey("keep_awake")

        val LEFT_SENS = floatPreferencesKey("left_stick_sens")
        val RIGHT_SENS = floatPreferencesKey("right_stick_sens")
        val STICK_DZ = floatPreferencesKey("stick_dz")
        val INV_LX = booleanPreferencesKey("inv_lx")
        val INV_LY = booleanPreferencesKey("inv_ly")
        val INV_RX = booleanPreferencesKey("inv_rx")
        val INV_RY = booleanPreferencesKey("inv_ry")
        val RESPONSE_CURVE = stringPreferencesKey("response_curve")

        val L2_SENS = floatPreferencesKey("l2_sens")
        val R2_SENS = floatPreferencesKey("r2_sens")
        val TRIGGER_DZ = floatPreferencesKey("trigger_dz")
        val TRIGGER_TAP_FULL = booleanPreferencesKey("trigger_tap_full")

        val BTN_MAPPING = stringPreferencesKey("btn_mapping_json")
        val BTN_SCALE = floatPreferencesKey("btn_scale")
        val BTN_SPACING = floatPreferencesKey("btn_spacing")
        val BTN_OPACITY = floatPreferencesKey("btn_opacity")
        val BTN_VIBRATION = booleanPreferencesKey("btn_vibration")

        val TOUCHPAD_ACTIONS = stringPreferencesKey("touchpad_actions_json")
        val CENTER_ACTION = stringPreferencesKey("center_action")

        val MOUSE_SENS = floatPreferencesKey("mouse_sens")
        val MOUSE_ACCEL = floatPreferencesKey("mouse_accel")

        val SHORTCUTS = stringPreferencesKey("shortcuts_json")

        val LAST_DEV_ADDR = stringPreferencesKey("last_dev_addr")
        val LAST_DEV_NAME = stringPreferencesKey("last_dev_name")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val UPDATE_RATE = intPreferencesKey("update_rate_hz")
        val ACTIVE_PROFILE = stringPreferencesKey("active_profile")
        val SAVED_PROFILES = stringPreferencesKey("saved_profiles_json")
    }

    val settingsFlow: Flow<AppSettings> = context.bluePadDataStore.data.map { prefs ->
        AppSettings(
            theme = prefs[Keys.THEME]?.let { runCatching { ControllerTheme.valueOf(it) }.getOrNull() }
                ?: ControllerTheme.GLACIER_BLUE,
            lockLandscape = prefs[Keys.LOCK_LANDSCAPE] ?: true,
            fullscreenMode = prefs[Keys.FULLSCREEN] ?: true,
            gamepadFullscreen = prefs[Keys.GAMEPAD_FULLSCREEN] ?: false,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            soundEffectsEnabled = prefs[Keys.SOUND_FX] ?: false,
            keepScreenAwake = prefs[Keys.KEEP_AWAKE] ?: true,
            leftStickSensitivity = prefs[Keys.LEFT_SENS] ?: 1.0f,
            rightStickSensitivity = prefs[Keys.RIGHT_SENS] ?: 1.0f,
            stickDeadZone = prefs[Keys.STICK_DZ] ?: 0.08f,
            invertLeftX = prefs[Keys.INV_LX] ?: false,
            invertLeftY = prefs[Keys.INV_LY] ?: false,
            invertRightX = prefs[Keys.INV_RX] ?: false,
            invertRightY = prefs[Keys.INV_RY] ?: false,
            responseCurve = prefs[Keys.RESPONSE_CURVE]?.let { runCatching { ResponseCurve.valueOf(it) }.getOrNull() }
                ?: ResponseCurve.PRECISION,
            l2Sensitivity = prefs[Keys.L2_SENS] ?: 1.0f,
            r2Sensitivity = prefs[Keys.R2_SENS] ?: 1.0f,
            triggerDeadZone = prefs[Keys.TRIGGER_DZ] ?: 0.05f,
            triggerTapForFull = prefs[Keys.TRIGGER_TAP_FULL] ?: true,
            buttonMapping = decodeButtonMapping(prefs[Keys.BTN_MAPPING]),
            buttonScale = prefs[Keys.BTN_SCALE] ?: 1.0f,
            buttonSpacing = prefs[Keys.BTN_SPACING] ?: 1.28f,
            buttonOpacity = prefs[Keys.BTN_OPACITY] ?: 1.0f,
            buttonVibration = prefs[Keys.BTN_VIBRATION] ?: true,
            touchpadActions = decodeTouchpadActions(prefs[Keys.TOUCHPAD_ACTIONS]),
            centerButtonAction = prefs[Keys.CENTER_ACTION]?.let { runCatching { CenterButtonAction.valueOf(it) }.getOrNull() }
                ?: CenterButtonAction.QUICK_MENU,
            mouseSensitivity = prefs[Keys.MOUSE_SENS] ?: 1.25f,
            mouseAcceleration = prefs[Keys.MOUSE_ACCEL] ?: 1.15f,
            customShortcuts = decodeShortcuts(prefs[Keys.SHORTCUTS]),
            lastDeviceAddress = prefs[Keys.LAST_DEV_ADDR],
            lastDeviceName = prefs[Keys.LAST_DEV_NAME],
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            updateRateHz = prefs[Keys.UPDATE_RATE] ?: 60,
            activeProfileName = prefs[Keys.ACTIVE_PROFILE] ?: "Default"
        )
    }

    val savedProfilesFlow: Flow<List<ControllerProfile>> = context.bluePadDataStore.data.map { prefs ->
        decodeProfiles(prefs[Keys.SAVED_PROFILES])
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.bluePadDataStore.edit { prefs ->
            prefs[Keys.THEME] = settings.theme.name
            prefs[Keys.LOCK_LANDSCAPE] = settings.lockLandscape
            prefs[Keys.FULLSCREEN] = settings.fullscreenMode
            prefs[Keys.GAMEPAD_FULLSCREEN] = settings.gamepadFullscreen
            prefs[Keys.VIBRATION] = settings.vibrationEnabled
            prefs[Keys.SOUND_FX] = settings.soundEffectsEnabled
            prefs[Keys.KEEP_AWAKE] = settings.keepScreenAwake

            prefs[Keys.LEFT_SENS] = settings.leftStickSensitivity
            prefs[Keys.RIGHT_SENS] = settings.rightStickSensitivity
            prefs[Keys.STICK_DZ] = settings.stickDeadZone
            prefs[Keys.INV_LX] = settings.invertLeftX
            prefs[Keys.INV_LY] = settings.invertLeftY
            prefs[Keys.INV_RX] = settings.invertRightX
            prefs[Keys.INV_RY] = settings.invertRightY
            prefs[Keys.RESPONSE_CURVE] = settings.responseCurve.name

            prefs[Keys.L2_SENS] = settings.l2Sensitivity
            prefs[Keys.R2_SENS] = settings.r2Sensitivity
            prefs[Keys.TRIGGER_DZ] = settings.triggerDeadZone
            prefs[Keys.TRIGGER_TAP_FULL] = settings.triggerTapForFull

            prefs[Keys.BTN_MAPPING] = encodeButtonMapping(settings.buttonMapping)
            prefs[Keys.BTN_SCALE] = settings.buttonScale
            prefs[Keys.BTN_SPACING] = settings.buttonSpacing
            prefs[Keys.BTN_OPACITY] = settings.buttonOpacity
            prefs[Keys.BTN_VIBRATION] = settings.buttonVibration

            prefs[Keys.TOUCHPAD_ACTIONS] = encodeTouchpadActions(settings.touchpadActions)
            prefs[Keys.CENTER_ACTION] = settings.centerButtonAction.name

            prefs[Keys.MOUSE_SENS] = settings.mouseSensitivity
            prefs[Keys.MOUSE_ACCEL] = settings.mouseAcceleration

            prefs[Keys.SHORTCUTS] = encodeShortcuts(settings.customShortcuts)

            if (settings.lastDeviceAddress != null) prefs[Keys.LAST_DEV_ADDR] = settings.lastDeviceAddress
            if (settings.lastDeviceName != null) prefs[Keys.LAST_DEV_NAME] = settings.lastDeviceName
            prefs[Keys.AUTO_RECONNECT] = settings.autoReconnect
            prefs[Keys.UPDATE_RATE] = settings.updateRateHz
            prefs[Keys.ACTIVE_PROFILE] = settings.activeProfileName
        }
    }

    suspend fun saveProfiles(profiles: List<ControllerProfile>) {
        context.bluePadDataStore.edit { prefs ->
            prefs[Keys.SAVED_PROFILES] = encodeProfiles(profiles)
        }
    }

    suspend fun restoreDefaults() {
        context.bluePadDataStore.edit { prefs ->
            val lastAddr = prefs[Keys.LAST_DEV_ADDR]
            val lastName = prefs[Keys.LAST_DEV_NAME]
            prefs.clear()
            if (lastAddr != null) prefs[Keys.LAST_DEV_ADDR] = lastAddr
            if (lastName != null) prefs[Keys.LAST_DEV_NAME] = lastName
        }
    }

    private fun encodeButtonMapping(map: Map<LogicalButton, Int>): String {
        val json = JSONObject()
        map.forEach { (k, v) -> json.put(k.name, v) }
        return json.toString()
    }

    private fun decodeButtonMapping(raw: String?): Map<LogicalButton, Int> {
        if (raw.isNullOrBlank()) return LogicalButton.defaultMap
        return runCatching {
            val json = JSONObject(raw)
            val result = LogicalButton.defaultMap.toMutableMap()
            LogicalButton.entries.forEach { btn ->
                if (json.has(btn.name)) {
                    result[btn] = json.getInt(btn.name)
                }
            }
            result
        }.getOrDefault(LogicalButton.defaultMap)
    }

    private fun encodeTouchpadActions(map: Map<TouchpadGesture, TouchpadAction>): String {
        val json = JSONObject()
        map.forEach { (k, v) -> json.put(k.name, v.name) }
        return json.toString()
    }

    private fun decodeTouchpadActions(raw: String?): Map<TouchpadGesture, TouchpadAction> {
        if (raw.isNullOrBlank()) return AppSettings.defaultTouchpadActions
        return runCatching {
            val json = JSONObject(raw)
            val result = AppSettings.defaultTouchpadActions.toMutableMap()
            TouchpadGesture.entries.forEach { gesture ->
                if (json.has(gesture.name)) {
                    runCatching { TouchpadAction.valueOf(json.getString(gesture.name)) }
                        .getOrNull()?.let { result[gesture] = it }
                }
            }
            result
        }.getOrDefault(AppSettings.defaultTouchpadActions)
    }

    private fun encodeShortcuts(list: List<KeyboardShortcut>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("label", s.label)
                    .put("mod", s.modifiers)
                    .put("hid", s.hidUsageCode)
            )
        }
        return arr.toString()
    }

    private fun decodeShortcuts(raw: String?): List<KeyboardShortcut> {
        if (raw.isNullOrBlank()) return KeyboardShortcut.defaults
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<KeyboardShortcut>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    KeyboardShortcut(
                        id = obj.getString("id"),
                        label = obj.getString("label"),
                        modifiers = obj.getInt("mod"),
                        hidUsageCode = obj.getInt("hid")
                    )
                )
            }
            if (list.isEmpty()) KeyboardShortcut.defaults else list
        }.getOrDefault(KeyboardShortcut.defaults)
    }

    private fun encodeProfiles(profiles: List<ControllerProfile>): String {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(
                JSONObject()
                    .put("name", p.name)
                    .put("ls", p.leftStickSensitivity.toDouble())
                    .put("rs", p.rightStickSensitivity.toDouble())
                    .put("dz", p.stickDeadZone.toDouble())
                    .put("curve", p.responseCurve.name)
                    .put("l2", p.l2Sensitivity.toDouble())
                    .put("r2", p.r2Sensitivity.toDouble())
                    .put("tdz", p.triggerDeadZone.toDouble())
                    .put("tap", p.triggerTapForFull)
                    .put("scale", p.buttonScale.toDouble())
                    .put("spacing", p.buttonSpacing.toDouble())
                    .put("opacity", p.buttonOpacity.toDouble())
                    .put("hz", p.updateRateHz)
                    .put("theme", p.theme.name)
            )
        }
        return arr.toString()
    }

    private fun decodeProfiles(raw: String?): List<ControllerProfile> {
        if (raw.isNullOrBlank()) return ControllerProfile.builtInPresets
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<ControllerProfile>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ControllerProfile(
                        name = o.getString("name"),
                        leftStickSensitivity = o.getDouble("ls").toFloat(),
                        rightStickSensitivity = o.getDouble("rs").toFloat(),
                        stickDeadZone = o.getDouble("dz").toFloat(),
                        responseCurve = runCatching { ResponseCurve.valueOf(o.getString("curve")) }
                            .getOrDefault(ResponseCurve.PRECISION),
                        l2Sensitivity = o.getDouble("l2").toFloat(),
                        r2Sensitivity = o.getDouble("r2").toFloat(),
                        triggerDeadZone = o.getDouble("tdz").toFloat(),
                        triggerTapForFull = o.getBoolean("tap"),
                        buttonScale = o.getDouble("scale").toFloat(),
                        buttonSpacing = if (o.has("spacing")) o.getDouble("spacing").toFloat() else 1.28f,
                        buttonOpacity = o.getDouble("opacity").toFloat(),
                        updateRateHz = o.getInt("hz"),
                        theme = runCatching { ControllerTheme.valueOf(o.getString("theme")) }
                            .getOrDefault(ControllerTheme.GLACIER_BLUE)
                    )
                )
            }
            if (list.isEmpty()) ControllerProfile.builtInPresets else list
        }.getOrDefault(ControllerProfile.builtInPresets)
    }
}
