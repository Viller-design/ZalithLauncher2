package com.movtery.zalithlauncher.ui.vidro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.live.HazeLive
import com.movtery.zalithlauncher.setting.VidroSettings
import com.movtery.zalithlauncher.setting.unit.BooleanSettingUnit
import com.movtery.zalithlauncher.setting.unit.StringSettingUnit

private val keyPages = listOf(
    "https://studio.youtube.com",
    "https://dashboard.twitch.tv/settings/stream",
    "https://dashboard.kick.com/settings/stream",
    ""
)

@Composable
private fun Field(label: String, unit: StringSettingUnit, secret: Boolean = false) {
    OutlinedTextField(
        value = unit.state,
        onValueChange = { unit.save(it) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else KeyboardType.Uri),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun Toggle(label: String, unit: BooleanSettingUnit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = unit.state, onCheckedChange = { unit.save(it) })
    }
}

/** Aba de Live: conta à esquerda, qualidade e LivePix à direita */
@Composable
fun LiveScreen(openLink: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassPanel(Modifier.weight(1f).fillMaxHeight()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Conta da live", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HazeLive.platforms.forEachIndexed { i, name ->
                        FilterChip(
                            VidroSettings.livePlatform.state == i,
                            { VidroSettings.livePlatform.save(i) },
                            { Text(name) })
                    }
                }
                Field("Servidor (rtmp:// ou rtmps://)", HazeLive.urlSetting)
                Field("Chave de transmissão", HazeLive.keySetting, secret = true)
                Text(
                    if (HazeLive.connected) "● ${HazeLive.platformName} conectado"
                    else "○ Cole o servidor e a chave para conectar",
                    color = if (HazeLive.connected) vidroAccent() else MaterialTheme.colorScheme.onSurfaceVariant
                )
                val page = keyPages[VidroSettings.livePlatform.state.coerceIn(keyPages.indices)]
                if (page.isNotEmpty()) {
                    Button(onClick = { openLink(page) }) { Text("Pegar minha chave") }
                }
                val keyToClear = HazeLive.keySetting
                OutlinedButton(onClick = { keyToClear.save("") }) { Text("Desconectar") }
                Text(
                    "Nunca mostre a chave para ninguém. A live começa dentro do jogo, no botão Go Live.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        GlassPanel(Modifier.weight(1f).fillMaxHeight()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Qualidade", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HazeLive.qualities.forEachIndexed { i, q ->
                        FilterChip(
                            VidroSettings.liveQuality.state == i,
                            { VidroSettings.liveQuality.save(i) },
                            { Text(q.label) })
                    }
                }
                Toggle("60 FPS", VidroSettings.liveFps60)
                Toggle("Usar microfone", VidroSettings.liveMic)

                if (HazeLive.connected) {
                    Text("LivePix", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Field("Link do widget de alerta", VidroSettings.pixAlertUrl)
                    Field("Segundo widget (meta, chat...)", VidroSettings.pixExtraUrl)
                    Toggle("Mostrar widgets no jogo", VidroSettings.pixShow)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("↖", "↗", "↙", "↘").forEachIndexed { i, label ->
                            FilterChip(
                                VidroSettings.pixPosition.state == i,
                                { VidroSettings.pixPosition.save(i) },
                                { Text(label) })
                        }
                    }
                    Text("Tamanho do widget: ${VidroSettings.pixSize.state}%")
                    Slider(
                        value = VidroSettings.pixSize.state.toFloat(),
                        valueRange = 20f..80f,
                        onValueChange = { VidroSettings.pixSize.updateState(it.toInt()) },
                        onValueChangeFinished = { VidroSettings.pixSize.save() }
                    )
                    Button(onClick = { openLink("https://livepix.gg") }) { Text("Abrir LivePix") }
                } else {
                    Text("Conecte a conta para liberar os widgets da LivePix.")
                }
            }
        }
    }
}
