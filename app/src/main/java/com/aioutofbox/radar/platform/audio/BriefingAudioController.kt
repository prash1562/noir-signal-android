package com.aioutofbox.radar.platform.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.aioutofbox.radar.data.local.NoirPreferencesDataStore
import com.aioutofbox.radar.data.repository.EnrichmentRepository
import com.aioutofbox.radar.domain.engine.EditorialEngines
import com.aioutofbox.radar.domain.model.Story
import com.aioutofbox.radar.presentation.components.NoirAudioUiHelper
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import java.io.File
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class BriefingAudioState(
    val isPlaying: Boolean = false,
    val isSynthesizing: Boolean = false,
    val currentStoryId: String? = null,
    val currentTitle: String = "Ready to play briefing",
    val currentPoster: String = "",
    val currentPublisher: String = "",
    val activeVoiceLabel: String = "System Default",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val queueIndex: Int = 0,
    val queueSize: Int = 0,
    val chunkIndex: Int = 0,
    val chunkCount: Int = 0,
    val isSingleArticle: Boolean = false,
    val error: String? = null,
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Gapless chunked audio synthesis & playback engine:
 * - Reads the **full extended card** (title, publisher, summary, EnrichedIntel README/model card/
 *   paper abstract/article paragraphs, highlights, latest update).
 * - Uses fast-start sentence-boundary chunking: Chunk #1 (~12–15s) starts playing almost immediately;
 *   Chunks #2..N (~22–26s each) synthesize on `Dispatchers.Default` in the background and append
 *   seamlessly into Media3 ExoPlayer's playlist (`addMediaItem`) with zero audible wait.
 * - Supports both Kitten TTS 2 Pico (7.2M, Eleanor default) and unmodified Android System Default TTS.
 * - Attaches real article thumbnails (or branded NOIR SIGNAL emblem bitmap) and clean non-truncated
 *   metadata to the Android system media player card.
 */
@Singleton
class BriefingAudioController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val kittenVoiceManager: KittenVoiceManager,
    private val prefsStore: NoirPreferencesDataStore,
    private val enrichmentRepo: EnrichmentRepository,
    private val okHttpClient: OkHttpClient,
) : TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var progressJob: Job? = null
    private var synthesisJob: Job? = null
    private var prefetchJob: Job? = null
    private var queue: List<Story> = emptyList()
    private var singleArticleMode = false

    private val _state = MutableStateFlow(BriefingAudioState())
    val state: StateFlow<BriefingAudioState> = _state.asStateFlow()

    private val audioDir: File by lazy {
        File(context.cacheDir, "briefing_audio").apply { mkdirs() }
    }

    fun connectIfNeeded() {
        if (tts == null) {
            tts = TextToSpeech(context, this)
        }
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, BriefingMediaSessionService::class.java))
        controllerFuture = MediaController.Builder(context, token).buildAsync().also { future ->
            future.addListener(
                {
                    runCatching { future.get() }.getOrNull()?.let { controller ->
                        mediaController = controller
                        attachListener(controller)
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            ttsReady = true
        }
    }

    private fun attachListener(controller: MediaController) {
        controller.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _state.value = _state.value.copy(
                        isPlaying = isPlaying,
                        durationMs = controller.duration.coerceAtLeast(0L),
                    )
                    if (isPlaying) startProgressLoop() else progressJob?.cancel()
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val idx = controller.currentMediaItemIndex.coerceAtLeast(0)
                    _state.value = _state.value.copy(
                        chunkIndex = idx,
                        positionMs = 0L,
                        durationMs = controller.duration.coerceAtLeast(0L),
                    )
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        _state.value = _state.value.copy(
                            durationMs = controller.duration.coerceAtLeast(0L),
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                        )
                    } else if (playbackState == Player.STATE_ENDED) {
                        // Only advance to next story once all prefetched chunks have finished
                        val pendingMore = prefetchJob?.isActive == true
                        if (!pendingMore && !singleArticleMode && _state.value.queueIndex + 1 < queue.size) {
                            next()
                        } else if (!pendingMore) {
                            _state.value = _state.value.copy(isPlaying = false)
                        }
                    }
                }
            },
        )
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val c = mediaController ?: break
                _state.value = _state.value.copy(
                    positionMs = c.currentPosition.coerceAtLeast(0L),
                    durationMs = c.duration.coerceAtLeast(0L),
                )
                delay(350)
            }
        }
    }

    fun playQueue(stories: List<Story>, startIndex: Int = 0) {
        if (stories.isEmpty()) return
        connectIfNeeded()
        queue = stories.distinctBy { it.id }
        singleArticleMode = queue.size <= 1
        playIndex(startIndex.coerceIn(0, queue.lastIndex))
    }

    fun playStory(story: Story) {
        connectIfNeeded()
        queue = listOf(story)
        singleArticleMode = true
        playIndex(0)
    }

    fun togglePlayPause() {
        val c = mediaController
        if (c != null && c.mediaItemCount > 0) {
            if (c.isPlaying) c.pause() else c.play()
        } else if (queue.isNotEmpty()) {
            playIndex(_state.value.queueIndex.coerceIn(0, queue.lastIndex))
        }
    }

    fun next() {
        if (singleArticleMode || queue.size <= 1) {
            // In single-article mode, jump forward 10s cleanly
            val c = mediaController ?: return
            val dur = c.duration.takeIf { it > 0L } ?: (c.currentPosition + 10_000L)
            c.seekTo((c.currentPosition + 10_000L).coerceAtMost(dur))
            return
        }
        val nextIdx = _state.value.queueIndex + 1
        if (nextIdx < queue.size) {
            playIndex(nextIdx)
        } else {
            mediaController?.pause()
            mediaController?.seekTo(0)
            _state.value = _state.value.copy(isPlaying = false, positionMs = 0L)
        }
    }

    fun previous() {
        if (singleArticleMode || queue.size <= 1) {
            // In single-article mode, rewind 10s cleanly
            val c = mediaController ?: return
            c.seekTo((c.currentPosition - 10_000L).coerceAtLeast(0L))
            return
        }
        val prevIdx = (_state.value.queueIndex - 1).coerceAtLeast(0)
        playIndex(prevIdx)
    }

    fun seekToFraction(fraction: Float) {
        val c = mediaController ?: return
        val dur = c.duration.coerceAtLeast(0L)
        if (dur > 0) {
            val target = (dur * fraction.coerceIn(0f, 1f)).toLong()
            c.seekTo(target)
            _state.value = _state.value.copy(positionMs = target)
        }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.85f, 1.0f, 1.25f, 1.5f, 2.0f)
        val cur = _state.value.speed
        val next = speeds[(speeds.indexOfFirst { it == cur } + 1) % speeds.size]
        mediaController?.playbackParameters = PlaybackParameters(next)
        _state.value = _state.value.copy(speed = next)
    }

    private fun cancelActiveSynthesis() {
        synthesisJob?.cancel()
        synthesisJob = null
        prefetchJob?.cancel()
        prefetchJob = null
    }

    private fun playIndex(idx: Int) {
        val story = queue.getOrNull(idx) ?: return
        val cur = _state.value
        if (cur.isSynthesizing && cur.currentStoryId == story.id) return

        cancelActiveSynthesis()
        val publisherClean = story.publisher.substringBefore('·').trim().ifBlank { story.source.uppercase() }

        _state.value = _state.value.copy(
            isSynthesizing = true,
            isPlaying = false,
            currentStoryId = story.id,
            currentTitle = story.title,
            currentPoster = story.poster,
            currentPublisher = publisherClean,
            queueIndex = idx,
            queueSize = queue.size,
            chunkIndex = 0,
            chunkCount = 0,
            isSingleArticle = singleArticleMode,
            error = null,
            positionMs = 0L,
            durationMs = 0L,
        )

        synthesisJob = scope.launch {
            try {
                val prefs = prefsStore.preferences.first()
                val wantKitten = prefs.briefingVoiceEngine != "system" && kittenVoiceManager.isReady()
                val voiceKey = prefs.kittenVoiceKey.ifBlank { KittenVoiceManager.DEFAULT_VOICE_KEY }
                val expectedVoiceLabel = if (wantKitten) {
                    "${KittenVoiceManager.voiceDisplayName(voiceKey)} · Kitten Pico 7M"
                } else {
                    "System Default"
                }
                val isChromatic = prefs.themeId.equals("joyride", ignoreCase = true)
                _state.value = _state.value.copy(activeVoiceLabel = expectedVoiceLabel)

                // Fetch full extended card brief (fast timeout so offline/slow sources never stall TTS)
                val enriched = withTimeoutOrNull(3500L) {
                    runCatching { enrichmentRepo.enrich(story) }.getOrNull()
                }
                val fullScript = EditorialEngines.buildBriefingSpeechScript(story, enriched)
                val chunks = EditorialEngines.splitSpeechIntoChunks(
                    script = fullScript,
                    firstChunkWords = 40,
                    nextChunkWords = 68,
                ).ifEmpty { listOf(story.title) }

                _state.value = _state.value.copy(chunkCount = chunks.size)

                // Fetch/generate crisp 512x512 artwork in parallel with chunk 0 synthesis? Sequential is fine and fast.
                val artworkBytes = withContext(Dispatchers.IO) {
                    MediaArtworkHelper.resolveArtworkBytes(
                        okHttpClient = okHttpClient,
                        storyId = story.id,
                        posterUrl = story.poster,
                        isChromatic = isChromatic,
                    )
                }

                // Synthesize Chunk #0 immediately (~12–15s) for near-instant playback start!
                val (chunk0File, usedVoiceLabel) = synthesizeChunk(
                    storyId = story.id,
                    chunkIndex = 0,
                    chunkText = chunks[0],
                    wantKitten = wantKitten,
                    voiceKey = voiceKey,
                    expectedVoiceLabel = expectedVoiceLabel,
                )

                if (chunk0File == null || !chunk0File.exists() || chunk0File.length() == 0L) {
                    _state.value = _state.value.copy(
                        isSynthesizing = false,
                        error = "Speech synthesizer unavailable for audio briefing.",
                    )
                    return@launch
                }

                var controller = mediaController
                if (controller == null) {
                    delay(450)
                    controller = mediaController
                }
                if (controller == null) {
                    _state.value = _state.value.copy(
                        isSynthesizing = false,
                        error = "Media3 playback session still connecting. Tap Play again.",
                    )
                    return@launch
                }

                // Configure system media card transport mode: -10s/+10s for single article, Prev/Next for queue
                runCatching {
                    val modeCmd = if (singleArticleMode) {
                        BriefingMediaSessionService.CMD_MODE_SINGLE
                    } else {
                        BriefingMediaSessionService.CMD_MODE_QUEUE
                    }
                    controller.sendCustomCommand(SessionCommand(modeCmd, Bundle.EMPTY), Bundle.EMPTY)
                }

                val firstItem = buildMediaItem(
                    story = story,
                    publisherClean = publisherClean,
                    chunkIndex = 0,
                    totalChunks = chunks.size,
                    voiceLabel = usedVoiceLabel,
                    file = chunk0File,
                    artworkBytes = artworkBytes,
                )

                controller.setMediaItem(firstItem)
                controller.playbackParameters = PlaybackParameters(_state.value.speed)
                controller.prepare()
                controller.play()

                _state.value = _state.value.copy(
                    isSynthesizing = false,
                    isPlaying = true,
                    activeVoiceLabel = usedVoiceLabel,
                    chunkIndex = 0,
                    chunkCount = chunks.size,
                )

                // Background-generate remaining chunks (~22–26s each) and append gaplessly to ExoPlayer!
                if (chunks.size > 1) {
                    val sessionStoryId = story.id
                    prefetchJob = scope.launch {
                        val useKittenForRest = wantKitten && !usedVoiceLabel.contains("fallback", ignoreCase = true)
                        for (cIdx in 1 until chunks.size) {
                            if (!isActive || _state.value.currentStoryId != sessionStoryId) break
                            val (cFile, _) = synthesizeChunk(
                                storyId = sessionStoryId,
                                chunkIndex = cIdx,
                                chunkText = chunks[cIdx],
                                wantKitten = useKittenForRest,
                                voiceKey = voiceKey,
                                expectedVoiceLabel = usedVoiceLabel,
                            )
                            if (!isActive || _state.value.currentStoryId != sessionStoryId) break
                            if (cFile != null && cFile.exists() && cFile.length() > 1024L) {
                                val nextItem = buildMediaItem(
                                    story = story,
                                    publisherClean = publisherClean,
                                    chunkIndex = cIdx,
                                    totalChunks = chunks.size,
                                    voiceLabel = usedVoiceLabel,
                                    file = cFile,
                                    artworkBytes = artworkBytes,
                                )
                                mediaController?.addMediaItem(nextItem)
                            }
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isSynthesizing = false,
                    error = "Unable to prepare audio: ${e.message?.take(80) ?: "Try again."}",
                )
            }
        }
    }

    private fun buildMediaItem(
        story: Story,
        publisherClean: String,
        chunkIndex: Int,
        totalChunks: Int,
        voiceLabel: String,
        file: File,
        artworkBytes: ByteArray,
    ): MediaItem {
        val voiceShort = NoirAudioUiHelper.formatVoiceShortName(voiceLabel)
        val albumText = if (totalChunks > 1) {
            "$publisherClean · Part ${chunkIndex + 1}/$totalChunks"
        } else {
            publisherClean
        }
        val meta = MediaMetadata.Builder()
            .setTitle(story.title)
            .setArtist("NOIR SIGNAL · $voiceShort")
            .setAlbumTitle(albumText)
            .setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            .build()
        return MediaItem.Builder()
            .setMediaId("${story.id}_c$chunkIndex")
            .setUri(Uri.fromFile(file))
            .setMediaMetadata(meta)
            .build()
    }

    private suspend fun synthesizeChunk(
        storyId: String,
        chunkIndex: Int,
        chunkText: String,
        wantKitten: Boolean,
        voiceKey: String,
        expectedVoiceLabel: String,
    ): Pair<File?, String> {
        if (wantKitten) {
            val kittenFile = synthesizeChunkWithKitten(storyId, chunkIndex, chunkText, voiceKey)
            if (kittenFile != null && kittenFile.exists() && kittenFile.length() > 1024L) {
                return kittenFile to expectedVoiceLabel
            }
            return synthesizeChunkWithSystemTts(storyId, chunkIndex, chunkText) to "System Default (fallback)"
        }
        return synthesizeChunkWithSystemTts(storyId, chunkIndex, chunkText) to "System Default"
    }

    private suspend fun synthesizeChunkWithKitten(
        storyId: String,
        chunkIndex: Int,
        text: String,
        voiceKey: String,
    ): File? = withContext(Dispatchers.Default) {
        val safeName = storyId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val safeVoice = voiceKey.lowercase().replace(Regex("[^a-z0-9]"), "")
        val outFile = File(audioDir, "kitten_${safeVoice}_${safeName}_c$chunkIndex.wav")
        if (outFile.exists() && outFile.length() > 1024L) return@withContext outFile
        val synth = kittenVoiceManager.getSynthesizer() ?: return@withContext null
        synth.synthesizeToWav(
            text = text,
            voiceKey = safeVoice,
            speed = 1.0f,
            outFile = outFile,
        )
    }

    private suspend fun synthesizeChunkWithSystemTts(
        storyId: String,
        chunkIndex: Int,
        text: String,
    ): File? {
        val safeName = storyId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(audioDir, "default_${safeName}_c$chunkIndex.wav")
        if (outFile.exists() && outFile.length() > 1024L) return outFile

        var waits = 0
        while (!ttsReady && waits < 12) {
            delay(200)
            waits++
        }
        val engine = tts ?: return null
        if (!ttsReady) return null

        // Guarantee clean unmodified system voice defaults (no pitch/rate warping)
        runCatching {
            engine.setPitch(1.0f)
            engine.setSpeechRate(1.0f)
        }

        return suspendCancellableCoroutine { cont ->
            val utteranceId = "noir_${safeName}_c$chunkIndex"
            engine.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) {
                        if (id == utteranceId && cont.isActive) cont.resume(outFile)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        if (id == utteranceId && cont.isActive) cont.resume(null)
                    }
                    override fun onError(id: String?, errorCode: Int) {
                        if (id == utteranceId && cont.isActive) cont.resume(null)
                    }
                },
            )
            val result = engine.synthesizeToFile(text, Bundle(), outFile, utteranceId)
            if (result != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(null)
            }
        }
    }

    fun dismiss() {
        cancelActiveSynthesis()
        mediaController?.pause()
        mediaController?.clearMediaItems()
        progressJob?.cancel()
        queue = emptyList()
        singleArticleMode = false
        _state.value = BriefingAudioState()
    }
}
