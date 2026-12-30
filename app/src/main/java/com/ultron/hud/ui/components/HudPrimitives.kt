package com.ultron.hud.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.hud.ui.theme.UltronColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Stark-style glass panel with sharp luminous angled corner brackets.
 */
@Composable
fun StarkPanel(
    accent: Color,
    modifier: Modifier = Modifier,
    bracketLength: Dp = 14.dp,
    background: Color = UltronColors.Panel,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(background, RoundedCornerShape(4.dp))
            .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(4.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val bl = bracketLength.toPx()
            val stroke = 2.dp.toPx()
            val w = size.width
            val h = size.height
            val c = accent.copy(alpha = 0.92f)

            // Top-left
            drawLine(c, Offset(0f, 0f), Offset(bl, 0f), stroke)
            drawLine(c, Offset(0f, 0f), Offset(0f, bl), stroke)
            // Top-right
            drawLine(c, Offset(w, 0f), Offset(w - bl, 0f), stroke)
            drawLine(c, Offset(w, 0f), Offset(w, bl), stroke)
            // Bottom-left
            drawLine(c, Offset(0f, h), Offset(bl, h), stroke)
            drawLine(c, Offset(0f, h), Offset(0f, h - bl), stroke)
            // Bottom-right
            drawLine(c, Offset(w, h), Offset(w - bl, h), stroke)
            drawLine(c, Offset(w, h), Offset(w, h - bl), stroke)
        }
        content()
    }
}

/**
 * Subtle CRT scanline + precision HUD reticle grid overlay.
 */
@Composable
fun ScanlineOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val step = 6.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = Color.White.copy(alpha = 0.018f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
            y += step
        }
    }
}

/**
 * Three-layer audio visualizer inspired by openclaw-jarvis-ui:
 * frequency bars + baseline oscilloscope wave.
 */
@Composable
fun AudioVisualizerBar(
    amplitude: Float,
    active: Boolean,
    primary: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "viz")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier.height(28.dp)) {
        val barCount = 28
        val gap = 3.dp.toPx()
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        val midY = size.height / 2f
        val energy = if (active) amplitude.coerceIn(0.22f, 1f) else 0.06f

        for (i in 0 until barCount) {
            val t = i.toFloat() / barCount
            val env = sin(t * PI).toFloat()
            val wave = abs(sin(phase * 1.4f + i * 0.48f))
            val barH = (size.height * (0.12f + env * wave * energy * 0.88f)).coerceAtLeast(2.dp.toPx())
            val x = i * (barW + gap)
            val color = if (i % 5 == 0 && active) accent else primary
            drawLine(
                color = color.copy(alpha = if (active) 0.85f else 0.28f),
                start = Offset(x + barW / 2f, midY - barH / 2f),
                end = Offset(x + barW / 2f, midY + barH / 2f),
                strokeWidth = barW
            )
        }

        // Oscilloscope overlay curve
        val path = Path()
        val samples = 48
        for (i in 0..samples) {
            val x = size.width * (i.toFloat() / samples)
            val y = midY + sin(phase * 2.1f + i * 0.35f) * (size.height * 0.35f * energy)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = accent.copy(alpha = if (active) 0.55f else 0.14f),
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

@Composable
fun CinematicBootOverlay(
    statusText: String,
    accent: Color,
    progress: Float
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UltronColors.Void),
        contentAlignment = Alignment.Center
    ) {
        ScanlineOverlay()
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "U L T R O N",
                color = accent,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 8.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "HOLOGRAPHIC NEURAL INTERFACE // v1.0",
                color = UltronColors.TextSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .width(220.dp)
                    .height(3.dp)
                    .background(accent.copy(alpha = 0.18f), RoundedCornerShape(2.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                        .height(3.dp)
                        .background(accent, RoundedCornerShape(2.dp))
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = statusText,
                color = UltronColors.TextPrimary.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.2.sp
            )
        }
    }
}
