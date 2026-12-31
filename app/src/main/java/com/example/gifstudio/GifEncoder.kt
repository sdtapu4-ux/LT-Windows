package com.example.gifstudio

import java.io.OutputStream

/**
 * Pure-Kotlin, zero-dependency animated GIF89a encoder (LZW + 3-3-2 uniform 256-color palette).
 * Safe on low-RAM Android devices and testable on pure JVM without Android Bitmap dependencies!
 */
class GifEncoder(
    private val out: OutputStream,
    private val width: Int,
    private val height: Int,
    private val loopCount: Int = 0, // 0 = loop forever
) {
    private var headerWritten = false

    fun writeHeader() {
        if (headerWritten) return
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShort(width)
        writeShort(height)
        // Global color table flag (1) + color res (7) + sort (0) + size (7 => 256 colors)
        out.write(0xF7)
        out.write(0) // background color index
        out.write(0) // pixel aspect ratio
        // Write fixed 3-3-2 RGB global palette (256 entries)
        for (i in 0 until 256) {
            val r = ((i shr 5) and 0x07) * 255 / 7
            val g = ((i shr 2) and 0x07) * 255 / 7
            val b = (i and 0x03) * 255 / 3
            out.write(r)
            out.write(g)
            out.write(b)
        }
        // Netscape 2.0 looping extension
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0x03, 0x01))
        writeShort(loopCount.coerceAtLeast(0))
        out.write(0)
        headerWritten = true
    }

    /** Adds an ARGB pixel frame with delay in milliseconds. */
    fun addFrame(argbPixels: IntArray, delayMs: Int) {
        if (!headerWritten) writeHeader()
        val delayCs = (delayMs / 10).coerceAtLeast(2)
        // Graphic Control Extension
        out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x04))
        writeShort(delayCs)
        out.write(0) // transparent index
        out.write(0) // block terminator

        // Image Descriptor
        out.write(0x2C)
        writeShort(0)
        writeShort(0)
        writeShort(width)
        writeShort(height)
        out.write(0) // use global color table

        // Convert ARGB -> 3-3-2 palette indices
        val indices = ByteArray(width * height)
        for (i in indices.indices) {
            val p = argbPixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            indices[i] = (((r shr 5) shl 5) or ((g shr 5) shl 2) or (b shr 6)).toByte()
        }
        // Uncompressed-safe simple LZW encoding (minCodeSize = 8)
        encodeSimpleLzw(indices, 8)
    }

    fun finish() {
        if (!headerWritten) writeHeader()
        out.write(0x3B) // GIF Trailer
        out.flush()
    }

    private fun writeShort(v: Int) {
        out.write(v and 0xFF)
        out.write((v shr 8) and 0xFF)
    }

    /**
     * Emits valid GIF LZW stream using periodic clear codes so no complex hash table is needed
     * and memory remains O(1) — ideal for low-end devices.
     */
    private fun encodeSimpleLzw(pixels: ByteArray, minCodeSize: Int) {
        out.write(minCodeSize)
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        val codeBits = minCodeSize + 1 // 9-bit codes

        var bitBuf = 0
        var bitCount = 0
        val subBlock = ByteArray(255)
        var subLen = 0

        fun flushSubBlock() {
            if (subLen > 0) {
                out.write(subLen)
                out.write(subBlock, 0, subLen)
                subLen = 0
            }
        }

        fun writeCode(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeBits
            while (bitCount >= 8) {
                subBlock[subLen++] = (bitBuf and 0xFF).toByte()
                if (subLen == 255) flushSubBlock()
                bitBuf = bitBuf shr 8
                bitCount -= 8
            }
        }

        writeCode(clearCode)
        var emitted = 0
        for (b in pixels) {
            writeCode(b.toInt() and 0xFF)
            emitted++
            // Reset code table before hitting 512 entries
            if (emitted >= 250) {
                writeCode(clearCode)
                emitted = 0
            }
        }
        writeCode(eoiCode)
        if (bitCount > 0) {
            subBlock[subLen++] = (bitBuf and 0xFF).toByte()
        }
        flushSubBlock()
        out.write(0) // block terminator
    }
}
