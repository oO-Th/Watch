package com.othmane.watch

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OthmaneNotificationListener : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private val activeCallbacks = mutableMapOf<MediaController, MediaController.Callback>()

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachMediaControllers(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val component = ComponentName(this, OthmaneNotificationListener::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsListener, component)
            val current = mediaSessionManager?.getActiveSessions(component).orEmpty()
            attachMediaControllers(current)
        } catch (_: Exception) {
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Exception) {
        }
        clearMediaCallbacks()
    }

    private fun clearMediaCallbacks() {
        activeCallbacks.forEach { (controller, cb) ->
            try {
                controller.unregisterCallback(cb)
            } catch (_: Exception) {
            }
        }
        activeCallbacks.clear()
    }

    private fun attachMediaControllers(controllers: List<MediaController>) {
        clearMediaCallbacks()
        controllers.forEach { controller ->
            updateFromMetadata(controller.metadata)
            val callback = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    updateFromMetadata(metadata)
                }
            }
            controller.registerCallback(callback)
            activeCallbacks[controller] = callback
        }
    }

    private fun updateFromMetadata(metadata: MediaMetadata?) {
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: return
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: "موسيقى"
        WatchRepository.update {
            it.copy(mediaTitle = title, mediaArtist = artist)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        if (!WatchRepository.state.value.whatsappEnabled) return
        if (pkg == "com.whatsapp" || pkg == "com.whatsapp.w4b") {
            val extras = sbn.notification?.extras ?: return
            val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            if (sender.isNotEmpty() && text.isNotEmpty()) {
                val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                WatchRepository.addWhatsAppAlert(sender, text, time)
            }
        }
    }
}
