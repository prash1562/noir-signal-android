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
import androidx.media3.session.SessionToken
import com.aioutofbox.radar.domain.engine.EditorialEngines
import com.aioutofbox.radar.domain.model.Story
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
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
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val queueIndex: Int = 0,
    val queueSize: Int = 0,
    val error: String? = null,
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Coordinates on-device Android TTS synthesis using the user's unmodified system default voice
 * (pitch 1.0x, rate 1.0x) into cached WAV files played back via Media3 ExoPlayer inside
 * BriefingMediaSessionService. Provides real seek, progress, speed control, background playback,
 * audio focus, and media notification controls.
 */
@Singleton
class BriefingAudioController @Inject constructor(
    @ApplicationContext private val context: Context,
) : TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var progressJob: Job? = null
    private var queue: List<Story> = emptyList()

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

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        next()
                    } else if (playbackState == Player.STATE_READY) {
                        _state.value = _state.value.copy(
                            durationMs = controller.duration.coerceAtLeast(0L),
                        )
                    }
                }
            },
        )
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val c = mediaController
                if (c != null) {
                    _state.value = _state.value.copy(
                        positionMs = c.currentPosition.coerceAtLeast(0L),
                        durationMs = c.duration.coerceAtLeast(0L),
                    )
                }
                delay(250)
            }
        }
    }

    fun playQueue(stories: List<Story>, startIndex: Int = 0) {
        if (stories.isEmpty()) return
        connectIfNeeded()
        queue = stories
        val idx = startIndex.coerceIn(0, stories.lastIndex)
        playIndex(idx)
    }

    fun playStory(story: Story) {
        playQueue(listOf(story), 0)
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
        if (queue.isEmpty()) return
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
        if (queue.isEmpty()) return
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

    private fun playIndex(idx: Int) {
        val story = queue.getOrNull(idx) ?: return
        _state.value = _state.value.copy(
            isSynthesizing = true,
            currentStoryId = story.id,
            currentTitle = story.title,
            queueIndex = idx,
            queueSize = queue.size,
            error = null,
            positionMs = 0L,
        )

        scope.launch {
            val script = EditorialEngines.buildBriefingSpeechScript(story)
            val file = synthesizeStoryToWav(story.id, script)
            if (file == null || !file.exists() || file.length() == 0L) {
                _state.value = _state.value.copy(
                    isSynthesizing = false,
                    error = "Device speech synthesizer unavailable for audio briefing.",
                )
                return@launch
            }
            val controller = mediaController
            if (controller == null) {
                delay(400)
            }
            val activeController = mediaController
            if (activeController == null) {
                _state.value = _state.value.copy(
                    isSynthesizing = false,
                    error = "Media3 playback session still connecting. Tap Play again.",
                )
                return@launch
            }

            val meta = MediaMetadata.Builder()
                .setTitle(story.title)
                .setArtist("NOIR SIGNAL · ${story.publisher.substringBefore('·').trim()}")
                .setAlbumTitle("Audio Intelligence Briefing")
                .build()
            val item = MediaItem.Builder()
                .setMediaId(story.id)
                .setUri(Uri.fromFile(file))
                .setMediaMetadata(meta)
                .build()

            activeController.setMediaItem(item)
            activeController.playbackParameters = PlaybackParameters(_state.value.speed)
            activeController.prepare()
            activeController.play()
            _state.value = _state.value.copy(isSynthesizing = false, isPlaying = true)
        }
    }

    fun dismiss() {
        mediaController?.pause()
        mediaController?.clearMediaItems()
        progressJob?.cancel()
        queue = emptyList()
        _state.value = BriefingAudioState()
    }

    private suspend fun synthesizeStoryToWav(storyId: String, text: String): File? {
        val safeName = storyId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outFile = File(audioDir, "default_$safeName.wav")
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
            val utteranceId = "noir_$safeName"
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
            val result = engine.synthesizeToFile(text.take(3500), Bundle(), outFile, utteranceId)
            if (result != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(null)
            }
        }
    }
}
