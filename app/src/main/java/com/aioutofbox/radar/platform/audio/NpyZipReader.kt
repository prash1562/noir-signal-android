package com.aioutofbox.radar.platform.audio

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

/**
 * Pure Kotlin reader for uncompressed NumPy `.npy` (v1/v2, `<f4` little-endian float32) arrays
 * inside KittenTTS `voices_en.npz` archives. Zero NumPy or native Python dependencies required.
 */
object NpyZipReader {

    data class FloatMatrix(
        val rows: Int,
        val cols: Int,
        val data: FloatArray,
    ) {
        fun row(index: Int): FloatArray {
            val safe = index.coerceIn(0, (rows - 1).coerceAtLeast(0))
            val start = safe * cols
            return data.copyOfRange(start, start + cols)
        }
    }

    private val SHAPE_REGEX = Regex("""'shape'\s*:\s*\(\s*(\d+)\s*,\s*(\d+)\s*,?\s*\)""")

    fun listVoiceKeys(npzFile: File): List<String> = runCatching {
        ZipFile(npzFile).use { zip ->
            zip.entries().asSequence()
                .map { it.name }
                .filter { it.endsWith(".npy") }
                .map { it.removeSuffix(".npy").lowercase() }
                .toList()
        }
    }.getOrDefault(emptyList())

    fun readFloatMatrix(npzFile: File, voiceKey: String): FloatMatrix? = runCatching {
        val targetEntry = "${voiceKey.lowercase()}.npy"
        ZipFile(npzFile).use { zip ->
            val entry = zip.getEntry(targetEntry) ?: return null
            val bytes = zip.getInputStream(entry).use { it.readBytes() }
            parseNpyFloatMatrix(bytes)
        }
    }.getOrNull()

    fun parseNpyFloatMatrix(bytes: ByteArray): FloatMatrix? {
        if (bytes.size < 16) return null
        // Check NumPy magic: 0x93 'N' 'U' 'M' 'P' 'Y'
        if (bytes[0] != 0x93.toByte() ||
            bytes[1] != 'N'.code.toByte() ||
            bytes[2] != 'U'.code.toByte() ||
            bytes[3] != 'M'.code.toByte() ||
            bytes[4] != 'P'.code.toByte() ||
            bytes[5] != 'Y'.code.toByte()
        ) return null

        val major = bytes[6].toInt() and 0xFF
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val headerLen: Int
        val headerStart: Int
        if (major == 1) {
            headerLen = bb.getShort(8).toInt() and 0xFFFF
            headerStart = 10
        } else {
            headerLen = bb.getInt(8)
            headerStart = 12
        }
        if (headerLen <= 0 || headerStart + headerLen > bytes.size) return null
        val header = String(bytes, headerStart, headerLen, Charsets.ISO_8859_1)
        if (!header.contains("<f4") && !header.contains("float32")) return null

        val shapeMatch = SHAPE_REGEX.find(header) ?: return null
        val rows = shapeMatch.groupValues[1].toIntOrNull() ?: return null
        val cols = shapeMatch.groupValues[2].toIntOrNull() ?: return null
        val expectedFloats = rows * cols
        val dataStart = headerStart + headerLen
        if (dataStart + expectedFloats * 4 > bytes.size) return null

        val floats = FloatArray(expectedFloats)
        val dataBuf = ByteBuffer.wrap(bytes, dataStart, expectedFloats * 4).order(ByteOrder.LITTLE_ENDIAN)
        dataBuf.asFloatBuffer().get(floats)
        return FloatMatrix(rows = rows, cols = cols, data = floats)
    }
}
