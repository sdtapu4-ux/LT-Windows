package com.example.core

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import kotlin.math.max

object MediaUtils {
    fun ltRootDir(context: Context, subFolder: String): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "LT_Desktop_Files/$subFolder").apply { mkdirs() }
    }

    fun queryDisplayName(context: Context, uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) return c.getString(0) ?: uri.lastPathSegment ?: "file"
            }
        }
        return uri.lastPathSegment ?: "file"
    }

    fun queryFileSize(context: Context, uri: Uri): Long {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) return c.getLong(0)
            }
        }
        return 0L
    }

    /** Memory-safe downsampled bitmap decode for low-RAM (~3 GB) Android devices. */
    fun decodeSampledBitmap(context: Context, uri: Uri, maxDimPx: Int = 1280): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull()

    fun decodeSampledFile(file: File, maxDimPx: Int = 1280): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()

    fun computeInSampleSize(width: Int, height: Int, maxDimPx: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        if (largest > maxDimPx && maxDimPx > 0) {
            while ((largest / inSampleSize) > maxDimPx) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    /** Chunked SHA-256 hashing so multi-GB files never load into RAM. */
    fun computeSha256(input: InputStream, bufferSize: Int = 64 * 1024): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(bufferSize)
        var read = input.read(buf)
        while (read >= 0) {
            if (read > 0) digest.update(buf, 0, read)
            read = input.read(buf)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
        else -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
    }

    fun saveBitmapToGalleryOrApp(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        subDir: String,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
        quality: Int = 90,
    ): File? = runCatching {
        val dir = ltRootDir(context, subDir)
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(format, quality.coerceIn(10, 100), fos)
        }
        // Also mirror to MediaStore Pictures on Android 10+ (zero broad storage permission required!)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val mime = if (format == Bitmap.CompressFormat.PNG) "image/png" else "image/jpeg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LT_$subDir")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(format, quality.coerceIn(10, 100), out)
                }
            }
        }
        outFile
    }.getOrNull()
}
