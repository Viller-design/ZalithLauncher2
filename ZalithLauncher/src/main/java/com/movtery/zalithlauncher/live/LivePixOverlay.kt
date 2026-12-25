package com.movtery.zalithlauncher.live

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import com.movtery.zalithlauncher.setting.VidroSettings

/** WebView transparente que deixa os toques passarem para o jogo */
private class PassThroughWebView(activity: Activity) : WebView(activity) {
    override fun dispatchTouchEvent(event: MotionEvent): Boolean = false
}

/** Widgets da LivePix por cima do jogo; como a live captura a tela, eles aparecem nela */
object LivePixOverlay {
    private val views = mutableListOf<WebView>()

    var visible = false
        private set

    fun isAllowed(url: String) = url.trim().startsWith("https://")

    @SuppressLint("SetJavaScriptEnabled")
    fun show(activity: Activity) {
        hide()
        val metrics = activity.resources.displayMetrics
        val width = metrics.widthPixels * VidroSettings.pixSize.getValue() / 100
        val position = VidroSettings.pixPosition.getValue()
        val corners = listOf(
            Gravity.TOP or Gravity.START, Gravity.TOP or Gravity.END,
            Gravity.BOTTOM or Gravity.START, Gravity.BOTTOM or Gravity.END
        )
        listOf(VidroSettings.pixAlertUrl.getValue(), VidroSettings.pixExtraUrl.getValue())
            .forEachIndexed { index, url ->
                if (!isAllowed(url)) return@forEachIndexed
                val web = PassThroughWebView(activity).apply {
                    setBackgroundColor(Color.TRANSPARENT)
                    isFocusable = false
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    webViewClient = WebViewClient()
                    loadUrl(url.trim())
                }
                // o segundo widget fica no canto oposto na vertical
                val corner = if (index == 0) position else (position + 2) % 4
                activity.addContentView(
                    web,
                    FrameLayout.LayoutParams(width, width * 9 / 16, corners[corner])
                )
                views.add(web)
            }
        visible = views.isNotEmpty()
    }

    fun hide() {
        views.forEach {
            (it.parent as? ViewGroup)?.removeView(it)
            it.destroy()
        }
        views.clear()
        visible = false
    }
}
