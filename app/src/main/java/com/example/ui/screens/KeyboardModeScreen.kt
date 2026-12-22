package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KeyboardShortcut
import com.example.protocol.BluePadProtocol
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBluePadPalette

@Composable
fun KeyboardModeScreen(
    activeModifiers: Int,
    shortcuts: List<KeyboardShortcut>,
    onToggleModifier: (Int) -> Unit,
    onKeyChange: (hidCode: Int, pressed: Boolean, label: String) -> Unit,
    onTriggerShortcut: (KeyboardShortcut) -> Unit,
    onAddShortcut: (label: String, modifiers: Int, hidCode: Int) -> Unit,
    onRemoveShortcut: (String) -> Unit,
    onReleaseAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current
    var showFunctionRow by remember { mutableStateOf(false) }
    var showAddShortcutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Row 0: Customizable Shortcuts Bar + F-Keys Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (showFunctionRow) palette.accent else palette.bodyDarkTop)
                    .border(1.dp, if (showFunctionRow) palette.accentBright else palette.divider, RoundedCornerShape(10.dp))
                    .clickable { showFunctionRow = !showFunctionRow }
                    .padding(horizontal = 12.dp)
                    .testTag("kb_toggle_fn_row"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (showFunctionRow) "1–0 Keys" else "F1–F12",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                shortcuts.forEach { sc ->
                    Row(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.bodyDarkTop)
                            .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .clickable { onTriggerShortcut(sc) }
                            .padding(start = 10.dp, end = 6.dp)
                            .testTag("kb_shortcut_${sc.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sc.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.accentBright,
                                fontSize = 10.sp
                            )
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove shortcut ${sc.label}",
                            tint = palette.textSecondary,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onRemoveShortcut(sc.id) }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accent.copy(alpha = 0.18f))
                        .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .clickable { showAddShortcutDialog = true }
                        .padding(horizontal = 10.dp)
                        .testTag("kb_add_shortcut"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Add, contentDescription = "Add shortcut", tint = palette.accentBright, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Macro", style = MaterialTheme.typography.labelSmall.copy(color = palette.textPrimary))
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.statusDisconnected.copy(alpha = 0.18f))
                    .border(1.dp, palette.statusDisconnected.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onReleaseAll)
                    .padding(horizontal = 10.dp)
                    .testTag("kb_release_all"),
                contentAlignment = Alignment.Center
            ) {
                Text("Clear", style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFFFF8A94)))
            }
        }

        // Row 1: Esc + Number Row (1..0) OR Function Keys (F1..F12) + Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            HoldKeyButton("ESC", BluePadProtocol.Hid.ESCAPE, onKeyChange, accentEdge = true, modifier = Modifier.weight(1.1f))
            if (showFunctionRow) {
                val fKeys = listOf(
                    "F1" to BluePadProtocol.Hid.F1, "F2" to BluePadProtocol.Hid.F2,
                    "F3" to BluePadProtocol.Hid.F3, "F4" to BluePadProtocol.Hid.F4,
                    "F5" to BluePadProtocol.Hid.F5, "F6" to BluePadProtocol.Hid.F6,
                    "F7" to BluePadProtocol.Hid.F7, "F8" to BluePadProtocol.Hid.F8,
                    "F9" to BluePadProtocol.Hid.F9, "F10" to BluePadProtocol.Hid.F10,
                    "F11" to BluePadProtocol.Hid.F11, "F12" to BluePadProtocol.Hid.F12
                )
                fKeys.forEach { (label, code) ->
                    HoldKeyButton(label, code, onKeyChange, modifier = Modifier.weight(1f))
                }
            } else {
                val numKeys = listOf(
                    "1" to BluePadProtocol.Hid.NUM_1, "2" to BluePadProtocol.Hid.NUM_2,
                    "3" to BluePadProtocol.Hid.NUM_3, "4" to BluePadProtocol.Hid.NUM_4,
                    "5" to BluePadProtocol.Hid.NUM_5, "6" to BluePadProtocol.Hid.NUM_6,
                    "7" to BluePadProtocol.Hid.NUM_7, "8" to BluePadProtocol.Hid.NUM_8,
                    "9" to BluePadProtocol.Hid.NUM_9, "0" to BluePadProtocol.Hid.NUM_0
                )
                numKeys.forEach { (label, code) ->
                    HoldKeyButton(label, code, onKeyChange, modifier = Modifier.weight(1f))
                }
                IconHoldKeyButton(
                    icon = Icons.AutoMirrored.Filled.Backspace,
                    desc = "Backspace",
                    hidCode = BluePadProtocol.Hid.BACKSPACE,
                    onKeyChange = onKeyChange,
                    modifier = Modifier.weight(1.5f)
                )
            }
        }

        // Main Lower Gaming Deck: Left (WASD + Mods), Middle (Action Keys + Space), Right (Arrows + Enter)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(3.1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // LEFT: Gaming WASD Cluster + Tab/Q/E/R/F
            Column(
                modifier = Modifier
                    .weight(1.35f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    HoldKeyButton("TAB", BluePadProtocol.Hid.TAB, onKeyChange, modifier = Modifier.weight(1.25f))
                    HoldKeyButton("Q", BluePadProtocol.Hid.Q, onKeyChange, modifier = Modifier.weight(1f))
                    HoldKeyButton("W", BluePadProtocol.Hid.W, onKeyChange, accentEdge = true, modifier = Modifier.weight(1.1f))
                    HoldKeyButton("E", BluePadProtocol.Hid.E, onKeyChange, modifier = Modifier.weight(1f))
                    HoldKeyButton("R", BluePadProtocol.Hid.R, onKeyChange, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ModifierToggleKey(
                        label = "SHIFT",
                        active = (activeModifiers and BluePadProtocol.MOD_SHIFT) != 0,
                        onClick = { onToggleModifier(BluePadProtocol.MOD_SHIFT) },
                        modifier = Modifier.weight(1.25f)
                    )
                    HoldKeyButton("A", BluePadProtocol.Hid.A, onKeyChange, accentEdge = true, modifier = Modifier.weight(1.1f))
                    HoldKeyButton("S", BluePadProtocol.Hid.S, onKeyChange, accentEdge = true, modifier = Modifier.weight(1.1f))
                    HoldKeyButton("D", BluePadProtocol.Hid.D, onKeyChange, accentEdge = true, modifier = Modifier.weight(1.1f))
                    HoldKeyButton("F", BluePadProtocol.Hid.F, onKeyChange, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    ModifierToggleKey(
                        label = "CTRL",
                        active = (activeModifiers and BluePadProtocol.MOD_CTRL) != 0,
                        onClick = { onToggleModifier(BluePadProtocol.MOD_CTRL) },
                        modifier = Modifier.weight(1.1f)
                    )
                    ModifierToggleKey(
                        label = "WIN",
                        active = (activeModifiers and BluePadProtocol.MOD_META) != 0,
                        onClick = { onToggleModifier(BluePadProtocol.MOD_META) },
                        modifier = Modifier.weight(0.9f)
                    )
                    ModifierToggleKey(
                        label = "ALT",
                        active = (activeModifiers and BluePadProtocol.MOD_ALT) != 0,
                        onClick = { onToggleModifier(BluePadProtocol.MOD_ALT) },
                        modifier = Modifier.weight(0.9f)
                    )
                    HoldKeyButton("SPACE", BluePadProtocol.Hid.SPACE, onKeyChange, accentEdge = true, modifier = Modifier.weight(2.2f))
                }
            }

            // RIGHT: Utility Keys + Dedicated Arrow Cluster + Enter
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    HoldKeyButton("C", BluePadProtocol.Hid.C, onKeyChange, modifier = Modifier.weight(1f))
                    HoldKeyButton("V", BluePadProtocol.Hid.V, onKeyChange, modifier = Modifier.weight(1f))
                    HoldKeyButton("G", BluePadProtocol.Hid.G, onKeyChange, modifier = Modifier.weight(1f))
                    HoldKeyButton("DEL", BluePadProtocol.Hid.DELETE, onKeyChange, modifier = Modifier.weight(1.1f))
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    HoldKeyButton("M", BluePadProtocol.Hid.M, onKeyChange, modifier = Modifier.weight(1f))
                    IconHoldKeyButton(
                        icon = Icons.Filled.KeyboardArrowUp,
                        desc = "Arrow Up",
                        hidCode = BluePadProtocol.Hid.UP,
                        onKeyChange = onKeyChange,
                        accentEdge = true,
                        modifier = Modifier.weight(1.1f)
                    )
                    IconHoldKeyButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                        desc = "Enter",
                        hidCode = BluePadProtocol.Hid.ENTER,
                        onKeyChange = onKeyChange,
                        accentEdge = true,
                        modifier = Modifier.weight(1.6f)
                    )
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    IconHoldKeyButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        desc = "Arrow Left",
                        hidCode = BluePadProtocol.Hid.LEFT,
                        onKeyChange = onKeyChange,
                        accentEdge = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconHoldKeyButton(
                        icon = Icons.Filled.KeyboardArrowDown,
                        desc = "Arrow Down",
                        hidCode = BluePadProtocol.Hid.DOWN,
                        onKeyChange = onKeyChange,
                        accentEdge = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconHoldKeyButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        desc = "Arrow Right",
                        hidCode = BluePadProtocol.Hid.RIGHT,
                        onKeyChange = onKeyChange,
                        accentEdge = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showAddShortcutDialog) {
        AddShortcutDialog(
            onDismiss = { showAddShortcutDialog = false },
            onSave = { label, mod, hid ->
                onAddShortcut(label, mod, hid)
                showAddShortcutDialog = false
            }
        )
    }
}

@Composable
private fun HoldKeyButton(
    label: String,
    hidCode: Int,
    onKeyChange: (Int, Boolean, String) -> Unit,
    accentEdge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (pressed) {
                    Brush.verticalGradient(listOf(palette.accent, palette.accentDeep))
                } else {
                    Brush.verticalGradient(listOf(palette.buttonTop, palette.buttonBottom))
                }
            )
            .border(
                width = if (pressed || accentEdge) 1.5.dp else 1.dp,
                color = when {
                    pressed -> palette.accentBright
                    accentEdge -> palette.accent.copy(alpha = 0.72f)
                    else -> palette.buttonRim
                },
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("kb_key_${label.lowercase()}")
            .pointerInput(hidCode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onKeyChange(hidCode, true, label)
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ptr.pressed) break
                        ptr.consume()
                    }
                    pressed = false
                    onKeyChange(hidCode, false, label)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (label.length >= 4) 10.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (pressed || accentEdge) Color.White else palette.textPrimary
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun IconHoldKeyButton(
    icon: ImageVector,
    desc: String,
    hidCode: Int,
    onKeyChange: (Int, Boolean, String) -> Unit,
    accentEdge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (pressed) {
                    Brush.verticalGradient(listOf(palette.accent, palette.accentDeep))
                } else {
                    Brush.verticalGradient(listOf(palette.buttonTop, palette.buttonBottom))
                }
            )
            .border(
                width = if (pressed || accentEdge) 1.5.dp else 1.dp,
                color = when {
                    pressed -> palette.accentBright
                    accentEdge -> palette.accent.copy(alpha = 0.72f)
                    else -> palette.buttonRim
                },
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("kb_icon_${desc.lowercase().replace(' ', '_')}")
            .pointerInput(hidCode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onKeyChange(hidCode, true, desc)
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ptr.pressed) break
                        ptr.consume()
                    }
                    pressed = false
                    onKeyChange(hidCode, false, desc)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ModifierToggleKey(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (active) Brush.verticalGradient(listOf(palette.accentBright, palette.accent))
                else Brush.verticalGradient(listOf(palette.bodyDarkTop, palette.bodyDarkBottom))
            )
            .border(
                width = if (active) 1.8.dp else 1.dp,
                color = if (active) Color.White else palette.buttonRim,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .testTag("kb_mod_${label.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) Color(0xFF041022) else palette.accentBright
            )
        )
    }
}

@Composable
private fun AddShortcutDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int, Int) -> Unit
) {
    val keyOptions = listOf(
        "A" to BluePadProtocol.Hid.A, "C" to BluePadProtocol.Hid.C,
        "D" to BluePadProtocol.Hid.D, "E" to BluePadProtocol.Hid.E,
        "F" to BluePadProtocol.Hid.F, "R" to BluePadProtocol.Hid.R,
        "S" to BluePadProtocol.Hid.S, "V" to BluePadProtocol.Hid.V,
        "W" to BluePadProtocol.Hid.W, "Z" to BluePadProtocol.Hid.Z,
        "Tab" to BluePadProtocol.Hid.TAB, "Esc" to BluePadProtocol.Hid.ESCAPE,
        "Enter" to BluePadProtocol.Hid.ENTER, "Space" to BluePadProtocol.Hid.SPACE,
        "F4" to BluePadProtocol.Hid.F4, "F5" to BluePadProtocol.Hid.F5,
        "F11" to BluePadProtocol.Hid.F11, "F12" to BluePadProtocol.Hid.F12
    )
    var label by remember { mutableStateOf("") }
    var ctrl by remember { mutableStateOf(true) }
    var shift by remember { mutableStateOf(false) }
    var alt by remember { mutableStateOf(false) }
    var meta by remember { mutableStateOf(false) }
    var selectedKeyIdx by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Keyboard Shortcut") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Shortcut Label (e.g. Save)") },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = ctrl, onCheckedChange = { ctrl = it })
                    Text("Ctrl", fontSize = 12.sp)
                    Checkbox(checked = shift, onCheckedChange = { shift = it })
                    Text("Shift", fontSize = 12.sp)
                    Checkbox(checked = alt, onCheckedChange = { alt = it })
                    Text("Alt", fontSize = 12.sp)
                    Checkbox(checked = meta, onCheckedChange = { meta = it })
                    Text("Win", fontSize = 12.sp)
                }
                Box {
                    TextButton(onClick = { expanded = true }) {
                        Text("Key: ${keyOptions[selectedKeyIdx].first}")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        keyOptions.forEachIndexed { i, (k, _) ->
                            DropdownMenuItem(
                                text = { Text(k) },
                                onClick = {
                                    selectedKeyIdx = i
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val mods = (if (ctrl) BluePadProtocol.MOD_CTRL else 0) or
                    (if (shift) BluePadProtocol.MOD_SHIFT else 0) or
                    (if (alt) BluePadProtocol.MOD_ALT else 0) or
                    (if (meta) BluePadProtocol.MOD_META else 0)
                val finalLabel = label.ifBlank {
                    buildString {
                        if (ctrl) append("Ctrl+")
                        if (shift) append("Shft+")
                        if (alt) append("Alt+")
                        if (meta) append("Win+")
                        append(keyOptions[selectedKeyIdx].first)
                    }
                }
                onSave(finalLabel, mods, keyOptions[selectedKeyIdx].second)
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
