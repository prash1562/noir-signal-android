package com.aioutofbox.radar.platform.audio

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.roundToInt

/**
 * Genuine on-device ONNX Runtime synthesizer for **Kitten TTS 2 Pico** (7.2M params, Apache 2.0).
 * Runs purely on smartphone CPU (2 threads, no GPU / PyTorch / eSpeak-NG needed), producing
 * 24 kHz 16-bit mono PCM WAV audio ready for Media3 ExoPlayer.
 */
class KittenOnnxSynthesizer(
    private val modelFile: File,
    private val voicesFile: File,
    private val vocabFile: File,
    private val lexiconFile: File,
) {
    private var env: OrtEnvironment? = null
    private var session: OrtSession? = null
    private var frontend: KittenTextFrontend? = null
    private val voiceCache = HashMap<String, NpyZipReader.FloatMatrix>()

    @Synchronized
    private fun ensureLoaded(): Boolean {
        if (session != null && frontend != null) return true
        if (!modelFile.exists() || !voicesFile.exists() || !vocabFile.exists() || !lexiconFile.exists()) return false
        return runCatching {
            val ortEnv = OrtEnvironment.getEnvironment()
            val opts = OrtSession.SessionOptions().apply {
                setIntraOpNumThreads(2)
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
            }
            val ortSession = ortEnv.createSession(modelFile.absolutePath, opts)
            val fe = KittenTextFrontend.loadFromFiles(vocabFile, lexiconFile)
                ?: error("Failed to load KittenTTS vocab/lexicon")
            env = ortEnv
            session = ortSession
            frontend = fe
            true
        }.getOrElse {
            release()
            false
        }
    }

    @Synchronized
    fun synthesizeToWav(
        text: String,
        voiceKey: String,
        speed: Float = 1.0f,
        outFile: File,
    ): File? {
        if (!ensureLoaded()) return null
        val ortEnv = env ?: return null
        val ortSession = session ?: return null
        val fe = frontend ?: return null

        val pack = voiceCache.getOrPut(voiceKey.lowercase()) {
            NpyZipReader.readFloatMatrix(voicesFile, voiceKey) ?: return null
        }

        val chunks = fe.chunkPhonemes(text)
        if (chunks.isEmpty()) return null

        val gapSamples = (GAP_SECONDS * SAMPLE_RATE).toInt()
        val combined = ArrayList<Float>(SAMPLE_RATE * 8)

        return runCatching {
            chunks.forEachIndexed { idx, phonemes ->
                val tokens = fe.tokenize(phonemes)
                if (tokens.size <= 3) return@forEachIndexed
                val styleRow = pack.row(minOf(tokens.size - 1, pack.rows - 1))

                val inputIdsTensor = OnnxTensor.createTensor(ortEnv, LongBuffer.wrap(tokens), longArrayOf(1L, tokens.size.toLong()))
                val styleTensor = OnnxTensor.createTensor(ortEnv, FloatBuffer.wrap(styleRow), longArrayOf(1L, pack.cols.toLong()))
                val speedTensor = OnnxTensor.createTensor(ortEnv, FloatBuffer.wrap(floatArrayOf(speed.coerceIn(0.6f, 1.8f))), longArrayOf(1L))

                val inputs = mapOf(
                    "input_ids" to inputIdsTensor,
                    "style" to styleTensor,
                    "speed" to speedTensor,
                )

                val chunkWav: FloatArray = try {
                    ortSession.run(inputs).use { results ->
                        val rawWav = flattenFloatTensor(results.get("waveform").orElse(null)?.value)
                        val durArr = flattenLongTensor(results.get("durations").orElse(null)?.value)
                        postProcessChunk(rawWav, durArr, keepStart = (idx == 0))
                    }
                } finally {
                    inputIdsTensor.close()
                    styleTensor.close()
                    speedTensor.close()
                }

                if (chunkWav.isNotEmpty()) {
                    if (combined.isNotEmpty()) {
                        repeat(gapSamples) { combined.add(0f) }
                    }
                    for (sample in chunkWav) combined.add(sample)
                }
            }

            if (combined.isEmpty()) return null
            val pcm = FloatArray(combined.size) { combined[it] }
            outFile.parentFile?.mkdirs()
            writePcm16Wav(outFile, pcm, SAMPLE_RATE)
            outFile.takeIf { it.exists() && it.length() > 44L }
        }.getOrNull()
    }

    @Synchronized
    fun release() {
        runCatching { session?.close() }
        session = null
        frontend = null
        voiceCache.clear()
    }

    private fun flattenFloatTensor(value: Any?): FloatArray = when (value) {
        is FloatArray -> value
        is Array<*> -> {
            val list = ArrayList<Float>()
            fun collect(x: Any?) {
                when (x) {
                    is FloatArray -> for (f in x) list.add(f)
                    is Array<*> -> for (c in x) collect(c)
                }
            }
            collect(value)
            FloatArray(list.size) { list[it] }
        }
        else -> FloatArray(0)
    }

    private fun flattenLongTensor(value: Any?): LongArray = when (value) {
        is LongArray -> value
        is IntArray -> LongArray(value.size) { value[it].toLong() }
        is Array<*> -> {
            val list = ArrayList<Long>()
            fun collect(x: Any?) {
                when (x) {
                    is LongArray -> for (v in x) list.add(v)
                    is IntArray -> for (v in x) list.add(v.toLong())
                    is Array<*> -> for (c in x) collect(c)
                }
            }
            collect(value)
            LongArray(list.size) { list[it] }
        }
        else -> LongArray(0)
    }

    companion object {
        const val SAMPLE_RATE = 24_000
        private const val GAP_SECONDS = 0.15f

        /**
         * Matches KittenML `tiny` post-processing: clamp [-1, 1], trim silent lead/trail
         * frames using predicted token durations, and apply 5 ms linear fade-in/out.
         */
        fun postProcessChunk(raw: FloatArray, durations: LongArray, keepStart: Boolean): FloatArray {
            if (raw.isEmpty()) return raw
            var start = 0
            var end = raw.size
            if (durations.isNotEmpty()) {
                val totalDur = durations.sum().coerceAtLeast(1L)
                val spf = maxOf(1, (raw.size.toFloat() / totalDur.toFloat()).roundToInt())
                val lead = if (keepStart) 0 else maxOf(0, durations.first().toInt() - 1) * spf
                val trail = maxOf(0, durations.last().toInt() - 1) * spf
                if (lead + trail + spf < raw.size) {
                    start = lead
                    end = raw.size - trail
                }
            }
            val len = (end - start).coerceAtLeast(0)
            if (len == 0) return FloatArray(0)
            val out = FloatArray(len) { raw[start + it].coerceIn(-1f, 1f) }
            val fade = minOf(120, out.size / 8)
            for (i in 0 until fade) {
                val ramp = i.toFloat() / fade.toFloat()
                out[i] *= ramp
                out[out.lastIndex - i] *= ramp
            }
            return out
        }

        fun writePcm16Wav(outFile: File, samples: FloatArray, sampleRate: Int = SAMPLE_RATE) {
            val numSamples = samples.size
            val dataBytes = numSamples * 2
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(36 + dataBytes)
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16) // PCM chunk size
                putShort(1) // PCM format
                putShort(1) // Mono
                putInt(sampleRate)
                putInt(sampleRate * 2) // byte rate
                putShort(2) // block align
                putShort(16) // bits per sample
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(dataBytes)
            }.array()

            val pcmBytes = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
            for (s in samples) {
                val clamped = s.coerceIn(-1f, 1f)
                pcmBytes.putShort((clamped * 32767f).roundToInt().toShort())
            }

            outFile.outputStream().buffered().use { fos ->
                fos.write(header)
                fos.write(pcmBytes.array())
            }
        }
    }
}
