package com.example.liquidglasswidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.PlaybackState
import android.os.SystemClock
import android.widget.RemoteViews
import java.util.Locale

/**
 * Builds the RemoteViews for every instance of the widget from whatever
 * MediaNotificationListenerService currently knows about Lark Player, and
 * pushes it to the AppWidgetManager. Called whenever the session, metadata
 * or playback state changes, and once a second while something is playing
 * so the progress bar and elapsed time keep moving.
 */
object WidgetUpdater {

    fun pushUpdate(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, NowPlayingWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(provider)
        if (ids.isEmpty()) return

        val controller = MediaNotificationListenerService.activeController
        val metadata = controller?.metadata
        val playback = controller?.playbackState

        val views = RemoteViews(context.packageName, R.layout.widget_black_glass)

        if (controller == null) {
            views.setTextViewText(R.id.song_title, context.getString(R.string.widget_no_session_title))
            views.setTextViewText(R.id.song_artist, context.getString(R.string.widget_no_session_subtitle))
            views.setImageViewResource(R.id.album_art, R.drawable.album_art_placeholder)
            views.setProgressBar(R.id.progress, 100, 0, false)
            views.setTextViewText(R.id.elapsed, "--:--")
            views.setTextViewText(R.id.remaining, "--:--")
            views.setImageViewResource(R.id.btn_play_pause, R.drawable.ic_play)
        } else {
            val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: context.getString(R.string.widget_unknown_title)
            val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: context.getString(R.string.widget_unknown_artist)
            views.setTextViewText(R.id.song_title, title)
            views.setTextViewText(R.id.song_artist, artist)

            val art: Bitmap? = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            if (art != null) {
                views.setImageViewBitmap(R.id.album_art, art)
            } else {
                views.setImageViewResource(R.id.album_art, R.drawable.album_art_placeholder)
            }

            val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            val position = playback?.let { estimatePosition(it) } ?: 0L
            val progressPercent = if (duration > 0) {
                ((position * 100) / duration).toInt().coerceIn(0, 100)
            } else 0

            views.setProgressBar(R.id.progress, 100, progressPercent, false)
            views.setTextViewText(R.id.elapsed, formatTime(position))
            views.setTextViewText(R.id.remaining, "-" + formatTime((duration - position).coerceAtLeast(0)))

            val isPlaying = playback?.state == PlaybackState.STATE_PLAYING
            views.setImageViewResource(
                R.id.btn_play_pause,
                if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
            )
        }

        views.setOnClickPendingIntent(R.id.btn_prev, actionPendingIntent(context, NowPlayingWidgetProvider.ACTION_PREV))
        views.setOnClickPendingIntent(R.id.btn_play_pause, actionPendingIntent(context, NowPlayingWidgetProvider.ACTION_PLAY_PAUSE))
        views.setOnClickPendingIntent(R.id.btn_next, actionPendingIntent(context, NowPlayingWidgetProvider.ACTION_NEXT))

        manager.updateAppWidget(provider, views)
    }

    private fun estimatePosition(state: PlaybackState): Long {
        if (state.state != PlaybackState.STATE_PLAYING) return state.position
        val elapsedSinceUpdate = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
        val speed = if (state.playbackSpeed == 0f) 1f else state.playbackSpeed
        return (state.position + (elapsedSinceUpdate * speed)).toLong().coerceAtLeast(0L)
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    private fun actionPendingIntent(context: Context, action: String): PendingIntent {
        val intent = Intent(context, NowPlayingWidgetProvider::class.java).apply {
            this.action = action
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, action.hashCode(), intent, flags)
    }
}
