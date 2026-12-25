/*
 * Vidro Launcher - versão modificada não oficial do Zalith Launcher 2
 * GPL-3.0
 */
package com.movtery.zalithlauncher.setting

/** Configurações de personalização do Vidro Launcher */
object VidroSettings : SettingsRegistry() {
    val globalTheme = boolSetting("vidroGlobalTheme", true)
    val liquidGlass = boolSetting("vidroLiquidGlass", false)
    val glassOpacity = intSetting("vidroGlassOpacity", 35, 10..90)
    val cornerRadius = intSetting("vidroCornerRadius", 24, 0..40)
    val accent = intSetting("vidroAccent", 0, 0..7)
    val playShape = intSetting("vidroPlayShape", 0, 0..2)
    val animatedBackground = boolSetting("vidroAnimatedBackground", true)
    val showClock = boolSetting("vidroShowClock", true)
    val showSkin = boolSetting("vidroShowSkin", true)
    val showCards = boolSetting("vidroShowCards", false)
    val dockOnTop = boolSetting("vidroDockOnTop", false)
    val greeting = stringSetting("vidroGreeting", "Bora jogar")

    val musicVolume = intSetting("vidroMusicVolume", 60, 0..100)
    val musicShuffle = boolSetting("vidroMusicShuffle", false)
    val musicRepeatOne = boolSetting("vidroMusicRepeatOne", false)
    val musicAutoPlay = boolSetting("vidroMusicAutoPlay", false)
    val musicInGame = boolSetting("vidroMusicInGame", true)

    // música dentro do jogo
    val musicOverlay = boolSetting("hazeMusicOverlay", true)

    // live
    val livePlatform = intSetting("hazeLivePlatform", 0, 0..3)
    val liveUrlYoutube = stringSetting("hazeLiveUrlYoutube", "rtmp://a.rtmp.youtube.com/live2")
    val liveUrlTwitch = stringSetting("hazeLiveUrlTwitch", "rtmp://live.twitch.tv/app")
    val liveUrlKick = stringSetting("hazeLiveUrlKick", "")
    val liveUrlCustom = stringSetting("hazeLiveUrlCustom", "")
    val liveKeyYoutube = stringSetting("hazeLiveKeyYoutube", "")
    val liveKeyTwitch = stringSetting("hazeLiveKeyTwitch", "")
    val liveKeyKick = stringSetting("hazeLiveKeyKick", "")
    val liveKeyCustom = stringSetting("hazeLiveKeyCustom", "")
    val liveQuality = intSetting("hazeLiveQuality", 1, 0..2)
    val liveFps60 = boolSetting("hazeLiveFps60", false)
    val liveMic = boolSetting("hazeLiveMic", true)

    // LivePix
    val pixAlertUrl = stringSetting("hazePixAlertUrl", "")
    val pixExtraUrl = stringSetting("hazePixExtraUrl", "")
    val pixShow = boolSetting("hazePixShow", true)
    val pixPosition = intSetting("hazePixPosition", 1, 0..3)
    val pixSize = intSetting("hazePixSize", 40, 20..80)

    // IA
    val aiKey = stringSetting("hazeAiKey", "")
    val aiModel = stringSetting("hazeAiModel", "gemini-2.5-flash")
}
