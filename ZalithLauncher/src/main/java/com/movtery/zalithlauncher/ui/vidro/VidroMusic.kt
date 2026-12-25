/*
 * Vidro Launcher - versão modificada não oficial do Zalith Launcher 2
 * GPL-3.0
 */
package com.movtery.zalithlauncher.ui.vidro

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.VidroSettings
import com.movtery.zalithlauncher.utils.logging.Logger
import java.io.File

private const val TAG = "VidroMusic"

/** Player dos arquivos .mp3 da pasta "musica" do launcher */
object VidroMusic {
    val folder: File
        get() = File(PathManager.DIR_FILES_EXTERNAL, "musica").apply { mkdirs() }

    var tracks by mutableStateOf<List<File>>(emptyList())
        private set
    var index by mutableIntStateOf(0)
        private set
    var isPlaying by mutableStateOf(false)
        private set

    val current: File? get() = tracks.getOrNull(index)

    /** faixas marcadas para tocar em seguida */
    var queue by mutableStateOf<List<File>>(emptyList())
        private set

    val position: Int get() = player?.currentPosition ?: 0
    val duration: Int get() = player?.duration?.coerceAtLeast(0) ?: 0

    private var player: MediaPlayer? = null
    private var pausedByBackground = false
    private var autoPlayDone = false

    fun refresh() {
        val playing = current
        tracks = folder.listFiles { f -> f.isFile && f.extension.equals("mp3", true) }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
        index = tracks.indexOf(playing).coerceAtLeast(0)
    }

    fun autoPlayOnce() {
        if (autoPlayDone) return
        autoPlayDone = true
        refresh()
        if (VidroSettings.musicAutoPlay.getValue() && tracks.isNotEmpty()) play(index)
    }

    fun play(position: Int) {
        if (tracks.isEmpty()) return
        index = position.mod(tracks.size)
        release()
        runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(tracks[index].absolutePath)
                setOnCompletionListener { onFinished() }
                prepare()
                start()
            }
            applyVolume(VidroSettings.musicVolume.getValue())
            isPlaying = true
        }.onFailure {
            Logger.error(TAG, "Falha ao tocar a musica", it)
            release()
        }
    }

    fun toggle() {
        val p = player
        when {
            p == null -> play(index)
            p.isPlaying -> {
                p.pause()
                isPlaying = false
            }
            else -> {
                p.start()
                isPlaying = true
            }
        }
    }

    fun seekTo(ms: Int) {
        player?.seekTo(ms)
    }

    fun playNext(file: File) {
        queue = queue + file
    }

    fun delete(file: File) {
        val wasCurrent = file == current
        if (wasCurrent) release()
        queue = queue - file
        file.delete()
        refresh()
    }

    fun next() {
        queue.firstOrNull()?.let { queued ->
            queue = queue.drop(1)
            val at = tracks.indexOf(queued)
            if (at >= 0) {
                play(at)
                return
            }
        }
        if (VidroSettings.musicShuffle.getValue() && tracks.size > 1) {
            play(tracks.indices.filter { it != index }.random())
        } else play(index + 1)
    }

    fun previous() = play(index - 1)

    fun applyVolume(percent: Int) {
        val v = percent / 100f
        player?.setVolume(v, v)
    }

    fun onBackground() {
        if (isPlaying) {
            player?.pause()
            isPlaying = false
            pausedByBackground = true
        }
    }

    fun onForeground() {
        if (pausedByBackground) {
            pausedByBackground = false
            player?.start()
            isPlaying = player != null
        }
    }

    /** Copia MP3 escolhidos pelo usuário para a pasta de música */
    fun import(context: Context, uris: List<Uri>) {
        uris.forEach { uri ->
            runCatching {
                val raw = context.contentResolver.query(
                    uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
                )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                    ?: "musica_${System.currentTimeMillis()}.mp3"
                // usa somente o nome, sem caminhos
                var name = File(raw).name
                if (!name.endsWith(".mp3", true)) name += ".mp3"
                context.contentResolver.openInputStream(uri)?.use { input ->
                    File(folder, name).outputStream().use { output -> input.copyTo(output) }
                }
            }.onFailure { Logger.error(TAG, "Falha ao importar a musica", it) }
        }
        refresh()
    }

    private fun onFinished() {
        if (VidroSettings.musicRepeatOne.getValue()) play(index) else next()
    }

    private fun release() {
        player?.release()
        player = null
        isPlaying = false
    }
}
