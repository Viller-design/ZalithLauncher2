package com.movtery.zalithlauncher.dual

import android.app.Activity
import android.app.ActivityManager
import android.app.PictureInPictureParams
import android.content.Context
import android.os.Build
import android.util.Rational
import com.movtery.zalithlauncher.game.launch.GameService
import com.movtery.zalithlauncher.ui.activities.VMActivity

/** Segundo jogo: roda em outro processo (:game2) */
class VMActivity2 : VMActivity()

class GameService2 : GameService()

object HazeDual {
    fun isSecondRunning(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return manager.runningAppProcesses.orEmpty().any { it.processName == context.packageName + ":game2" }
    }

    /** Coloca o jogo atual numa janela flutuante */
    fun float(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            activity.enterPictureInPictureMode(
                PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
            )
        }.getOrDefault(false)
    }
}
