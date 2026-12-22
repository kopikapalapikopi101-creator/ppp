package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.ui.theme.BluePadPalette
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.abs

/**
 * Analog Trigger (L2 / R2):
 * Slide horizontally (or vertically) inside the trigger capsule to modulate 0-100% pressure,
 * with live neon liquid fill gauge. When [tapForFull] is enabled, a quick stationary tap
 * outputs 100% pressure immediately while sliding smoothly adjusts intermediate values.
 */
@Composable
fun AnalogTriggerButton(
    label: String,
    palette: BluePadPalette,
    tapForFull: Boolean,
    isRightSide: Boolean,
    width: Dp,
    height: Dp,
    opacity: Float,
    testTag: String,
    onPressureChange: (Float, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var pressure by remember { mutableFloatStateOf(0f) }
    var isPressed by remember { mutableStateOf(false) }
    val currentOnPressureChange by rememberUpdatedState(onPressureChange)
    val currentTapForFull by rememberUpdatedState(tapForFull)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(70),
        label = "trigger_scale"
    )

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = opacity
            }
            .testTag(testTag)
            .semantics { contentDescription = "$label analog trigger" }
            .pointerInput(isRightSide) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val activeId = down.id
                    val startX = down.position.x
                    val startY = down.position.y
                    var moved = false
                    isPressed = true

                    try {
                        val w = this@pointerInput.size.width.coerceAtLeast(1).toFloat()
                        val initialSlide = if (isRightSide) {
                            (down.position.x / w).coerceIn(0f, 1f)
                        } else {
                            ((w - down.position.x) / w).coerceIn(0f, 1f)
                        }
                        pressure = if (currentTapForFull) 1f else initialSlide.coerceAtLeast(0.15f)
                        currentOnPressureChange(pressure, true)
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val ptr = event.changes.firstOrNull { it.id == activeId } ?: break
                            if (!ptr.pressed) {
                                ptr.consume()
                                break
                            }
                            val dragDist = abs(ptr.position.x - startX) + abs(ptr.position.y - startY)
                            if (dragDist > 8f) {
                                moved = true
                            }
                            if (moved || !currentTapForFull) {
                                val horiz = if (isRightSide) {
                                    (ptr.position.x / w).coerceIn(0f, 1f)
                                } else {
                                    ((w - ptr.position.x) / w).coerceIn(0f, 1f)
                                }
                                val vert = (ptr.position.y / this@pointerInput.size.height.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                                val computed = maxOf(horiz, vert * 0.9f).coerceIn(0f, 1f)
                                if (abs(computed - pressure) > 0.01f) {
                                    pressure = computed
                                    currentOnPressureChange(computed, false)
                                }
                            }
                            ptr.consume()
                        }
                    } finally {
                        isPressed = false
                        pressure = 0f
                        currentOnPressureChange(0f, false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = size.height / 2f
            // Drop shadow onto white shell
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(0f, 3f),
                size = size,
                cornerRadius = CornerRadius(r)
            )
            // Glossy obsidian body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(palette.buttonTop, palette.buttonBottom)
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(r)
            )
            // Live analog neon pressure fill
            if (pressure > 0.01f) {
                val fillW = (size.width * pressure).coerceAtLeast(size.height * 0.35f).coerceAtMost(size.width)
                val fillLeft = if (isRightSide) 0f else size.width - fillW
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(palette.accentDeep.copy(alpha = 0.85f), palette.accentBright.copy(alpha = 0.9f))
                    ),
                    topLeft = Offset(fillLeft + 2f, 2f),
                    size = Size((fillW - 4f).coerceAtLeast(0f), size.height - 4f),
                    cornerRadius = CornerRadius(r - 2f)
                )
            }
            // Crisp bevel border
            drawRoundRect(
                color = if (isPressed) palette.accentBright else palette.buttonRim,
                topLeft = Offset(1f, 1f),
                size = Size(size.width - 2f, size.height - 2f),
                cornerRadius = CornerRadius(r),
                style = Stroke(width = if (isPressed) 2.6f else 1.8f)
            )
        }

        Text(
            text = if (isPressed && pressure > 0.02f) "${(pressure * 100).toInt()}%" else label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = if (isPressed) JetBrainsMonoFontFamily else MaterialTheme.typography.labelLarge.fontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isPressed) Color.White else Color(0xFFE7EEFF)
            ),
            maxLines = 1
        )
    }
}

/** Digital shoulder bumper button (L1 / R1) with independent multi-touch press tracking. */
@Composable
fun ShoulderBumperButton(
    label: String,
    palette: BluePadPalette,
    width: Dp,
    height: Dp,
    opacity: Float,
    testTag: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var isPressed by remember { mutableStateOf(false) }
    val currentOnPressedChange by rememberUpdatedState(onPressedChange)
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(70),
        label = "bumper_scale"
    )

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = opacity
            }
            .testTag(testTag)
            .semantics { contentDescription = "$label shoulder button" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val activeId = down.id
                    isPressed = true
                    currentOnPressedChange(true)
                    down.consume()

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val ptr = event.changes.firstOrNull { it.id == activeId } ?: break
                            if (!ptr.pressed) {
                                ptr.consume()
                                break
                            }
                            ptr.consume()
                        }
                    } finally {
                        isPressed = false
                        currentOnPressedChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = size.height / 2f
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset(0f, 3f),
                size = size,
                cornerRadius = CornerRadius(r)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    if (isPressed) listOf(palette.accent, palette.accentDeep)
                    else listOf(palette.buttonTop, palette.buttonBottom)
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(r)
            )
            drawRoundRect(
                color = if (isPressed) palette.accentBright else palette.buttonRim,
                topLeft = Offset(1f, 1f),
                size = Size(size.width - 2f, size.height - 2f),
                cornerRadius = CornerRadius(r),
                style = Stroke(width = if (isPressed) 2.5f else 1.8f)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            ),
            maxLines = 1
        )
    }
}
