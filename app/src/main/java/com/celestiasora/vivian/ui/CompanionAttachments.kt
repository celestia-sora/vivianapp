package com.celestiasora.vivian.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.celestiasora.vivian.data.Screen
import java.io.File
import java.nio.ByteBuffer
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MaxTextBytes = 8192
private const val MaxTextChars = 2800
private val documentTypes = setOf("text/plain", "text/markdown", "text/csv", "application/json")

internal fun companionFileDraft(bytes: ByteArray, displayName: String?): String? {
    if (bytes.isEmpty() || bytes.size > MaxTextBytes) return null
    val text = runCatching { Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString() }.getOrNull()
        ?.removePrefix("\uFEFF")?.trim() ?: return null
    if (text.isEmpty() || text.length > MaxTextChars ||
        text.any { it.isISOControl() && it !in "\n\t\r" }
    ) return null
    val name = displayName.orEmpty().filterNot { it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt() }
        .trim().take(120)
    return if (name.isBlank()) text else "[$name]\n$text"
}

private fun Context.readCompanionDocument(uri: Uri): String? = runCatching {
    val name = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
    val bytes = contentResolver.openInputStream(uri)?.use { stream ->
        val buffer = ByteArray(MaxTextBytes + 1)
        var read = 0
        while (read < buffer.size) {
            val count = stream.read(buffer, read, buffer.size - read)
            if (count <= 0) break
            read += count
        }
        buffer.copyOf(read)
    } ?: return@runCatching null
    companionFileDraft(bytes, name)
}.getOrNull()

internal fun deleteCompanionCapture(uri: Uri) {
    if (uri.scheme == "file" && uri.lastPathSegment?.startsWith("vivian-live-") == true) {
        uri.path?.let { path -> runCatching { File(path).delete() } }
    }
}

internal data class CompanionAttachmentControls(
    val pending: Boolean,
    val notice: String?,
    val clearNotice: () -> Unit,
    val document: () -> Unit,
    val camera: () -> Unit,
    val gallery: () -> Unit,
)

@Composable
internal fun rememberCompanionAttachments(actions: CompanionActions): CompanionAttachmentControls {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentActions by rememberUpdatedState(actions)
    val active = remember { booleanArrayOf(true) }
    DisposableEffect(Unit) { onDispose { active[0] = false } }
    var pending by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var ownerEmail by rememberSaveable { mutableStateOf<String?>(null) }
    var ownerConversation by rememberSaveable { mutableStateOf<String?>(null) }
    var captureName by rememberSaveable { mutableStateOf<String?>(null) }
    var requestsCamera by rememberSaveable { mutableStateOf(false) }

    val openFailed = tr("toast.openImage")
    val invalidFile = localCompanion(
        "Choose an image or a short UTF-8 text file (TXT, Markdown, CSV, JSON). PDF and other documents aren't supported yet.",
        "เลือกภาพหรือไฟล์ข้อความ UTF-8 สั้น ๆ (TXT, Markdown, CSV, JSON) ยังไม่รองรับ PDF และเอกสารอื่น",
        "画像または短いUTF-8テキスト（TXT、Markdown、CSV、JSON）を選んでください。PDFなどには未対応です。",
        "이미지나 짧은 UTF-8 파일(TXT, Markdown, CSV, JSON)을 골라 주세요. PDF 등은 아직 지원하지 않아요.",
        "请选择图片或简短的 UTF-8 文本（TXT、Markdown、CSV、JSON）。暂不支持 PDF 等文档。",
    )
    val cameraDenied = localCompanion(
        "Allow camera access to take a photo.", "อนุญาตให้ใช้กล้องเพื่อถ่ายรูป", "撮影するにはカメラを許可してください。",
        "사진을 찍으려면 카메라 권한을 허용해 주세요.", "请允许相机权限以拍照。",
    )
    val cameraUnavailable = localCompanion(
        "No camera app could take a photo.", "เปิดแอปกล้องเพื่อถ่ายรูปไม่ได้", "撮影できるカメラアプリがありません。",
        "사진을 찍을 카메라 앱이 없어요.", "无法打开相机应用拍照。",
    )
    val fileDraftNotice = localCompanion(
        "File text added to the draft. Review it before sending.",
        "ใส่ข้อความจากไฟล์ไว้ในช่องพิมพ์แล้ว ตรวจดูก่อนกดส่งนะ",
        "ファイルのテキストを下書きに追加しました。送信前に確認してください。",
        "파일의 텍스트를 초안에 넣었어요. 보내기 전에 확인해 주세요.",
        "已将文件中的文字加到草稿，发送前请先检查。",
    )

    fun matches(email: String?, conversation: String?): Boolean {
        val state = currentActions.current()
        return active[0] && state.screen == Screen.COMPANION && email == state.email &&
            conversation == state.conversationId && !state.sending && !state.loadingMessages
    }

    fun begin() {
        val current = currentActions.current()
        ownerEmail = current.email
        ownerConversation = current.conversationId
        notice = null
    }

    fun attach(uri: Uri, cleanup: () -> Unit = {}) {
        val email = ownerEmail
        val conversation = ownerConversation
        if (!matches(email, conversation)) { cleanup(); return }
        pending = true
        currentActions.attachImage(uri, { matches(email, conversation) }) { prepared ->
            cleanup()
            if (active[0]) {
                pending = false
                if (!prepared && matches(email, conversation)) notice = openFailed
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && matches(ownerEmail, ownerConversation)) {
            val mime = runCatching { context.contentResolver.getType(uri)?.substringBefore(';')?.lowercase() }.getOrNull()
            when {
                mime?.startsWith("image/") == true -> attach(uri)
                mime in documentTypes -> {
                    val email = ownerEmail
                    val conversation = ownerConversation
                    val openingDraft = currentActions.current().input
                    pending = true
                    scope.launch {
                        val imported = withContext(Dispatchers.IO) { context.readCompanionDocument(uri) }
                        pending = false
                        if (!matches(email, conversation) || currentActions.current().input != openingDraft) return@launch
                        if (imported == null) notice = invalidFile
                        else {
                            currentActions.input(listOf(openingDraft.trimEnd(), imported).filter { it.isNotEmpty() }.joinToString("\n\n"))
                            notice = fileDraftNotice
                        }
                    }
                }
                else -> notice = invalidFile
            }
        }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) attach(uri)
    }

    val shot = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val name = captureName
        captureName = null
        if (name != null) {
            val file = File(File(context.cacheDir, "camera"), name)
            if (success) attach(Uri.fromFile(file)) { file.delete() }
            else file.delete()
        }
    }
    fun takePicture() {
        try {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val name = "vivian-shot-${UUID.randomUUID()}.jpg"
            val file = File(dir, name)
            captureName = name
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            shot.launch(uri)
        } catch (_: Exception) {
            captureName?.let { File(File(context.cacheDir, "camera"), it).delete() }
            captureName = null
            notice = cameraUnavailable
        }
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val requested = requestsCamera
        requestsCamera = false
        if (requested && matches(ownerEmail, ownerConversation)) {
            if (granted) takePicture() else notice = cameraDenied
        }
    }

    return CompanionAttachmentControls(
        pending = pending || requestsCamera, notice = notice, clearNotice = { notice = null },
        document = {
            begin()
            try { filePicker.launch((listOf("image/*") + documentTypes).toTypedArray()) }
            catch (_: Exception) { notice = invalidFile }
        },
        camera = {
            begin()
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                takePicture()
            } else {
                requestsCamera = true
                cameraPermission.launch(Manifest.permission.CAMERA)
            }
        },
        gallery = {
            begin()
            try { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            catch (_: Exception) { notice = openFailed }
        },
    )
}
