package com.nakshmirg.loom.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.nakshmirg.loom.core.WidgetType
import com.nakshmirg.loom.widgets.WidgetUpdater

/**
 * Event-driven NotificationListenerService exposing active MediaSession metadata to the
 * Media Control widget without any background polling.
 */
class MediaListenerService : NotificationListenerService() {

    data class MediaSnapshot(
        val title: String = "Nothing playing",
        val artist: String = "Tap to open music",
        val isPlaying: Boolean = false,
        val albumArt: Bitmap? = null,
        val packageName: String? = null
    )

    private var controller: MediaController? = null

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateSnapshotFromController(controller)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateSnapshotFromController(controller)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        bindActiveSession()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        bindActiveSession()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        bindActiveSession()
    }

    override fun onDestroy() {
        controller?.unregisterCallback(callback)
        controller = null
        super.onDestroy()
    }

    private fun bindActiveSession() {
        try {
            val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            val comp = ComponentName(this, MediaListenerService::class.java)
            val sessions = mgr.getActiveSessions(comp)
            val chosen = sessions.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: sessions.firstOrNull()

            if (chosen?.sessionToken != controller?.sessionToken) {
                controller?.unregisterCallback(callback)
                controller = chosen
                controller?.registerCallback(callback)
            }
            activeController = controller
            updateSnapshotFromController(controller)
        } catch (_: SecurityException) {
            // Notification access not yet granted
        }
    }

    private fun updateSnapshotFromController(ctrl: MediaController?) {
        if (ctrl == null) {
            latestSnapshot = MediaSnapshot()
        } else {
            val md = ctrl.metadata
            val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?: "Unknown track"
            val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                ?: ""
            val rawArt = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            val art = rawArt?.let { src ->
                val max = 160
                if (src.width > max || src.height > max) {
                    val ratio = minOf(max.toFloat() / src.width, max.toFloat() / src.height)
                    Bitmap.createScaledBitmap(
                        src,
                        (src.width * ratio).toInt().coerceAtLeast(1),
                        (src.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else src
            }
            val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
            latestSnapshot = MediaSnapshot(
                title = title,
                artist = artist,
                isPlaying = playing,
                albumArt = art,
                packageName = ctrl.packageName
            )
        }
        WidgetUpdater.refreshType(applicationContext, WidgetType.MEDIA)
    }

    companion object {
        @Volatile
        var latestSnapshot: MediaSnapshot = MediaSnapshot()
            private set

        @Volatile
        private var activeController: MediaController? = null

        fun isPermissionGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?: return false
            return enabled.contains(context.packageName)
        }

        fun togglePlayPause() {
            val ctrl = activeController ?: return
            val state = ctrl.playbackState?.state
            if (state == PlaybackState.STATE_PLAYING) {
                ctrl.transportControls.pause()
            } else {
                ctrl.transportControls.play()
            }
        }

        fun skipNext() {
            activeController?.transportControls?.skipToNext()
        }

        fun skipPrevious() {
            activeController?.transportControls?.skipToPrevious()
        }
    }
}
