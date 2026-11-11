package com.celestiasora.vivian.ui

import android.content.Context
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import java.io.InputStream
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import org.json.JSONArray

/** Local (intercepted) host the stage and pack manifests are served on. */
private const val HOST = "appassets.androidplatform.net"

/** The stage page, served from bundled assets. */
private const val STAGE_URL = "https://$HOST/assets/live2d/index.html"

/**
 * WebView-backed Live2D stage. The model files live under
 * `filesDir/live2d/packages` and are served through an intercepted local
 * host so the pixi-live2d-display runtime can fetch them like the web does.
 */
object StageHost {

    /** Local URL of a manifest: `/pack/{packId}/{manifestPath}`. */
    fun stageUrl(packId: String, manifestPath: String): String {
        val segments = manifestPath.split('/').filter { it.isNotBlank() }
        val encoded = segments.joinToString("/") { segment ->
            URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }
        return "https://$HOST/pack/$packId/$encoded"
    }

    @Volatile
    private var instance: StageWebView? = null

    private val _previewVersion = kotlinx.coroutines.flow.MutableStateFlow(0)
    val previewVersion: kotlinx.coroutines.flow.StateFlow<Int> = _previewVersion

    fun notifyPreviewUpdated() {
        _previewVersion.value += 1
    }

    fun requestSnapshot() {
        instance?.post {
            instance?.evaluateJavascript("window.stage && window.stage.captureSnapshot && window.stage.captureSnapshot()", null)
        }
    }

    fun getPreviewFile(context: Context, packId: String): File? {
        val snapshot = File(context.filesDir, "live2d/previews/$packId.jpg")
        if (snapshot.exists() && snapshot.length() > 0) return snapshot
        val packDir = File(context.filesDir, "live2d/packages/$packId")
        if (packDir.isDirectory) {
            val candidate = packDir.walkTopDown().filter { file ->
                file.isFile && (file.name.equals("preview.png", true) ||
                        file.name.equals("preview.jpg", true) ||
                        file.name.equals("thumbnail.png", true) ||
                        file.name.equals("icon.png", true) ||
                        file.name.equals("character.png", true))
            }.firstOrNull()
            if (candidate != null) return candidate
        }
        return null
    }

    /** A process-wide stage reused across chat recompositions. */
    fun obtain(context: Context): StageWebView {
        instance?.let { existing ->
            (existing.parent as? android.view.ViewGroup)?.removeView(existing)
            return existing
        }
        return StageWebView(context.applicationContext).also { instance = it }
    }
}

class StageWebView(context: Context) : WebView(context) {

    private val packagesDir = File(context.applicationContext.filesDir, "live2d/packages")
    private var isStageReady = false
    private var pendingModelUrl: String? = null
    private var pendingExpressions: Set<String> = emptySet()
    private var lastLoadedUrl: String? = null
    private var currentPackId: String? = null

    init {
        with(settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mediaPlaybackRequiresUserGesture = false
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage): Boolean {
                Log.d(TAG, "[Stage JS ${consoleMessage.messageLevel()}] ${consoleMessage.message()} (line ${consoleMessage.lineNumber()})")
                return true
            }
        }
        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest,
            ): WebResourceResponse? = serve(request.url.toString())

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                evaluateJavascript("typeof window.stage !== 'undefined'") { value ->
                    if (value == "true" && !isStageReady) {
                        onStageInitialized()
                    }
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                if (request.isForMainFrame) Log.w(TAG, "stage error: ${error.description}")
            }
        }
        addJavascriptInterface(Bridge(), "VivianStage")
        setBackgroundColor(0x00000000)
        // No explicit hardware layer: on some GPUs (Adreno 619L WebViews on
        // custom ROMs) a transparent WebView pinned to its own layer keeps
        // presenting stale or blank frames until something forces it.
        loadUrl(STAGE_URL)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0 && isStageReady) {
            post {
                evaluateJavascript("window.stage && window.stage.fit && window.stage.fit()", null)
            }
        }
    }

    private fun onStageInitialized() {
        isStageReady = true
        pendingModelUrl?.let { url ->
            lastLoadedUrl = url
            currentPackId = extractPackId(url)
            val payload = "'" + url.replace("\\", "\\\\").replace("'", "\\'") + "'"
            evaluateJavascript("window.stage && window.stage.load($payload)", null)
        }
        if (pendingExpressions.isNotEmpty()) {
            val array = JSONArray()
            pendingExpressions.forEach { array.put(it) }
            val encoded = array.toString().replace("'", "\\'")
            evaluateJavascript("window.stage && window.stage.setExpressions('$encoded')", null)
        }
    }

    /** Loads a local manifest (null empties the stage). */
    fun loadModel(manifestUrl: String?) {
        pendingModelUrl = manifestUrl
        currentPackId = manifestUrl?.let(::extractPackId)
        post {
            if (!isStageReady) return@post
            if (manifestUrl != null && manifestUrl == lastLoadedUrl) return@post
            lastLoadedUrl = manifestUrl
            val payload = manifestUrl
                ?.let { "'" + it.replace("\\", "\\\\").replace("'", "\\'") + "'" }
                ?: "null"
            evaluateJavascript("window.stage && window.stage.load($payload)", null)
        }
    }

    private fun extractPackId(url: String): String? {
        val prefix = "https://$HOST/pack/"
        if (!url.startsWith(prefix)) return null
        return url.removePrefix(prefix).substringBefore('/')
    }

    fun setExpressions(names: Collection<String>) {
        pendingExpressions = names.toSet()
        post {
            if (!isStageReady) return@post
            val array = JSONArray()
            names.forEach { array.put(it) }
            val encoded = array.toString().replace("'", "\\'")
            evaluateJavascript("window.stage && window.stage.setExpressions('$encoded')", null)
        }
    }

    fun setMouthLevel(level: Float) {
        post {
            if (!isStageReady) return@post
            evaluateJavascript("window.stage && window.stage.setMouthLevel(${level.coerceIn(0f, 1f)})", null)
        }
    }

    fun resetStage() {
        post {
            if (!isStageReady) return@post
            evaluateJavascript("window.stage && window.stage.reset()", null)
        }
    }

    /** Resolve local-host URLs against bundled assets and synced packs. */
    private fun serve(rawUrl: String): WebResourceResponse? {
        val uri = runCatching { android.net.Uri.parse(rawUrl) }.getOrNull() ?: return null
        if (uri.host != HOST) return null
        val path = uri.path ?: return null

        return when {
            path.startsWith("/assets/") -> {
                val assetRelative = path.removePrefix("/assets/").removePrefix("live2d/")
                val stream = runCatching { context.assets.open("live2d/$assetRelative") }.getOrNull()
                if (stream != null) response(path, stream) else null
            }

            path.startsWith("/pack/") -> {
                val relative = path.removePrefix("/pack/")
                if (relative.contains("..")) {
                    Log.w(TAG, "pack path rejected: $relative")
                    null
                } else {
                    openPack(relative)?.let { response(path, it) }
                }
            }

            else -> null
        }
    }

    private fun response(path: String, stream: InputStream): WebResourceResponse =
        WebResourceResponse(mimeOf(path), if (isText(path)) "UTF-8" else null, stream).apply {
            responseHeaders = mapOf(
                "Cache-Control" to "no-cache",
                "Access-Control-Allow-Origin" to "*",
            )
        }

    private fun openPack(relative: String): InputStream? {
        val index = relative.indexOf('/')
        if (index <= 0) return null
        val packId = relative.substring(0, index)
        val decodedFile = runCatching {
            URLDecoder.decode(relative.substring(index + 1), "UTF-8")
        }.getOrDefault(relative.substring(index + 1))
        val file = File(File(packagesDir, packId), decodedFile)
        if (!file.isFile) return null
        return runCatching { file.inputStream() }.getOrNull()
    }

    private inner class Bridge {
        @JavascriptInterface
        fun onStageInit() {
            post { onStageInitialized() }
        }

        @JavascriptInterface
        fun onReady(width: Int, height: Int) {
            Log.i(TAG, "stage ready ${width}x$height")
        }

        @JavascriptInterface
        fun onError(message: String) {
            Log.w(TAG, "stage: $message")
        }

        @JavascriptInterface
        fun onSnapshot(dataUrl: String) {
            val packId = currentPackId ?: return
            post {
                runCatching {
                    val base64 = dataUrl.substringAfter("base64,")
                    val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
                    val previewsDir = File(context.applicationContext.filesDir, "live2d/previews")
                    if (!previewsDir.exists()) previewsDir.mkdirs()
                    val target = File(previewsDir, "$packId.jpg")
                    target.writeBytes(bytes)
                    Log.i(TAG, "Saved preview for $packId (${bytes.size} bytes)")
                    StageHost.notifyPreviewUpdated()
                }.onFailure { Log.w(TAG, "Failed to save preview: ${it.message}") }
            }
        }
    }

    private companion object {
        private const val TAG = "Live2dStage"
    }
}

private fun isText(path: String): Boolean = when (path.substringAfterLast('.').lowercase(Locale.US)) {
    "html", "js", "json", "css" -> true
    else -> false
}

/** MIME guesses for the files this host serves. */
private fun mimeOf(path: String): String = when (path.substringAfterLast('.').lowercase(Locale.US)) {
    "html" -> "text/html"
    "js" -> "application/javascript"
    "json" -> "application/json"
    "png" -> "image/png"
    "jpg", "jpeg" -> "image/jpeg"
    "webp" -> "image/webp"
    "ogg" -> "audio/ogg"
    "wav" -> "audio/wav"
    "mp3" -> "audio/mpeg"
    else -> "application/octet-stream"
}

/**
 * Renders the active Live2D model behind the chat UI. A null [manifestUrl]
 * empties the stage; a bump of [resetKey] re-centers the model.
 */
@Composable
fun Live2dStage(
    manifestUrl: String?,
    expressions: Set<String>,
    resetKey: Int,
    mouthLevel: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val web = remember { StageHost.obtain(context) }
    AndroidView(
        factory = { web },
        modifier = modifier,
    )
    LaunchedEffect(manifestUrl) { web.loadModel(manifestUrl) }
    LaunchedEffect(expressions) { web.setExpressions(expressions) }
    LaunchedEffect(mouthLevel) { web.setMouthLevel(mouthLevel) }
    LaunchedEffect(resetKey) { if (resetKey > 0) web.resetStage() }
}
