package com.movtery.zalithlauncher.live

import android.app.Activity
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.notification.NotificationChannelData
import com.movtery.zalithlauncher.utils.logging.Logger
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.sources.audio.InternalAudioSource
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.encoder.input.sources.audio.MixAudioSource
import com.pedro.encoder.input.sources.video.NoVideoSource
import com.pedro.encoder.input.sources.video.ScreenSource
import com.pedro.library.base.recording.RecordController
import com.pedro.library.generic.GenericStream
import java.io.File

private const val TAG = "RecordService"
private const val NOTIFICATION_ID = 7712

/** Estado da gravação, lido pela aba Extra (processo do launcher) */
object HazeRecord {
    var recording by mutableStateOf(false)
    var message by mutableStateOf("")
    var lastFile by mutableStateOf("")
}

/** Grava a tela do launcher em MP4, sem transmitir. Roda no processo principal. */
class RecordService : Service(), ConnectChecker {
    private var generic: GenericStream? = null
    private var projection: MediaProjection? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || generic != null) return START_NOT_STICKY
        runCatching { begin(intent) }.onFailure {
            Logger.error(TAG, "Falha ao gravar", it)
            fail("Não deu para gravar: ${it.message}")
        }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun begin(intent: Intent) {
        foreground()
        val data: Intent = intent.getParcelableExtra(EXTRA_DATA) ?: error("sem permissão de captura")
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val mp = manager.getMediaProjection(intent.getIntExtra(EXTRA_CODE, Activity.RESULT_CANCELED), data)
            ?: error("captura negada")
        projection = mp
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            mp.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() = finish(null)
            }, Handler(Looper.getMainLooper()))
        }

        val path = intent.getStringExtra(EXTRA_PATH) ?: error("sem arquivo de gravação")
        File(path).parentFile?.mkdirs()

        val g = GenericStream(baseContext, this, NoVideoSource(), MicrophoneSource())
        generic = g
        g.getGlInterface().setForceRender(true, 15)
        check(g.prepareVideo(1280, 720, 3_000_000, fps = 30)) { "vídeo não suportado neste celular" }
        check(g.prepareAudio(32000, true, 128_000, echoCanceler = true, noiseSuppressor = true)) {
            "áudio não suportado neste celular"
        }
        g.changeVideoSource(ScreenSource(applicationContext, mp))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (intent.getBooleanExtra(EXTRA_MIC, true)) {
                g.changeAudioSource(MixAudioSource(mp))
            } else {
                g.changeAudioSource(InternalAudioSource(mp))
            }
        }
        g.startRecord(path, null, object : RecordController.Listener {
            override fun onStatusChange(status: RecordController.Status) {}
            override fun onNewBitrate(bitrate: Long) {}
        })
        HazeRecord.lastFile = path
        HazeRecord.recording = true
        HazeRecord.message = "Gravando..."
    }

    private fun foreground() {
        val notification: Notification = NotificationCompat.Builder(this, NotificationChannelData.GAME_SERVICE_CHANNEL.channelId)
            .setContentTitle("Haze Launcher: gravando a tela")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun fail(message: String) {
        HazeRecord.message = message
        finish(null)
    }

    /** Para a gravação. Com [saved] não nulo, mostra o caminho do arquivo gravado. */
    private fun finish(saved: String?) {
        HazeRecord.recording = false
        if (saved != null) HazeRecord.message = "Gravação salva em: $saved"
        generic?.let { runCatching { it.release() } }
        generic = null
        projection?.let { runCatching { it.stop() } }
        projection = null
        stopSelf()
    }

    override fun onDestroy() {
        if (HazeRecord.recording) finish(HazeRecord.lastFile)
        super.onDestroy()
    }

    override fun onConnectionStarted(url: String) {}
    override fun onConnectionSuccess() {}
    override fun onConnectionFailed(reason: String) {}
    override fun onDisconnect() {}
    override fun onAuthError() {}
    override fun onAuthSuccess() {}
    override fun onNewBitrate(bitrate: Long) {}

    companion object {
        private const val EXTRA_CODE = "code"
        private const val EXTRA_DATA = "data"
        private const val EXTRA_PATH = "path"
        private const val EXTRA_MIC = "mic"

        fun start(context: Context, resultCode: Int, data: Intent, path: String, mic: Boolean) {
            HazeRecord.message = "Iniciando..."
            val intent = Intent(context, RecordService::class.java)
                .putExtra(EXTRA_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
                .putExtra(EXTRA_PATH, path)
                .putExtra(EXTRA_MIC, mic)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, RecordService::class.java))
        }
    }
}
