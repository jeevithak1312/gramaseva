package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

const val MAX_IMAGE_BYTES = 5L * 1024L * 1024L
private const val MAX_PREVIEW_DIM = 640
private const val MAX_BASE64_LENGTH = 440_000

sealed interface ImagePickResult {
    data class Valid(
        val base64: String,
        val displayName: String,
        val mimeType: String,
        val bitmap: Bitmap
    ) : ImagePickResult

    data class Invalid(val error: String) : ImagePickResult
}

object ImageProcessor {
    private val allowedMimeTypes = setOf("image/jpeg", "image/png", "image/webp")

    suspend fun processSelectedImage(
        context: Context,
        uri: Uri,
        isKannada: Boolean
    ): ImagePickResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri)?.lowercase() ?: "image/jpeg"
        val normalizedMime = if (rawMime == "image/jpg") "image/jpeg" else rawMime
        if (normalizedMime !in allowedMimeTypes) {
            return@withContext ImagePickResult.Invalid(
                if (isKannada) "ದಯವಿಟ್ಟು JPG, PNG ಅಥವಾ WEBP ಚಿತ್ರವನ್ನು ಮಾತ್ರ ಆಯ್ಕೆ ಮಾಡಿ."
                else "Please select a JPG, PNG, or WEBP image only."
            )
        }

        var displayName = "evidence.jpg"
        var fileSizeBytes = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx).take(140)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        fileSizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }

        if (fileSizeBytes > MAX_IMAGE_BYTES) {
            return@withContext ImagePickResult.Invalid(
                if (isKannada) "ಚಿತ್ರದ ಗಾತ್ರ 5 MB ಗಿಂತ ಕಡಿಮೆ ಇರಬೇಕು."
                else "Image size must be 5 MB or less."
            )
        }

        val rawBytes = resolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = stream.read(chunk)
                if (read <= 0) break
                total += read
                if (total > MAX_IMAGE_BYTES) {
                    return@withContext ImagePickResult.Invalid(
                        if (isKannada) "ಚಿತ್ರದ ಗಾತ್ರ 5 MB ಗಿಂತ ಕಡಿಮೆ ಇರಬೇಕು."
                        else "Image size must be 5 MB or less."
                    )
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: return@withContext ImagePickResult.Invalid(
            if (isKannada) "ಆಯ್ಕೆ ಮಾಡಿದ ಚಿತ್ರವನ್ನು ಓದಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ."
            else "Could not read the selected image."
        )

        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: return@withContext ImagePickResult.Invalid(
                if (isKannada) "ಅಮಾನ್ಯವಾದ ಚಿತ್ರ ಫೈಲ್. ಬೇರೆ ಚಿತ್ರವನ್ನು ಪ್ರಯತ್ನಿಸಿ."
                else "Invalid image file. Please try another photo."
            )

        val maxDim = max(decoded.width, decoded.height)
        val scaled = if (maxDim > MAX_PREVIEW_DIM) {
            val scale = MAX_PREVIEW_DIM.toFloat() / maxDim.toFloat()
            val newW = (decoded.width * scale).toInt().coerceAtLeast(1)
            val newH = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, newW, newH, true)
        } else {
            decoded
        }

        var quality = 72
        var encodedBytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            encodedBytes = out.toByteArray()
            quality -= 12
        } while (Base64.encodeToString(encodedBytes, Base64.NO_WRAP).length > MAX_BASE64_LENGTH && quality >= 28)

        val base64 = Base64.encodeToString(encodedBytes, Base64.NO_WRAP)
        if (base64.length > MAX_BASE64_LENGTH) {
            return@withContext ImagePickResult.Invalid(
                if (isKannada) "ಚಿತ್ರ ತುಂಬಾ ದೊಡ್ಡದಾಗಿದೆ. ಚಿಕ್ಕ ಚಿತ್ರವನ್ನು ಆಯ್ಕೆ ಮಾಡಿ."
                else "Image is too large after compression. Please select a smaller photo."
            )
        }

        ImagePickResult.Valid(
            base64 = base64,
            displayName = displayName,
            mimeType = "image/jpeg",
            bitmap = scaled
        )
    }

    fun decodeBase64ToBitmap(base64: String?): Bitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }
}
