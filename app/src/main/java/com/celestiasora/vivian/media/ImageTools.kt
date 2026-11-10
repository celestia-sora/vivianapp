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
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDimension * 2) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            var bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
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

    fun readForUpload(context: Context, uri: Uri, maxBytes: Int = 8 * 1024 * 1024): Triple<ByteArray, String, String>? {
        return try {
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (bytes.isEmpty() || bytes.size > maxBytes) return null
            val extension = when (mime) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/avif" -> "avif"
                else -> "jpg"
            }
            Triple(bytes, mime, "scene.$extension")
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
}
