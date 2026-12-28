package com.example.liquidglasswidget

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Bridges Lark Player's standard Android media session into the widget.
 *
 * This relies on nothing Lark-specific: any compliant Android music app
 * publishes a MediaSession so the system can show lock-screen / Bluetooth
 * controls, and this service reads that same session via the official
 * MediaSessionManager API. It requires the user to grant this app
 * Notification Access (Settings > Apps > Special app access > Notification
 * access), which is what unlocks android.permission.BIND_NOTIFICATION_
 * LISTENER_SERVICE and the ability to call getActiveSessions().
 */
class MediaNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "MediaListener"

        // Lark Player's package id (Lark Player Studio / DYWX).
        private const val TARGET_PACKAGE = "com.dywx.larkplayer"

        private const val TICK_MS = 1000L

        @Volatile
        var activeController: MediaController? = null
            private set
    }

    private lateinit var sessionManager: MediaSessionManager
    private val handler = Handler(Looper.getMainLooper())
    private var controllerCallback: MediaController.Callback? = null

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            bindToLarkPlayer(controllers)
        }

    private val tick = object : Runnable {
        override fun run() {
            // Drives the live progress bar / elapsed-time readout while a
            // session is active; harmless no-op when nothing is playing.
            WidgetUpdater.pushUpdate(applicationContext)
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        sessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val component = ComponentName(this, MediaNotificationListenerService::class.java)
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
            bindToLarkPlayer(sessionManager.getActiveSessions(component))
        } catch (e: SecurityException) {
            Log.e(TAG, "Notification access not granted yet", e)
        }
        handler.post(tick)
    }

    override fun onListenerDisconnected() {
        handler.removeCallbacks(tick)
        detachCallback()
        super.onListenerDisconnected()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Lark Player's media notification disappearing is a reasonable sign
        // its session may have gone away; re-check the active session list.
        if (sbn?.packageName == TARGET_PACKAGE) {
            handler.post { bindToLarkPlayer(safeActiveSessions()) }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // No-op: session changes (not individual notifications) drive updates.
    }

    private fun safeActiveSessions(): List<MediaController> {
        val component = ComponentName(this, MediaNotificationListenerService::class.java)
        return try {
            sessionManager.getActiveSessions(component)
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    private fun bindToLarkPlayer(controllers: List<MediaController>?) {
        val match = controllers?.firstOrNull { it.packageName == TARGET_PACKAGE }

        if (match != null && activeController != null &&
            match.sessionToken == activeController?.sessionToken
        ) {
            WidgetUpdater.pushUpdate(applicationContext)
            return
        }

        detachCallback()
        activeController = match

        if (match != null) {
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    WidgetUpdater.pushUpdate(applicationContext)
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    WidgetUpdater.pushUpdate(applicationContext)
                }

                override fun onSessionDestroyed() {
                    activeController = null
                    WidgetUpdater.pushUpdate(applicationContext)
                }
            }
            match.registerCallback(callback, handler)
            controllerCallback = callback
        }

        WidgetUpdater.pushUpdate(applicationContext)
    }

    private fun detachCallback() {
        controllerCallback?.let { cb -> activeController?.unregisterCallback(cb) }
        controllerCallback = null
    }
}
