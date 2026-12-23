package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.min

object AvatarPhotoHelper {
    const val MAX_BASE64_LENGTH = 56_000
    private const val TARGET_SIZE_PX = 112

    suspend fun encodeUriToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Unable to open image")

            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > TARGET_SIZE_PX * 4) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: error("Unable to decode image")

            val squareSize = min(decoded.width, decoded.height)
            val xOffset = (decoded.width - squareSize) / 2
            val yOffset = (decoded.height - squareSize) / 2
            val cropped = Bitmap.createBitmap(decoded, xOffset, yOffset, squareSize, squareSize)
            val scaled = Bitmap.createScaledBitmap(cropped, TARGET_SIZE_PX, TARGET_SIZE_PX, true)

            val output = ByteArrayOutputStream()
            var quality = 72
            var encoded: String
            do {
                output.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
                encoded = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
                quality -= 12
            } while (encoded.length > MAX_BASE64_LENGTH && quality >= 24)

            if (cropped !== decoded) cropped.recycle()
            if (scaled !== cropped && scaled !== decoded) scaled.recycle()
            decoded.recycle()

            check(encoded.length <= MAX_BASE64_LENGTH) { "Image is too large even after compression" }
            encoded
        }
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank() || base64.length > MAX_BASE64_LENGTH + 4000) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
