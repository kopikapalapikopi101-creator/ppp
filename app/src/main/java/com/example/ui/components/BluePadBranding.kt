package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Original BluePad glowing controller emblem used in header, touchpad, and center button. */
@Composable
fun BluePadEmblem(
    accent: Color,
    accentBright: Color,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    glow: Boolean = true,
    monochromeWhite: Boolean = false
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "BluePad emblem" }
    ) {
        val w = this.size.width
        val h = this.size.height

        val bodyPath = Path().apply {
            moveTo(w * 0.24f, h * 0.30f)
            lineTo(w * 0.76f, h * 0.30f)
            cubicTo(w * 0.89f, h * 0.30f, w * 0.95f, h * 0.56f, w * 0.91f, h * 0.74f)
            cubicTo(w * 0.88f, h * 0.84f, w * 0.79f, h * 0.84f, w * 0.73f, h * 0.73f)
            lineTo(w * 0.66f, h * 0.61f)
            lineTo(w * 0.34f, h * 0.61f)
            lineTo(w * 0.27f, h * 0.73f)
            cubicTo(w * 0.21f, h * 0.84f, w * 0.12f, h * 0.84f, w * 0.09f, h * 0.74f)
            cubicTo(w * 0.05f, h * 0.56f, w * 0.11f, h * 0.30f, w * 0.24f, h * 0.30f)
            close()
        }

        if (glow && !monochromeWhite) {
            drawPath(
                path = bodyPath,
                color = accent.copy(alpha = 0.28f),
                style = Stroke(width = w * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = bodyPath,
                color = accent.copy(alpha = 0.55f),
                style = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        val fillBrush = if (monochromeWhite) {
            Brush.verticalGradient(listOf(Color.White, Color(0xFFD6E4FF)))
        } else {
            Brush.linearGradient(
                colors = listOf(accentBright, accent),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        }

        drawPath(path = bodyPath, brush = fillBrush)

        // Inner D-Pad cross cutout
        val cutoutColor = if (monochromeWhite) Color(0xFF0D1528) else Color(0xFF06132E)
        val crossThick = w * 0.055f
        drawRoundRect(
            color = cutoutColor,
            topLeft = Offset(w * 0.23f, h * 0.43f),
            size = Size(w * 0.16f, crossThick),
            cornerRadius = CornerRadius(crossThick / 2f)
        )
        drawRoundRect(
            color = cutoutColor,
            topLeft = Offset(w * 0.282f, h * 0.375f),
            size = Size(crossThick, w * 0.16f),
            cornerRadius = CornerRadius(crossThick / 2f)
        )

        // Right geometric diamond dots
        val dotR = w * 0.032f
        val cx = w * 0.70f
        val cy = h * 0.455f
        val spread = w * 0.068f
        drawCircle(color = cutoutColor, radius = dotR, center = Offset(cx, cy - spread))
        drawCircle(color = cutoutColor, radius = dotR, center = Offset(cx, cy + spread))
        drawCircle(color = cutoutColor, radius = dotR, center = Offset(cx - spread, cy))
        drawCircle(color = cutoutColor, radius = dotR, center = Offset(cx + spread, cy))
    }
}
