/*
 * Vidro Launcher - versão modificada não oficial do Zalith Launcher 2
 * GPL-3.0
 */
package com.movtery.zalithlauncher.ui.vidro

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.VidroSettings
import com.movtery.zalithlauncher.setting.unit.BooleanSettingUnit
import com.movtery.zalithlauncher.setting.unit.IntSettingUnit

@Composable
private fun PanelHeader(title: String, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = onClose) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = "Fechar")
        }
    }
}

@Composable
private fun SwitchRow(text: String, unit: BooleanSettingUnit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = unit.state, onCheckedChange = { unit.save(it) })
    }
}

@Composable
private fun SliderRow(text: String, unit: IntSettingUnit, onChange: (Int) -> Unit = {}) {
    Column {
        Text("$text: ${unit.state}", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = unit.state.toFloat(),
            valueRange = unit.valueRange.first.toFloat()..unit.valueRange.last.toFloat(),
            onValueChange = {
                unit.updateState(it.toInt())
                onChange(it.toInt())
            },
            onValueChangeFinished = { unit.save() }
        )
    }
}

@Composable
fun CustomizePanel(onClose: () -> Unit, modifier: Modifier = Modifier) {
    GlassPanel(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(VidroGap)
        ) {
            PanelHeader("Personalizar", onClose)

            Button(onClick = {
                VidroSettings.accent.reset()
                VidroSettings.glassOpacity.reset()
                VidroSettings.cornerRadius.reset()
                VidroSettings.playShape.reset()
                VidroSettings.liquidGlass.reset()
                VidroSettings.globalTheme.reset()
            }) { Text("Restaurar cores padrão") }
            SwitchRow("Tema Haze em todo o app", VidroSettings.globalTheme)

            Text("Cor de destaque")
            val selected = VidroSettings.accent.state
            VidroAccents.indices.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(VidroGap)) {
                    row.forEach { i ->
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(VidroAccents[i])
                                .border(
                                    width = if (selected == i) 3.dp else 0.dp,
                                    color = if (selected == i) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { VidroSettings.accent.save(i) }
                        )
                    }
                }
            }

            Text("Formato do botão jogar")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Círculo", "Pílula", "Hexágono").forEachIndexed { i, name ->
                    FilterChip(
                        selected = VidroSettings.playShape.state == i,
                        onClick = { VidroSettings.playShape.save(i) },
                        label = { Text(name) }
                    )
                }
            }

            SliderRow("Arredondamento", VidroSettings.cornerRadius)
            SliderRow("Intensidade do vidro", VidroSettings.glassOpacity)
            SwitchRow("Fundo animado", VidroSettings.animatedBackground)
            SwitchRow("Relógio", VidroSettings.showClock)
            SwitchRow("Mostrar minha skin", VidroSettings.showSkin)
            SwitchRow("Cartões (servidores, versões)", VidroSettings.showCards)

            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = VidroSettings.greeting.state,
                onValueChange = { VidroSettings.greeting.save(it.take(30)) },
                label = { Text("Frase de boas-vindas") },
                singleLine = true
            )
            Text(
                "Papel de parede (imagem ou vídeo): Configurações > Launcher.",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
fun MusicPanel(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        VidroMusic.import(context, uris)
    }
    LaunchedEffect(Unit) { VidroMusic.refresh() }

    GlassPanel(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PanelHeader("Música", onClose)
            Row(horizontalArrangement = Arrangement.spacedBy(VidroGap)) {
                Button(onClick = { picker.launch(arrayOf("audio/mpeg")) }) { Text("Importar MP3") }
                Button(onClick = { VidroMusic.refresh() }) { Text("Atualizar") }
            }
            LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    Text(
                        "Pasta: ${VidroMusic.folder.absolutePath}",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                itemsIndexed(VidroMusic.tracks) { i, file ->
                    Text(
                        text = file.nameWithoutExtension,
                        color = if (i == VidroMusic.index) vidroAccent() else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { VidroMusic.play(i) }
                            .padding(vertical = 8.dp)
                    )
                }
                item { SliderRow("Volume", VidroSettings.musicVolume) { VidroMusic.applyVolume(it) } }
                item { SwitchRow("Aleatório", VidroSettings.musicShuffle) }
                item { SwitchRow("Repetir a mesma", VidroSettings.musicRepeatOne) }
                item { SwitchRow("Tocar ao abrir o launcher", VidroSettings.musicAutoPlay) }
                item { SwitchRow("Continuar tocando no jogo", VidroSettings.musicInGame) }
            }
        }
    }
}

@Composable
fun MiniPlayer(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    GlassPanel(modifier = modifier, onClick = onOpen) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.ic_music_note), contentDescription = null, tint = vidroAccent())
            Text(
                text = VidroMusic.current?.nameWithoutExtension ?: "Sem músicas",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
            IconButton(onClick = { VidroMusic.previous() }) {
                Icon(painterResource(R.drawable.ic_skip_previous_filled), contentDescription = "Anterior")
            }
            IconButton(onClick = { VidroMusic.toggle() }) {
                Icon(
                    painterResource(
                        if (VidroMusic.isPlaying) R.drawable.ic_pause_filled
                        else R.drawable.ic_play_arrow_filled
                    ),
                    contentDescription = "Tocar ou pausar"
                )
            }
            IconButton(onClick = { VidroMusic.next() }) {
                Icon(painterResource(R.drawable.ic_skip_next_filled), contentDescription = "Próxima")
            }
        }
    }
}
