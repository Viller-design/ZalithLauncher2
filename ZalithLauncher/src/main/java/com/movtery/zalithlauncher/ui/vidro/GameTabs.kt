package com.movtery.zalithlauncher.ui.vidro

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.movtery.zalithlauncher.ui.activities.VMActivity
import com.movtery.zalithlauncher.dual.HazeDual
import com.movtery.zalithlauncher.dual.VMActivity2
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.launch.GameLaunchFlow
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.live.HazeLive
import com.movtery.zalithlauncher.live.LivePixOverlay
import com.movtery.zalithlauncher.live.LiveService
import com.movtery.zalithlauncher.live.LiveState
import com.movtery.zalithlauncher.setting.VidroSettings

private fun Context.activity(): Activity? =
    this as? Activity ?: (this as? ContextWrapper)?.baseContext?.activity()

private val LiveRed = Color(0xFFFF1F3D)

/** Aba Live do menu do jogo, com o botão GO LIVE embaixo */
@Composable
fun LiveGameTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = context.activity()
    val second = activity is VMActivity2
    var pixVisible by remember { mutableStateOf(LivePixOverlay.visible) }

    val capture = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            LiveService.start(context, result.resultCode, data)
            if (VidroSettings.pixShow.getValue() && activity != null) {
                LivePixOverlay.show(activity)
                pixVisible = LivePixOverlay.visible
            }
        } else HazeLive.message = "Permissão de gravar a tela negada"
    }
    fun askCapture() {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        capture.launch(manager.createScreenCaptureIntent())
    }
    val audio = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) askCapture() else HazeLive.message = "Sem permissão de áudio a live não começa"
    }

    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.weight(1f).widthIn(max = 480.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                if (HazeLive.connected) "${HazeLive.platformName} conectado"
                else "Nenhuma conta conectada. Conecte na aba Live do launcher.",
                fontWeight = FontWeight.Bold
            )
            if (HazeLive.message.isNotEmpty()) Text(HazeLive.message)
            if (second) Text("A live só funciona pelo primeiro jogo.")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Widgets LivePix na tela", Modifier.weight(1f))
                Switch(checked = pixVisible, onCheckedChange = { on ->
                    if (on && activity != null) LivePixOverlay.show(activity) else LivePixOverlay.hide()
                    pixVisible = LivePixOverlay.visible
                    if (on && !pixVisible) HazeLive.message = "Coloque o link do widget na aba Live do launcher"
                })
            }
            if (HazeLive.state == LiveState.LIVE && VidroSettings.liveMic.state) {
                OutlinedButton(onClick = { LiveService.instance?.setMicMuted(!HazeLive.micMuted) }) {
                    Text(if (HazeLive.micMuted) "Ligar microfone" else "Mutar microfone")
                }
            }
        }
        val off = HazeLive.state == LiveState.OFF
        Button(
            enabled = !off || (HazeLive.connected && !second),
            colors = ButtonDefaults.buttonColors(containerColor = LiveRed, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp).height(52.dp),
            onClick = {
                if (!off) {
                    LiveService.stop(context)
                    HazeLive.message = "Live encerrada"
                } else if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    askCapture()
                } else {
                    audio.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        ) {
            Text(
                when (HazeLive.state) {
                    LiveState.OFF -> "● GO LIVE"
                    LiveState.CONNECTING -> "CANCELAR"
                    LiveState.LIVE -> "■ ENCERRAR LIVE"
                },
                fontWeight = FontWeight.Black
            )
        }
    }
}

/** Aba Duplo: abre um segundo jogo com outra versão e outra conta */
@Composable
fun DualGameTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = context.activity()
    // o escopo da activity continua vivo mesmo com o menu fechado ou o jogo em janelinha
    val host = activity as? VMActivity ?: return
    val flow = remember { GameLaunchFlow(host.lifecycleScope) }
    val versions by VersionsManager.versions.collectAsStateWithLifecycle()
    val accounts by AccountsManager.accountsFlow.collectAsStateWithLifecycle()
    val tasks by flow.tasksFlow.collectAsStateWithLifecycle()
    var warning by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf<Version?>(null) }
    var account by remember { mutableStateOf<Account?>(null) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(choosing) { if (choosing) VersionsManager.refresh("HazeDual") }

    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (activity is VMActivity2) {
            Text("Este já é o segundo jogo.")
        } else if (!choosing) {
            Text("Jogo duplo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text("Abre outra versão, com outra conta. Este jogo vai para uma janelinha flutuante.")
            Button(onClick = { warning = true }) { Text("Abrir segundo jogo") }
            OutlinedButton(onClick = {
                if (HazeDual.isSecondRunning(context)) {
                    HazeDual.float(host)
                    host.startActivity(Intent(host, VMActivity2::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } else Toast.makeText(context, "O segundo jogo não está aberto", Toast.LENGTH_SHORT).show()
            }) { Text("Voltar ao segundo jogo") }
        } else {
            Text("Conta do segundo jogo")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                accounts.take(4).forEach { item ->
                    FilterChip(account == item, { account = item }, { Text(item.username) })
                }
            }
            Text("Versão (diferente da que está aberta)")
            LazyColumn(Modifier.weight(1f)) {
                items(versions.filter { it.isValid() && it.getVersionName() != host.gameName }) { item ->
                    TextButton(onClick = { version = item }) {
                        Text((if (version == item) "✓ " else "") + item.getVersionName())
                    }
                }
            }
            if (status.isNotEmpty()) Text(status)
            val chosenVersion = version
            val chosenAccount = account
            Button(
                enabled = chosenVersion != null && chosenAccount != null && tasks.isEmpty(),
                onClick = {
                    if (chosenVersion == null || chosenAccount == null || activity == null) return@Button
                    status = "Preparando o segundo jogo..."
                    flow.launch(
                        context = activity,
                        version = chosenVersion,
                        account = chosenAccount,
                        second = true,
                        skipAccountRefresh = true,
                        exitActivity = { HazeDual.float(activity) },
                        onComplete = { status = "" },
                        onError = {
                            status = "Não deu para abrir o segundo jogo."
                            Toast.makeText(activity, status, Toast.LENGTH_LONG).show()
                        }
                    )
                }
            ) { Text("Jogar em dupla") }
        }
    }

    if (warning) {
        AlertDialog(
            onDismissRequest = { warning = false },
            title = { Text("⚠ Aviso de superaquecimento") },
            text = {
                Text(
                    "Dois Minecraft ao mesmo tempo usam muita memória e bateria. O celular pode esquentar, " +
                            "travar ou fechar os jogos. Não jogue carregando e pare se ele ficar muito quente."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    warning = false
                    if (HazeDual.isSecondRunning(context)) {
                        Toast.makeText(context, "O segundo jogo já está aberto", Toast.LENGTH_LONG).show()
                    } else choosing = true
                }) { Text("Entendi, continuar") }
            },
            dismissButton = { TextButton(onClick = { warning = false }) { Text("Cancelar") } }
        )
    }
}
