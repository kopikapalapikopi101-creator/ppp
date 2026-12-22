package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.model.GamepadLiveState
import com.example.model.LogicalButton
import com.example.model.TouchpadGesture
import com.example.ui.components.ActionButtonCluster
import com.example.ui.components.AnalogStick
import com.example.ui.components.AnalogTriggerButton
import com.example.ui.components.BluePadEmblem
import com.example.ui.components.DPadControl
import com.example.ui.components.DualSenseChassisBackground
import com.example.ui.components.ShoulderBumperButton
import com.example.ui.components.TouchpadPanel
import androidx.compose.foundation.clickable
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.theme.LocalBluePadPalette

@Composable
fun GamepadScreen(
    isConnected: Boolean,
    settings: AppSettings,
    liveInput: GamepadLiveState,
    isFullscreen: Boolean,
    onEnterFullscreen: () -> Unit,
    onExitFullscreen: () -> Unit,
    onLeftStickChange: (Float, Float) -> Unit,
    onRightStickChange: (Float, Float) -> Unit,
    onL2Change: (Float, Boolean) -> Unit,
    onR2Change: (Float, Boolean) -> Unit,
    onButtonState: (LogicalButton, Boolean) -> Unit,
    onCenterButtonClick: () -> Unit,
    onTouchpadMove: (Float, Float, Int) -> Unit,
    onTouchpadGesture: (TouchpadGesture) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalBluePadPalette.current
    val btnScale = settings.buttonScale.coerceIn(0.8f, 1.25f)
    val btnOpacity = settings.buttonOpacity.coerceIn(0.5f, 1.0f)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight

        // Responsive unit sizes tuned to preserve reference proportions on every phone/tablet
        val dpadSize = (minOf(w * 0.19f, h * 0.46f) * btnScale).coerceIn(104.dp, 168.dp)
        val stickSize = (minOf(w * 0.155f, h * 0.42f)).coerceIn(88.dp, 146.dp)
        val faceBtnSize = (minOf(w * 0.068f, h * 0.165f) * btnScale).coerceIn(42.dp, 62.dp)
        val shoulderW = (w * 0.092f).coerceIn(66.dp, 98.dp)
        val shoulderH = (h * 0.135f).coerceIn(36.dp, 48.dp)
        val touchW = (w * 0.37f).coerceIn(200.dp, 380.dp)
        val touchH = (h * 0.46f).coerceIn(108.dp, 178.dp)
        val centerBtnSize = (h * 0.18f).coerceIn(48.dp, 68.dp)

        // 1. Sculpted DualSense-inspired chassis background
        DualSenseChassisBackground(
            palette = palette,
            isConnected = isConnected,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top Shoulder Triggers & Bumpers (L2/L1 left, R1/R2 right)
        AnalogTriggerButton(
            label = "L2",
            palette = palette,
            tapForFull = settings.triggerTapForFull,
            isRightSide = false,
            width = shoulderW,
            height = shoulderH,
            opacity = btnOpacity,
            testTag = "btn_l2",
            onPressureChange = onL2Change,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = w * 0.088f, y = h * 0.075f)
                .rotate(-10f)
        )
        ShoulderBumperButton(
            label = "L1",
            palette = palette,
            width = shoulderW,
            height = shoulderH,
            opacity = btnOpacity,
            testTag = "btn_l1",
            onPressedChange = { onButtonState(LogicalButton.L1, it) },
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = w * 0.205f, y = h * 0.085f)
                .rotate(6f)
        )
        ShoulderBumperButton(
            label = "R1",
            palette = palette,
            width = shoulderW,
            height = shoulderH,
            opacity = btnOpacity,
            testTag = "btn_r1",
            onPressedChange = { onButtonState(LogicalButton.R1, it) },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = -(w * 0.205f), y = h * 0.085f)
                .rotate(-6f)
        )
        AnalogTriggerButton(
            label = "R2",
            palette = palette,
            tapForFull = settings.triggerTapForFull,
            isRightSide = true,
            width = shoulderW,
            height = shoulderH,
            opacity = btnOpacity,
            testTag = "btn_r2",
            onPressureChange = onR2Change,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = -(w * 0.088f), y = h * 0.075f)
                .rotate(10f)
        )

        // 3. Left Section: 4-way D-Pad
        DPadControl(
            palette = palette,
            size = dpadSize,
            opacity = btnOpacity,
            onDirectionState = onButtonState,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = w * 0.068f, y = -(h * 0.01f))
        )

        // 4. Right Section: Diamond Action Buttons (Triangle/Y, Square/X, Circle/B, Cross/A)
        val extraSpacingFactor = ((settings.buttonSpacing - 1.0f).coerceAtLeast(0f)) * 0.028f
        val actionRightInset = (w * (0.048f - extraSpacingFactor * 0.4f)).coerceAtLeast(12.dp)
        ActionButtonCluster(
            palette = palette,
            buttonSize = faceBtnSize,
            opacity = btnOpacity,
            spacingMultiplier = settings.buttonSpacing,
            onButtonState = onButtonState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = -actionRightInset, y = -(h * 0.01f))
        )

        // 5. Center Section: Large Glowing Touchpad
        TouchpadPanel(
            palette = palette,
            lastGestureLabel = liveInput.lastTouchGestureLabel,
            onMove = onTouchpadMove,
            onGesture = onTouchpadGesture,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = h * 0.055f)
                .width(touchW)
                .height(touchH)
        )

        // 6. Lower Analog Sticks flanking the middle function buttons
        AnalogStick(
            label = "Left analog stick",
            palette = palette,
            size = stickSize,
            testTag = "left_analog_stick",
            onAxisChange = onLeftStickChange,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = -(w * 0.175f), y = -(h * 0.08f))
        )
        AnalogStick(
            label = "Right analog stick",
            palette = palette,
            size = stickSize,
            testTag = "right_analog_stick",
            onAxisChange = onRightStickChange,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = (w * 0.175f), y = -(h * 0.08f))
        )

        // 7. Center Function Row: SELECT • BluePad Center • START
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = h * 0.21f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CenterPillButton(
                label = "SELECT",
                isStart = false,
                opacity = btnOpacity,
                testTag = "btn_select",
                onPressedChange = { onButtonState(LogicalButton.SELECT, it) }
            )
            BluePadCenterButton(
                size = centerBtnSize,
                opacity = btnOpacity,
                onClick = onCenterButtonClick
            )
            CenterPillButton(
                label = "START",
                isStart = true,
                opacity = btnOpacity,
                testTag = "btn_start",
                onPressedChange = { onButtonState(LogicalButton.START, it) }
            )
        }

        // 8. Top-left Fullscreen toggle (normal mode) or accessible BACK pill (immersive fullscreen)
        if (isFullscreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 8.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.bodyDarkTop.copy(alpha = 0.88f))
                    .border(1.dp, palette.accentBright.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onExitFullscreen)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("gamepad_fullscreen_back_button")
                    .semantics { contentDescription = "Exit fullscreen gamepad mode" },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "BACK",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.8.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 8.dp, top = 4.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.bodyDarkTop.copy(alpha = 0.80f))
                    .border(1.dp, palette.buttonRim.copy(alpha = 0.9f), RoundedCornerShape(18.dp))
                    .clickable(onClick = onEnterFullscreen)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("gamepad_fullscreen_button")
                    .semantics { contentDescription = "Enter fullscreen gamepad mode" },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = null,
                        tint = palette.accentBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "FULL",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.6.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CenterPillButton(
    label: String,
    isStart: Boolean,
    opacity: Float,
    testTag: String,
    onPressedChange: (Boolean) -> Unit
) {
    val palette = LocalBluePadPalette.current
    var pressed by remember { mutableStateOf(false) }
    val latestOnPressedChange by rememberUpdatedState(onPressedChange)

    Box(
        modifier = Modifier
            .height(34.dp)
            .graphicsLayer { alpha = opacity }
            .clip(RoundedCornerShape(17.dp))
            .background(
                if (pressed) {
                    Brush.verticalGradient(listOf(palette.accent, palette.accentDeep))
                } else {
                    Brush.verticalGradient(listOf(palette.buttonTop, palette.buttonBottom))
                }
            )
            .border(
                width = if (pressed) 1.5.dp else 1.dp,
                color = if (pressed) palette.accentBright else palette.buttonRim,
                shape = RoundedCornerShape(17.dp)
            )
            .testTag(testTag)
            .semantics { contentDescription = "$label button" }
            .pointerInput(testTag) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val id = down.id
                    pressed = true
                    latestOnPressedChange(true)
                    down.consume()
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val p = ev.changes.firstOrNull { it.id == id } ?: break
                            if (!p.pressed) {
                                p.consume()
                                break
                            }
                            p.consume()
                        }
                    } finally {
                        pressed = false
                        latestOnPressedChange(false)
                    }
                }
            }
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isStart) Icons.Filled.PlayArrow else Icons.Filled.Stop,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(if (isStart) 13.dp else 10.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.6.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BluePadCenterButton(
    size: Dp,
    opacity: Float,
    onClick: () -> Unit
) {
    val palette = LocalBluePadPalette.current
    var pressed by remember { mutableStateOf(false) }
    val latestOnClick by rememberUpdatedState(onClick)

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = if (pressed) 0.92f else 1f
                scaleY = if (pressed) 0.92f else 1f
                alpha = opacity
            }
            .testTag("btn_bluepad_center")
            .semantics { contentDescription = "BluePad center function button" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val id = down.id
                    pressed = true
                    down.consume()
                    var releasedCleanly = false
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val p = ev.changes.firstOrNull { it.id == id } ?: break
                            if (!p.pressed) {
                                p.consume()
                                releasedCleanly = true
                                break
                            }
                            p.consume()
                        }
                    } finally {
                        pressed = false
                    }
                    if (releasedCleanly) {
                        latestOnClick()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = minOf(this.size.width, this.size.height) / 2f
            drawCircle(
                color = if (pressed) palette.accentBright.copy(alpha = 0.45f) else palette.accent.copy(alpha = 0.18f),
                radius = r * 1.06f,
                center = c
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFF283247), palette.bodyDarkTop, Color(0xFF0A0E17)),
                    center = Offset(c.x - r * 0.2f, c.y - r * 0.2f),
                    radius = r * 1.2f
                ),
                radius = r * 0.94f,
                center = c
            )
            drawCircle(
                color = if (pressed) palette.accentBright else palette.buttonRim,
                radius = r * 0.94f,
                center = c,
                style = Stroke(width = if (pressed) 2.5f else 1.5f)
            )
        }
        BluePadEmblem(
            accent = palette.accent,
            accentBright = palette.accentBright,
            size = size * 0.56f,
            monochromeWhite = !pressed,
            glow = pressed
        )
    }
}
