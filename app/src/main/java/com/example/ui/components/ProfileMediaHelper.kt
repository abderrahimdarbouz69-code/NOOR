package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ProfileMediaHelper {

    suspend fun copyPickedImageToInternalStorage(
        context: Context,
        sourceUri: Uri,
        userId: String,
        kind: String // "avatar" or "cover"
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "profile_media").apply { mkdirs() }
            val safeUid = userId.replace(Regex("[^a-zA-Z0-9_]"), "_").take(40)
            val dest = File(dir, "${kind}_${safeUid}_${System.currentTimeMillis()}.jpg")
            // Clean up previous images of the same kind for this user
            dir.listFiles()?.filter { it.name.startsWith("${kind}_${safeUid}_") }?.forEach {
                runCatching { it.delete() }
            }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@runCatching null
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        }.getOrNull()
    }

    fun deleteLocalImage(path: String) {
        if (path.isBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists()) f.delete()
        }
    }

    fun generateProfileQrBitmap(
        payload: String,
        sizePx: Int = 512,
        foregroundColor: Int = Color.parseColor("#0D3B2E"),
        backgroundColor: Int = Color.WHITE
    ): Bitmap? {
        return runCatching {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix.get(x, y)) foregroundColor else backgroundColor)
                }
            }
            bmp
        }.getOrNull()
    }
}
