package com.example.modules

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.net.URLConnection

object LtWorkspaceFiles {
    fun rootDir(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "LT_Desktop_Files").apply {
            if (!exists()) {
                mkdirs()
                File(this, "Documents").mkdirs()
                File(this, "Downloads").mkdirs()
                File(this, "Pictures").mkdirs()
                File(this, "Recordings").mkdirs()
                File(this, "Archives").mkdirs()
            }
        }
    }

    fun picturesDir(context: Context): File = File(rootDir(context), "Pictures").apply { mkdirs() }
    fun recordingsDir(context: Context): File = File(rootDir(context), "Recordings").apply { mkdirs() }
    fun archivesDir(context: Context): File = File(rootDir(context), "Archives").apply { mkdirs() }
    fun documentsDir(context: Context): File = File(rootDir(context), "Documents").apply { mkdirs() }

    fun recycleBinDir(context: Context): File = File(context.filesDir, "LT_Recycle_Bin").apply { mkdirs() }

    fun shareFile(context: Context, file: File, onError: (String) -> Unit = {}) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val mime = URLConnection.guessContentTypeFromName(file.name) ?: "*/*"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share ${file.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.onFailure {
            onError("Unable to share ${file.name}: ${it.localizedMessage ?: "error"}")
        }
    }

    fun shareText(context: Context, text: String, subject: String = "Shared from LT Windows 11 Launcher") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Share text").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1_073_741_824L -> "%.1f GB".format(bytes / 1_073_741_824f)
        bytes >= 1_048_576L -> "%.1f MB".format(bytes / 1_048_576f)
        bytes >= 1024L -> "${bytes / 1024L} KB"
        else -> "$bytes B"
    }
}
