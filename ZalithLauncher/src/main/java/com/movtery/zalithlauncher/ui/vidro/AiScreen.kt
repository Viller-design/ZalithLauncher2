package com.movtery.zalithlauncher.ui.vidro

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.ai.HazeAi
import com.movtery.zalithlauncher.setting.VidroSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


/** Aba IA: chat que responde só sobre Minecraft e analisa crash logs */
@Composable
fun AiScreen(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val accent = vidroAccent()
    val messages = remember { mutableStateListOf<Pair<Boolean, String>>() }
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var crashMode by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let {
                input = it
                crashMode = true
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || busy) return
        val shown = if (crashMode) "Crash log enviado (${text.length} caracteres)" else text
        messages.add(true to shown)
        input = ""
        busy = true
        val crash = crashMode
        scope.launch {
            val result = withContext(Dispatchers.IO) { HazeAi.respond(text, crash) }
            messages.add(false to result.getOrElse { "Não deu certo: ${it.message}" })
            busy = false
        }
    }

    Column(
        modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GlassPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "IA HAZE",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                    TextButton(onClick = { showKey = !showKey }) {
                        Text(if (showKey) "Fechar chave" else "Chave")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!crashMode, { crashMode = false }, { Text("Pergunta") })
                    FilterChip(crashMode, { crashMode = true }, { Text("Crash log") })
                }
                if (showKey) {
                    KeyField()
                }
            }
        }

        GlassPanel(Modifier.weight(1f).fillMaxWidth()) {
            if (messages.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "IA Haze: pergunte sobre memória, Java, FPS ou mods.\nPara um erro, escolha Crash log e cole o texto ou abra o arquivo.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages) { (fromUser, text) ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start
                        ) {
                            GlassPanel(Modifier.widthIn(max = 560.dp)) {
                                Text(
                                    text,
                                    Modifier.padding(12.dp),
                                    color = if (fromUser) accent else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (fromUser) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { picker.launch(arrayOf("text/*")) }) { Text("Arquivo") }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                label = { Text(if (crashMode) "Cole o crash log" else "Sua pergunta") }
            )
            Button(onClick = { send() }, enabled = !busy && input.isNotBlank()) {
                Text(if (busy) "..." else "Enviar")
            }
        }
    }
}

@Composable
private fun KeyField() {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Opcional: com uma chave gratuita do Google AI Studio, as perguntas podem ter respostas mais completas. Sem a chave, a IA Haze responde sozinha. A chave fica só neste celular.",
            style = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = VidroSettings.aiKey.state,
            onValueChange = { VidroSettings.aiKey.save(it) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Chave do Gemini") },
            visualTransformation = PasswordVisualTransformation()
        )
    }
}
