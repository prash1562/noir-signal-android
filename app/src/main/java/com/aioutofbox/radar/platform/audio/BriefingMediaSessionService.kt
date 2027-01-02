package com.aioutofbox.radar.platform.audio

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.aioutofbox.radar.MainActivity
import com.aioutofbox.radar.R
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * Genuine Android Media3 foreground service hosting ExoPlayer + MediaSession for
 * background briefing & whole-article playback:
 * - Custom monochrome NOIR SIGNAL small notification icon
 * - Dynamic transport buttons: Rewind 10s / Forward 10s for single articles,
 *   Prev / Next when playing a multi-story Briefing queue
 * - Full audio focus, lock-screen controls, and headphone button support
 */
class BriefingMediaSessionService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setNotificationId(NOTIFICATION_ID)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_noir_signal_notif)
        setMediaNotificationProvider(notificationProvider)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_OFF
            }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val rewindButton = CommandButton.Builder()
            .setDisplayName("-10s")
            .setIconResId(android.R.drawable.ic_media_rew)
            .setSessionCommand(SessionCommand(CMD_REWIND_10, Bundle.EMPTY))
            .build()
        val forwardButton = CommandButton.Builder()
            .setDisplayName("+10s")
            .setIconResId(android.R.drawable.ic_media_ff)
            .setSessionCommand(SessionCommand(CMD_FORWARD_10, Bundle.EMPTY))
            .build()

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
                val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                    .buildUpon()
                    .add(SessionCommand(CMD_REWIND_10, Bundle.EMPTY))
                    .add(SessionCommand(CMD_FORWARD_10, Bundle.EMPTY))
                    .add(SessionCommand(CMD_MODE_SINGLE, Bundle.EMPTY))
                    .add(SessionCommand(CMD_MODE_QUEUE, Bundle.EMPTY))
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(sessionCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle,
            ): ListenableFuture<SessionResult> {
                val p = session.player
                when (customCommand.customAction) {
                    CMD_REWIND_10 -> {
                        val target = (p.currentPosition - SEEK_INCREMENT_MS).coerceAtLeast(0L)
                        p.seekTo(target)
                    }
                    CMD_FORWARD_10 -> {
                        val dur = p.duration.takeIf { it > 0L } ?: (p.currentPosition + SEEK_INCREMENT_MS)
                        val target = (p.currentPosition + SEEK_INCREMENT_MS).coerceAtMost(dur)
                        p.seekTo(target)
                    }
                    CMD_MODE_SINGLE -> {
                        session.setCustomLayout(ImmutableList.of(rewindButton, forwardButton))
                    }
                    CMD_MODE_QUEUE -> {
                        session.setCustomLayout(ImmutableList.of())
                    }
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
        }

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityIntent)
            .setCallback(callback)
            .setCustomLayout(ImmutableList.of(rewindButton, forwardButton))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "noir_briefing_media"
        const val NOTIFICATION_ID = 4102
        const val SEEK_INCREMENT_MS = 10_000L
        const val CMD_REWIND_10 = "com.aioutofbox.radar.audio.REWIND_10"
        const val CMD_FORWARD_10 = "com.aioutofbox.radar.audio.FORWARD_10"
        const val CMD_MODE_SINGLE = "com.aioutofbox.radar.audio.MODE_SINGLE"
        const val CMD_MODE_QUEUE = "com.aioutofbox.radar.audio.MODE_QUEUE"
    }
}
