package com.aracmuzik

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.opentune.data.account.AccountStore
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

private const val MUSIC = "https://music.youtube.com"
private const val SIGN_IN_URL =
    "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&passive=true&continue=" +
        "https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue%26next%3Dhttps%253A%252F%252Fmusic.youtube.com%252F"

/**
 * Google's own sign-in page in a WebView. Once it lands on YouTube Music with a
 * session cookie, the cookie goes to AccountStore and the screen closes.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LoginScreen(onDone: () -> Unit) {
    val gone = remember { AtomicBoolean(false) }
    val left = remember { AtomicBoolean(false) }
    val web = remember { AtomicReference<WebView?>(null) }
    val main = remember { Handler(Looper.getMainLooper()) }
    var unavailable by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { gone.set(true) } }
    val leave = { if (!gone.get() && left.compareAndSet(false, true)) onDone() }
    BackHandler {
        val page = web.get()
        if (page != null && !left.get() && page.canGoBack()) page.goBack() else leave()
    }
    Column(Modifier.fillMaxSize().background(C.Bg), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Pill("‹  Geri", C.Card, C.Acc) { leave() }
            Text("YouTube Music girişi", color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp))
        }
        if (unavailable) {
            Text("Giriş için Android System WebView gerekli ve bu cihazda çalışmıyor.", color = C.Mut, fontSize = 14.sp)
        }
        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { context ->
                val view = runCatching {
                    CookieManager.getInstance().setAcceptCookie(true)
                    WebView(context)
                }.onFailure { unavailable = true }.getOrNull() ?: return@AndroidView android.view.View(context)
                view.apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    var finished = false
                    var sentToMusic = false
                    fun check(v: WebView, url: String?) {
                        if (gone.get() || finished) return
                        val host = url?.let { runCatching { android.net.Uri.parse(it).host }.getOrNull() }?.lowercase() ?: return
                        if (host != "youtube.com" && !host.endsWith(".youtube.com")) return
                        if (runCatching { android.net.Uri.parse(url).path }.getOrNull()?.startsWith("/signin") == true) return
                        val cookie = CookieManager.getInstance().getCookie(MUSIC) ?: return
                        if (!AccountStore.hasSession(cookie)) return
                        if (host != "music.youtube.com") {
                            if (!sentToMusic) { sentToMusic = true; v.loadUrl("$MUSIC/") }
                            return
                        }
                        finished = true
                        CookieManager.getInstance().flush()
                        AccountStore.signIn(cookie)
                        main.post { leave() }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(v: WebView, url: String?) {
                            if (gone.get()) return
                            check(v, url)
                            for (wait in listOf(1_000L, 2_500L, 5_000L)) main.postDelayed({ if (!gone.get()) check(v, v.url) }, wait)
                        }
                        override fun onPageStarted(v: WebView, url: String?, favicon: Bitmap?) {}
                        override fun doUpdateVisitedHistory(v: WebView, url: String?, isReload: Boolean) {
                            if (!gone.get()) check(v, url)
                        }
                    }
                    web.set(this)
                    CookieManager.getInstance().removeAllCookies {
                        main.post { if (!gone.get()) loadUrl(SIGN_IN_URL) }
                    }
                }
            },
            onRelease = { view ->
                gone.set(true)
                web.set(null)
                (view as? WebView)?.run {
                    stopLoading()
                    onPause()
                    webViewClient = WebViewClient()
                    (parent as? android.view.ViewGroup)?.removeView(this)
                    main.postDelayed({ runCatching { destroy() } }, 1_500L)
                }
            },
        )
    }
}
