package com.movtery.zalithlauncher.ui.vidro

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.VidroSettings
import kotlinx.coroutines.delay

private fun time(ms: Int) = "%d:%02d".format(ms / 60000, ms / 1000 % 60)

/** Aba de músicas: tocador à esquerda, biblioteca à direita */
@Composable
fun MusicScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        VidroMusic.import(context, it)
    }
    LaunchedEffect(Unit) { VidroMusic.refresh() }

    Row(modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassPanel(Modifier.weight(1f).fillMaxHeight()) {
            NowPlaying(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            )
        }
        GlassPanel(Modifier.weight(1.2f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Procurar música") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Button(onClick = { picker.launch(arrayOf("audio/mpeg", "audio/mp3")) }) {
                        Text("+ Colocar MP3")
                    }
                }
                val list = VidroMusic.tracks.filter { it.name.contains(search, ignoreCase = true) }
                if (list.isEmpty()) {
                    Text("Nenhuma música. Toque em \"+ Colocar MP3\".", Modifier.padding(8.dp))
                }
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(list) { _, file ->
                        val playing = file == VidroMusic.current
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { VidroMusic.play(VidroMusic.tracks.indexOf(file)) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                (if (playing) "▶  " else "") + file.nameWithoutExtension,
                                color = if (playing) vidroAccent() else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { VidroMusic.playNext(file) }) { Text("A seguir") }
                            TextButton(onClick = { VidroMusic.delete(file) }) { Text("Apagar") }
                        }
                    }
                }
            }
        }
    }
}

/** Controles do tocador, usados na aba e no menu dentro do jogo */
@Composable
fun NowPlaying(modifier: Modifier = Modifier) {
    var position by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableFloatStateOf(-1f) }
    LaunchedEffect(Unit) {
        while (true) {
            position = VidroMusic.position
            delay(500L)
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            VidroMusic.current?.nameWithoutExtension ?: "Nada tocando",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val total = VidroMusic.duration
        Slider(
            value = if (dragging >= 0f) dragging else position.toFloat().coerceAtMost(total.toFloat()),
            valueRange = 0f..total.coerceAtLeast(1).toFloat(),
            onValueChange = { dragging = it },
            onValueChangeFinished = {
                VidroMusic.seekTo(dragging.toInt())
                position = dragging.toInt()
                dragging = -1f
            }
        )
        Text("${time(position)} / ${time(total)}", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { VidroMusic.previous() }) { Text("⏮") }
            Button(onClick = {
                if (VidroMusic.tracks.isEmpty()) VidroMusic.refresh()
                VidroMusic.toggle()
            }) { Text(if (VidroMusic.isPlaying) "Pausar" else "Tocar") }
            OutlinedButton(onClick = { VidroMusic.next() }) { Text("Próxima ⏭") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val shuffle = VidroSettings.musicShuffle
            val repeat = VidroSettings.musicRepeatOne
            val shuffleOn = shuffle.state
            FilterChip(shuffleOn, { shuffle.save(!shuffleOn) }, { Text("Aleatório") })
            val repeatOn = repeat.state
            FilterChip(repeatOn, { repeat.save(!repeatOn) }, { Text("Repetir") })
            val badge = VidroSettings.musicOverlay
            val badgeOn = badge.state
            FilterChip(badgeOn, { badge.save(!badgeOn) }, { Text("Nome no jogo") })
        }
        val volume = VidroSettings.musicVolume
        Text("Volume: ${volume.state}")
        Slider(
            value = volume.state.toFloat(),
            valueRange = 0f..100f,
            onValueChange = {
                volume.updateState(it.toInt())
                VidroMusic.applyVolume(it.toInt())
            },
            onValueChangeFinished = { volume.save() }
        )
        if (VidroMusic.queue.isNotEmpty()) {
            Text("A seguir: " + VidroMusic.queue.joinToString { it.nameWithoutExtension })
        }
    }
}

/** Aba Música do menu do jogo */
@Composable
fun MusicGameTab() {
    LaunchedEffect(Unit) { VidroMusic.refresh() }
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        NowPlaying(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()))
        LazyColumn(Modifier.weight(1f).fillMaxHeight()) {
            itemsIndexed(VidroMusic.tracks) { i, file ->
                TextButton(onClick = { VidroMusic.play(i) }) {
                    Text((if (file == VidroMusic.current) "▶ " else "") + file.nameWithoutExtension, maxLines = 1)
                }
            }
        }
    }
}

/** Nome da música no alto da tela do jogo */
@Composable
fun MusicBadge() {
    val track = VidroMusic.current
    if (!VidroMusic.isPlaying || track == null) return
    Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.TopCenter) {
        Surface(color = Color(0xAA000000), contentColor = Color.White, shape = RoundedCornerShape(50)) {
            Text(
                "♪ " + track.nameWithoutExtension,
                Modifier.widthIn(max = 260.dp).padding(horizontal = 12.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
