package com.celestiasora.vivian.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream

object ImageTools {

    data class PreparedImage(val dataUrl: String, val preview: ImageBitmap, val bytes: Int)

    /** Decode, orient, downscale and JPEG-compress a picked photo for /api/chat. */
    fun prepareChatImage(context: Context, uri: Uri, maxDimension: Int = 1280): PreparedImage? {
        return try {
            val bitmap = decodeOriented(context, uri, maxDimension) ?: return null
            var quality = 84
            var bytes = compress(bitmap, quality)
            while (bytes.size > 1_800_000 && quality > 50) {
                quality -= 10
                bytes = compress(bitmap, quality)
            }
            val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            PreparedImage(
                dataUrl = "data:image/jpeg;base64,$base64",
                preview = bitmap.asImageBitmap(),
                bytes = bytes.size,
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Reads a picked image for `/api/scenes`. Supported formats are uploaded
     * byte-for-byte (the server stores the original), while HEIC/GIF or a file
     * whose declared MIME type does not match its bytes is re-encoded to JPEG
     * so the upload cannot be rejected for using an unsupported type.
     */
    fun readForUpload(context: Context, uri: Uri, maxBytes: Int = SCENE_MAX_BYTES): Triple<ByteArray, String, String>? {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (raw.isEmpty()) return null
            val declared = context.contentResolver.getType(uri)?.substringBefore(';')?.trim()?.lowercase()
            val mime = canonicalMime(sniffMime(raw) ?: declared)
            if (mime != null && mime in SCENE_MIME_TYPES && raw.size <= maxBytes) {
                return Triple(raw, mime, "scene.${extensionFor(mime)}")
            }
            val bitmap = decodeOriented(context, uri, 2048) ?: return null
            var quality = 90
            var bytes = compress(bitmap, quality)
            while (bytes.size > maxBytes && quality > 50) {
                quality -= 10
                bytes = compress(bitmap, quality)
            }
            if (bytes.size > maxBytes) null else Triple(bytes, "image/jpeg", "scene.jpg")
        } catch (_: Exception) {
            null
        }
    }

    fun decodeScene(bytes: ByteArray, maxDimension: Int = 1600): ImageBitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDimension) sample *= 2
            val bitmap = BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size,
                BitmapFactory.Options().apply { inSampleSize = sample },
            ) ?: return null
            bitmap.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    private fun compress(bitmap: Bitmap, quality: Int): ByteArray {
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)
        return output.toByteArray()
    }

    /** Decode with EXIF orientation applied and the longest edge capped. */
    private fun decodeOriented(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDimension * 2) sample *= 2
        var bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val rotation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
        if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }

        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest > maxDimension) {
            val scale = maxDimension.toFloat() / longest
            bitmap = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        }
        return bitmap
    }

    /** Magic-byte detection; the declared MIME type is not always truthful. */
    private fun sniffMime(bytes: ByteArray): String? {
        fun at(offset: Int, vararg value: Int): Boolean =
            bytes.size >= offset + value.size && value.indices.all { bytes[offset + it] == value[it].toByte() }

        return when {
            at(0, 0xFF, 0xD8, 0xFF) -> "image/jpeg"
            at(0, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) -> "image/png"
            at(0, 'R'.code, 'I'.code, 'F'.code, 'F'.code) && at(8, 'W'.code, 'E'.code, 'B'.code, 'P'.code) -> "image/webp"
            at(4, 'f'.code, 't'.code, 'y'.code, 'p'.code) -> when {
                at(8, 'a'.code, 'v'.code, 'i'.code, 'f'.code) -> "image/avif"
                at(8, 'h'.code, 'e'.code, 'i'.code, 'c'.code) ||
                    at(8, 'h'.code, 'e'.code, 'i'.code, 'x'.code) ||
                    at(8, 'm'.code, 'i'.code, 'f'.code, '1'.code) -> "image/heic"
                else -> null
            }
            else -> null
        }
    }

    private fun canonicalMime(raw: String?): String? = when (raw?.lowercase()) {
        null, "" -> null
        "image/jpg", "image/pjpeg" -> "image/jpeg"
        else -> raw
    }

    private fun extensionFor(mime: String): String = when (mime) {
        "image/png" -> "png"
        "image/webp" -> "webp"
        "image/avif" -> "avif"
        else -> "jpg"
    }

    /** Mirrors `SCENE_MAX_BYTES` in the API (`lib/scenes.ts`). */
    private const val SCENE_MAX_BYTES = 8 * 1024 * 1024
    private val SCENE_MIME_TYPES = setOf("image/jpeg", "image/png", "image/webp", "image/avif")
}
