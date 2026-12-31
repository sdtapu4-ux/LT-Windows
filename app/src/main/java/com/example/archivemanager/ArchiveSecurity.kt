package com.example.archivemanager

import java.io.File

/**
 * Pure-Kotlin Archive security helpers (Zip Slip path traversal defense, extension warnings,
 * zip-bomb extraction size caps). Directly covered by JVM unit tests.
 */
object ArchiveSecurity {
    const val MAX_EXTRACTED_BYTES: Long = 250L * 1024 * 1024 // 250 MB safety cap
    const val MAX_ENTRY_COUNT: Int = 2_000

    private val SUSPICIOUS_EXTENSIONS = setOf(
        "apk", "dex", "so", "sh", "bat", "cmd", "exe", "msi", "js", "jar", "ps1", "vbs"
    )

    /** Resolves [entryName] safely inside [destDir]; returns null if path traversal is attempted. */
    fun resolveSafeEntry(destDir: File, entryName: String): File? {
        if (entryName.isBlank() || entryName.contains('\u0000')) return null
        val normalized = entryName.replace('\\', '/')
        if (normalized.startsWith("/") || Regex("^[A-Za-z]:").containsMatchIn(normalized)) return null
        val canonicalRoot = destDir.canonicalFile
        val target = File(canonicalRoot, normalized).canonicalFile
        val rootPath = canonicalRoot.path + File.separator
        return if (target.path.startsWith(rootPath) || target == canonicalRoot) target else null
    }

    fun isSuspiciousExtension(entryName: String): Boolean {
        val ext = entryName.substringAfterLast('.', "").lowercase()
        return ext in SUSPICIOUS_EXTENSIONS
    }

    fun isFormatSupported(fileName: String): Boolean {
        val lower = fileName.lowercase()
        return lower.endsWith(".zip") || lower.endsWith(".gz") || lower.endsWith(".gzip")
    }
}
