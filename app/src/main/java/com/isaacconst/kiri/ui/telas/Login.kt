package com.isaacconst.kiri.ui.telas

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val ENTRAR =
    "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&passive=true" +
        "&continue=https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue%26next%3Dhttps%253A%252F%252Fmusic.youtube.com%252F"

/**
 * Login do Google numa página web dentro do app. A senha é digitada no site do Google; o app
 * só guarda o cookie da sessão do YouTube Music quando o site volta para music.youtube.com.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TelaLogin(aoVoltar: () -> Unit, aoEntrar: (cookie: String, pronto: (Boolean) -> Unit) -> Unit) {
    var web by remember { mutableStateOf<WebView?>(null) }
    var validando by remember { mutableStateOf(false) }
    BackHandler { if (web?.canGoBack() == true) web?.goBack() else aoVoltar() }
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        CabecalhoVoltar(aoVoltar, "Entrar no YouTube Music")
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        CookieManager.getInstance().setAcceptCookie(true)
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView, url: String?) {
                                if (validando || url?.startsWith("https://music.youtube.com") != true) return
                                val cookie = CookieManager.getInstance().getCookie(url) ?: return
                                if ("SAPISID" !in cookie) return
                                validando = true
                                aoEntrar(cookie) { ok -> validando = false; if (ok) aoVoltar() }
                            }
                        }
                        loadUrl(ENTRAR)
                        web = this
                    }
                },
            )
            if (validando) Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Text("Conectando sua conta", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
