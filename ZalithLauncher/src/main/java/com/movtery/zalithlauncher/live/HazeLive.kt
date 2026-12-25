package com.movtery.zalithlauncher.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.movtery.zalithlauncher.setting.VidroSettings
import com.movtery.zalithlauncher.setting.unit.StringSettingUnit

enum class LiveState { OFF, CONNECTING, LIVE }

data class LiveQuality(val label: String, val width: Int, val height: Int, val bitrate: Int)

object HazeLive {
    val platforms = listOf("YouTube", "Twitch", "Kick", "Outro")
    val qualities = listOf(
        LiveQuality("480p", 854, 480, 1_500_000),
        LiveQuality("720p", 1280, 720, 3_000_000),
        LiveQuality("1080p", 1920, 1080, 5_000_000)
    )

    private val urls = listOf(
        VidroSettings.liveUrlYoutube, VidroSettings.liveUrlTwitch,
        VidroSettings.liveUrlKick, VidroSettings.liveUrlCustom
    )
    private val keys = listOf(
        VidroSettings.liveKeyYoutube, VidroSettings.liveKeyTwitch,
        VidroSettings.liveKeyKick, VidroSettings.liveKeyCustom
    )

    private val platform: Int
        @Composable get() = VidroSettings.livePlatform.state.coerceIn(platforms.indices)
    val urlSetting: StringSettingUnit
        @Composable get() = urls[platform]
    val keySetting: StringSettingUnit
        @Composable get() = keys[platform]
    val platformName: String
        @Composable get() = platforms[platform]

    /** A conta está "conectada" quando há servidor RTMP e chave de transmissão */
    val connected: Boolean
        @Composable get() = urlSetting.state.trim().startsWith("rtmp") && keySetting.state.isNotBlank()

    fun endpoint(): String {
        // fora da interface: lê o valor salvo direto
        val index = VidroSettings.livePlatform.getValue().coerceIn(platforms.indices)
        return urls[index].getValue().trim().trimEnd('/') + "/" + keys[index].getValue().trim()
    }

    var state by mutableStateOf(LiveState.OFF)
    var message by mutableStateOf("")
    var micMuted by mutableStateOf(false)
}
