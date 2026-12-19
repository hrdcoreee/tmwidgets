package com.tmwidgets.app.media

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.view.KeyEvent
import com.tmwidgets.app.model.MediaSnapshot

object MediaControlHelper {

    fun hasNotificationListenerAccess(context: Context): Boolean {
        val cn = ComponentName(context, MediaNotificationListener::class.java)
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        return flat.split(':').any { it.equals(cn.flattenToString(), ignoreCase = true) ||
            it.equals(cn.flattenToShortString(), ignoreCase = true) }
    }

    fun getSnapshot(context: Context): MediaSnapshot {
        val hasAccess = hasNotificationListenerAccess(context)
        if (!hasAccess) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            return MediaSnapshot(
                title = "",
                artist = "",
                sourceApp = "",
                isPlaying = audio?.isMusicActive == true,
                positionSec = 0,
                durationSec = 0,
                hasNotificationAccess = false
            )
        }

        return runCatching {
            val mgr = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
                ?: return@runCatching emptySnapshot(hasAccess = true)
            val cn = ComponentName(context, MediaNotificationListener::class.java)
            val controllers = mgr.getActiveSessions(cn)
            val chosen = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()
                ?: return@runCatching emptySnapshot(hasAccess = true)

            extractSnapshot(context, chosen)
        }.getOrElse {
            emptySnapshot(hasAccess = hasAccess)
        }
    }

    fun extractSnapshot(context: Context, controller: MediaController): MediaSnapshot {
        val meta = controller.metadata
        val state = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val durationMs = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val posMs = state?.position ?: 0L
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING
        val sourceApp = runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(controller.packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrDefault(controller.packageName.substringAfterLast('.'))

        return MediaSnapshot(
            title = title,
            artist = artist,
            sourceApp = sourceApp,
            isPlaying = isPlaying,
            positionSec = (posMs / 1000L).toInt().coerceAtLeast(0),
            durationSec = (durationMs / 1000L).toInt().coerceAtLeast(0),
            hasNotificationAccess = true
        )
    }

    fun sendMediaKey(context: Context, keyCode: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
    }

    private fun emptySnapshot(hasAccess: Boolean) = MediaSnapshot(
        title = "",
        artist = "",
        sourceApp = "",
        isPlaying = false,
        positionSec = 0,
        durationSec = 0,
        hasNotificationAccess = hasAccess
    )
}
