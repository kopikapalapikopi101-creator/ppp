package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BluePadPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * True 360-degree analog thumbstick with illuminated neon ring, knurled textured rim,
 * independent multi-touch pointer tracking, and spring return-to-center.
 */
@Composable
fun AnalogStick(
    label: String,
    palette: BluePadPalette,
    size: Dp,
    testTag: String,
    onAxisChange: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var targetNormalized by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }
    val currentOnAxisChange by rememberUpdatedState(onAxisChange)

    val animatedOffset by animateOffsetAsState(
        targetValue = targetNormalized,
        animationSpec = if (isActive) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f)
        },
        label = "stick_offset"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .testTag(testTag)
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val activeId = down.id
                    isActive = true
                    var lastSentX = Float.NaN
                    var lastSentY = Float.NaN

                    fun updateFromPosition(pos: Offset) {
                        val center = Offset(this@pointerInput.size.width / 2f, this@pointerInput.size.height / 2f)
                        val maxRadius = (minOf(this@pointerInput.size.width, this@pointerInput.size.height) * 0.28f).coerceAtLeast(1f)
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        val clampedDist = dist.coerceAtMost(maxRadius)
                        val nx = if (dist > 0f) (dx / dist) * (clampedDist / maxRadius) else 0f
                        val ny = if (dist > 0f) (dy / dist) * (clampedDist / maxRadius) else 0f
                        targetNormalized = Offset(nx, ny)
                        val changedEnough = lastSentX.isNaN() ||
                            kotlin.math.abs(nx - lastSentX) > 0.004f ||
                            kotlin.math.abs(ny - lastSentY) > 0.004f
                        if (changedEnough) {
                            lastSentX = nx
                            lastSentY = ny
                            currentOnAxisChange(nx, ny)
                        }
                    }

                    try {
                        updateFromPosition(down.position)
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val pointer = event.changes.firstOrNull { it.id == activeId } ?: break
                            if (!pointer.pressed) {
                                pointer.consume()
                                break
                            }
                            updateFromPosition(pointer.position)
                            pointer.consume()
                        }
                    } finally {
                        isActive = false
                        targetNormalized = Offset.Zero
                        currentOnAxisChange(0f, 0f)
                    }
                }
            }
    ) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val outerR = minOf(this.size.width, this.size.height) / 2f
        val ringR = outerR * 0.80f
        val maxTravel = outerR * 0.28f
        val knobCenter = Offset(
            x = center.x + animatedOffset.x * maxTravel,
            y = center.y + animatedOffset.y * maxTravel
        )
        val knobR = outerR * 0.62f

        // 1. Deep circular well recess
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.bodyRecess, Color(0xFF0A0E17), Color(0xFF1C2436)),
                center = center,
                radius = outerR
            ),
            radius = outerR,
            center = center
        )

        // 2. Soft electric neon outer halo bloom
        val glowAlpha = if (isActive) 0.55f else 0.34f
        drawCircle(
            color = palette.accentGlow.copy(alpha = glowAlpha),
            radius = ringR,
            center = center,
            style = Stroke(width = outerR * 0.16f)
        )
        drawCircle(
            color = palette.accent.copy(alpha = if (isActive) 0.95f else 0.78f),
            radius = ringR,
            center = center,
            style = Stroke(width = outerR * 0.068f)
        )
        drawCircle(
            color = palette.accentBright.copy(alpha = if (isActive) 1f else 0.88f),
            radius = ringR,
            center = center,
            style = Stroke(width = outerR * 0.025f)
        )

        // 3. Directional inner glow cue when tilted
        if (animatedOffset.getDistance() > 0.05f) {
            drawLine(
                color = palette.accentBright.copy(alpha = 0.35f),
                start = center,
                end = knobCenter,
                strokeWidth = outerR * 0.05f
            )
        }

        // 4. Cast shadow under concave thumb cap
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
                center = Offset(knobCenter.x + 2f, knobCenter.y + 5f),
                radius = knobR * 1.18f
            ),
            radius = knobR * 1.18f,
            center = Offset(knobCenter.x + 2f, knobCenter.y + 5f)
        )

        // 5. Outer rubberized rim of thumbstick cap
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF333C4D), Color(0xFF171C26), Color(0xFF0A0D13)),
                center = Offset(knobCenter.x - knobR * 0.25f, knobCenter.y - knobR * 0.25f),
                radius = knobR * 1.2f
            ),
            radius = knobR,
            center = knobCenter
        )

        // 6. Subtle knurled grip tick dots around rubber ring
        val tickCount = 24
        val tickR = knobR * 0.88f
        val tickDotSize = (outerR * 0.014f).coerceIn(1.2f, 2.6f)
        for (i in 0 until tickCount) {
            val angle = (2.0 * PI * i) / tickCount
            val tx = knobCenter.x + (cos(angle) * tickR).toFloat()
            val ty = knobCenter.y + (sin(angle) * tickR).toFloat()
            drawCircle(
                color = if (isActive) palette.accentBright.copy(alpha = 0.32f) else Color(0xFF4F5A70).copy(alpha = 0.4f),
                radius = tickDotSize,
                center = Offset(tx, ty)
            )
        }

        // 7. Concave glossy inner dome
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF10151F), Color(0xFF1C2330), Color(0xFF0B0E14)),
                center = Offset(knobCenter.x + knobR * 0.14f, knobCenter.y + knobR * 0.14f),
                radius = knobR * 0.72f
            ),
            radius = knobR * 0.70f,
            center = knobCenter
        )

        // 8. Fine beveled inner ring highlight
        drawCircle(
            color = if (isActive) palette.accentBright.copy(alpha = 0.5f) else Color(0xFF5D6A85).copy(alpha = 0.45f),
            radius = knobR * 0.70f,
            center = knobCenter,
            style = Stroke(width = 1.6f)
        )
    }
}
