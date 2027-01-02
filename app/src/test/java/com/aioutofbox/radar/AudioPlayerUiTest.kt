package com.aioutofbox.radar

import com.aioutofbox.radar.presentation.components.ListenButtonPhase
import com.aioutofbox.radar.presentation.components.NoirAudioUiHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioPlayerUiTest {

    @Test
    fun resolvesAllFourListenButtonPhasesAccurately() {
        assertEquals(
            ListenButtonPhase.IDLE,
            NoirAudioUiHelper.resolveListenPhase(
                currentStoryId = "other",
                storyId = "target",
                isPlaying = true,
                isSynthesizing = false,
            ),
        )
        assertEquals(
            ListenButtonPhase.PREPARING,
            NoirAudioUiHelper.resolveListenPhase(
                currentStoryId = "target",
                storyId = "target",
                isPlaying = false,
                isSynthesizing = true,
            ),
        )
        assertEquals(
            ListenButtonPhase.PLAYING,
            NoirAudioUiHelper.resolveListenPhase(
                currentStoryId = "target",
                storyId = "target",
                isPlaying = true,
                isSynthesizing = false,
            ),
        )
        assertEquals(
            ListenButtonPhase.PAUSED,
            NoirAudioUiHelper.resolveListenPhase(
                currentStoryId = "target",
                storyId = "target",
                isPlaying = false,
                isSynthesizing = false,
            ),
        )
    }

    @Test
    fun formatsVoiceShortNameAndMiniPlayerMetadata() {
        assertEquals("Eleanor", NoirAudioUiHelper.formatVoiceShortName("Eleanor · Kitten Pico 7M"))
        assertEquals("System", NoirAudioUiHelper.formatVoiceShortName("System Default"))
        assertEquals("System", NoirAudioUiHelper.formatVoiceShortName("System Default (fallback)"))
        assertEquals("Audio", NoirAudioUiHelper.formatVoiceShortName(""))

        assertEquals(
            "PREPARING · ELEANOR",
            NoirAudioUiHelper.formatMiniPlayerMeta(
                isSynthesizing = true,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                activeVoiceLabel = "Eleanor · Kitten Pico 7M",
            ),
        )
        assertEquals(
            "0:14 / 1:42 · ELEANOR",
            NoirAudioUiHelper.formatMiniPlayerMeta(
                isSynthesizing = false,
                isPlaying = true,
                positionMs = 14_000L,
                durationMs = 102_000L,
                activeVoiceLabel = "Eleanor · Kitten Pico 7M",
            ),
        )
        assertEquals(
            "PAUSED · SYSTEM",
            NoirAudioUiHelper.formatMiniPlayerMeta(
                isSynthesizing = false,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                activeVoiceLabel = "System Default",
            ),
        )
    }
}
