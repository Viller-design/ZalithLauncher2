/*
 * Vidro Launcher - versão modificada não oficial do Zalith Launcher 2
 * GPL-3.0
 */
package com.movtery.zalithlauncher.ui.vidro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.VidroSettings
import com.movtery.zalithlauncher.ui.screens.content.elements.backgroundGlass
import kotlin.math.hypot

val VidroAccents = listOf(
    Color(0xFF4FC3F7), Color(0xFFB388FF), Color(0xFFFF5C8A), Color(0xFFFF3B30),
    Color(0xFFFF9F0A), Color(0xFFFFD60A), Color(0xFF30D158), Color(0xFFE5E5EA)
)

@Composable
fun vidroAccent(): Color = VidroAccents[VidroSettings.accent.state.coerceIn(VidroAccents.indices)]

/**
 * Painel base da interface. Com o Liquid Glass ligado fica translúcido,
 * com borda refletiva e um brilho que atravessa a superfície.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(VidroSettings.cornerRadius.state.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = VidroSettings.liquidGlass.state
    val opacity = VidroSettings.glassOpacity.state / 100f
    val accent = vidroAccent()
    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    val surface = if (glass) {
        Modifier
            .backgroundGlass(blur = 24, color = Color.White.copy(alpha = opacity * 0.35f))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = opacity * 0.55f),
                        Color.White.copy(alpha = opacity * 0.12f),
                        accent.copy(alpha = opacity * 0.35f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.White.copy(alpha = 0.08f),
                        accent.copy(alpha = 0.7f)
                    )
                ),
                shape = shape
            )
    } else {
        Modifier
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f))
            .border(1.dp, accent.copy(alpha = 0.25f), shape)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(surface)
            .then(clickableModifier),
        content = content
    )
}

/** Fundo com manchas de cor em movimento lento, para o vidro ter o que "refratar" */
@Composable
fun AnimatedBlobs(accent: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "blobs")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse),
        label = "t"
    )
    Canvas(modifier = modifier) {
        fun blob(color: Color, center: Offset, radius: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(color, Color.Transparent),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }
        val w = size.width
        val h = size.height
        blob(accent.copy(alpha = 0.45f), Offset(w * (0.15f + 0.5f * t), h * 0.25f), h * 0.8f)
        blob(Color(0xFF7C4DFF).copy(alpha = 0.35f), Offset(w * (0.85f - 0.4f * t), h * (0.9f - 0.5f * t)), h * 0.9f)
        blob(Color(0xFF00E5FF).copy(alpha = 0.25f), Offset(w * 0.55f, h * (0.1f + 0.8f * t)), h * 0.6f)
    }
}

/**
 * Animação disparada ao ativar/desativar o Liquid Glass:
 * ondas de "líquido" se espalham a partir do botão tocado.
 */
@Composable
fun LiquidBurst(trigger: Int, origin: Offset, accent: Color, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        }
    }
    val p = progress.value
    if (p >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val max = hypot(size.width, size.height)
        val fade = 1f - p
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.05f * fade), accent.copy(alpha = 0.45f * fade)),
                center = origin,
                radius = (max * p).coerceAtLeast(1f)
            ),
            radius = max * p,
            center = origin
        )
        repeat(3) { i ->
            val ring = (p - i * 0.12f).coerceIn(0f, 1f)
            if (ring > 0f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f * fade),
                    radius = max * ring,
                    center = origin,
                    style = Stroke(width = (18.dp.toPx() * fade).coerceAtLeast(1f))
                )
            }
        }
    }
}

val VidroGap: Dp = 10.dp
