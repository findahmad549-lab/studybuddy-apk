package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Message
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
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PublicOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateSurface
import java.util.Locale

private const val CHROME_MOBILE_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Mobile Safari/537.36"

private const val CHROME_DESKTOP_USER_AGENT =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36"

fun isWhatsAppWebUrl(url: String?): Boolean {
    val host = runCatching { Uri.parse(url.orEmpty()).host.orEmpty().lowercase(Locale.ROOT) }
        .getOrDefault("")
    return host == "web.whatsapp.com" || (host.endsWith(".whatsapp.com") && host.startsWith("web."))
}

private fun isInteractiveChatAppUrl(url: String?): Boolean {
    val host = runCatching { Uri.parse(url.orEmpty()).host.orEmpty().lowercase(Locale.ROOT) }
        .getOrDefault("")
    return host.contains("instagram.com") ||
        host.contains("whatsapp.com") ||
        host.contains("telegram.org") ||
        host.contains("snapchat.com")
}

private fun isInstagramUrl(url: String?): Boolean {
    val host = runCatching { Uri.parse(url.orEmpty()).host.orEmpty().lowercase(Locale.ROOT) }
        .getOrDefault("")
    return host.contains("instagram.com")
}

private fun applySliderTouchAssist(webView: WebView, pageUrl: String?) {
    if (!isInstagramUrl(pageUrl)) return
    val js = """
        (function() {
            try {
                if (document.getElementById('studybuddy-slider-fix')) return;
                var style = document.createElement('style');
                style.id = 'studybuddy-slider-fix';
                style.textContent = 'input[type="range"], [role="slider"] { touch-action: none !important; -webkit-user-select: none !important; user-select: none !important; }';
                (document.head || document.documentElement).appendChild(style);
            } catch (e) {}
        })();
    """.trimIndent()
    runCatching { webView.evaluateJavascript(js, null) }
}

private fun resolveEffectiveUserAgent(url: String?, isDesktopMode: Boolean): String {
    return if (isDesktopMode || isWhatsAppWebUrl(url)) {
        CHROME_DESKTOP_USER_AGENT
    } else {
        CHROME_MOBILE_USER_AGENT
    }
}

private data class WebContextTarget(
    val url: String,
    val isImage: Boolean,
    val linkUrl: String? = null
)

private class WebViewHolder {
    var instance: WebView? = null
    var disposed: Boolean = false
    var fileUploadCallback: ValueCallback<Array<Uri>>? = null
    var pendingPermissionRequest: PermissionRequest? = null
    var customViewCallback: WebChromeClient.CustomViewCallback? = null
    var lastLoadedUrl: String? = null

    fun clearPendingPermission(deny: Boolean) {
        val pending = pendingPermissionRequest
        pendingPermissionRequest = null
        if (deny && pending != null) {
            runCatching { pending.deny() }
        }
    }

    fun cancelFileUpload() {
        val cb = fileUploadCallback
        fileUploadCallback = null
        if (cb != null) {
            runCatching { cb.onReceiveValue(null) }
        }
    }

    fun clearCustomView() {
        val cb = customViewCallback
        customViewCallback = null
        if (cb != null) {
            runCatching { cb.onCustomViewHidden() }
        }
    }
}

fun openUrlInExternalBrowser(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No app available to open this link", Toast.LENGTH_SHORT).show()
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

private fun normalizeAcceptMimeTypes(params: WebChromeClient.FileChooserParams?): List<String> {
    val rawTokens = params?.acceptTypes.orEmpty()
        .flatMap { it.split(',') }
        .map { it.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotBlank() }

    return rawTokens.mapNotNull { token ->
        when {
            token == "*/*" -> "*/*"
            token.contains('/') -> token
            token == ".jpg" || token == ".jpeg" -> "image/jpeg"
            token == ".png" -> "image/png"
            token == ".webp" -> "image/webp"
            token == ".gif" -> "image/gif"
            token == ".heic" || token == ".heif" -> "image/heic"
            token == ".bmp" -> "image/bmp"
            token == ".mp4" -> "video/mp4"
            token == ".mov" || token == ".qt" -> "video/quicktime"
            token == ".webm" -> "video/webm"
            token == ".mkv" -> "video/x-matroska"
            token == ".3gp" -> "video/3gpp"
            token == ".avi" -> "video/x-msvideo"
            token == ".mp3" -> "audio/mpeg"
            token == ".m4a" -> "audio/mp4"
            token == ".wav" -> "audio/wav"
            token == ".ogg" || token == ".opus" -> "audio/ogg"
            token == ".aac" -> "audio/aac"
            token == ".flac" -> "audio/flac"
            token == ".amr" -> "audio/amr"
            token == ".pdf" -> "application/pdf"
            token == ".zip" -> "application/zip"
            token == ".apk" -> "application/vnd.android.package-archive"
            else -> null
        }
    }.distinct()
}

private fun extractUrisFromIntent(resultCode: Int, data: Intent?): Array<Uri>? {
    if (resultCode != Activity.RESULT_OK || data == null) return null
    val clip = data.clipData
    if (clip != null && clip.itemCount > 0) {
        val list = buildList {
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { add(it) }
            }
        }
        if (list.isNotEmpty()) return list.toTypedArray()
    }
    data.data?.let { return arrayOf(it) }
    val parsed = runCatching { WebChromeClient.FileChooserParams.parseResult(resultCode, data) }
        .getOrNull()
    return parsed?.takeIf { it.isNotEmpty() }
}

private fun resolveGrantableWebResources(
    context: Context,
    requestedResources: Array<String>
): Array<String> {
    val hasCamera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

    return requestedResources.filter { res ->
        when (res) {
            PermissionRequest.RESOURCE_VIDEO_CAPTURE -> hasCamera
            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> hasMic
            PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID -> true
            else -> false
        }
    }.toTypedArray()
}

private fun isIgnorableMainFrameError(code: Int, description: String): Boolean {
    val lower = description.lowercase(Locale.ROOT)
    return code == WebViewClient.ERROR_UNKNOWN ||
        code == WebViewClient.ERROR_UNSUPPORTED_AUTH_SCHEME ||
        "err_aborted" in lower ||
        "err_cache_miss" in lower ||
        "err_blocked_by_orb" in lower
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
    val context = LocalContext.current
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var webViewSessionKey by remember { mutableIntStateOf(0) }
    var contextTarget by remember { mutableStateOf<WebContextTarget?>(null) }

    val holder = remember { WebViewHolder() }
    val currentCanGoBackChanged by rememberUpdatedState(onCanGoBackChanged)
    val currentCanGoForwardChanged by rememberUpdatedState(onCanGoForwardChanged)
    val currentUrlChanged by rememberUpdatedState(onCurrentUrlChanged)
    val currentIsMuted by rememberUpdatedState(isMuted)
    val currentIsDesktopMode by rememberUpdatedState(isDesktopMode)

    // Exit HTML5 fullscreen video cleanly when Android back button is pressed.
    BackHandler(enabled = customFullscreenView != null) {
        customFullscreenView = null
        holder.clearCustomView()
    }

    LaunchedEffect(reloadTrigger) {
        if (reloadTrigger > 0) {
            errorText = null
            isLoading = true
            progress = 0
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        runCatching { CookieManager.getInstance().flush() }
        runCatching { holder.instance?.onPause() }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        runCatching { holder.instance?.onResume() }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val pending = holder.pendingPermissionRequest
        holder.pendingPermissionRequest = null
        if (pending != null && !holder.disposed) {
            val grantable = resolveGrantableWebResources(context, pending.resources)
            runCatching {
                if (grantable.isNotEmpty()) {
                    pending.grant(grantable)
                } else {
                    pending.deny()
                    Toast.makeText(
                        context,
                        "Allow Camera/Microphone permission for calls and stories",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // DownloadManager runs regardless; notification shows if allowed.
    }

    val genericFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = extractUrisFromIntent(result.resultCode, result.data)
        runCatching { holder.fileUploadCallback?.onReceiveValue(uris) }
        holder.fileUploadCallback = null
    }

    val singleMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val uris = uri?.let { arrayOf(it) }
        runCatching { holder.fileUploadCallback?.onReceiveValue(uris) }
        holder.fileUploadCallback = null
    }

    val multiMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        val arr = if (uris.isNotEmpty()) uris.toTypedArray() else null
        runCatching { holder.fileUploadCallback?.onReceiveValue(arr) }
        holder.fileUploadCallback = null
    }

    val ensureNotificationPermissionIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    DisposableEffect(holder) {
        holder.disposed = false
        onDispose {
            holder.disposed = true
            holder.cancelFileUpload()
            holder.clearPendingPermission(deny = true)
            holder.clearCustomView()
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

                            // JS bridge for blob: URL downloads (WhatsApp Web, Telegram Web, Instagram, etc.).
                            runCatching {
                                addJavascriptInterface(
                                    StudyBuddyDownloadBridge(ctx.applicationContext),
                                    DOWNLOAD_JS_BRIDGE_NAME
                                )
                            }

                            val initialUrl = holder.lastLoadedUrl?.takeIf { webViewSessionKey > 0 } ?: url
                            val effectiveDesktop = currentIsDesktopMode || isWhatsAppWebUrl(initialUrl)

                            isFocusable = true
                            isFocusableInTouchMode = true
                            overScrollMode = View.OVER_SCROLL_NEVER
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            setInitialScale(0)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                @Suppress("DEPRECATION")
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

                            // Let WebView keep full horizontal/vertical drag control (for song trimmers, audio sliders, stories).
                            setOnTouchListener { v, event ->
                                when (event.actionMasked) {
                                    android.view.MotionEvent.ACTION_DOWN,
                                    android.view.MotionEvent.ACTION_MOVE -> {
                                        v.parent?.requestDisallowInterceptTouchEvent(true)
                                    }

                                    android.view.MotionEvent.ACTION_UP,
                                    android.view.MotionEvent.ACTION_CANCEL -> {
                                        v.parent?.requestDisallowInterceptTouchEvent(false)
                                    }
                                }
                                false
                            }

                            // Download listener for APK, PDF, ZIP, images, videos, audio, data:, and blob: URLs.
                            setDownloadListener { downloadUrl, userAgent, contentDisposition, mimeType, _ ->
                                isLoading = false
                                ensureNotificationPermissionIfNeeded()
                                handleWebDownload(
                                    context = ctx,
                                    webView = currentWebView,
                                    url = downloadUrl,
                                    userAgent = userAgent,
                                    contentDisposition = contentDisposition,
                                    mimeType = mimeType,
                                    referer = currentWebView.url
                                )
                            }

                            // Long-press context menu for downloading Google Images, saving links, and copying URLs.
                            // Disabled on interactive chat apps so press-and-hold (View Once, voice/song sliders) works natively.
                            isLongClickable = true
                            setOnLongClickListener {
                                if (isInteractiveChatAppUrl(currentWebView.url)) {
                                    return@setOnLongClickListener false
                                }
                                val hit = currentWebView.hitTestResult
                                val type = hit.type
                                val extra = hit.extra.orEmpty()
                                when (type) {
                                    WebView.HitTestResult.IMAGE_TYPE -> {
                                        if (extra.isNotBlank()) {
                                            contextTarget = WebContextTarget(
                                                url = extra,
                                                isImage = true
                                            )
                                            true
                                        } else {
                                            false
                                        }
                                    }

                                    WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                                        val msg = Handler(Looper.getMainLooper()) { m ->
                                            val imgSrc = m.data.getString("src").orEmpty().ifBlank { extra }
                                            val anchorHref = m.data.getString("url").orEmpty()
                                                .takeIf { it.isNotBlank() }
                                            if (imgSrc.isNotBlank()) {
                                                contextTarget = WebContextTarget(
                                                    url = imgSrc,
                                                    isImage = true,
                                                    linkUrl = anchorHref
                                                )
                                            }
                                            true
                                        }.obtainMessage()
                                        currentWebView.requestFocusNodeHref(msg)
                                        true
                                    }

                                    WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                                        if (extra.isNotBlank() &&
                                            (extra.startsWith("http://", true) ||
                                                extra.startsWith("https://", true) ||
                                                extra.startsWith("blob:", true) ||
                                                extra.startsWith("data:", true))
                                        ) {
                                            contextTarget = WebContextTarget(
                                                url = extra,
                                                isImage = false
                                            )
                                            true
                                        } else {
                                            false
                                        }
                                    }

                                    else -> false
                                }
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
                                    resultMsg: Message?
                                ): Boolean {
                                    val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                                    val tempWebView = WebView(ctx)
                                    var cleanedUp = false
                                    val cleanup = {
                                        if (!cleanedUp) {
                                            cleanedUp = true
                                            runCatching {
                                                tempWebView.stopLoading()
                                                tempWebView.destroy()
                                            }
                                        }
                                    }
                                    // Safety cleanup in case popup never triggers navigation.
                                    Handler(Looper.getMainLooper()).postDelayed({ cleanup() }, 8_000L)
                                    tempWebView.webViewClient = object : WebViewClient() {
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
                                            cleanup()
                                            return true
                                        }

                                        override fun onPageStarted(
                                            popupView: WebView?,
                                            popupUrl: String?,
                                            favicon: Bitmap?
                                        ) {
                                            if (!popupUrl.isNullOrBlank() &&
                                                (popupUrl.startsWith("http://", true) ||
                                                    popupUrl.startsWith("https://", true))
                                            ) {
                                                currentWebView.loadUrl(popupUrl)
                                            }
                                            cleanup()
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
                                    if (holder.customViewCallback != null && holder.customViewCallback !== callback) {
                                        holder.clearCustomView()
                                    }
                                    holder.customViewCallback = callback
                                    customFullscreenView = view
                                }

                                override fun onHideCustomView() {
                                    customFullscreenView = null
                                    holder.clearCustomView()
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
                                    holder.cancelFileUpload()
                                    holder.fileUploadCallback = filePathCallback

                                    val acceptMimes = normalizeAcceptMimeTypes(fileChooserParams)
                                    val isMultiple = fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
                                    val acceptsAll = acceptMimes.isEmpty() || acceptMimes.contains("*/*")
                                    val hasImage = acceptMimes.any { it.startsWith("image/") }
                                    val hasVideo = acceptMimes.any { it.startsWith("video/") }
                                    val hasAudio = acceptMimes.any { it.startsWith("audio/") }
                                    val hasOther = acceptMimes.any {
                                        it != "*/*" &&
                                            !it.startsWith("image/") &&
                                            !it.startsWith("video/") &&
                                            !it.startsWith("audio/")
                                    }

                                    // Use Android Photo Picker strictly for pure image/video selections (e.g. Instagram photo/reel story).
                                    if (!acceptsAll && !hasAudio && !hasOther && (hasImage || hasVideo)) {
                                        val mediaType = when {
                                            hasImage && hasVideo -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                            hasVideo -> ActivityResultContracts.PickVisualMedia.VideoOnly
                                            else -> ActivityResultContracts.PickVisualMedia.ImageOnly
                                        }
                                        val pickerResult = runCatching {
                                            if (isMultiple) {
                                                multiMediaPickerLauncher.launch(
                                                    PickVisualMediaRequest(mediaType)
                                                )
                                            } else {
                                                singleMediaPickerLauncher.launch(
                                                    PickVisualMediaRequest(mediaType)
                                                )
                                            }
                                        }
                                        if (pickerResult.isSuccess) return true
                                    }

                                    // Multi-MIME document/media chooser supports image + video + audio (Instagram stories audio/video, WhatsApp, Telegram).
                                    val baseIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                                        addCategory(Intent.CATEGORY_OPENABLE)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        when {
                                            acceptsAll -> {
                                                type = "*/*"
                                            }

                                            acceptMimes.size == 1 -> {
                                                type = acceptMimes.first()
                                            }

                                            else -> {
                                                type = "*/*"
                                                putExtra(Intent.EXTRA_MIME_TYPES, acceptMimes.toTypedArray())
                                            }
                                        }
                                        if (isMultiple) {
                                            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                        }
                                    }

                                    val launched = runCatching {
                                        genericFileLauncher.launch(Intent.createChooser(baseIntent, "Select file"))
                                    }.recoverCatching {
                                        val fallback = Intent(Intent.ACTION_GET_CONTENT).apply {
                                            addCategory(Intent.CATEGORY_OPENABLE)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            type = "*/*"
                                            if (isMultiple) {
                                                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                                            }
                                        }
                                        genericFileLauncher.launch(fallback)
                                    }

                                    if (launched.isFailure) {
                                        holder.cancelFileUpload()
                                        return false
                                    }
                                    return true
                                }

                                override fun onPermissionRequest(request: PermissionRequest?) {
                                    if (request == null || holder.disposed) return
                                    val requested = request.resources
                                    val needsCamera = requested.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
                                    val needsMic = requested.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)

                                    val osPermissionsNeeded = buildList {
                                        if (needsCamera &&
                                            ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) !=
                                            PackageManager.PERMISSION_GRANTED
                                        ) {
                                            add(Manifest.permission.CAMERA)
                                        }
                                        if (needsMic &&
                                            ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) !=
                                            PackageManager.PERMISSION_GRANTED
                                        ) {
                                            add(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }

                                    if (osPermissionsNeeded.isEmpty()) {
                                        val grantable = resolveGrantableWebResources(ctx, requested)
                                        runCatching {
                                            if (grantable.isNotEmpty()) {
                                                request.grant(grantable)
                                            } else {
                                                request.deny()
                                            }
                                        }
                                    } else {
                                        holder.clearPendingPermission(deny = true)
                                        holder.pendingPermissionRequest = request
                                        val launchResult = runCatching {
                                            mediaPermissionLauncher.launch(osPermissionsNeeded.toTypedArray())
                                        }
                                        if (launchResult.isFailure) {
                                            holder.clearPendingPermission(deny = true)
                                        }
                                    }
                                }

                                override fun onPermissionRequestCanceled(request: PermissionRequest?) {
                                    if (holder.pendingPermissionRequest == request) {
                                        holder.pendingPermissionRequest = null
                                    }
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val targetUri = request?.url ?: return false
                                    val scheme = targetUri.scheme?.lowercase(Locale.ROOT).orEmpty()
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
                                            if (!fallback.isNullOrBlank() &&
                                                (fallback.startsWith("http://", true) ||
                                                    fallback.startsWith("https://", true))
                                            ) {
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
                                            if (!pageUrl.isNullOrBlank() && pageUrl != holder.lastLoadedUrl) {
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
                                            if (!pageUrl.isNullOrBlank() && pageUrl != holder.lastLoadedUrl) {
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
                                            if (!pageUrl.isNullOrBlank() && pageUrl != holder.lastLoadedUrl) {
                                                holder.lastLoadedUrl = pageUrl
                                                currentUrlChanged(pageUrl)
                                            }
                                            if (currentIsMuted) {
                                                applyWebViewMuteState(view, true)
                                            }
                                            applySliderTouchAssist(view, pageUrl ?: view.url)
                                        }
                                    }
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    val code = error?.errorCode ?: 0
                                    val desc = error?.description?.toString().orEmpty()
                                    if (request?.isForMainFrame == true && !isIgnorableMainFrameError(code, desc)) {
                                        val msg = desc.ifBlank { "Unable to reach this website." }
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
                                    holder.cancelFileUpload()
                                    holder.clearPendingPermission(deny = true)
                                    holder.clearCustomView()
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

                    if (lastUrl != url) {
                        webView.setTag(R.id.webview_url_tag, url)
                        webView.setTag(R.id.webview_reload_tag, reloadTrigger)
                        webView.setTag(R.id.webview_desktop_tag, effectiveDesktop)
                        // Guard against SPA refresh loops when parent mirrors the navigated URL back into `url`.
                        if (url != holder.lastLoadedUrl) {
                            webView.settings.userAgentString = resolveEffectiveUserAgent(url, effectiveDesktop)
                            holder.lastLoadedUrl = url
                            errorText = null
                            isLoading = true
                            webView.loadUrl(url)
                        } else if (lastDesktop != effectiveDesktop) {
                            webView.settings.userAgentString = resolveEffectiveUserAgent(targetUrl, effectiveDesktop)
                            webView.reload()
                        }
                    } else if (lastDesktop != effectiveDesktop) {
                        webView.setTag(R.id.webview_desktop_tag, effectiveDesktop)
                        webView.settings.userAgentString = resolveEffectiveUserAgent(targetUrl, effectiveDesktop)
                        webView.reload()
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
                    holder.cancelFileUpload()
                    holder.clearPendingPermission(deny = true)
                    holder.clearCustomView()
                    val webView = view as? WebView ?: return@AndroidView
                    runCatching {
                        CookieManager.getInstance().flush()
                        webView.removeJavascriptInterface(DOWNLOAD_JS_BRIDGE_NAME)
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
                    .background(Color.Black),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        keepScreenOn = true
                        setBackgroundColor(android.graphics.Color.BLACK)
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

    contextTarget?.let { target ->
        WebLongPressDialog(
            target = target,
            onDismiss = { contextTarget = null },
            onDownload = { downloadUrl ->
                contextTarget = null
                ensureNotificationPermissionIfNeeded()
                handleWebDownload(
                    context = context,
                    webView = holder.instance,
                    url = downloadUrl,
                    userAgent = holder.instance?.settings?.userAgentString,
                    referer = holder.instance?.url
                )
            },
            onOpenInView = { openUrl ->
                contextTarget = null
                holder.instance?.loadUrl(openUrl)
            },
            onOpenExternal = { openUrl ->
                contextTarget = null
                openUrlInExternalBrowser(context, openUrl)
            },
            onCopyUrl = { copyUrl ->
                contextTarget = null
                copyTextToClipboard(context, "Web URL", copyUrl)
            }
        )
    }
}

@Composable
private fun WebLongPressDialog(
    target: WebContextTarget,
    onDismiss: () -> Unit,
    onDownload: (String) -> Unit,
    onOpenInView: (String) -> Unit,
    onOpenExternal: (String) -> Unit,
    onCopyUrl: (String) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorder, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = if (target.isImage) "Image Options" else "Link Options",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
                Text(
                    text = target.url.take(120),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))

                ContextMenuRow(
                    icon = Icons.Outlined.Download,
                    label = if (target.isImage) "Download Image to Files" else "Download File / APK",
                    tint = AcademicSky,
                    onClick = { onDownload(target.url) }
                )

                if (target.isImage &&
                    (target.url.startsWith("http://", true) || target.url.startsWith("https://", true))
                ) {
                    ContextMenuRow(
                        icon = Icons.Outlined.Image,
                        label = "Open Image Full Size",
                        onClick = { onOpenInView(target.url) }
                    )
                }

                if (!target.linkUrl.isNullOrBlank()) {
                    ContextMenuRow(
                        icon = Icons.Outlined.Download,
                        label = "Download Linked Page / File",
                        onClick = { onDownload(target.linkUrl) }
                    )
                }

                val openUrl = target.linkUrl ?: target.url
                if (openUrl.startsWith("http://", true) || openUrl.startsWith("https://", true)) {
                    ContextMenuRow(
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        label = "Open in External Browser",
                        onClick = { onOpenExternal(openUrl) }
                    )
                }

                ContextMenuRow(
                    icon = Icons.Outlined.ContentCopy,
                    label = "Copy URL",
                    onClick = { onCopyUrl(target.url) }
                )

                HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
