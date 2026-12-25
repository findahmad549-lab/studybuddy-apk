package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PublicOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SlateCard

private const val CHROME_MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

private const val CHROME_DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

fun isWhatsAppWebUrl(url: String?): Boolean {
    val host = runCatching { Uri.parse(url.orEmpty()).host.orEmpty().lowercase() }.getOrDefault("")
    return host == "web.whatsapp.com" || host.endsWith(".whatsapp.com") && host.startsWith("web.")
}

private fun resolveEffectiveUserAgent(url: String?, isDesktopMode: Boolean): String {
    return if (isDesktopMode || isWhatsAppWebUrl(url)) {
        CHROME_DESKTOP_USER_AGENT
    } else {
        CHROME_MOBILE_USER_AGENT
    }
}

private class WebViewHolder {
    var instance: WebView? = null
    var disposed: Boolean = false
    var fileUploadCallback: ValueCallback<Array<Uri>>? = null
    var customViewCallback: WebChromeClient.CustomViewCallback? = null
    var lastLoadedUrl: String? = null
}

fun openUrlInExternalBrowser(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun applyWebViewMuteState(webView: WebView, muted: Boolean) {
    val js = """
        (function() {
            try {
                window.__studyHubMuted = ${if (muted) "true" else "false"};
                var media = document.querySelectorAll('video, audio');
                for (var i = 0; i < media.length; i++) {
                    media[i].muted = ${if (muted) "true" else "false"};
                }
            } catch (e) {}
        })();
    """.trimIndent()
    runCatching { webView.evaluateJavascript(js, null) }
}

private fun isImageOnlyChooser(params: WebChromeClient.FileChooserParams?): Boolean {
    val types = params?.acceptTypes?.filter { it.isNotBlank() }.orEmpty()
    if (types.isEmpty()) return false
    return types.all { raw ->
        val t = raw.trim().lowercase()
        t.startsWith("image/") || t == ".jpg" || t == ".jpeg" || t == ".png" || t == ".webp" || t == ".gif"
    }
}

private fun extractUrisFromIntent(resultCode: Int, data: Intent?): Array<Uri>? {
    if (resultCode != Activity.RESULT_OK || data == null) return null
    val parsed = WebChromeClient.FileChooserParams.parseResult(resultCode, data)
    if (parsed != null && parsed.isNotEmpty()) return parsed

    val clip = data.clipData
    if (clip != null && clip.itemCount > 0) {
        val list = buildList {
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { add(it) }
            }
        }
        if (list.isNotEmpty()) return list.toTypedArray()
    }
    return data.data?.let { arrayOf(it) }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VaultWebView(
    url: String,
    reloadTrigger: Int,
    backTrigger: Int = 0,
    forwardTrigger: Int = 0,
    isDesktopMode: Boolean = false,
    isMuted: Boolean = false,
    muteTrigger: Int = 0,
    modifier: Modifier = Modifier,
    onCanGoBackChanged: (Boolean) -> Unit = {},
    onCanGoForwardChanged: (Boolean) -> Unit = {},
    onCurrentUrlChanged: (String) -> Unit = {},
    onEditUrlClick: (() -> Unit)? = null,
    onOpenExternal: ((String) -> Unit)? = null
) {
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var webViewSessionKey by remember { mutableIntStateOf(0) }

    val holder = remember { WebViewHolder() }
    val currentCanGoBackChanged by rememberUpdatedState(onCanGoBackChanged)
    val currentCanGoForwardChanged by rememberUpdatedState(onCanGoForwardChanged)
    val currentUrlChanged by rememberUpdatedState(onCurrentUrlChanged)
    val currentIsMuted by rememberUpdatedState(isMuted)

    LaunchedEffect(url, reloadTrigger) {
        errorText = null
        isLoading = true
        progress = 0
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        runCatching { holder.instance?.onPause() }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        runCatching { holder.instance?.onResume() }
    }

    val genericFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = extractUrisFromIntent(result.resultCode, result.data)
        runCatching { holder.fileUploadCallback?.onReceiveValue(uris) }
        holder.fileUploadCallback = null
    }

    val singleImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val uris = uri?.let { arrayOf(it) }
        runCatching { holder.fileUploadCallback?.onReceiveValue(uris) }
        holder.fileUploadCallback = null
    }

    val multiImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        val arr = if (uris.isNotEmpty()) uris.toTypedArray() else null
        runCatching { holder.fileUploadCallback?.onReceiveValue(arr) }
        holder.fileUploadCallback = null
    }

    DisposableEffect(holder) {
        holder.disposed = false
        onDispose {
            holder.disposed = true
            runCatching { holder.fileUploadCallback?.onReceiveValue(null) }
            holder.fileUploadCallback = null
            runCatching { holder.customViewCallback?.onCustomViewHidden() }
            holder.customViewCallback = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightBg)
    ) {
        key(webViewSessionKey) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    holder.disposed = false
                    try {
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            val currentWebView = this
                            holder.instance = currentWebView

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                runCatching {
                                    setRendererPriorityPolicy(
                                        WebView.RENDERER_PRIORITY_IMPORTANT,
                                        false
                                    )
                                }
                            }

                            runCatching {
                                CookieManager.getInstance().apply {
                                    setAcceptCookie(true)
                                    setAcceptThirdPartyCookies(currentWebView, true)
                                }
                            }

                            val initialUrl = holder.lastLoadedUrl?.takeIf { webViewSessionKey > 0 } ?: url
                            val effectiveDesktop = isDesktopMode || isWhatsAppWebUrl(initialUrl)

                            setInitialScale(0)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                allowFileAccess = true
                                allowContentAccess = true
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                textZoom = 100
                                layoutAlgorithm = WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING
                                setSupportZoom(true)
                                builtInZoomControls = true
                                displayZoomControls = false
                                setSupportMultipleWindows(true)
                                javaScriptCanOpenWindowsAutomatically = true
                                mediaPlaybackRequiresUserGesture = false
                                cacheMode = WebSettings.LOAD_DEFAULT
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                userAgentString = resolveEffectiveUserAgent(initialUrl, effectiveDesktop)
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    if (holder.disposed) return
                                    progress = newProgress
                                    isLoading = newProgress in 1..99
                                }

                                override fun onCreateWindow(
                                    view: WebView?,
                                    isDialog: Boolean,
                                    isUserGesture: Boolean,
                                    resultMsg: android.os.Message?
                                ): Boolean {
                                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                    val tempWebView = WebView(ctx).apply {
                                        webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(
                                                popupView: WebView?,
                                                request: WebResourceRequest?
                                            ): Boolean {
                                                val popupUrl = request?.url?.toString()
                                                if (!popupUrl.isNullOrBlank() &&
                                                    (popupUrl.startsWith("http://", true) ||
                                                        popupUrl.startsWith("https://", true))
                                                ) {
                                                    currentWebView.loadUrl(popupUrl)
                                                }
                                                runCatching { popupView?.destroy() }
                                                return true
                                            }
                                        }
                                    }
                                    transport.webView = tempWebView
                                    resultMsg.sendToTarget()
                                    return true
                                }

                                override fun onShowCustomView(
                                    view: View?,
                                    callback: CustomViewCallback?
                                ) {
                                    if (holder.disposed || view == null) {
                                        callback?.onCustomViewHidden()
                                        return
                                    }
                                    holder.customViewCallback = callback
                                    customFullscreenView = view
                                }

                                override fun onHideCustomView() {
                                    customFullscreenView = null
                                    runCatching { holder.customViewCallback?.onCustomViewHidden() }
                                    holder.customViewCallback = null
                                }

                                override fun onShowFileChooser(
                                    webView: WebView?,
                                    filePathCallback: ValueCallback<Array<Uri>>?,
                                    fileChooserParams: FileChooserParams?
                                ): Boolean {
                                    if (holder.disposed) {
                                        filePathCallback?.onReceiveValue(null)
                                        return false
                                    }
                                    runCatching { holder.fileUploadCallback?.onReceiveValue(null) }
                                    holder.fileUploadCallback = filePathCallback

                                    if (isImageOnlyChooser(fileChooserParams)) {
                                        val launchedPhotoPicker = runCatching {
                                            if (fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                                                multiImagePickerLauncher.launch(
                                                    PickVisualMediaRequest(
                                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                                    )
                                                )
                                            } else {
                                                singleImagePickerLauncher.launch(
                                                    PickVisualMediaRequest(
                                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                                    )
                                                )
                                            }
                                        }
                                        if (launchedPhotoPicker.isSuccess) return true
                                    }

                                    val chooserIntent = runCatching {
                                        fileChooserParams?.createIntent()
                                    }.getOrNull() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        type = "*/*"
                                    }
                                    if (fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE) {
                                        chooserIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                    }

                                    val launched = runCatching {
                                        genericFileLauncher.launch(chooserIntent)
                                    }.recoverCatching {
                                        val fallback = Intent(Intent.ACTION_GET_CONTENT).apply {
                                            addCategory(Intent.CATEGORY_OPENABLE)
                                            type = "*/*"
                                        }
                                        genericFileLauncher.launch(fallback)
                                    }
                                    if (launched.isFailure) {
                                        runCatching { holder.fileUploadCallback?.onReceiveValue(null) }
                                        holder.fileUploadCallback = null
                                        return false
                                    }
                                    return true
                                }

                                override fun onPermissionRequest(request: PermissionRequest?) {
                                    request?.let { req ->
                                        val allowed = req.resources.filter {
                                            it == PermissionRequest.RESOURCE_AUDIO_CAPTURE ||
                                                it == PermissionRequest.RESOURCE_VIDEO_CAPTURE
                                        }.toTypedArray()
                                        runCatching {
                                            if (allowed.isNotEmpty()) {
                                                req.grant(allowed)
                                            } else {
                                                req.deny()
                                            }
                                        }
                                    }
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val targetUri = request?.url ?: return false
                                    val scheme = targetUri.scheme?.lowercase().orEmpty()
                                    if (scheme == "http" || scheme == "https" ||
                                        scheme == "about" || scheme == "data" || scheme == "blob"
                                    ) {
                                        return false
                                    }
                                    if (scheme == "javascript") {
                                        return true
                                    }
                                    if (scheme == "intent") {
                                        runCatching {
                                            val intent = Intent.parseUri(
                                                targetUri.toString(),
                                                Intent.URI_INTENT_SCHEME
                                            )
                                            val fallback = intent.getStringExtra("browser_fallback_url")
                                            if (!fallback.isNullOrBlank()) {
                                                view?.loadUrl(fallback)
                                            } else {
                                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                ctx.startActivity(intent)
                                            }
                                        }
                                        return true
                                    }
                                    openUrlInExternalBrowser(ctx, targetUri.toString())
                                    return true
                                }

                                override fun doUpdateVisitedHistory(
                                    view: WebView?,
                                    pageUrl: String?,
                                    isReload: Boolean
                                ) {
                                    view?.post {
                                        if (!holder.disposed) {
                                            currentCanGoBackChanged(view.canGoBack())
                                            currentCanGoForwardChanged(view.canGoForward())
                                            if (!pageUrl.isNullOrBlank()) {
                                                holder.lastLoadedUrl = pageUrl
                                                currentUrlChanged(pageUrl)
                                            }
                                        }
                                    }
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    pageUrl: String?,
                                    favicon: Bitmap?
                                ) {
                                    view?.post {
                                        if (!holder.disposed) {
                                            isLoading = true
                                            errorText = null
                                            currentCanGoBackChanged(view.canGoBack())
                                            currentCanGoForwardChanged(view.canGoForward())
                                            if (!pageUrl.isNullOrBlank()) {
                                                holder.lastLoadedUrl = pageUrl
                                                currentUrlChanged(pageUrl)
                                            }
                                        }
                                    }
                                }

                                override fun onPageCommitVisible(view: WebView?, pageUrl: String?) {
                                    view?.post {
                                        if (!holder.disposed) {
                                            isLoading = false
                                            currentCanGoBackChanged(view.canGoBack())
                                            currentCanGoForwardChanged(view.canGoForward())
                                            if (currentIsMuted) {
                                                applyWebViewMuteState(view, true)
                                            }
                                        }
                                    }
                                }

                                override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                    runCatching { CookieManager.getInstance().flush() }
                                    view?.post {
                                        if (!holder.disposed) {
                                            isLoading = false
                                            currentCanGoBackChanged(view.canGoBack())
                                            currentCanGoForwardChanged(view.canGoForward())
                                            if (!pageUrl.isNullOrBlank()) {
                                                holder.lastLoadedUrl = pageUrl
                                                currentUrlChanged(pageUrl)
                                            }
                                            if (currentIsMuted) {
                                                applyWebViewMuteState(view, true)
                                            }
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    val code = error?.errorCode ?: 0
                                    if (request?.isForMainFrame == true && code != -1 && code != -3) {
                                        val msg = error?.description?.toString()
                                            ?: "Unable to reach this website."
                                        view?.post {
                                            if (!holder.disposed) {
                                                isLoading = false
                                                errorText = msg
                                            }
                                        }
                                    }
                                }

                                override fun onRenderProcessGone(
                                    view: WebView?,
                                    detail: RenderProcessGoneDetail?
                                ): Boolean {
                                    // Returning true prevents the host Android app process from being killed!
                                    holder.instance = null
                                    runCatching { holder.fileUploadCallback?.onReceiveValue(null) }
                                    holder.fileUploadCallback = null
                                    runCatching { holder.customViewCallback?.onCustomViewHidden() }
                                    holder.customViewCallback = null
                                    customFullscreenView = null
                                    runCatching {
                                        (view?.parent as? ViewGroup)?.removeView(view)
                                        view?.destroy()
                                    }
                                    isLoading = false
                                    errorText = if (detail?.didCrash() == true) {
                                        "Web page renderer stopped on heavy media. Tap Retry to reload."
                                    } else {
                                        "Web page paused by system memory. Tap Retry to reload."
                                    }
                                    return true
                                }
                            }

                            setTag(R.id.webview_url_tag, url)
                            setTag(R.id.webview_reload_tag, reloadTrigger)
                            setTag(R.id.webview_back_tag, backTrigger)
                            setTag(R.id.webview_forward_tag, forwardTrigger)
                            setTag(R.id.webview_desktop_tag, effectiveDesktop)
                            setTag(R.id.webview_mute_tag, muteTrigger)
                            holder.lastLoadedUrl = initialUrl
                            loadUrl(initialUrl)
                        }
                    } catch (t: Throwable) {
                        if (t is VirtualMachineError) throw t
                        isLoading = false
                        errorText = t.localizedMessage ?: "Android WebView is unavailable on this device."
                        View(ctx)
                    }
                },
                update = { view ->
                    val webView = view as? WebView ?: return@AndroidView
                    holder.instance = webView
                    val lastUrl = webView.getTag(R.id.webview_url_tag) as? String
                    val lastReload = webView.getTag(R.id.webview_reload_tag) as? Int ?: 0
                    val lastBack = webView.getTag(R.id.webview_back_tag) as? Int ?: 0
                    val lastForward = webView.getTag(R.id.webview_forward_tag) as? Int ?: 0
                    val lastDesktop = webView.getTag(R.id.webview_desktop_tag) as? Boolean ?: false
                    val lastMute = webView.getTag(R.id.webview_mute_tag) as? Int ?: 0

                    val targetUrl = holder.lastLoadedUrl ?: url
                    val effectiveDesktop = isDesktopMode || isWhatsAppWebUrl(url) || isWhatsAppWebUrl(targetUrl)

                    if (lastDesktop != effectiveDesktop && lastUrl == url) {
                        webView.setTag(R.id.webview_desktop_tag, effectiveDesktop)
                        webView.settings.userAgentString = resolveEffectiveUserAgent(targetUrl, effectiveDesktop)
                        webView.reload()
                    } else if (lastUrl != url) {
                        webView.setTag(R.id.webview_url_tag, url)
                        webView.setTag(R.id.webview_reload_tag, reloadTrigger)
                        webView.setTag(R.id.webview_desktop_tag, effectiveDesktop)
                        webView.settings.userAgentString = resolveEffectiveUserAgent(url, effectiveDesktop)
                        holder.lastLoadedUrl = url
                        webView.loadUrl(url)
                    } else if (lastReload != reloadTrigger) {
                        webView.setTag(R.id.webview_reload_tag, reloadTrigger)
                        webView.reload()
                    }

                    if (lastBack != backTrigger) {
                        webView.setTag(R.id.webview_back_tag, backTrigger)
                        if (webView.canGoBack()) {
                            webView.goBack()
                        }
                    }

                    if (lastForward != forwardTrigger) {
                        webView.setTag(R.id.webview_forward_tag, forwardTrigger)
                        if (webView.canGoForward()) {
                            webView.goForward()
                        }
                    }

                    if (lastMute != muteTrigger) {
                        webView.setTag(R.id.webview_mute_tag, muteTrigger)
                        applyWebViewMuteState(webView, isMuted)
                    }
                },
                onRelease = { view ->
                    holder.disposed = true
                    holder.instance = null
                    runCatching { holder.fileUploadCallback?.onReceiveValue(null) }
                    holder.fileUploadCallback = null
                    runCatching { holder.customViewCallback?.onCustomViewHidden() }
                    holder.customViewCallback = null
                    val webView = view as? WebView ?: return@AndroidView
                    runCatching {
                        webView.stopLoading()
                        webView.webChromeClient = null
                        webView.webViewClient = WebViewClient()
                        webView.removeAllViews()
                        webView.destroy()
                    }
                }
            )
        }

        customFullscreenView?.let { fsView ->
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightBg),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(
                            fsView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                onRelease = { container ->
                    runCatching { (container as? ViewGroup)?.removeAllViews() }
                }
            )
        }

        if (isLoading) {
            LinearProgressIndicator(
                progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                color = AcademicSky,
                trackColor = SlateCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .align(Alignment.TopCenter)
            )
        }

        errorText?.let { err ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MidnightBg.copy(alpha = 0.96f))
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.PublicOff,
                    contentDescription = null,
                    tint = AcademicSky,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Website Could Not Load",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$url\n($err)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            errorText = null
                            isLoading = true
                            val active = holder.instance
                            if (active != null) {
                                active.loadUrl(holder.lastLoadedUrl ?: url)
                            } else {
                                // Recreate WebView after renderer process gone
                                webViewSessionKey++
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AcademicSky,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry")
                    }

                    if (onEditUrlClick != null) {
                        OutlinedButton(
                            onClick = onEditUrlClick,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit URL")
                        }
                    } else if (onOpenExternal != null) {
                        OutlinedButton(
                            onClick = { onOpenExternal(url) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Open in Browser")
                        }
                    }
                }
            }
        }
    }
}
