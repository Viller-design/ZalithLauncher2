/*
 * Vidro Launcher - versão modificada não oficial do Zalith Launcher 2
 * GPL-3.0
 */
package com.movtery.zalithlauncher.ui.vidro

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.ResolutionRule
import com.movtery.zalithlauncher.setting.unit.BooleanSettingUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private val TurboRed = Color(0xFFFF1F3D)
private val TurboDark = Color(0xF20B0C10)

/** Modos do painel. Mudam apenas a resolução de renderização e a taxa de atualização. */
private enum class TurboMode(val label: String, val scale: Int, val maxRefresh: Boolean) {
    SAVER("ECONOMIA", 70, false),
    BALANCE("EQUILÍBRIO", 85, true),
    TURBO("TURBO", 60, true)
}

private data class DeviceStats(val battery: Int = 0, val temperature: Float = 0f, val clock: String = "")

private fun readStats(context: Context): DeviceStats {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
    val temp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    return DeviceStats(level * 100 / scale, temp, SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
}

/** Painel em tela cheia no estilo "game turbo" */
@Composable
fun TurboPanel(
    visible: Boolean,
    onClose: () -> Unit,
    fps: () -> Int,
    onRefreshWindowSize: () -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
    extraTabs: List<Pair<String, @Composable () -> Unit>> = emptyList()
) {
    var tab by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onClose
                    )
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (listOf("JOGO") + extraTabs.map { it.first }).forEachIndexed { index, label ->
                    Surface(
                        onClick = { tab = index },
                        shape = CutCornerShape(8.dp),
                        color = if (tab == index) TurboRed else TurboDark,
                        contentColor = Color.White
                    ) {
                        Text(
                            label,
                            Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = visible && tab > 0,
            modifier = Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, top = 40.dp, bottom = 8.dp),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val shape = CutCornerShape(24.dp)
            Surface(
                modifier = Modifier.fillMaxSize().border(1.5.dp, TurboRed, shape),
                shape = shape,
                color = TurboDark,
                contentColor = Color.White
            ) {
                Box(Modifier.fillMaxSize().padding(16.dp)) {
                    extraTabs.getOrNull(tab - 1)?.second?.invoke()
                }
            }
        }
        if (tab == 0) Row(Modifier.fillMaxSize().padding(start = 8.dp, end = 8.dp, top = 38.dp, bottom = 8.dp)) {
            // asa esquerda: controles originais
            AnimatedVisibility(
                visible = visible,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                enter = slideInHorizontally { -it } + fadeIn(),
                exit = slideOutHorizontally { -it } + fadeOut()
            ) {
                Wing(left = true, content = controls)
            }
            // núcleo
            AnimatedVisibility(
                visible = visible,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Core(fps = fps, onRefreshWindowSize = onRefreshWindowSize)
            }
            // asa direita: resolução, FPS, ações
            AnimatedVisibility(
                visible = visible,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut()
            ) {
                Wing(left = false, content = actions)
            }
        }
    }
}

@Composable
private fun Wing(left: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val shape = if (left) CutCornerShape(topEnd = 36.dp, bottomEnd = 36.dp)
    else CutCornerShape(topStart = 36.dp, bottomStart = 36.dp)
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .border(1.5.dp, Brush.verticalGradient(listOf(TurboRed, TurboRed.copy(alpha = 0.15f))), shape),
        color = TurboDark,
        contentColor = Color.White
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 6.dp), content = content)
    }
}

@Composable
private fun Core(fps: () -> Int, onRefreshWindowSize: () -> Unit) {
    val context = LocalContext.current
    var stats by remember { mutableStateOf(DeviceStats()) }
    var currentFps by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            stats = readStats(context)
            currentFps = fps()
            delay(1000L)
        }
    }

    val rule = RendererSettings.resolutionRule.state
    val ratio = RendererSettings.resolutionRatio.state
    val maxRefresh = RendererSettings.requestMaxRefreshRate.state
    val selected = TurboMode.entries.firstOrNull {
        rule == ResolutionRule.PERCENTAGE && ratio == it.scale && maxRefresh == it.maxRefresh
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "${stats.clock}   BAT ${stats.battery}%   ${"%.1f".format(stats.temperature)}°C",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium
        )
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Butt)
                val inset = stroke.width
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)
                drawCircle(color = TurboDark)
                drawArc(Color.White.copy(alpha = 0.15f), 135f, 270f, false, topLeft, arcSize, style = stroke)
                drawArc(TurboRed, 135f, 270f * (currentFps / 120f).coerceIn(0f, 1f), false, topLeft, arcSize, style = stroke)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$currentFps", color = Color.White, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black)
                Text("FPS", color = TurboRed, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TurboMode.entries.forEach { mode ->
                TurboTile(
                    text = "${mode.label}\n${mode.scale}%",
                    active = selected == mode,
                    modifier = Modifier.weight(1f)
                ) {
                    RendererSettings.resolutionRule.save(ResolutionRule.PERCENTAGE)
                    RendererSettings.resolutionRatio.save(mode.scale)
                    RendererSettings.requestMaxRefreshRate.save(mode.maxRefresh)
                    onRefreshWindowSize()
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            ToggleTile("Mostrar FPS", GameUiSettings.showFPS, Modifier.weight(1f))
            ToggleTile("Memória", GameUiSettings.showMemory, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ToggleTile(text: String, unit: BooleanSettingUnit, modifier: Modifier) {
    val on = unit.state
    TurboTile(text = text, active = on, modifier = modifier) { unit.save(!on) }
}

@Composable
private fun TurboTile(text: String, active: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = CutCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) TurboRed else TurboDark)
            .border(1.dp, TurboRed.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 2
        )
    }
}
