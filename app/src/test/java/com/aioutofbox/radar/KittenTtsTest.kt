package com.aioutofbox.radar

import com.aioutofbox.radar.platform.audio.KittenOnnxSynthesizer
import com.aioutofbox.radar.platform.audio.KittenTextFrontend
import com.aioutofbox.radar.platform.audio.KittenVoiceManager
import com.aioutofbox.radar.platform.audio.KittenVoicePromptPolicy
import com.aioutofbox.radar.platform.audio.NpyZipReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class KittenTtsTest {

    private fun buildTestNpyV1(rows: Int, cols: Int, values: FloatArray): ByteArray {
        val headerStr = "{'descr': '<f4', 'fortran_order': False, 'shape': ($rows, $cols), }"
        val rawHeader = headerStr.toByteArray(Charsets.ISO_8859_1)
        val totalHeader = 10 + rawHeader.size + 1
        val padLen = (16 - (totalHeader % 16)) % 16
        val headerLen = rawHeader.size + padLen + 1

        val out = ByteArrayOutputStream()
        out.write(0x93)
        out.write("NUMPY".toByteArray(Charsets.US_ASCII))
        out.write(1) // major
        out.write(0) // minor
        val lenBuf = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(headerLen.toShort())
        out.write(lenBuf.array())
        out.write(rawHeader)
        repeat(padLen) { out.write(' '.code) }
        out.write('\n'.code)

        val dataBuf = ByteBuffer.allocate(values.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        values.forEach { dataBuf.putFloat(it) }
        out.write(dataBuf.array())
        return out.toByteArray()
    }

    @Test
    fun npyReaderParsesFloat32MatrixAndClampsRow() {
        val data = floatArrayOf(
            0.1f, 0.2f, 0.3f, 0.4f,
            1.1f, 1.2f, 1.3f, 1.4f,
        )
        val bytes = buildTestNpyV1(rows = 2, cols = 4, values = data)
        val matrix = NpyZipReader.parseNpyFloatMatrix(bytes)
        assertNotNull(matrix)
        assertEquals(2, matrix!!.rows)
        assertEquals(4, matrix.cols)
        assertEquals(0.3f, matrix.row(0)[2], 1e-6f)
        assertEquals(1.4f, matrix.row(99)[3], 1e-6f) // clamped to last row
    }

    @Test
    fun npyReaderRejectsInvalidMagic() {
        assertNull(NpyZipReader.parseNpyFloatMatrix(ByteArray(32) { 0x42 }))
    }

    @Test
    fun textFrontendNormalizesExpandsAndFramesTokens() {
        val vocab = mapOf(
            ' ' to 1L, ',' to 3L, '.' to 4L,
            'a' to 5L, 'b' to 6L, 'd' to 7L, 'e' to 8L, 'f' to 9L,
            'i' to 11L, 'k' to 12L, 'l' to 13L, 'm' to 14L, 'n' to 15L,
            'o' to 16L, 'p' to 17L, 'r' to 18L, 's' to 19L, 't' to 20L,
            'u' to 21L, 'v' to 22L, 'w' to 23L, 'ˈ' to 24L, 'ɪ' to 25L,
            'ɑ' to 26L, 'ɔ' to 27L, 'ɹ' to 28L, 'ʊ' to 29L, 'ə' to 30L,
            'ˌ' to 31L, 'ɛ' to 32L, 'ɡ' to 33L, 'z' to 34L, 'ŋ' to 35L,
            'ʃ' to 36L, 'ʒ' to 37L, 'θ' to 38L, 'ð' to 39L, 'h' to 40L,
            'j' to 41L, 'æ' to 42L, 'ʌ' to 43L,
        )
        val frontend = KittenTextFrontend(vocab = vocab, lexicon = emptyMap())

        val expanded = frontend.normalizeText("API cost is \$15 and 95% in 2027.")
        assertTrue(expanded.contains("dollars"))
        assertTrue(expanded.contains("percent"))
        assertTrue(expanded.contains("twenty twenty seven"))

        val noir = frontend.lookupWord("NOIR")
        assertTrue(noir.isNotBlank())
        val gpt = frontend.lookupWord("GPT")
        assertTrue(gpt.isNotBlank())
        val api = frontend.lookupWord("API")
        assertTrue(api.isNotBlank())
        val onnx = frontend.lookupWord("ONNX")
        assertTrue(onnx.isNotBlank())

        val tokens = frontend.tokenize("nˈɔɹ.")
        assertEquals(0L, tokens.first())
        assertEquals(10L, tokens[tokens.size - 2])
        assertEquals(0L, tokens.last())

        val chunks = frontend.chunkPhonemes("First sentence about NOIR. Second sentence about AI models.", maxChunkChars = 32)
        assertTrue(chunks.isNotEmpty())
    }

    @Test
    fun promptPolicyTriggersOnUseTwoAndRemindsOnceOnUseFive() {
        assertFalse(KittenVoicePromptPolicy.shouldPrompt(isInstalled = false, neverAskAgain = false, listenCount = 0, dismissCount = 0))
        assertFalse(KittenVoicePromptPolicy.shouldPrompt(isInstalled = false, neverAskAgain = false, listenCount = 1, dismissCount = 0))
        assertTrue(KittenVoicePromptPolicy.shouldPrompt(isInstalled = false, neverAskAgain = false, listenCount = 2, dismissCount = 0))
        assertTrue(KittenVoicePromptPolicy.shouldPrompt(isInstalled = false, neverAskAgain = false, listenCount = 3, dismissCount = 0))

        // After 1st dismissal, stay quiet until 5th use
        assertFalse(KittenVoicePromptPolicy.shouldPrompt(isInstalled = false, neverAskAgain = false, listenCount = 2, dismissCount = 1))
        assertFalse(KittenVoicePromptPolicy.shouldPrompt(isInstalled = false, neverAskAgain = false, listenCount = 4, dismissCount = 1))
        assertTrue(KittenVoicePromptPolicy.shouldPrompt(isInstalled = false, neverAskAgain = false, listenCount = 5, dismissCount = 1))

        // After 2nd dismissal, installed, or neverAskAgain: never prompt
        assertFalse(KittenVoicePromptPolicy.shouldPrompt(isInstalled = false, neverAskAgain = false, listenCount = 10, dismissCount = 2))
        assertFalse(KittenVoicePromptPolicy.shouldPrompt(isInstalled = true, neverAskAgain = false, listenCount = 10, dismissCount = 0))
        assertFalse(KittenVoicePromptPolicy.shouldPrompt(isInstalled = false, neverAskAgain = true, listenCount = 10, dismissCount = 0))
    }

    @Test
    fun defaultVoiceIsEleanorAndPackHasFourVoices() {
        assertEquals("eleanor", KittenVoiceManager.DEFAULT_VOICE_KEY)
        assertEquals("Eleanor", KittenVoiceManager.voiceDisplayName("eleanor"))
        assertEquals(4, KittenVoiceManager.AVAILABLE_VOICES.size)
        assertTrue(KittenVoiceManager.AVAILABLE_VOICES.any { it.key == "eleanor" })
    }

    @Test
    fun postProcessClampsAndWritesValid24kHzWavHeader() {
        val raw = FloatArray(1000) { if (it % 2 == 0) 2.5f else -2.5f }
        val processed = KittenOnnxSynthesizer.postProcessChunk(raw, longArrayOf(2, 6, 2), keepStart = false)
        assertTrue(processed.isNotEmpty())
        assertTrue(processed.size < raw.size)
        assertTrue(processed.all { it in -1f..1f })
        assertEquals(0f, processed.first(), 1e-5f)
        assertEquals(0f, processed.last(), 1e-5f)

        val tmp = File.createTempFile("kitten_test_", ".wav")
        try {
            KittenOnnxSynthesizer.writePcm16Wav(tmp, processed, sampleRate = 24_000)
            val bytes = tmp.readBytes()
            assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
            val sr = ByteBuffer.wrap(bytes, 24, 4).order(ByteOrder.LITTLE_ENDIAN).int
            assertEquals(24_000, sr)
            assertEquals(44 + processed.size * 2, bytes.size)
        } finally {
            tmp.delete()
        }
    }
}
