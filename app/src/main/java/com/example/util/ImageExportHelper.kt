package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

enum class ExportImageFormat(
    val extension: String,
    val mimeType: String,
    val compressFormat: Bitmap.CompressFormat
) {
    PNG("png", "image/png", Bitmap.CompressFormat.PNG),
    JPEG("jpg", "image/jpeg", Bitmap.CompressFormat.JPEG),
    WEBP(
        "webp",
        "image/webp",
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
    )
}

object ImageExportHelper {

    fun saveBitmapToGalleryOrUri(
        context: Context,
        bitmap: Bitmap,
        displayName: String,
        format: ExportImageFormat = ExportImageFormat.PNG,
        quality: Int = 100
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.${format.extension}")
            put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LightToolbox")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = runCatching {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        }.getOrNull() ?: return null

        return try {
            val ok = resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(format.compressFormat, quality.coerceIn(1, 100), out)
            } ?: false
            if (!ok) {
                runCatching { resolver.delete(uri, null, null) }
                return null
            }
            val publishValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, publishValues, null, null)
            uri
        } catch (_: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    fun writeBitmapToUri(
        context: Context,
        uri: Uri,
        bitmap: Bitmap,
        format: ExportImageFormat = ExportImageFormat.PNG,
        quality: Int = 100
    ): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(format.compressFormat, quality.coerceIn(1, 100), out)
            } ?: false
        }.getOrDefault(false)
    }

    fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        chooserTitle: String,
        format: ExportImageFormat = ExportImageFormat.PNG,
        quality: Int = 100
    ): Boolean {
        return runCatching {
            val cacheDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
            cacheDir.listFiles()?.forEach { stale ->
                if (stale.isFile && stale.lastModified() < cutoff) {
                    stale.delete()
                }
            }
            val imageFile = File(cacheDir, "$fileName.${format.extension}")
            val compressed = FileOutputStream(imageFile).use { out ->
                bitmap.compress(format.compressFormat, quality.coerceIn(1, 100), out)
            }
            if (!compressed) return false
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
