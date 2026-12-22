package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.protocol.BluePadProtocol
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBluePadPalette
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun MouseModeScreen(
    settings: AppSettings,
    onMouseMove: (Float, Float) -> Unit,
    onMouseScroll: (Int, Int) -> Unit,
    onMouseButton: (Int, Boolean) -> Unit,
    onMouseDoubleClick: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onAccelerationChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current
    var activeCursorPoint by remember { mutableStateOf<Offset?>(null) }
    var lastTapMs by remember { mutableStateOf(0L) }
    var fingerHint by remember { mutableStateOf("Drag to move • Tap click • 2-finger scroll") }
    var scrollAccum by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Spacious Trackpad + Physical Left / Middle / Right Buttons
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(listOf(palette.touchpadTop, palette.touchpadBottom))
                    )
                    .border(
                        width = 1.8.dp,
                        brush = Brush.verticalGradient(listOf(palette.accentBright.copy(alpha = 0.85f), palette.accent)),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .testTag("mouse_trackpad_surface")
                    .pointerInput(Unit) {
                        coroutineScope {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downTime = System.currentTimeMillis()
                                var prevAvg = down.position
                                var maxFingers = 1
                                var totalMove = 0f
                                var dragLocked = false
                                activeCursorPoint = down.position

                                val longPressJob = launch {
                                    delay(450L)
                                    if (totalMove < 18f && maxFingers == 1) {
                                        dragLocked = true
                                        fingerHint = "Dragging (Left Hold)"
                                        onMouseButton(BluePadProtocol.MOUSE_LEFT, true)
                                    }
                                }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size > maxFingers) maxFingers = pressed.size
                                    if (pressed.isEmpty()) break

                                    val avg = pressed.fold(Offset.Zero) { acc, c -> acc + c.position } / pressed.size.toFloat()
                                    val delta = avg - prevAvg
                                    prevAvg = avg
                                    activeCursorPoint = avg
                                    totalMove += abs(delta.x) + abs(delta.y)

                                    if (pressed.size >= 2) {
                                        scrollAccum += -delta.y
                                        if (abs(scrollAccum) >= 14f) {
                                            val steps = (scrollAccum / 14f).toInt()
                                            scrollAccum -= steps * 14f
                                            onMouseScroll(steps, 0)
                                            fingerHint = "Two-Finger Scroll"
                                        }
                                    } else {
                                        onMouseMove(delta.x, delta.y)
                                    }
                                    pressed.forEach { it.consume() }
                                }

                                longPressJob.cancel()
                                activeCursorPoint = null
                                scrollAccum = 0f

                                if (dragLocked) {
                                    onMouseButton(BluePadProtocol.MOUSE_LEFT, false)
                                    fingerHint = "Drag released"
                                } else if (totalMove < 16f && (System.currentTimeMillis() - downTime) < 350L) {
                                    if (maxFingers >= 2) {
                                        onMouseButton(BluePadProtocol.MOUSE_RIGHT, true)
                                        onMouseButton(BluePadProtocol.MOUSE_RIGHT, false)
                                        fingerHint = "Right Click"
                                    } else {
                                        val now = System.currentTimeMillis()
                                        if (now - lastTapMs < 290L) {
                                            lastTapMs = 0L
                                            onMouseDoubleClick()
                                            fingerHint = "Double Click"
                                        } else {
                                            lastTapMs = now
                                            onMouseButton(BluePadProtocol.MOUSE_LEFT, true)
                                            onMouseButton(BluePadProtocol.MOUSE_LEFT, false)
                                            fingerHint = "Left Click"
                                        }
                                    }
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle precision grid dots
                    val stepX = size.width / 12f
                    val stepY = size.height / 6f
                    val dotColor = palette.accent.copy(alpha = 0.14f)
                    for (ix in 1..11) {
                        for (iy in 1..5) {
                            drawCircle(dotColor, radius = 2.2f, center = Offset(ix * stepX, iy * stepY))
                        }
                    }
                    activeCursorPoint?.let { pt ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(palette.accentBright.copy(alpha = 0.45f), Color.Transparent),
                                center = pt,
                                radius = 56f
                            ),
                            radius = 56f,
                            center = pt
                        )
                        drawCircle(color = palette.accentBright, radius = 8f, center = pt)
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = palette.accentBright.copy(alpha = 0.35f),
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = fingerHint,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = palette.textSecondary.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    )
                }
            }

            // Mouse click buttons row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MouseClickPad(
                    label = "LEFT CLICK",
                    testTag = "mouse_left_click",
                    onPressedChange = { onMouseButton(BluePadProtocol.MOUSE_LEFT, it) },
                    modifier = Modifier.weight(1.3f)
                )
                MouseClickPad(
                    label = "DOUBLE",
                    testTag = "mouse_double_click",
                    onPressedChange = { pressed -> if (pressed) onMouseDoubleClick() },
                    modifier = Modifier.weight(0.9f)
                )
                MouseClickPad(
                    label = "RIGHT CLICK",
                    testTag = "mouse_right_click",
                    onPressedChange = { onMouseButton(BluePadProtocol.MOUSE_RIGHT, it) },
                    modifier = Modifier.weight(1.3f)
                )
            }
        }

        // Right Column: Dedicated Scroll Strip + Tuning Panel
        Row(
            modifier = Modifier
                .width(248.dp)
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Vertical scroll strip
            var scrollStripAccum by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.bodyDarkTop)
                    .border(1.dp, palette.divider, RoundedCornerShape(18.dp))
                    .testTag("mouse_scroll_strip")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var prevY = down.position.y
                            down.consume()
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ptr.pressed) break
                                val dy = ptr.position.y - prevY
                                prevY = ptr.position.y
                                scrollStripAccum += -dy
                                if (abs(scrollStripAccum) >= 12f) {
                                    val steps = (scrollStripAccum / 12f).toInt()
                                    scrollStripAccum -= steps * 12f
                                    onMouseScroll(steps, 0)
                                }
                                ptr.consume()
                            }
                            scrollStripAccum = 0f
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.SwapVert,
                        contentDescription = "Scroll strip",
                        tint = palette.accentBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "SCROLL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = palette.textSecondary,
                            fontSize = 8.5.sp
                        )
                    )
                }
            }

            // Live mouse tuning panel
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.bodyDarkTop.copy(alpha = 0.9f))
                    .border(1.dp, palette.divider, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Mouse,
                        contentDescription = null,
                        tint = palette.accentBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Pointer Tuning",
                        style = MaterialTheme.typography.titleSmall.copy(color = palette.textPrimary)
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sensitivity", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Text(
                            text = String.format("%.2fx", settings.mouseSensitivity),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.accentBright
                            )
                        )
                    }
                    Slider(
                        value = settings.mouseSensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.4f..3.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accentBright,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.divider
                        ),
                        modifier = Modifier.testTag("mouse_sensitivity_slider")
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Acceleration", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Text(
                            text = String.format("%.2fx", settings.mouseAcceleration),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = palette.accentBright
                            )
                        )
                    }
                    Slider(
                        value = settings.mouseAcceleration,
                        onValueChange = onAccelerationChange,
                        valueRange = 1.0f..2.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accentBright,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.divider
                        ),
                        modifier = Modifier.testTag("mouse_acceleration_slider")
                    )
                }

                Text(
                    text = "Tip: Long-press on trackpad to hold left-click & drag windows.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = palette.textSecondary)
                )
            }
        }
    }
}

@Composable
private fun MouseClickPad(
    label: String,
    testTag: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (pressed) {
                    Brush.verticalGradient(listOf(palette.accent, palette.accentDeep))
                } else {
                    Brush.verticalGradient(listOf(palette.buttonTop, palette.buttonBottom))
                }
            )
            .border(
                width = if (pressed) 1.8.dp else 1.dp,
                color = if (pressed) palette.accentBright else palette.buttonRim,
                shape = RoundedCornerShape(16.dp)
            )
            .testTag(testTag)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressedChange(true)
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ptr = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ptr.pressed) break
                        ptr.consume()
                    }
                    pressed = false
                    onPressedChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 0.5.sp
            )
        )
    }
}
