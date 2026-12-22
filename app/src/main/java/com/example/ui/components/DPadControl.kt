package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.LogicalButton
import com.example.ui.theme.BluePadPalette
import kotlin.math.abs

/**
 * DualSense-inspired 4-direction D-Pad with sculpted inward-pointing dark wedge caps.
 * Tracks every active finger independently so simultaneous diagonal input (e.g. Up+Right) works cleanly.
 */
@Composable
fun DPadControl(
    palette: BluePadPalette,
    size: Dp,
    opacity: Float,
    onDirectionState: (LogicalButton, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDirs by remember { mutableStateOf(emptySet<LogicalButton>()) }
    val currentOnDirectionState by rememberUpdatedState(onDirectionState)

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { alpha = opacity }
            .testTag("dpad_control")
            .semantics { contentDescription = "Directional pad" }
            .pointerInput(Unit) {
                val allDirs = listOf(
                    LogicalButton.DPAD_UP,
                    LogicalButton.DPAD_DOWN,
                    LogicalButton.DPAD_LEFT,
                    LogicalButton.DPAD_RIGHT
                )
                val pointerDirections = mutableMapOf<PointerId, Set<LogicalButton>>()

                fun syncActiveDirs(newDirs: Set<LogicalButton>) {
                    if (newDirs != activeDirs) {
                        allDirs.forEach { dir ->
                            val was = dir in activeDirs
                            val now = dir in newDirs
                            if (was != now) currentOnDirectionState(dir, now)
                        }
                        activeDirs = newDirs
                    }
                }

                try {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val w = this@pointerInput.size.width.toFloat()
                            val h = this@pointerInput.size.height.toFloat()
                            val cx = w / 2f
                            val cy = h / 2f
                            val deadRadius = minOf(w, h) * 0.11f

                            val presentIds = mutableSetOf<PointerId>()
                            for (change in event.changes) {
                                presentIds.add(change.id)
                                if (change.pressed) {
                                    val dx = change.position.x - cx
                                    val dy = change.position.y - cy
                                    val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                    val dirsForPointer = if (dist >= deadRadius) {
                                        val absX = abs(dx)
                                        val absY = abs(dy)
                                        buildSet {
                                            if (absX > absY * 0.42f) {
                                                add(if (dx < 0) LogicalButton.DPAD_LEFT else LogicalButton.DPAD_RIGHT)
                                            }
                                            if (absY > absX * 0.42f) {
                                                add(if (dy < 0) LogicalButton.DPAD_UP else LogicalButton.DPAD_DOWN)
                                            }
                                        }
                                    } else emptySet()
                                    pointerDirections[change.id] = dirsForPointer
                                    change.consume()
                                } else {
                                    pointerDirections.remove(change.id)
                                }
                            }
                            pointerDirections.keys.retainAll(presentIds)

                            val mergedDirs = buildSet {
                                pointerDirections.values.forEach { addAll(it) }
                            }
                            syncActiveDirs(mergedDirs)
                        }
                    }
                } finally {
                    pointerDirections.clear()
                    syncActiveDirs(emptySet())
                }
            }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        fun drawWedge(
            direction: LogicalButton,
            tipOffset: Offset,
            backCenter: Offset,
            halfWidth: Float,
            isVertical: Boolean
        ) {
            val pressed = direction in activeDirs
            val path = Path().apply {
                if (isVertical) {
                    val dirY = if (backCenter.y < tipOffset.y) -1f else 1f
                    moveTo(cx, tipOffset.y)
                    lineTo(cx - halfWidth, tipOffset.y + dirY * (w * 0.14f))
                    lineTo(cx - halfWidth, backCenter.y - dirY * (w * 0.04f))
                    quadraticBezierTo(cx, backCenter.y + dirY * (w * 0.04f), cx + halfWidth, backCenter.y - dirY * (w * 0.04f))
                    lineTo(cx + halfWidth, tipOffset.y + dirY * (w * 0.14f))
                    close()
                } else {
                    val dirX = if (backCenter.x < tipOffset.x) -1f else 1f
                    moveTo(tipOffset.x, cy)
                    lineTo(tipOffset.x + dirX * (w * 0.14f), cy - halfWidth)
                    lineTo(backCenter.x - dirX * (w * 0.04f), cy - halfWidth)
                    quadraticBezierTo(backCenter.x + dirX * (w * 0.04f), cy, backCenter.x - dirX * (w * 0.04f), cy + halfWidth)
                    lineTo(tipOffset.x + dirX * (w * 0.14f), cy + halfWidth)
                    close()
                }
            }

            // Soft drop shadow
            drawPath(
                path = path,
                color = Color.Black.copy(alpha = 0.42f),
                style = Stroke(width = 7f, join = StrokeJoin.Round)
            )
            // Sculpted wedge body
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    if (pressed) listOf(palette.accent, palette.accentDeep)
                    else listOf(palette.buttonTop, palette.buttonBottom)
                )
            )
            drawPath(
                path = path,
                color = if (pressed) palette.accentBright else palette.buttonRim.copy(alpha = 0.85f),
                style = Stroke(width = if (pressed) 2.5f else 1.5f, join = StrokeJoin.Round)
            )

            // Crisp small directional arrow glyph inside wedge
            val arrowColor = if (pressed) Color.White else Color(0xFFE7EEFF)
            val aSize = w * 0.042f
            val arrowCenter = Offset(
                (tipOffset.x + backCenter.x) / 2f,
                (tipOffset.y + backCenter.y) / 2f
            )
            val arrowPath = Path().apply {
                when (direction) {
                    LogicalButton.DPAD_UP -> {
                        moveTo(arrowCenter.x, arrowCenter.y - aSize)
                        lineTo(arrowCenter.x - aSize * 0.9f, arrowCenter.y + aSize * 0.7f)
                        lineTo(arrowCenter.x + aSize * 0.9f, arrowCenter.y + aSize * 0.7f)
                    }
                    LogicalButton.DPAD_DOWN -> {
                        moveTo(arrowCenter.x, arrowCenter.y + aSize)
                        lineTo(arrowCenter.x - aSize * 0.9f, arrowCenter.y - aSize * 0.7f)
                        lineTo(arrowCenter.x + aSize * 0.9f, arrowCenter.y - aSize * 0.7f)
                    }
                    LogicalButton.DPAD_LEFT -> {
                        moveTo(arrowCenter.x - aSize, arrowCenter.y)
                        lineTo(arrowCenter.x + aSize * 0.7f, arrowCenter.y - aSize * 0.9f)
                        lineTo(arrowCenter.x + aSize * 0.7f, arrowCenter.y + aSize * 0.9f)
                    }
                    else -> {
                        moveTo(arrowCenter.x + aSize, arrowCenter.y)
                        lineTo(arrowCenter.x - aSize * 0.7f, arrowCenter.y - aSize * 0.9f)
                        lineTo(arrowCenter.x - aSize * 0.7f, arrowCenter.y + aSize * 0.9f)
                    }
                }
                close()
            }
            drawPath(arrowPath, color = arrowColor)
        }

        val halfW = w * 0.145f
        val innerGap = w * 0.09f
        val outerEdge = w * 0.44f

        drawWedge(LogicalButton.DPAD_UP, Offset(cx, cy - innerGap), Offset(cx, cy - outerEdge), halfW, true)
        drawWedge(LogicalButton.DPAD_DOWN, Offset(cx, cy + innerGap), Offset(cx, cy + outerEdge), halfW, true)
        drawWedge(LogicalButton.DPAD_LEFT, Offset(cx - innerGap, cy), Offset(cx - outerEdge, cy), halfW, false)
        drawWedge(LogicalButton.DPAD_RIGHT, Offset(cx + innerGap, cy), Offset(cx + outerEdge, cy), halfW, false)
    }
}
