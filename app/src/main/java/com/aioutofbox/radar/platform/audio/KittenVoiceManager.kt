package com.aioutofbox.radar.platform.audio

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class KittenVoiceOption(
    val key: String,
    val name: String,
    val description: String,
)

data class KittenVoiceState(
    val isInstalled: Boolean = false,
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val statusText: String = "Not downloaded",
    val error: String? = null,
    val installedBytes: Long = 0L,
    val selectedVoiceKey: String = KittenVoiceManager.DEFAULT_VOICE_KEY,
)

/**
 * Pure JVM prompt rule: reminds users gently to download Eleanor (Kitten TTS 2 Pico)
 * after 2 uses of Briefing/Listen, with at most one final reminder on the 5th use if dismissed.
 */
object KittenVoicePromptPolicy {
    const val FIRST_PROMPT_COUNT = 2
    const val REMINDER_PROMPT_COUNT = 5
    const val MAX_DISMISSALS = 2

    fun shouldPrompt(
        isInstalled: Boolean,
        neverAskAgain: Boolean,
        listenCount: Int,
        dismissCount: Int,
    ): Boolean {
        if (isInstalled || neverAskAgain || dismissCount >= MAX_DISMISSALS) return false
        return when (dismissCount) {
            0 -> listenCount >= FIRST_PROMPT_COUNT
            1 -> listenCount >= REMINDER_PROMPT_COUNT
            else -> false
        }
    }
}

/**
 * Manages on-demand download, verification, storage, and deletion of **Kitten TTS 2 Pico (7.2M)**
 * English ONNX weights (`KittenML/kitten-tts-2-pico`, Apache 2.0, ~13.5 MB total).
 *
 * Models are NEVER bundled into the APK and NEVER auto-downloaded in the background.
 */
@Singleton
class KittenVoiceManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
) {
    private data class RemoteAsset(
        val url: String,
        val localName: String,
        val expectedBytes: Long,
    )

    private val modelDir: File by lazy {
        File(context.filesDir, "tts_models/kitten_pico_en").apply { mkdirs() }
    }

    val modelFile: File get() = File(modelDir, "kitten_tts_2_pico_en.onnx")
    val voicesFile: File get() = File(modelDir, "voices_en.npz")
    val lexiconFile: File get() = File(modelDir, "cmu_misaki_us.json")
    val vocabFile: File get() = File(modelDir, "vocab.json")

    private val assets = listOf(
        RemoteAsset("$HF_BASE/kitten_tts_2_pico_en.onnx", "kitten_tts_2_pico_en.onnx", 7_953_526L),
        RemoteAsset("$HF_BASE/voices_en.npz", "voices_en.npz", 2_089_952L),
        RemoteAsset("$HF_BASE/g2p/cmu_misaki_us.json", "cmu_misaki_us.json", 3_418_388L),
        RemoteAsset("$HF_BASE/vocab.json", "vocab.json", 1_313L),
    )

    val totalDownloadBytes: Long = assets.sumOf { it.expectedBytes }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null
    private var synthesizer: KittenOnnxSynthesizer? = null

    private val _state = MutableStateFlow(readDiskState())
    val state: StateFlow<KittenVoiceState> = _state.asStateFlow()

    private fun readDiskState(): KittenVoiceState {
        val allExist = modelFile.exists() && voicesFile.exists() && lexiconFile.exists() && vocabFile.exists()
        val bytes = if (allExist) {
            modelFile.length() + voicesFile.length() + lexiconFile.length() + vocabFile.length()
        } else 0L
        return KittenVoiceState(
            isInstalled = allExist && bytes > 5_000_000L,
            isDownloading = false,
            progress = if (allExist) 1f else 0f,
            statusText = if (allExist) "Installed · %.1f MB".format(bytes / (1024.0 * 1024.0)) else "Not downloaded (~13.5 MB)",
            installedBytes = bytes,
        )
    }

    fun refreshState() {
        if (!_state.value.isDownloading) {
            _state.value = readDiskState().copy(selectedVoiceKey = _state.value.selectedVoiceKey)
        }
    }

    fun isReady(): Boolean = readDiskState().isInstalled

    fun getSynthesizer(): KittenOnnxSynthesizer? {
        if (!isReady()) return null
        val existing = synthesizer
        if (existing != null) return existing
        return KittenOnnxSynthesizer(
            modelFile = modelFile,
            voicesFile = voicesFile,
            vocabFile = vocabFile,
            lexiconFile = lexiconFile,
        ).also { synthesizer = it }
    }

    fun startDownload() {
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch {
            _state.value = _state.value.copy(
                isDownloading = true,
                progress = 0.02f,
                error = null,
                statusText = "Connecting to Hugging Face…",
            )
            val dlClient = okHttpClient.newBuilder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .callTimeout(180, TimeUnit.SECONDS)
                .build()

            var completedBytes = 0L
            try {
                modelDir.mkdirs()
                for (asset in assets) {
                    val finalFile = File(modelDir, asset.localName)
                    if (finalFile.exists() && finalFile.length() >= (asset.expectedBytes * 0.9).toLong()) {
                        completedBytes += asset.expectedBytes
                        continue
                    }
                    val partFile = File(modelDir, "${asset.localName}.part")
                    partFile.delete()

                    _state.value = _state.value.copy(
                        statusText = "Downloading ${friendlyAssetName(asset.localName)}…",
                    )

                    val req = Request.Builder()
                        .url(asset.url)
                        .header("Accept", "*/*")
                        .build()

                    dlClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            error("HTTP ${resp.code} while downloading ${asset.localName}")
                        }
                        val body = resp.body ?: error("Empty response for ${asset.localName}")
                        val expected = body.contentLength().takeIf { it > 0L } ?: asset.expectedBytes
                        var written = 0L
                        val buf = ByteArray(32 * 1024)
                        body.byteStream().use { input ->
                            partFile.outputStream().buffered().use { output ->
                                while (true) {
                                    val n = input.read(buf)
                                    if (n == -1) break
                                    output.write(buf, 0, n)
                                    written += n
                                    val frac = ((completedBytes + written).toFloat() / totalDownloadBytes.toFloat())
                                        .coerceIn(0.02f, 0.99f)
                                    _state.value = _state.value.copy(
                                        progress = frac,
                                        statusText = "Downloading ${friendlyAssetName(asset.localName)} · ${(frac * 100).toInt()}%",
                                    )
                                }
                            }
                        }
                        if (written < minOf(expected / 2, asset.expectedBytes / 2)) {
                            partFile.delete()
                            error("Incomplete download for ${asset.localName}")
                        }
                    }

                    if (finalFile.exists()) finalFile.delete()
                    if (!partFile.renameTo(finalFile)) {
                        partFile.copyTo(finalFile, overwrite = true)
                        partFile.delete()
                    }
                    completedBytes += asset.expectedBytes
                }

                synthesizer?.release()
                synthesizer = null
                _state.value = readDiskState().copy(
                    statusText = "Eleanor ready · Kitten Pico 7M",
                    selectedVoiceKey = _state.value.selectedVoiceKey,
                )
            } catch (ce: CancellationException) {
                cleanupParts()
                _state.value = readDiskState().copy(
                    statusText = "Download cancelled",
                    selectedVoiceKey = _state.value.selectedVoiceKey,
                )
                throw ce
            } catch (e: Exception) {
                cleanupParts()
                _state.value = readDiskState().copy(
                    error = e.message?.take(120) ?: "Download failed. Check your connection and retry.",
                    statusText = "Download failed",
                    selectedVoiceKey = _state.value.selectedVoiceKey,
                )
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun deleteModel() {
        cancelDownload()
        synthesizer?.release()
        synthesizer = null
        runCatching {
            modelDir.listFiles()?.forEach { it.delete() }
        }
        // Also clear cached Kitten WAV files
        runCatching {
            File(context.cacheDir, "briefing_audio").listFiles()
                ?.filter { it.name.startsWith("kitten_") }
                ?.forEach { it.delete() }
        }
        _state.value = readDiskState().copy(selectedVoiceKey = _state.value.selectedVoiceKey)
    }

    private fun cleanupParts() {
        runCatching {
            modelDir.listFiles()?.filter { it.name.endsWith(".part") }?.forEach { it.delete() }
        }
    }

    private fun friendlyAssetName(name: String): String = when {
        name.endsWith(".onnx") -> "Kitten Pico 7M"
        name.endsWith(".npz") -> "Eleanor voice pack"
        name.contains("cmu_misaki") -> "English dictionary"
        else -> "voice config"
    }

    companion object {
        const val HF_BASE = "https://huggingface.co/KittenML/kitten-tts-2-pico/resolve/main"
        const val DEFAULT_VOICE_KEY = "eleanor"

        val AVAILABLE_VOICES = listOf(
            KittenVoiceOption("eleanor", "Eleanor", "Somber historian · Female"),
            KittenVoiceOption("edith", "Edith", "Soft & calm · Female"),
            KittenVoiceOption("otis", "Otis", "Warm blues baritone · Male"),
            KittenVoiceOption("frank", "Frank", "Gravelly veteran · Male"),
        )

        fun voiceDisplayName(key: String): String =
            AVAILABLE_VOICES.firstOrNull { it.key.equals(key, ignoreCase = true) }?.name ?: "Eleanor"
    }
}
