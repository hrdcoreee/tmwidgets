package com.tmwidgets.app.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.tmwidgets.app.model.WidgetType
import com.tmwidgets.app.widget.WidgetRendererHelper

class MediaNotificationListener : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private val trackedControllers = mutableListOf<MediaController>()

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            WidgetRendererHelper.updateAllWidgetsOfType(this@MediaNotificationListener, WidgetType.MEDIA)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            WidgetRendererHelper.updateAllWidgetsOfType(this@MediaNotificationListener, WidgetType.MEDIA)
        }
    }

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        rebindControllers(controllers.orEmpty())
        WidgetRendererHelper.updateAllWidgetsOfType(this@MediaNotificationListener, WidgetType.MEDIA)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            sessionManager = mgr
            val cn = ComponentName(this, MediaNotificationListener::class.java)
            mgr.addOnActiveSessionsChangedListener(sessionsChangedListener, cn)
            rebindControllers(mgr.getActiveSessions(cn))
            WidgetRendererHelper.updateAllWidgetsOfType(this, WidgetType.MEDIA)
        }
    }

    override fun onListenerDisconnected() {
        runCatching {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            rebindControllers(emptyList())
        }
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Updates are driven via MediaController.Callback
    }

    private fun rebindControllers(next: List<MediaController>) {
        for (c in trackedControllers) {
            runCatching { c.unregisterCallback(controllerCallback) }
        }
        trackedControllers.clear()
        for (c in next) {
            runCatching {
                c.registerCallback(controllerCallback)
                trackedControllers.add(c)
            }
        }
    }
}
