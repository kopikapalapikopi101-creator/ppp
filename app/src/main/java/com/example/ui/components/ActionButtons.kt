package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.LogicalButton
import com.example.ui.theme.BluePadPalette

@Composable
fun ActionButtonCluster(
    palette: BluePadPalette,
    buttonSize: Dp,
    opacity: Float,
    spacingMultiplier: Float = 1.28f,
    onButtonState: (LogicalButton, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    // Balanced diamond spacing preventing accidental simultaneous taps while staying compact
    val clampedSpacing = spacingMultiplier.coerceIn(0.85f, 1.65f)
    val verticalGap = buttonSize * (0.20f * clampedSpacing)
    val horizontalGap = buttonSize * (0.94f * clampedSpacing)
    val clusterGap = verticalGap.coerceAtLeast(6.dp)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlossyFaceButton(
            button = LogicalButton.TRIANGLE,
            symbolColor = palette.triangleColor,
            palette = palette,
            size = buttonSize,
            opacity = opacity,
            testTag = "btn_triangle",
            onPressedChange = { onButtonState(LogicalButton.TRIANGLE, it) }
        )
        Spacer(Modifier.height(clusterGap))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlossyFaceButton(
                button = LogicalButton.SQUARE,
                symbolColor = palette.squareColor,
                palette = palette,
                size = buttonSize,
                opacity = opacity,
                testTag = "btn_square",
                onPressedChange = { onButtonState(LogicalButton.SQUARE, it) }
            )
            Spacer(Modifier.width(horizontalGap))
            GlossyFaceButton(
                button = LogicalButton.CIRCLE,
                symbolColor = palette.circleColor,
                palette = palette,
                size = buttonSize,
                opacity = opacity,
                testTag = "btn_circle",
                onPressedChange = { onButtonState(LogicalButton.CIRCLE, it) }
            )
        }
        Spacer(Modifier.height(clusterGap))
        GlossyFaceButton(
            button = LogicalButton.CROSS,
            symbolColor = palette.crossColor,
            palette = palette,
            size = buttonSize,
            opacity = opacity,
            testTag = "btn_cross",
            onPressedChange = { onButtonState(LogicalButton.CROSS, it) }
        )
    }
}

@Composable
private fun GlossyFaceButton(
    button: LogicalButton,
    symbolColor: Color,
    palette: BluePadPalette,
    size: Dp,
    opacity: Float,
    testTag: String,
    onPressedChange: (Boolean) -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val currentOnPressedChange by rememberUpdatedState(onPressedChange)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = tween(65),
        label = "face_btn_scale"
    )

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = opacity
            }
            .testTag(testTag)
            .semantics { contentDescription = "${button.displayName} button (${button.defaultXboxLabel})" }
            .pointerInput(button) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val activeId = down.id
                    pressed = true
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
                        pressed = false
                        currentOnPressedChange(false)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = minOf(this.size.width, this.size.height) / 2f

            // Ambient colored glow when pressed
            if (pressed) {
                drawCircle(
                    color = symbolColor.copy(alpha = 0.42f),
                    radius = r * 1.15f,
                    center = center
                )
            }

            // Cast shadow on white shell
            drawCircle(
                color = Color.Black.copy(alpha = 0.36f),
                radius = r * 0.98f,
                center = Offset(center.x, center.y + 3.5f)
            )

            // Glossy obsidian spherical cap
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (pressed) {
                        listOf(symbolColor.copy(alpha = 0.35f), palette.buttonTop, palette.buttonBottom)
                    } else {
                        listOf(Color(0xFF313B50), palette.buttonTop, palette.buttonBottom)
                    },
                    center = Offset(center.x - r * 0.25f, center.y - r * 0.28f),
                    radius = r * 1.3f
                ),
                radius = r * 0.94f,
                center = center
            )

            // Rim bevel
            drawCircle(
                color = if (pressed) symbolColor else palette.buttonRim.copy(alpha = 0.85f),
                radius = r * 0.94f,
                center = center,
                style = Stroke(width = if (pressed) 3f else 1.6f)
            )

            // Crisp neon geometric symbol
            val symR = r * 0.44f
            val strokeW = (r * 0.145f).coerceIn(3f, 6.5f)
            val symStroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (button) {
                LogicalButton.TRIANGLE -> {
                    val path = Path().apply {
                        moveTo(center.x, center.y - symR * 0.96f)
                        lineTo(center.x - symR * 0.96f, center.y + symR * 0.78f)
                        lineTo(center.x + symR * 0.96f, center.y + symR * 0.78f)
                        close()
                    }
                    drawPath(path, color = symbolColor, style = symStroke)
                }
                LogicalButton.SQUARE -> {
                    val side = symR * 1.56f
                    drawRect(
                        color = symbolColor,
                        topLeft = Offset(center.x - side / 2f, center.y - side / 2f),
                        size = Size(side, side),
                        style = symStroke
                    )
                }
                LogicalButton.CIRCLE -> {
                    drawCircle(
                        color = symbolColor,
                        radius = symR * 0.86f,
                        center = center,
                        style = symStroke
                    )
                }
                LogicalButton.CROSS -> {
                    val d = symR * 0.76f
                    drawLine(
                        color = symbolColor,
                        start = Offset(center.x - d, center.y - d),
                        end = Offset(center.x + d, center.y + d),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = symbolColor,
                        start = Offset(center.x + d, center.y - d),
                        end = Offset(center.x - d, center.y + d),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
                else -> Unit
            }
        }
    }
}
