package com.celestiasora.vivian.ui

import android.animation.ValueAnimator
import android.content.Context
import android.net.Uri
import android.util.Log
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

private const val NativeAvatarOrigin = "https://vivian-avatar.android.invalid"
private const val NativeAvatarPage = "$NativeAvatarOrigin/assets/avatar3d/index.html"

internal fun AppState.activeNativeAvatar3D(): NativeAvatarModel? {
    val selected = activeModelId ?: return null
    val packId = selected.substringBefore(':')
    val path = selected.substringAfter(':', "")
    val local = syncedModelPacks[packId] ?: return null
    if (!path.endsWith(".vrm", true) && !path.endsWith(".fbx", true)) return null
    if (path != local.manifestPath && path !in local.media) return null
    return NativeAvatarModel(packId, path, local.media)
}

internal data class NativeAvatarModel(val packId: String, val path: String, val files: List<String>, val fixture: Boolean = false) {
    val format = path.substringAfterLast('.').lowercase(Locale.ROOT)
    val key = "$packId:$path"
}

private fun modelRouteSegment(value: String): Boolean =
    value.isNotBlank() && value != "." && value != ".." && value.none { it == '/' || it == '\\' || it == '\u0000' }

private fun NativeAvatarModel.routePrefix() = if (fixture) "/avatar-fixture/" else "/avatar-pack/${Uri.encode(packId)}/"

private fun NativeAvatarModel.renderUrl(): String? {
    if (format !in setOf("vrm", "fbx") || !modelRouteSegment(packId)) return null
    val segments = path.split('/')
    if (segments.any { !modelRouteSegment(it) }) return null
    return NativeAvatarOrigin + routePrefix() + segments.joinToString("/") { Uri.encode(it) }
}

private class NativeAvatarView(
    context: Context,
    private val model: NativeAvatarModel,
    private val studio: Boolean,
    private val onStatus: (Int?) -> Unit,
    private val onHold: (IntOffset) -> Unit,
) : WebView(context) {
    private var initialized = false
    private var disposed = false
    private var modelReady = false
    private var touchEligible = false
    private var touchX = 0f
    private var touchY = 0f
    private var touchStart = 0L
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var pendingMouth = 0f
    private var savedExpressions = emptySet<String>()
    private var motion = true
    private val pagePrefix = model.routePrefix()
    private val pack = File(context.filesDir, "live2d/packages/${model.packId}")

    init {
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
        }
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
        isVerticalScrollBarEnabled = false
        isHorizontalScrollBarEnabled = false
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                request.url.toString() != NativeAvatarPage

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse =
                serve(request)

            override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                disposed = true
                (parent as? android.view.ViewGroup)?.removeView(this@NativeAvatarView)
                destroy()
                onStatus(null)
                return true
            }
        }
        addJavascriptInterface(Bridge(), "VivianAvatar3D")
        loadUrl(NativeAvatarPage)
    }

    private fun serve(request: WebResourceRequest): WebResourceResponse {
        val uri = request.url
        if (request.method != "GET" || uri.scheme != "https" || uri.host != "vivian-avatar.android.invalid" ||
            uri.port != -1 || uri.encodedAuthority != "vivian-avatar.android.invalid"
        ) return denied()
        val encoded = uri.encodedPath ?: return denied()
        val path = uri.path ?: return denied()
        val opened = when {
            path in setOf("/assets/avatar3d/index.html", "/assets/avatar3d/stage.css", "/assets/avatar3d/stage.js") ->
                runCatching { context.assets.open(path.removePrefix("/assets/")) }.getOrNull()
            encoded.startsWith(pagePrefix) && modelRouteSegment(model.packId) -> {
                val relative = encoded.removePrefix(pagePrefix).split('/').map(Uri::decode)
                if (relative.isEmpty() || relative.any { !modelRouteSegment(it) }) return denied()
                val internalPath = relative.joinToString("/")
                if (internalPath != model.path && internalPath !in model.files) return denied()
                if (model.fixture) runCatching { context.assets.open("avatar3d-fixture/$internalPath") }.getOrNull()
                else runCatching {
                    val base = pack.canonicalFile
                    val target = File(base, internalPath).canonicalFile
                    if (target.path.startsWith(base.path + File.separator) && target.isFile) target.inputStream() else null
                }.getOrNull()
            }
            else -> null
        } ?: return denied()
        val type = when (path.substringAfterLast('.').lowercase(Locale.ROOT)) {
            "html" -> "text/html"
            "css" -> "text/css"
            "js" -> "application/javascript"
            "json", "gltf" -> "application/json"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }
        return WebResourceResponse(type, if (type.startsWith("text/") || type == "application/javascript") "UTF-8" else null, opened)
            .apply { responseHeaders = mapOf("Cache-Control" to "no-store", "X-Content-Type-Options" to "nosniff") }
    }

    private fun denied() = WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", mapOf("Cache-Control" to "no-store"),
        byteArrayOf().inputStream())

    private fun script(code: String) {
        if (initialized && !disposed) evaluateJavascript("window.avatarStage && window.avatarStage.$code", null)
    }

    fun applyMouth(value: Float) {
        pendingMouth = if (value.isFinite()) value.coerceIn(0f, 1f) else 0f
        script("mouth($pendingMouth)")
    }

    fun applyExpressions(names: Set<String>) {
        savedExpressions = names
        script("expressions(${JSONArray(names.toList())})")
    }

    fun motionEnabled(value: Boolean) {
        motion = value
        script("motion($value)")
    }

    fun zoom(direction: Int) = script("zoom(${if (direction < 0) -1 else 1})")
    fun resetPlacement() = script("reset()")

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                touchEligible = modelReady
                touchX = event.x
                touchY = event.y
                touchStart = event.eventTime
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> touchEligible = false
            MotionEvent.ACTION_MOVE -> if (abs(event.x - touchX) > touchSlop || abs(event.y - touchY) > touchSlop) {
                touchEligible = false
            }
        }
        val openTools = action == MotionEvent.ACTION_UP && touchEligible && event.eventTime - touchStart >= 450L
        if (action == MotionEvent.ACTION_UP) touchEligible = false
        val handled = super.onTouchEvent(event)
        // A focusable native popup opened during the physical hold can consume the handoff
        // and dismiss on that same contact. Defer it until WebView processes the release.
        if (openTools) postTools(touchX, touchY)
        return handled || modelReady
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (modelReady && event.actionMasked == MotionEvent.ACTION_BUTTON_RELEASE &&
            event.actionButton == MotionEvent.BUTTON_SECONDARY
        ) {
            postTools(event.x, event.y)
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    private fun postTools(x: Float, y: Float) {
        val density = resources.displayMetrics.density
        val point = IntOffset((x / density).roundToInt(), (y / density).roundToInt())
        post { if (!disposed && modelReady) onHold(point) }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        script("pause(${visibility != android.view.View.VISIBLE})")
    }

    fun disposeStage() {
        if (disposed) return
        script("dispose()")
        disposed = true
        removeJavascriptInterface("VivianAvatar3D")
        stopLoading()
        destroy()
    }

    private inner class Bridge {
        @JavascriptInterface
        fun initialized() { post {
            if (initialized || disposed) return@post
            initialized = true
            val url = model.renderUrl()
            if (url == null) { onStatus(null); return@post }
            val config = JSONObject().put("url", url).put("format", model.format).put("path", model.path)
                .put("files", JSONArray(model.files)).put("studio", studio)
            script("load($config)")
            applyMouth(pendingMouth)
            applyExpressions(savedExpressions)
            motionEnabled(motion)
            script("pause(${windowVisibility != android.view.View.VISIBLE})")
        } }

        @JavascriptInterface
        fun ready(vertices: Int) { post {
            if (!disposed) {
                modelReady = vertices > 0
                Log.i("VivianAvatar3D", "native local model rendered: $vertices vertices")
                onStatus(vertices.takeIf { it > 0 })
            }
        } }

        @JavascriptInterface
        fun failed() { post { if (!disposed) { modelReady = false; onStatus(null) } } }

    }
}

@Composable
internal fun NativeAvatar3D(
    model: NativeAvatarModel,
    modifier: Modifier,
    expressions: Set<String> = emptySet(),
    mouth: Float = 0f,
    resetKey: Int = 0,
    studio: Boolean = false,
    onOpenCharacter: (() -> Unit)? = null,
) {
    key(model.key, studio) {
        val haptic = LocalHapticFeedback.current
        val onOpen by rememberUpdatedState(onOpenCharacter)
        var view by remember { mutableStateOf<NativeAvatarView?>(null) }
        var hold by remember { mutableStateOf<IntOffset?>(null) }
        var stageOrigin by remember { mutableStateOf(Offset.Zero) }
        var toolsOpen by remember { mutableStateOf(false) }
        var openCharacterAfterRetract by remember { mutableStateOf(false) }
        var vertices by remember { mutableStateOf(0) }
        var failed by remember { mutableStateOf(false) }
        val motion = ValueAnimator.areAnimatorsEnabled()
        LaunchedEffect(view, resetKey) { if (resetKey != 0) view?.resetPlacement() }

        Box(modifier.testTag("vivian-avatar3d-frame").onGloballyPositioned { stageOrigin = it.positionInRoot() }) {
            if (!failed) AndroidView(
                factory = { context ->
                    NativeAvatarView(context, model, studio, onStatus = {
                        failed = it == null
                        vertices = it ?: 0
                    }, onHold = {
                        if (hold == null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            hold = it
                            toolsOpen = true
                        }
                    }).also { view = it }
                },
                modifier = Modifier.fillMaxSize(),
                update = { stage ->
                    stage.applyMouth(mouth)
                    stage.applyExpressions(expressions)
                    stage.motionEnabled(motion)
                },
                onRelease = { it.disposeStage(); if (view === it) view = null },
            )
            if (vertices == 0 && !failed) {
                val label = localCompanion("Loading 3D model…", "กำลังโหลดโมเดล 3D…", "3Dモデルを読み込み中…", "3D 모델 불러오는 중…", "正在加载 3D 模型…")
                Surface(Modifier.align(Alignment.Center).testTag("vivian-avatar3d-loading"), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (failed) {
                Surface(Modifier.align(Alignment.Center).testTag("vivian-avatar3d-error"), shape = RoundedCornerShape(14.dp)) {
                    Text(localCompanion("Can't render this model on this device.", "เครื่องนี้แสดงโมเดลนี้ไม่ได้",
                        "この端末ではこのモデルを表示できません。", "이 기기에서 모델을 표시할 수 없어요.", "此设备无法渲染此模型。"),
                        Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
            val density = LocalDensity.current
            val anchor = hold?.let { point -> with(density) {
                val center = stageOrigin + Offset(point.x.dp.toPx(), point.y.dp.toPx())
                val radius = 11.dp.toPx()
                Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
            } }
            val title = localCompanion("Avatar tools", "เครื่องมือตัวละคร", "アバターツール", "캐릭터 도구", "角色工具")
            VivianSourceMenu(
                toolsOpen, anchor, title, MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.outline.copy(alpha = .30f), 222.dp, Modifier.matchParentSize(),
                onDismiss = { toolsOpen = false },
                onClosed = {
                    hold = null
                    if (openCharacterAfterRetract) {
                        openCharacterAfterRetract = false
                        onOpen?.invoke()
                    }
                },
            ) { active ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 3.dp)
                    .testTag("vivian-avatar3d-tools")) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        VivianGrowthButton({ view?.zoom(-1) }, enabled = active) {
                            Icon(Icons.Rounded.Remove, localCompanion("Zoom out", "ซูมออก", "縮小", "축소", "缩小"))
                        }
                        VivianGrowthButton({ view?.resetPlacement() }, enabled = active) {
                            Icon(Icons.Rounded.CenterFocusStrong, localCompanion("Reset position", "คืนตำแหน่ง",
                                "位置をリセット", "위치 초기화", "重置位置"))
                        }
                        VivianGrowthButton({ view?.zoom(1) }, enabled = active) {
                            Icon(Icons.Rounded.Add, localCompanion("Zoom in", "ซูมเข้า", "拡大", "확대", "放大"))
                        }
                    }
                    if (onOpen != null) {
                        VivianGrowthAction(action = { openCharacterAfterRetract = true; toolsOpen = false },
                            modifier = Modifier.fillMaxWidth(), enabled = active) {
                            Text(localCompanion("Character settings", "ตั้งค่าตัวละคร", "キャラクター設定", "캐릭터 설정", "角色设置"),
                                Modifier.padding(horizontal = 12.dp, vertical = 13.dp), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
