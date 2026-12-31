package com.example.filecomparator

import java.io.InputStream
import java.security.MessageDigest

enum class DiffKind { SAME, ADDED, REMOVED, MODIFIED }

data class TextDiffLine(val lineNumber: Int, val kind: DiffKind, val leftText: String, val rightText: String)

data class BinaryCompareResult(
    val identical: Boolean,
    val leftSha256: String,
    val rightSha256: String,
    val leftBytes: Long,
    val rightBytes: Long,
    val firstDiffOffset: Long,
)

/**
 * Pure-Kotlin chunked binary comparator, SHA-256 checksum engine, and line-by-line text differ.
 * Never loads multi-GB files completely into RAM. Directly covered by JVM unit tests.
 */
object FileComparatorEngine {
    private const val CHUNK_SIZE = 64 * 1024

    fun compareStreams(left: InputStream, right: InputStream): BinaryCompareResult {
        val mdL = MessageDigest.getInstance("SHA-256")
        val mdR = MessageDigest.getInstance("SHA-256")
        val bufL = ByteArray(CHUNK_SIZE)
        val bufR = ByteArray(CHUNK_SIZE)
        var totalL = 0L
        var totalR = 0L
        var diffOffset = -1L

        while (true) {
            val nL = readFully(left, bufL)
            val nR = readFully(right, bufR)
            if (nL > 0) { mdL.update(bufL, 0, nL); totalL += nL }
            if (nR > 0) { mdR.update(bufR, 0, nR); totalR += nR }
            if (diffOffset == -1L) {
                val minN = minOf(nL, nR)
                for (i in 0 until minN) {
                    if (bufL[i] != bufR[i]) {
                        diffOffset = (totalL - nL) + i
                        break
                    }
                }
                if (diffOffset == -1L && nL != nR) {
                    diffOffset = minOf(totalL, totalR)
                }
            }
            if (nL == 0 && nR == 0) break
        }
        val shaL = mdL.digest().joinToString("") { "%02x".format(it) }
        val shaR = mdR.digest().joinToString("") { "%02x".format(it) }
        val identical = diffOffset == -1L && totalL == totalR && shaL == shaR
        return BinaryCompareResult(identical, shaL, shaR, totalL, totalR, diffOffset)
    }

    private fun readFully(stream: InputStream, buffer: ByteArray): Int {
        var offset = 0
        while (offset < buffer.size) {
            val read = stream.read(buffer, offset, buffer.size - offset)
            if (read <= 0) break
            offset += read
        }
        return offset
    }

    fun diffTextLines(leftText: String, rightText: String, maxLines: Int = 400): List<TextDiffLine> {
        val left = leftText.lines().take(maxLines)
        val right = rightText.lines().take(maxLines)
        val maxLen = maxOf(left.size, right.size)
        val out = mutableListOf<TextDiffLine>()
        for (i in 0 until maxLen) {
            val l = left.getOrNull(i)
            val r = right.getOrNull(i)
            val kind = when {
                l == r -> DiffKind.SAME
                l == null -> DiffKind.ADDED
                r == null -> DiffKind.REMOVED
                else -> DiffKind.MODIFIED
            }
            out.add(TextDiffLine(i + 1, kind, l.orEmpty(), r.orEmpty()))
        }
        return out
    }
}
