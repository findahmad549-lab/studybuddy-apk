package com.example.ui.screens

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.webkit.WebView
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.Locale

private const val MAX_REDIRECT_HOPS = 5
private const val CONNECT_TIMEOUT_MS = 20_000
private const val READ_TIMEOUT_MS = 30_000
const val DOWNLOAD_JS_BRIDGE_NAME = "StudyBuddyDownloads"

private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val mainHandler = Handler(Looper.getMainLooper())

private fun notifyUser(context: Context, message: String, longDuration: Boolean = false) {
    val appContext = context.applicationContext
    mainHandler.post {
        Toast.makeText(
            appContext,
            message,
            if (longDuration) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        ).show()
    }
}

fun copyTextToClipboard(context: Context, label: String, value: String) {
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
        notifyUser(context, "Link copied")
    }
}

fun sanitizeDownloadFileName(rawName: String, fallbackMime: String?): String {
    val cleaned = rawName
        .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
        .replace("..", "_")
        .trim()
        .trim('.')
    val base = if (cleaned.isBlank()) {
        "download_${System.currentTimeMillis()}"
    } else {
        cleaned
    }
    val hasExt = base.substringAfterLast('.', "").let { ext ->
        ext.isNotEmpty() && ext.length in 1..6 && ext.all { it.isLetterOrDigit() }
    }
    val ext = if (!hasExt) {
        guessExtensionFromMime(fallbackMime)
    } else {
        null
    }
    val withExt = if (!ext.isNullOrBlank()) "$base.$ext" else base
    return if (withExt.length > 120) {
        val finalExt = withExt.substringAfterLast('.', "")
        if (finalExt.isNotEmpty() && finalExt.length <= 6) {
            withExt.take(112) + "." + finalExt
        } else {
            withExt.take(120)
        }
    } else {
        withExt
    }
}

private fun guessExtensionFromMime(mimeType: String?): String? {
    val cleanMime = mimeType
        ?.substringBefore(';')
        ?.trim()
        ?.lowercase(Locale.ROOT)
        .orEmpty()
    if (cleanMime.isBlank() || cleanMime == "application/octet-stream") return null
    return when (cleanMime) {
        "application/vnd.android.package-archive" -> "apk"
        "image/jpeg", "image/jpg" -> "jpg"
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/gif" -> "gif"
        "image/svg+xml" -> "svg"
        "video/mp4" -> "mp4"
        "video/webm" -> "webm"
        "video/quicktime" -> "mov"
        "audio/mpeg", "audio/mp3" -> "mp3"
        "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
        "audio/ogg" -> "ogg"
        "audio/wav", "audio/x-wav" -> "wav"
        "application/pdf" -> "pdf"
        "application/zip" -> "zip"
        else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(cleanMime)
    }
}

private fun normalizeMimeType(url: String, reportedMime: String?, fileName: String): String {
    val lowerName = fileName.lowercase(Locale.ROOT)
    val lowerUrl = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
    if (lowerName.endsWith(".apk") || lowerUrl.endsWith(".apk")) {
        return "application/vnd.android.package-archive"
    }
    val cleanReported = reportedMime?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
    if (cleanReported.isNotBlank() && cleanReported != "application/octet-stream" && cleanReported != "*/*") {
        return cleanReported
    }
    val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (ext.isNotBlank()) {
        val guessed = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        if (!guessed.isNullOrBlank()) return guessed
    }
    return cleanReported.ifBlank { "application/octet-stream" }
}

private fun resolveFileName(
    url: String,
    contentDisposition: String?,
    mimeType: String?
): String {
    // Check filename*=UTF-8''... or filename="..." in Content-Disposition first.
    if (!contentDisposition.isNullOrBlank()) {
        val utf8Match = Regex("filename\\*\\s*=\\s*(?:UTF-8|utf-8)''([^;]+)")
            .find(contentDisposition)
            ?.groupValues?.getOrNull(1)
        if (!utf8Match.isNullOrBlank()) {
            val decoded = runCatching { URLDecoder.decode(utf8Match.trim(), "UTF-8") }.getOrDefault(utf8Match)
            return sanitizeDownloadFileName(decoded, mimeType)
        }
        val plainMatch = Regex("filename\\s*=\\s*\"?([^\";]+)\"?")
            .find(contentDisposition)
            ?.groupValues?.getOrNull(1)
        if (!plainMatch.isNullOrBlank()) {
            return sanitizeDownloadFileName(plainMatch.trim(), mimeType)
        }
    }

    val effectiveMime = when {
        url.substringBefore('?').lowercase(Locale.ROOT).endsWith(".apk") ->
            "application/vnd.android.package-archive"
        else -> mimeType
    }
    val guessed = runCatching { URLUtil.guessFileName(url, contentDisposition, effectiveMime) }
        .getOrDefault("download_${System.currentTimeMillis()}")
    // URLUtil often falls back to .bin when downloading Google Images or dynamic endpoints.
    val fixedGuessed = if (guessed.endsWith(".bin", ignoreCase = true)) {
        val betterExt = guessExtensionFromMime(effectiveMime)
        if (!betterExt.isNullOrBlank()) guessed.dropLast(3) + betterExt else guessed
    } else {
        guessed
    }
    return sanitizeDownloadFileName(fixedGuessed, effectiveMime)
}

fun handleWebDownload(
    context: Context,
    webView: WebView?,
    url: String,
    userAgent: String? = null,
    contentDisposition: String? = null,
    mimeType: String? = null,
    referer: String? = null
) {
    val cleanUrl = url.trim()
    if (cleanUrl.isEmpty()) return

    val lowerUrl = cleanUrl.lowercase(Locale.ROOT)
    when {
        lowerUrl.startsWith("data:") -> {
            saveDataUrlToDownloads(
                context = context,
                dataUrl = cleanUrl,
                preferredFileName = contentDisposition?.let { resolveFileName(cleanUrl, it, mimeType) }
            )
        }

        lowerUrl.startsWith("blob:") -> {
            if (webView == null) {
                notifyUser(context, "Unable to download blob link outside browser")
                return
            }
            val suggestedName = resolveFileName(
                url = "download_${System.currentTimeMillis()}",
                contentDisposition = contentDisposition,
                mimeType = mimeType
            )
            triggerBlobDownloadFromJs(webView, cleanUrl, suggestedName, mimeType.orEmpty())
        }

        lowerUrl.startsWith("http://") || lowerUrl.startsWith("https://") -> {
            val fileName = resolveFileName(cleanUrl, contentDisposition, mimeType)
            val resolvedMime = normalizeMimeType(cleanUrl, mimeType, fileName)
            val effectiveUserAgent = userAgent?.takeIf { it.isNotBlank() }
                ?: runCatching { webView?.settings?.userAgentString }.getOrNull()
            val effectiveReferer = referer?.takeIf { it.isNotBlank() }
                ?: runCatching { webView?.url }.getOrNull()
            val cookie = runCatching { CookieManager.getInstance().getCookie(cleanUrl) }.getOrNull()

            enqueueOrFallbackDownload(
                context = context,
                url = cleanUrl,
                fileName = fileName,
                mimeType = resolvedMime,
                userAgent = effectiveUserAgent,
                referer = effectiveReferer,
                cookie = cookie
            )
        }

        else -> {
            notifyUser(context, "Unsupported download link")
        }
    }
}

private fun enqueueOrFallbackDownload(
    context: Context,
    url: String,
    fileName: String,
    mimeType: String,
    userAgent: String?,
    referer: String?,
    cookie: String?
) {
    val appContext = context.applicationContext
    val dmResult = runCatching {
        val manager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(url)).apply {
            setTitle(fileName)
            setDescription("Downloading via Study Buddy")
            setMimeType(mimeType)
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
            if (!cookie.isNullOrBlank()) {
                addRequestHeader("Cookie", cookie)
            }
            if (!userAgent.isNullOrBlank()) {
                addRequestHeader("User-Agent", userAgent)
            }
            if (!referer.isNullOrBlank()) {
                addRequestHeader("Referer", referer)
            }
        }
        manager.enqueue(request)
    }

    if (dmResult.isSuccess) {
        notifyUser(appContext, "Downloading $fileName to Downloads…", longDuration = true)
    } else {
        notifyUser(appContext, "Saving $fileName…")
        downloadScope.launch {
            val saved = streamHttpDownloadToDownloads(
                context = appContext,
                startUrl = url,
                preferredFileName = fileName,
                preferredMime = mimeType,
                userAgent = userAgent,
                referer = referer,
                cookie = cookie
            )
            saved.onSuccess { savedName ->
                notifyUser(appContext, "Saved $savedName to Downloads", longDuration = true)
            }.onFailure { err ->
                notifyUser(
                    appContext,
                    "Download failed: ${err.localizedMessage ?: "unable to save file"}",
                    longDuration = true
                )
            }
        }
    }
}

private fun streamHttpDownloadToDownloads(
    context: Context,
    startUrl: String,
    preferredFileName: String,
    preferredMime: String,
    userAgent: String?,
    referer: String?,
    cookie: String?
): Result<String> = runCatching {
    var currentUrl = startUrl
    var connection: HttpURLConnection? = null
    try {
        for (hop in 0..MAX_REDIRECT_HOPS) {
            val parsed = URL(currentUrl)
            val proto = parsed.protocol.lowercase(Locale.ROOT)
            require(proto == "http" || proto == "https") { "Unsupported protocol" }

            val conn = (parsed.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                if (!userAgent.isNullOrBlank()) setRequestProperty("User-Agent", userAgent)
                if (!referer.isNullOrBlank()) setRequestProperty("Referer", referer)
                val hopCookie = runCatching { CookieManager.getInstance().getCookie(currentUrl) }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: cookie
                if (!hopCookie.isNullOrBlank()) setRequestProperty("Cookie", hopCookie)
            }
            conn.connect()
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Empty redirect")
                }
                currentUrl = URL(parsed, location).toString()
                continue
            }
            if (code !in 200..299) {
                conn.disconnect()
                throw IllegalStateException("Server returned HTTP $code")
            }
            connection = conn
            break
        }

        val activeConn = connection ?: throw IllegalStateException("Too many redirects")
        val serverMime = activeConn.contentType?.substringBefore(';')?.trim()
        val serverDisposition = activeConn.getHeaderField("Content-Disposition")
        val finalName = if (!serverDisposition.isNullOrBlank()) {
            resolveFileName(currentUrl, serverDisposition, serverMime ?: preferredMime)
        } else {
            sanitizeDownloadFileName(preferredFileName, serverMime ?: preferredMime)
        }
        val finalMime = normalizeMimeType(currentUrl, serverMime ?: preferredMime, finalName)

        activeConn.inputStream.use { input ->
            saveInputStreamToDownloads(context, input, finalName, finalMime)
        }
        finalName
    } finally {
        connection?.disconnect()
    }
}

private fun saveDataUrlToDownloads(
    context: Context,
    dataUrl: String,
    preferredFileName: String? = null
) {
    downloadScope.launch {
        runCatching {
            val commaIndex = dataUrl.indexOf(',')
            require(commaIndex > 5) { "Invalid data URL" }
            val header = dataUrl.substring(5, commaIndex)
            val payload = dataUrl.substring(commaIndex + 1)
            val isBase64 = header.contains(";base64", ignoreCase = true)
            val mime = header.substringBefore(';').trim().ifBlank { "application/octet-stream" }
            val bytes = if (isBase64) {
                Base64.decode(payload, Base64.DEFAULT)
            } else {
                URLDecoder.decode(payload, "UTF-8").toByteArray(Charsets.UTF_8)
            }
            require(bytes.isNotEmpty()) { "Empty file data" }

            val ext = guessExtensionFromMime(mime) ?: "bin"
            val baseName = preferredFileName?.takeIf { it.isNotBlank() }
                ?: "studybuddy_${System.currentTimeMillis()}.$ext"
            val fileName = sanitizeDownloadFileName(baseName, mime)
            saveBytesToDownloads(context.applicationContext, bytes, fileName, mime)
            fileName
        }.onSuccess { savedName ->
            notifyUser(context, "Saved $savedName to Downloads", longDuration = true)
        }.onFailure { err ->
            notifyUser(
                context,
                "Could not save file: ${err.localizedMessage ?: "invalid data"}",
                longDuration = true
            )
        }
    }
}

private fun saveBytesToDownloads(
    context: Context,
    bytes: ByteArray,
    fileName: String,
    mimeType: String
) {
    bytes.inputStream().use { input ->
        saveInputStreamToDownloads(context, input, fileName, mimeType)
    }
}

private fun saveInputStreamToDownloads(
    context: Context,
    input: InputStream,
    fileName: String,
    mimeType: String
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Could not create file in Downloads")
        try {
            resolver.openOutputStream(destUri)?.use { out ->
                input.copyTo(out)
            } ?: throw IllegalStateException("Could not write to Downloads")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(destUri, values, null, null)
        } catch (t: Throwable) {
            runCatching { resolver.delete(destUri, null, null) }
            throw t
        }
    } else {
        @Suppress("DEPRECATION")
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            ?.takeIf { it.exists() || it.mkdirs() }
            ?: context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: context.filesDir
        var target = File(downloadsDir, fileName)
        if (target.exists()) {
            val dot = fileName.lastIndexOf('.')
            val base = if (dot > 0) fileName.substring(0, dot) else fileName
            val ext = if (dot > 0) fileName.substring(dot) else ""
            target = File(downloadsDir, "${base}_${System.currentTimeMillis()}$ext")
        }
        FileOutputStream(target).use { out ->
            input.copyTo(out)
        }
    }
}

private fun triggerBlobDownloadFromJs(
    webView: WebView,
    blobUrl: String,
    suggestedName: String,
    mimeType: String
) {
    val quotedBlob = JSONObject.quote(blobUrl)
    val quotedName = JSONObject.quote(suggestedName)
    val quotedMime = JSONObject.quote(mimeType)
    val script = """
        (function() {
            try {
                fetch($quotedBlob)
                    .then(function(res) { return res.blob(); })
                    .then(function(blob) {
                        var reader = new FileReader();
                        reader.onloadend = function() {
                            if (window.$DOWNLOAD_JS_BRIDGE_NAME && reader.result) {
                                window.$DOWNLOAD_JS_BRIDGE_NAME.onBlobData(
                                    reader.result,
                                    $quotedName,
                                    blob.type || $quotedMime || ''
                                );
                            }
                        };
                        reader.readAsDataURL(blob);
                    })
                    .catch(function(err) {
                        if (window.$DOWNLOAD_JS_BRIDGE_NAME) {
                            window.$DOWNLOAD_JS_BRIDGE_NAME.onBlobError(String(err || 'Failed'));
                        }
                    });
            } catch (e) {
                if (window.$DOWNLOAD_JS_BRIDGE_NAME) {
                    window.$DOWNLOAD_JS_BRIDGE_NAME.onBlobError(String(e || 'Failed'));
                }
            }
        })();
    """.trimIndent()
    webView.post {
        runCatching { webView.evaluateJavascript(script, null) }
    }
}

class StudyBuddyDownloadBridge(private val context: Context) {
    @JavascriptInterface
    fun onBlobData(dataUrl: String?, suggestedName: String?, mimeType: String?) {
        if (dataUrl.isNullOrBlank() || !dataUrl.startsWith("data:", ignoreCase = true)) {
            notifyUser(context, "Could not download file data")
            return
        }
        val cleanName = sanitizeDownloadFileName(
            rawName = suggestedName.orEmpty().ifBlank { "download_${System.currentTimeMillis()}" },
            fallbackMime = mimeType
        )
        saveDataUrlToDownloads(
            context = context,
            dataUrl = dataUrl,
            preferredFileName = cleanName
        )
    }

    @JavascriptInterface
    fun onBlobError(message: String?) {
        notifyUser(
            context,
            "Blob download failed${if (!message.isNullOrBlank()) ": $message" else ""}",
            longDuration = true
        )
    }
}
