package com.movtery.zalithlauncher.ui.vidro

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val HOME = "https://pt.namemc.com/minecraft-skins"

/** NameMC aberto dentro do launcher. Os downloads vão para a pasta Download. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NameMcScreen(modifier: Modifier = Modifier) {
    var web by remember { mutableStateOf<WebView?>(null) }
    var canBack by remember { mutableStateOf(false) }
    BackHandler(enabled = canBack) { web?.goBack() }

    Column(modifier.fillMaxSize().padding(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { web?.goBack() }, enabled = canBack) { Text("◀ Voltar") }
            TextButton(onClick = { web?.loadUrl(HOME) }) { Text("Skins em alta") }
            TextButton(onClick = { web?.reload() }) { Text("Recarregar") }
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                            canBack = view.canGoBack()
                        }
                    }
                    setDownloadListener { url, userAgent, disposition, mime, _ ->
                        runCatching {
                            val name = URLUtil.guessFileName(url, disposition, mime)
                            val request = DownloadManager.Request(Uri.parse(url))
                                .addRequestHeader("User-Agent", userAgent)
                                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
                            (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                            Toast.makeText(context, "Baixando $name para Download", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, "Não deu para baixar", Toast.LENGTH_SHORT).show()
                        }
                    }
                    loadUrl(HOME)
                    web = this
                }
            }
        )
    }
    DisposableEffect(Unit) {
        onDispose {
            web?.destroy()
            web = null
        }
    }
}
