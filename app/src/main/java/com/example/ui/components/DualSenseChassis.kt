package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.BluePadPalette

/**
 * Custom Canvas sculpting the DualSense-inspired controller body:
 * - Upper electric blue ambient shoulder streaks
 * - Glossy pearl-white sculpted left & right side shells
 * - Satin obsidian central chassis
 * - Micro speaker grille dots
 * - Bottom neon LED status bar
 */
@Composable
fun DualSenseChassisBackground(
    palette: BluePadPalette,
    isConnected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Deep obsidian cockpit backdrop
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(palette.cockpitBgTop, palette.cockpitBgBottom, palette.cockpitBgTop)
            )
        )

        // 2. Electric blue ambient shoulder glow streaks (top-left & top-right curves)
        val leftStreak = Path().apply {
            moveTo(0f, h * 0.24f)
            quadraticBezierTo(w * 0.05f, h * 0.04f, w * 0.20f, h * 0.02f)
        }
        val rightStreak = Path().apply {
            moveTo(w, h * 0.24f)
            quadraticBezierTo(w * 0.95f, h * 0.04f, w * 0.80f, h * 0.02f)
        }
        drawPath(leftStreak, color = palette.accentGlow.copy(alpha = 0.28f), style = Stroke(w * 0.025f, cap = StrokeCap.Round))
        drawPath(leftStreak, color = palette.accentBright.copy(alpha = 0.72f), style = Stroke(w * 0.005f, cap = StrokeCap.Round))
        drawPath(rightStreak, color = palette.accentGlow.copy(alpha = 0.28f), style = Stroke(w * 0.025f, cap = StrokeCap.Round))
        drawPath(rightStreak, color = palette.accentBright.copy(alpha = 0.72f), style = Stroke(w * 0.005f, cap = StrokeCap.Round))

        // 3. Central black DualSense-style core chassis (extends between both white shells)
        val bodyPath = Path().apply {
            moveTo(w * 0.02f, h * 0.99f)
            lineTo(w * 0.06f, h * 0.25f)
            quadraticBezierTo(w * 0.08f, h * 0.06f, w * 0.22f, h * 0.05f)
            lineTo(w * 0.78f, h * 0.05f)
            quadraticBezierTo(w * 0.92f, h * 0.06f, w * 0.94f, h * 0.25f)
            lineTo(w * 0.98f, h * 0.99f)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
                colors = listOf(palette.bodyDarkTop, palette.bodyDarkBottom, Color(0xFF05080F))
            )
        )

        // 4. Sculpted glossy white LEFT side panel (wraps D-Pad and upper shoulder, dips around left analog stick)
        val leftShell = Path().apply {
            moveTo(0f, h * 0.36f)
            cubicTo(w * 0.01f, h * 0.12f, w * 0.06f, h * 0.04f, w * 0.18f, h * 0.04f)
            lineTo(w * 0.255f, h * 0.04f)
            cubicTo(w * 0.295f, h * 0.04f, w * 0.305f, h * 0.12f, w * 0.312f, h * 0.28f)
            cubicTo(w * 0.318f, h * 0.42f, w * 0.310f, h * 0.50f, w * 0.280f, h * 0.56f)
            cubicTo(w * 0.225f, h * 0.67f, w * 0.145f, h * 0.84f, w * 0.095f, h * 1.00f)
            lineTo(0f, h * 1.00f)
            close()
        }
        drawPath(
            path = leftShell,
            brush = Brush.linearGradient(
                colors = listOf(palette.shellLight, palette.shellMid, palette.shellShadow),
                start = Offset(w * 0.06f, 0f),
                end = Offset(w * 0.29f, h * 0.98f)
            )
        )
        // Subtle glossy rim highlight along inner contour of left white shell
        drawPath(
            path = leftShell,
            color = palette.shellRimHighlight.copy(alpha = if (palette.isDarkShell) 0.22f else 0.7f),
            style = Stroke(width = 2.5f)
        )

        // 5. Sculpted glossy white RIGHT side panel (mirrored)
        val rightShell = Path().apply {
            moveTo(w, h * 0.36f)
            cubicTo(w * 0.99f, h * 0.12f, w * 0.94f, h * 0.04f, w * 0.82f, h * 0.04f)
            lineTo(w * 0.745f, h * 0.04f)
            cubicTo(w * 0.705f, h * 0.04f, w * 0.695f, h * 0.12f, w * 0.688f, h * 0.28f)
            cubicTo(w * 0.682f, h * 0.42f, w * 0.690f, h * 0.50f, w * 0.720f, h * 0.56f)
            cubicTo(w * 0.775f, h * 0.67f, w * 0.855f, h * 0.84f, w * 0.905f, h * 1.00f)
            lineTo(w, h * 1.00f)
            close()
        }
        drawPath(
            path = rightShell,
            brush = Brush.linearGradient(
                colors = listOf(palette.shellLight, palette.shellMid, palette.shellShadow),
                start = Offset(w * 0.94f, 0f),
                end = Offset(w * 0.71f, h * 0.98f)
            )
        )
        drawPath(
            path = rightShell,
            color = palette.shellRimHighlight.copy(alpha = if (palette.isDarkShell) 0.22f else 0.7f),
            style = Stroke(width = 2.5f)
        )

        // 6. Sculpted dark glossy separator curve along bottom center frame
        val lowerArch = Path().apply {
            moveTo(w * 0.11f, h * 0.99f)
            cubicTo(w * 0.24f, h * 0.84f, w * 0.34f, h * 0.91f, w * 0.50f, h * 0.91f)
            cubicTo(w * 0.66f, h * 0.91f, w * 0.76f, h * 0.84f, w * 0.89f, h * 0.99f)
        }
        drawPath(
            path = lowerArch,
            color = Color(0xFF28344E).copy(alpha = 0.55f),
            style = Stroke(width = 2f)
        )

        // 7. Subtle micro speaker grille dots beneath touchpad
        val dotColor = Color(0xFF03050A)
        val dotRim = Color(0xFF2A354B).copy(alpha = 0.45f)
        val row1Y = h * 0.562f
        val row2Y = h * 0.585f
        val spacing = w * 0.0115f
        val dotR = (w * 0.0042f).coerceIn(2f, 5.5f)
        for (i in -2..2) {
            val x = w * 0.5f + i * spacing
            drawCircle(dotRim, radius = dotR + 0.8f, center = Offset(x, row1Y + 0.8f))
            drawCircle(dotColor, radius = dotR, center = Offset(x, row1Y))
        }
        for (i in -3..3) {
            val x = w * 0.5f + i * spacing
            drawCircle(dotRim, radius = dotR + 0.8f, center = Offset(x, row2Y + 0.8f))
            drawCircle(dotColor, radius = dotR, center = Offset(x, row2Y))
        }

        // 8. Center status LED pill directly under the BluePad function button
        val ledColor = if (isConnected) palette.accentBright else palette.accent.copy(alpha = 0.65f)
        val ledW = w * 0.056f
        val ledH = (h * 0.018f).coerceIn(3f, 7f)
        val ledTopLeft = Offset(w * 0.5f - ledW / 2f, h * 0.86f)
        // Outer glow
        drawRoundRect(
            color = ledColor.copy(alpha = 0.30f),
            topLeft = Offset(ledTopLeft.x - 6f, ledTopLeft.y - 4f),
            size = Size(ledW + 12f, ledH + 8f),
            cornerRadius = CornerRadius(ledH)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(palette.accent, ledColor, palette.accent)),
            topLeft = ledTopLeft,
            size = Size(ledW, ledH),
            cornerRadius = CornerRadius(ledH / 2f)
        )
    }
}
