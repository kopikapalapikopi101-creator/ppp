package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TouchpadGesture
import com.example.ui.theme.BluePadPalette
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Large central DualSense-inspired trapezoidal touchpad with electric blue neon perimeter,
 * subtle woven texture, glowing bottom strip, original BluePad emblem, and multi-finger
 * gesture recognizer (single tap, double tap, long press, two-finger tap, swipes, drag move).
 */
@Composable
fun TouchpadPanel(
    palette: BluePadPalette,
    lastGestureLabel: String,
    onMove: (dx: Float, dy: Float, fingers: Int) -> Unit,
    onGesture: (TouchpadGesture) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTouchPoint by remember { mutableStateOf<Offset?>(null) }
    var lastTapTimeMs by remember { mutableStateOf(0L) }
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnGesture by rememberUpdatedState(onGesture)

    Box(
        modifier = modifier
            .testTag("central_touchpad")
            .semantics { contentDescription = "Interactive controller touchpad" }
            .pointerInput(Unit) {
                coroutineScope {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val startPos = firstDown.position
                        val downTime = System.currentTimeMillis()
                        var maxFingers = 1
                        var movedDistance = 0f
                        var prevPos = startPos
                        var longPressFired = false
                        activeTouchPoint = startPos

                        val longPressJob = launch {
                            delay(500L)
                            if (movedDistance < 24f && maxFingers == 1) {
                                longPressFired = true
                                currentOnGesture(TouchpadGesture.LONG_PRESS)
                            }
                        }

                        var lastEndPos = startPos
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.size > maxFingers) maxFingers = pressed.size
                                if (pressed.isEmpty()) break

                                val currentAvg = pressed.fold(Offset.Zero) { acc, c -> acc + c.position } / pressed.size.toFloat()
                                val delta = currentAvg - prevPos
                                prevPos = currentAvg
                                lastEndPos = currentAvg
                                activeTouchPoint = currentAvg
                                movedDistance += abs(delta.x) + abs(delta.y)
                                if (movedDistance > 8f) {
                                    currentOnMove(delta.x, delta.y, pressed.size)
                                }
                                pressed.forEach { it.consume() }
                            }
                        } finally {
                            longPressJob.cancel()
                            activeTouchPoint = null
                        }

                        if (!longPressFired) {
                            val elapsed = System.currentTimeMillis() - downTime
                            val totalDx = lastEndPos.x - startPos.x
                            val totalDy = lastEndPos.y - startPos.y
                            val swipeThresh = 58f

                            when {
                                maxFingers >= 2 && movedDistance < 32f -> {
                                    currentOnGesture(TouchpadGesture.TWO_FINGER_TAP)
                                }
                                abs(totalDx) > swipeThresh || abs(totalDy) > swipeThresh -> {
                                    if (abs(totalDx) > abs(totalDy)) {
                                        currentOnGesture(if (totalDx > 0) TouchpadGesture.SWIPE_RIGHT else TouchpadGesture.SWIPE_LEFT)
                                    } else {
                                        currentOnGesture(if (totalDy > 0) TouchpadGesture.SWIPE_DOWN else TouchpadGesture.SWIPE_UP)
                                    }
                                }
                                movedDistance < 22f && elapsed < 380L -> {
                                    val now = System.currentTimeMillis()
                                    if (now - lastTapTimeMs < 290L) {
                                        lastTapTimeMs = 0L
                                        currentOnGesture(TouchpadGesture.DOUBLE_TAP)
                                    } else {
                                        lastTapTimeMs = now
                                        currentOnGesture(TouchpadGesture.SINGLE_TAP)
                                    }
                                }
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val inset = 6f
            val topInset = w * 0.01f
            val bottomTaper = w * 0.095f
            val corner = h * 0.10f

            val padPath = Path().apply {
                moveTo(inset + topInset + corner, inset)
                lineTo(w - inset - topInset - corner, inset)
                quadraticBezierTo(w - inset - topInset, inset, w - inset - topInset, inset + corner)
                lineTo(w - inset - bottomTaper, h - inset - corner)
                quadraticBezierTo(w - inset - bottomTaper, h - inset, w - inset - bottomTaper - corner, h - inset)
                lineTo(inset + bottomTaper + corner, h - inset)
                quadraticBezierTo(inset + bottomTaper, h - inset, inset + bottomTaper, h - inset - corner)
                lineTo(inset + topInset, inset + corner)
                quadraticBezierTo(inset + topInset, inset, inset + topInset + corner, inset)
                close()
            }

            // Soft electric neon perimeter bloom
            drawPath(
                path = padPath,
                color = palette.accentGlow.copy(alpha = 0.28f),
                style = Stroke(width = 16f, join = StrokeJoin.Round)
            )
            drawPath(
                path = padPath,
                color = palette.accent.copy(alpha = 0.72f),
                style = Stroke(width = 6f, join = StrokeJoin.Round)
            )

            // Dark carbon-matte surface
            drawPath(
                path = padPath,
                brush = Brush.verticalGradient(
                    colors = listOf(palette.touchpadTop, palette.touchpadBottom)
                )
            )

            // Crisp neon inner rim
            drawPath(
                path = padPath,
                brush = Brush.verticalGradient(
                    colors = listOf(palette.accentBright.copy(alpha = 0.9f), palette.accent)
                ),
                style = Stroke(width = 2.6f, join = StrokeJoin.Round)
            )

            // Bottom bright horizontal accent flare inside touchpad
            val flareY = h * 0.80f
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.accent.copy(alpha = 0.6f),
                        palette.accentBright,
                        palette.accent.copy(alpha = 0.6f),
                        Color.Transparent
                    ),
                    startX = w * 0.16f,
                    endX = w * 0.84f
                ),
                start = Offset(w * 0.16f, flareY),
                end = Offset(w * 0.84f, flareY),
                strokeWidth = 3.5f
            )

            // Active finger ripple highlight
            activeTouchPoint?.let { pt ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accentBright.copy(alpha = 0.35f), Color.Transparent),
                        center = pt,
                        radius = 42f
                    ),
                    radius = 42f,
                    center = pt
                )
            }
        }

        // Original BluePad crest in center of touchpad
        BluePadEmblem(
            accent = palette.accent,
            accentBright = palette.accentBright,
            size = 46.dp,
            monochromeWhite = true,
            glow = false,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (lastGestureLabel != "Ready") {
            Text(
                text = lastGestureLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.accentBright.copy(alpha = 0.85f)
                ),
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            )
        }
    }
}
