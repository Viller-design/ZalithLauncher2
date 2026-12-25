package com.movtery.zalithlauncher.ui.vidro

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.ResolutionRule

/** Guia em dois passos: escolhe a versão e depois um dos três modos */
@Composable
fun OptimizeGuide(versions: List<Version>) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var step by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf<Version?>(null) }
    var msg by remember { mutableStateOf("") }

    Button(onClick = {
        open = true
        step = 0
        chosen = null
    }) { Text("Guia de otimização") }
    if (msg.isNotEmpty()) Text(msg)

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(if (step == 0) "1. Escolha a versão" else "2. Escolha o modo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (step == 0) {
                        if (versions.isEmpty()) Text("Nenhuma versão instalada.")
                        versions.forEach { v ->
                            OutlinedButton(onClick = {
                                chosen = v
                                step = 1
                            }) { Text(v.getVersionName()) }
                        }
                    } else {
                        Text("Versão: ${chosen?.getVersionName().orEmpty()}")
                        OutlinedButton(onClick = {
                            applyMode(context, chosen, 2048, 70, false)
                            msg = "Leve aplicado em ${chosen?.getVersionName()}"
                            open = false
                        }) { Text("Leve: menos memória e resolução 70%") }
                        OutlinedButton(onClick = {
                            applyMode(context, chosen, 3072, 85, true)
                            msg = "Equilíbrio aplicado em ${chosen?.getVersionName()}"
                            open = false
                        }) { Text("Equilíbrio: 3 GB e resolução 85%") }
                        OutlinedButton(onClick = {
                            applyMode(context, chosen, 4096, 60, true)
                            msg = "Turbo aplicado em ${chosen?.getVersionName()}"
                            open = false
                        }) { Text("Turbo: até 4 GB e resolução 60%") }
                        Text("A resolução vale para todas as versões.", style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    if (step == 1) step = 0 else open = false
                }) { Text(if (step == 1) "Voltar" else "Fechar") }
            }
        )
    }
}

/** Aplica memória na versão escolhida e a resolução global. A memória nunca passa do que o celular suporta. */
private fun applyMode(context: Context, version: Version?, wantedMb: Int, ratio: Int, maxRefresh: Boolean) {
    if (version == null) return
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    val totalMb = (info.totalMem / 1_048_576L).toInt()
    // deixa 1 GB livre para o Android
    val mb = wantedMb.coerceAtMost(totalMb - 1024).coerceAtLeast(1024)
    val config = version.getVersionConfig()
    config.ramAllocation = mb
    config.save()
    RendererSettings.resolutionRule.save(ResolutionRule.PERCENTAGE)
    RendererSettings.resolutionRatio.save(ratio)
    RendererSettings.requestMaxRefreshRate.save(maxRefresh)
}
