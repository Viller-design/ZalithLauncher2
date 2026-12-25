package com.movtery.zalithlauncher.ui.vidro

import android.app.Activity
import android.content.Context
import android.Manifest
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.live.HazeRecord
import com.movtery.zalithlauncher.live.RecordService
import com.movtery.zalithlauncher.path.PathManager
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.style.TextOverflow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.VidroSettings
import com.movtery.zalithlauncher.setting.enums.ResolutionRule
import com.movtery.zalithlauncher.setting.unit.BooleanSettingUnit

/** Links da aba Web. Para adicionar uma rede, coloque um par "Nome" to "https://..." na lista. */
object HazeLinks {
    const val LIVEPIX = "https://livepix.gg/yamizao"
    val socials: List<Pair<String, String>> = listOf(
        // "Instagram" to "https://instagram.com/seu_usuario",
    )
}

/** Aba Web: LivePix, redes sociais e site (em breve) */
@Composable
fun WebTab(openLink: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("LpProGG", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
        GlassPanel(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(14.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Apoie na LivePix", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Button(onClick = { openLink(HazeLinks.LIVEPIX) }) { Text("Abrir") }
            }
        }
        GlassPanel(Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(14.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Site", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = {}, enabled = false) { Text("Em breve") }
            }
        }
        HazeLinks.socials.forEach { (name, url) ->
            GlassPanel(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    Button(onClick = { openLink(url) }) { Text("Abrir") }
                }
            }
        }
    }
}

/** Aba Extra Haze: gravação, otimização por versão e opções extras */
@Composable
fun ExtraTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    var chosen by remember { mutableStateOf<Version?>(null) }
    var status by remember { mutableStateOf("") }
    val recording = HazeRecord.recording
    var lastFile by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { VersionsManager.refresh("ExtraHaze") }

    val capture = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val folder = File(PathManager.DIR_FILES_EXTERNAL, "gravacoes").apply { mkdirs() }
            val file = File(folder, "HazeRec-${System.currentTimeMillis()}.mp4")
            val mic = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            RecordService.start(context, result.resultCode, data, file.absolutePath, mic)
            lastFile = file.absolutePath
        } else HazeRecord.message = "Permissão de gravar a tela negada"
    }
    val audio = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) askCapture(context, capture) else HazeRecord.message = "Sem permissão de áudio a gravação não começa"
    }

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Extra Haze", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)

        Text("Gravar a tela", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Button(onClick = {
            if (recording) {
                RecordService.stop(context)
            } else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                askCapture(context, capture)
            } else {
                audio.launch(Manifest.permission.RECORD_AUDIO)
            }
        }) {
            Text(if (recording) "■ Parar gravação" else "● Gravar")
        }

        RecordingsList(recording)

        Text("Otimização por versão", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Escolha a versão e um modo. Ele define a memória do jogo só para essa versão.")
        versions.filter { it.isValid() }.take(10).forEach { item ->
            OutlinedButton(onClick = { chosen = item; status = "" }) {
                Text((if (chosen == item) "✓ " else "") + item.getVersionName())
            }
        }
        chosen?.let { version ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RamPreset(version, "Leve", 2048) { status = it }
                RamPreset(version, "Equilíbrio", 3072) { status = it }
                RamPreset(version, "Turbo", 4096) { status = it }
            }
        }

        Text("Resolução (vale para todas as versões)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OptimizePreset("Leve", 70, false)
            OptimizePreset("Equilíbrio", 85, true)
            OptimizePreset("Turbo", 60, true)
        }

        Text("Extras", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ExtraToggle("Mostrar nome da música no jogo", VidroSettings.musicOverlay)
        ExtraToggle("Tocar música dentro do jogo", VidroSettings.musicInGame)
        HazeSurprises(versions.filter { it.isValid() })

        if (HazeRecord.message.isNotEmpty()) Text(HazeRecord.message)
        if (status.isNotEmpty()) Text(status)
    }
}

@Composable
private fun RamPreset(version: Version, label: String, mb: Int, onStatus: (String) -> Unit) {
    OutlinedButton(onClick = {
        val config = version.getVersionConfig()
        config.ramAllocation = mb
        config.save()
        onStatus("${version.getVersionName()}: memória ajustada para $mb MB ($label)")
    }) { Text(label) }
}

private fun askCapture(
    context: Context,
    capture: androidx.activity.compose.ManagedActivityResultLauncher<android.content.Intent, androidx.activity.result.ActivityResult>
) {
    val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    capture.launch(manager.createScreenCaptureIntent())
}

@Composable
private fun OptimizePreset(label: String, scale: Int, maxRefresh: Boolean) {
    val selected = RendererSettings.resolutionRule.state == ResolutionRule.PERCENTAGE &&
            RendererSettings.resolutionRatio.state == scale &&
            RendererSettings.requestMaxRefreshRate.state == maxRefresh
    val apply = {
        RendererSettings.resolutionRule.save(ResolutionRule.PERCENTAGE)
        RendererSettings.resolutionRatio.save(scale)
        RendererSettings.requestMaxRefreshRate.save(maxRefresh)
    }
    if (selected) {
        Button(onClick = apply) { Text(label) }
    } else {
        OutlinedButton(onClick = apply) { Text(label) }
    }
}

@Composable
private fun ExtraToggle(label: String, unit: BooleanSettingUnit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = unit.state, onCheckedChange = { unit.save(it) })
    }
}

/** Lista das gravações salvas, com opção de apagar */
@Composable
fun RecordingsList(recording: Boolean) {
    var refresh by remember { mutableIntStateOf(0) }
    val files = remember(refresh, recording) {
        File(PathManager.DIR_FILES_EXTERNAL, "gravacoes")
            .listFiles { f -> f.extension.equals("mp4", true) }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
    }
    Text("Gravações", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    if (files.isEmpty()) Text("Nenhuma gravação ainda.")
    files.forEach { file ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${file.length() / 1_000_000} MB · " +
                            SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(file.lastModified())),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = {
                file.delete()
                refresh++
            }) { Text("Apagar") }
        }
    }
}
