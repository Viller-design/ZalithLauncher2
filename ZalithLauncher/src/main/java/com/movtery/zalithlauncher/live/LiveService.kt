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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.notification.NotificationChannelData
import com.movtery.zalithlauncher.setting.VidroSettings
import com.movtery.zalithlauncher.utils.logging.Logger
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.sources.audio.InternalAudioSource
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.encoder.input.sources.audio.MixAudioSource
import com.pedro.encoder.input.sources.video.NoVideoSource
import com.pedro.encoder.input.sources.video.ScreenSource
import com.pedro.library.base.recording.RecordController
import com.pedro.library.generic.GenericStream

private const val TAG = "LiveService"
private const val NOTIFICATION_ID = 7711

/** Captura a tela e o áudio do jogo e envia por RTMP */
class LiveService : Service(), ConnectChecker {
    private var stream: GenericStream? = null
    private var projection: MediaProjection? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || stream != null) return START_NOT_STICKY
        instance = this
        runCatching { begin(intent) }.onFailure {
            Logger.error(TAG, "Falha ao iniciar a live", it)
            fail("Não deu para iniciar: ${it.message}")
        }
        return START_NOT_STICKY
    }

    private fun begin(intent: Intent) {
        foreground()
        @Suppress("DEPRECATION")
        val data: Intent = intent.getParcelableExtra(EXTRA_DATA) ?: error("sem permissão de captura")
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val mediaProjection = manager.getMediaProjection(intent.getIntExtra(EXTRA_CODE, Activity.RESULT_CANCELED), data)
            ?: error("captura negada")
        projection = mediaProjection
        // registerCallback só existe a partir do Android 14; em versões antigas o fim da captura
        // chega pelo próprio ScreenSource, então a checagem evita erro de método inexistente
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            mediaProjection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() = stopLive()
            }, Handler(Looper.getMainLooper()))
        }

        val generic = GenericStream(baseContext, this, NoVideoSource(), MicrophoneSource())
        stream = generic
        generic.getGlInterface().setForceRender(true, 15)

        val quality = HazeLive.qualities[VidroSettings.liveQuality.getValue().coerceIn(HazeLive.qualities.indices)]
        val fps = if (VidroSettings.liveFps60.getValue()) 60 else 30
        check(generic.prepareVideo(quality.width, quality.height, quality.bitrate, fps = fps)) {
            "o celular não suporta ${quality.label}"
        }
        check(generic.prepareAudio(32000, true, 128_000, echoCanceler = true, noiseSuppressor = true)) {
            "áudio não suportado"
        }
        generic.changeVideoSource(ScreenSource(applicationContext, mediaProjection))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (VidroSettings.liveMic.getValue()) {
                generic.changeAudioSource(MixAudioSource(mediaProjection))
            } else {
                generic.changeAudioSource(InternalAudioSource(mediaProjection))
            }
        }
        HazeLive.micMuted = false
        if (intent.getBooleanExtra(EXTRA_RECORD, false)) {
            val path = intent.getStringExtra(EXTRA_PATH) ?: error("sem arquivo de gravação")
            java.io.File(path).parentFile?.mkdirs()
            generic.startRecord(path, null, object : RecordController.Listener {
                override fun onStatusChange(status: RecordController.Status) {}
                override fun onNewBitrate(bitrate: Long) {}
            })
            HazeLive.state = LiveState.LIVE
            HazeLive.message = "Gravando a tela"
        } else {
            generic.startStream(HazeLive.endpoint())
        }
    }

    private fun foreground() {
        val notification: Notification = NotificationCompat.Builder(this, NotificationChannelData.GAME_SERVICE_CHANNEL.channelId)
            .setContentTitle("Haze Launcher: live ligada")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }
            startForeground(NOTIFICATION_ID, notification, type)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    fun setMicMuted(muted: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val source = stream?.audioSource as? MixAudioSource ?: return
        if (muted) source.mute() else source.unMute()
        HazeLive.micMuted = muted
    }

    private fun fail(message: String) {
        HazeLive.message = message
        stopLive()
    }

    fun stopLive() {
        HazeLive.state = LiveState.OFF
        stream?.let { runCatching { it.release() } }
        stream = null
        projection?.let { runCatching { it.stop() } }
        projection = null
        stopSelf()
    }

    override fun onDestroy() {
        stopLive()
        instance = null
        super.onDestroy()
    }

    override fun onConnectionStarted(url: String) {
        HazeLive.state = LiveState.CONNECTING
        HazeLive.message = "Conectando..."
    }

    override fun onConnectionSuccess() {
        HazeLive.state = LiveState.LIVE
        HazeLive.message = "Você está ao vivo"
    }

    override fun onConnectionFailed(reason: String) {
        Handler(Looper.getMainLooper()).post { fail("Falhou: $reason") }
    }

    override fun onNewBitrate(bitrate: Long) {
        if (HazeLive.state == LiveState.LIVE) HazeLive.message = "Ao vivo · ${bitrate / 1000} kbps"
    }

    override fun onDisconnect() {
        HazeLive.state = LiveState.OFF
    }

    override fun onAuthError() {
        Handler(Looper.getMainLooper()).post { fail("Chave de transmissão recusada") }
    }

    override fun onAuthSuccess() {}

    companion object {
        private const val EXTRA_CODE = "code"
        private const val EXTRA_DATA = "data"
        private const val EXTRA_RECORD = "record"
        private const val EXTRA_PATH = "path"

        var instance: LiveService? = null
            private set

        fun start(context: Context, resultCode: Int, data: Intent) {
            HazeLive.state = LiveState.CONNECTING
            val intent = Intent(context, LiveService::class.java)
                .putExtra(EXTRA_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
            ContextCompat.startForegroundService(context, intent)
        }

        /** Grava a tela (sem transmitir) num arquivo MP4 */
        fun startRecord(context: Context, resultCode: Int, data: Intent, path: String) {
            HazeLive.state = LiveState.CONNECTING
            val intent = Intent(context, LiveService::class.java)
                .putExtra(EXTRA_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
                .putExtra(EXTRA_RECORD, true)
                .putExtra(EXTRA_PATH, path)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            instance?.stopLive() ?: context.stopService(Intent(context, LiveService::class.java))
            HazeLive.state = LiveState.OFF
        }
    }
}
