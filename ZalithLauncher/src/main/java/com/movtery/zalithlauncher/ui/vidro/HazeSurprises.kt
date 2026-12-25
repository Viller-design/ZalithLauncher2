package com.movtery.zalithlauncher.ui.vidro

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.ResolutionRule
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.game.version.installed.Version
import java.time.LocalDate

private val tips = listOf(
    "Feche apps em segundo plano antes de abrir o jogo.",
    "Shaders pesados cobram caro de celulares fracos.",
    "Java 17 cobre do 1.17 até o 1.20.4. Java 21 é para o resto.",
    "Mods de versões diferentes quase sempre dão erro.",
    "Se o jogo travar, mande o log para a IA Haze.",
    "Modo Leve primeiro. Depois suba a resolução aos poucos."
)

/** Três extras escondidos da aba Extra */
@Composable
fun HazeSurprises(versions: List<Version>, modifier: Modifier = Modifier) {
    var refresh by remember { mutableIntStateOf(0) }
    var lucky by remember { mutableStateOf("") }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Dica do dia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(tips[LocalDate.now().dayOfYear % tips.size])

        Text("Termômetro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        BatteryLine(refresh)
        OutlinedButton(onClick = { refresh++ }) { Text("Atualizar") }

        Text("Sorte", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Button(onClick = {
            val pick = versions.randomOrNull()
            lucky = if (pick == null) {
                "Nenhuma versão instalada"
            } else {
                val mb = listOf(2048, 2560, 3072, 3584, 4096).random()
                val config = pick.getVersionConfig()
                config.ramAllocation = mb
                config.save()
                "Sorteado: ${pick.getVersionName()} com $mb MB"
            }
        }) { Text("Sortear versão") }
        if (lucky.isNotEmpty()) Text(lucky)

        MaxOptimizeButton(versions)
        OptimizeGuide(versions)
    }
}

/** Escolhe a configuração mais forte que ainda é segura para a memória deste celular */
@Composable
fun MaxOptimizeButton(versions: List<Version>) {
    val context = LocalContext.current
    var msg by remember { mutableStateOf("") }
    Button(onClick = {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val totalMb = (info.totalMem / 1_048_576L).toInt()
        // 40% da memória total, entre 2 e 4 GB, deixando 1 GB livre para o Android
        val mb = (totalMb * 0.4).toInt().coerceIn(2048, 4096).coerceAtMost(totalMb - 1024).coerceAtLeast(1024)
        versions.forEach { v ->
            val config = v.getVersionConfig()
            config.ramAllocation = mb
            config.save()
        }
        RendererSettings.resolutionRule.save(ResolutionRule.PERCENTAGE)
        RendererSettings.resolutionRatio.save(85)
        RendererSettings.requestMaxRefreshRate.save(false)
        msg = "Otimizado: $mb MB em ${versions.size} versões, resolução 85%, 60 FPS desligado"
    }) { Text("Otimizar tudo ao máximo") }
    if (msg.isNotEmpty()) Text(msg)
}

@Composable
private fun BatteryLine(refresh: Int) {
    val context = LocalContext.current
    val intent = remember(refresh) {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else -1
    val text = buildString {
        append("Bateria: ")
        append(if (percent >= 0) "$percent%" else "?")
        append("  ·  Temperatura: ")
        append(if (tenths >= 0) "%.1f °C".format(tenths / 10f) else "?")
    }
    Text(text)
}
