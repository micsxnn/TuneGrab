package com.tunegrab.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.tunegrab.app.R
import com.tunegrab.app.YtCookies
import com.tunegrab.app.security.YoutubeLinks
import com.tunegrab.app.theme.GoldTheme

private const val YT_HOME_URL = "https://m.youtube.com/"
private const val YT_COOKIE_URL = "https://www.youtube.com"

/** Preserva o histórico da WebView entre trocas de aba do BottomNav. */
internal object YoutubeNavState {
    var savedWebState: Bundle? = null
    var lastUrl: String? = null
}

/**
 * Aba YouTube em Compose: WebView embutida (via AndroidView) presa aos
 * domínios YouTube/Google, captura automática de cookies de login e botão
 * flutuante "Baixar" em páginas de vídeo.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YoutubeScreen(
    onGrab: (String) -> Unit
) {
    val context = LocalContext.current
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf(YoutubeNavState.lastUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = canGoBack) {
        webViewRef?.let { web ->
            if (web.canGoBack()) web.goBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val web = webViewRef ?: return@onDispose
            try {
                val bundle = Bundle()
                web.saveState(bundle)
                YoutubeNavState.savedWebState = bundle
            } catch (_: Throwable) {
            }
            YoutubeNavState.lastUrl = web.url ?: YoutubeNavState.lastUrl
            web.stopLoading()
            (web.parent as? ViewGroup)?.removeView(web)
            try {
                web.destroy()
            } catch (_: Throwable) {
            }
            webViewRef = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        mediaPlaybackRequiresUserGesture = true
                        if (Build.VERSION.SDK_INT >= 26) safeBrowsingEnabled = true
                        javaScriptCanOpenWindowsAutomatically = true
                    }

                    val web = this
                    CookieManager.getInstance().apply {
                        setAcceptCookie(true)
                        setAcceptThirdPartyCookies(web, true)
                    }

                    setBackgroundColor(ContextCompat.getColor(ctx, R.color.background))

                    fun syncUi(view: WebView) {
                        canGoBack = view.canGoBack()
                        val url = view.url
                        if (url != null) {
                            currentUrl = url
                            YoutubeNavState.lastUrl = url
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: WebResourceRequest
                        ): Boolean {
                            val url = request.url
                            val internal = YoutubeLinks.browserUrl(url.toString())
                            if (internal != null) {
                                if (url.scheme == "http") {
                                    view.loadUrl(internal)
                                    return true
                                }
                                return false
                            }
                            if (request.isForMainFrame && request.hasGesture() &&
                                YoutubeLinks.mayOpenExternally(url.toString())
                            ) {
                                try {
                                    ctx.startActivity(
                                        Intent(Intent.ACTION_VIEW, url)
                                            .addCategory(Intent.CATEGORY_BROWSABLE)
                                    )
                                } catch (_: Exception) {
                                }
                            }
                            return true
                        }

                        override fun doUpdateVisitedHistory(
                            view: WebView,
                            url: String?,
                            isReload: Boolean
                        ) {
                            syncUi(view)
                            syncYoutubeCookies(ctx.applicationContext, view.url)
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            syncUi(view)
                            syncYoutubeCookies(ctx.applicationContext, view.url)
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }

                    val saved = YoutubeNavState.savedWebState
                    val restored = if (saved != null) {
                        try {
                            restoreState(saved) != null
                        } catch (_: Throwable) {
                            false
                        }
                    } else {
                        false
                    }
                    if (!restored || url?.let(YoutubeLinks::browserUrl) == null) {
                        loadUrl(YoutubeNavState.lastUrl?.let(YoutubeLinks::browserUrl) ?: YT_HOME_URL)
                    }
                    webViewRef = this
                    syncUi(this)
                }
            }
        )

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = progress / 100f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.TopCenter),
                color = GoldTheme.Primary,
                trackColor = Color.Transparent
            )
        }

        val activeVideoUrl = currentUrl?.takeIf { YoutubeLinks.videoIdOf(it) != null }
        if (activeVideoUrl != null) {
            Button(
                onClick = { onGrab(activeVideoUrl) },
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldTheme.Primary,
                    contentColor = GoldTheme.Background
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .height(44.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_download),
                    contentDescription = stringResource(R.string.yt_grab),
                    tint = GoldTheme.Background,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.yt_grab),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldTheme.Background
                )
            }
        }
    }
}

private fun syncYoutubeCookies(appContext: Context, url: String?) {
    val host = try {
        (Uri.parse(url ?: return).host ?: return).lowercase()
    } catch (_: Throwable) {
        return
    }
    if (host != "youtube.com" && !host.endsWith(".youtube.com") && host != "youtu.be") return
    val header = try {
        CookieManager.getInstance().getCookie(YT_COOKIE_URL)
    } catch (_: Throwable) {
        null
    }
    if (YtCookies.captureFromWebView(appContext, header)) {
        Toast.makeText(appContext, R.string.acc_toast_on, Toast.LENGTH_LONG).show()
    } else if (YtCookies.syncLoggedOut(appContext, header)) {
        Toast.makeText(appContext, R.string.acc_toast_off, Toast.LENGTH_LONG).show()
    }
}
