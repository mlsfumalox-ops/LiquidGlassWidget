package com.example.liquidglasswidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.media.session.PlaybackState

class NowPlayingWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.liquidglasswidget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.liquidglasswidget.ACTION_NEXT"
        const val ACTION_PREV = "com.example.liquidglasswidget.ACTION_PREV"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.pushUpdate(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.pushUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val controller = MediaNotificationListenerService.activeController ?: return

        when (intent.action) {
            ACTION_PLAY_PAUSE -> {
                val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                if (isPlaying) controller.transportControls.pause() else controller.transportControls.play()
            }
            ACTION_NEXT -> controller.transportControls.skipToNext()
            ACTION_PREV -> controller.transportControls.skipToPrevious()
            else -> return
        }

        // Reflect the change immediately; the controller callback will also
        // fire shortly after once Lark Player confirms the new state.
        WidgetUpdater.pushUpdate(context)
    }
}
