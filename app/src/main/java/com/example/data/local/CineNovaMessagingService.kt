package com.example.data.local

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.remote.RemoteConfigRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Handles instant Admin Push Notifications sent from Firebase Cloud Messaging (FCM).
 * Supports both Notification-type campaigns and custom `data` payloads (`title`, `body`, `url`).
 */
class CineNovaMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val appCtx = applicationContext
        ContentAlertScheduler.ensureNotificationChannel(appCtx)
        if (!ContentAlertScheduler.canPostNotifications(appCtx)) return

        val title = message.notification?.title?.takeIf { it.isNotBlank() }
            ?: message.data["title"]?.takeIf { it.isNotBlank() }
            ?: "CineNova"
        val body = message.notification?.body?.takeIf { it.isNotBlank() }
            ?: message.data["body"]?.takeIf { it.isNotBlank() }
            ?: message.data["message"]?.takeIf { it.isNotBlank() }
            ?: return

        val actionUrl = RemoteConfigRepository.sanitizeHttpsUrl(message.data["url"].orEmpty())
        val launchIntent = if (actionUrl.isNotBlank()) {
            Intent(Intent.ACTION_VIEW, Uri.parse(actionUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(appCtx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }

        val notifId = ((System.currentTimeMillis() / 1000L) and 0x7FFFFFFFL).toInt().coerceAtLeast(60000)
        val pendingIntent = PendingIntent.getActivity(
            appCtx,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runCatching {
            val notification = NotificationCompat.Builder(appCtx, "cinenova_new_releases")
                .setSmallIcon(R.drawable.ic_stat_cinenova)
                .setColor(0xFFE50914.toInt())
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            NotificationManagerCompat.from(appCtx).notify(notifId, notification)
        }.onFailure { err ->
            Log.w(TAG, "Failed to post FCM push notification: ${err.message}")
        }
    }

    companion object {
        private const val TAG = "CineNovaFCM"
    }
}
