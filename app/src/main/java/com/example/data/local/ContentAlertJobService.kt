package com.example.data.local

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.remote.MovieBoxDirectClient
import com.example.data.remote.RemoteConfigRepository
import com.example.data.remote.YouTubeFeedClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Zero-server background notification engine using Android's native JobScheduler.
 * Periodically checks for:
 *  1. Admin broadcast alerts in CineNova-Releases `config.json` (noticeEnabled + noticeMessage)
 *  2. Fresh hit / trending movies (MovieBox Direct)
 *  3. Newly uploaded Bangla Natoks (YouTube InnerTube)
 * Deduplicates via SharedPreferences so users never receive duplicate alerts.
 */
class ContentAlertJobService : JobService() {

    private val jobScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        val appCtx = applicationContext
        if (!ContentAlertScheduler.isAlertsEnabled(appCtx) || !ContentAlertScheduler.canPostNotifications(appCtx)) {
            jobFinished(params, false)
            return false
        }

        jobScope.launch {
            try {
                ContentAlertScheduler.checkAndNotifyNow(appCtx, respectCooldown = true)
            } catch (e: Exception) {
                Log.w(TAG, "Background content alert check failed: ${e.message}")
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        jobScope.cancel()
        return true
    }

    override fun onDestroy() {
        jobScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ContentAlertJob"
    }
}

object ContentAlertScheduler {
    private const val TAG = "ContentAlertSched"
    private const val JOB_ID = 77421
    private const val CHANNEL_ID = "cinenova_new_releases"
    private const val PREFS_NAME = "cinenova_alerts_prefs"
    private const val KEY_ALERTS_ENABLED = "alerts_enabled"
    private const val KEY_LAST_NOTICE_SIG = "last_notice_sig"
    private const val KEY_LAST_MOVIE_ID = "last_movie_id"
    private const val KEY_LAST_NATOK_ID = "last_natok_id"
    private const val KEY_LAST_AUTO_ALERT_MS = "last_auto_alert_ms"
    private const val PERIODIC_INTERVAL_MS = 4 * 60 * 60 * 1000L // Every 4 hours
    private const val AUTO_ALERT_COOLDOWN_MS = 3 * 60 * 60 * 1000L // Minimum 3h between auto alerts

    fun isAlertsEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ALERTS_ENABLED, true)
    }

    fun setAlertsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ALERTS_ENABLED, enabled)
            .apply()
        if (enabled) {
            schedule(context)
        } else {
            cancel(context)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "New Movies & Trending Alerts",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Notifies you when new hit movies, series, or Bangla natoks arrive"
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }
    }

    fun schedule(context: Context) {
        if (!isAlertsEnabled(context)) return
        ensureNotificationChannel(context)
        runCatching {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val existing = scheduler.getPendingJob(JOB_ID)
            if (existing != null) return
            val component = ComponentName(context, ContentAlertJobService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(PERIODIC_INTERVAL_MS)
                .setPersisted(false)
                .build()
            scheduler.schedule(info)
        }.onFailure {
            Log.w(TAG, "Unable to schedule ContentAlertJobService: ${it.message}")
        }
    }

    fun cancel(context: Context) {
        runCatching {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            scheduler?.cancel(JOB_ID)
        }
    }

    suspend fun checkAndNotifyNow(context: Context, respectCooldown: Boolean = true) {
        if (!isAlertsEnabled(context) || !canPostNotifications(context)) return
        ensureNotificationChannel(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // 1. Check Admin Broadcast Notice from CineNova-Releases config.json (fires immediately once)
        val remoteRes = runCatching { RemoteConfigRepository().fetchConfig("") }.getOrNull()
        val cfg = remoteRes?.config
        if (cfg != null && cfg.hasActiveNotice) {
            val noticeSig = "${cfg.noticeTitle}|${cfg.noticeMessage}".hashCode().toString()
            if (prefs.getString(KEY_LAST_NOTICE_SIG, "") != noticeSig) {
                prefs.edit().putString(KEY_LAST_NOTICE_SIG, noticeSig).apply()
                postContentNotification(
                    context = context,
                    notifId = 52001,
                    title = cfg.noticeTitle.ifBlank { "CineNova Update" },
                    body = cfg.noticeMessage
                )
                return
            }
        }

        val now = System.currentTimeMillis()
        val lastAuto = prefs.getLong(KEY_LAST_AUTO_ALERT_MS, 0L)
        if (respectCooldown && lastAuto > 0L && now - lastAuto < AUTO_ALERT_COOLDOWN_MS) {
            return
        }

        // 2. Check New Hit / Trending Movie
        val trendingMovies = runCatching { MovieBoxDirectClient().getTrending(page = 1, lang = "en", safeMode = true) }
            .getOrDefault(emptyList())
        val topMovie = trendingMovies.firstOrNull { it.id.isNotBlank() && it.title.isNotBlank() }
        if (topMovie != null) {
            val lastMovieId = prefs.getString(KEY_LAST_MOVIE_ID, "").orEmpty()
            if (lastMovieId.isBlank()) {
                // First seed: store current top movie silently so we alert on the NEXT new hit
                prefs.edit().putString(KEY_LAST_MOVIE_ID, topMovie.id).apply()
            } else if (lastMovieId != topMovie.id) {
                prefs.edit()
                    .putString(KEY_LAST_MOVIE_ID, topMovie.id)
                    .putLong(KEY_LAST_AUTO_ALERT_MS, now)
                    .apply()
                val yearSuffix = if (topMovie.year.isNotBlank()) " (${topMovie.year})" else ""
                postContentNotification(
                    context = context,
                    notifId = 52002,
                    title = "New Hit on CineNova: ${topMovie.title}$yearSuffix",
                    body = "Trending now in HD — tap to watch on CineNova."
                )
                return
            }
        }

        // 3. Check Brand-New Bangla Natok
        val latestNatoks = runCatching { YouTubeFeedClient().fetchNatokCatalog(page = 1, forceRefresh = true) }
            .getOrDefault(emptyList())
        val topNatok = latestNatoks.firstOrNull { it.id.isNotBlank() && it.title.isNotBlank() }
        if (topNatok != null) {
            val lastNatokId = prefs.getString(KEY_LAST_NATOK_ID, "").orEmpty()
            if (lastNatokId.isBlank()) {
                prefs.edit().putString(KEY_LAST_NATOK_ID, topNatok.id).apply()
            } else if (lastNatokId != topNatok.id) {
                prefs.edit()
                    .putString(KEY_LAST_NATOK_ID, topNatok.id)
                    .putLong(KEY_LAST_AUTO_ALERT_MS, now)
                    .apply()
                val channelSuffix = if (topNatok.country.isNotBlank()) " • ${topNatok.country}" else ""
                postContentNotification(
                    context = context,
                    notifId = 52003,
                    title = "New Bangla Natok: ${topNatok.title}",
                    body = "Just released$channelSuffix — tap to watch now."
                )
            }
        }
    }

    private fun postContentNotification(
        context: Context,
        notifId: Int,
        title: String,
        body: String
    ) {
        if (!canPostNotifications(context)) return
        runCatching {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_cinenova)
                .setColor(0xFFE50914.toInt())
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }
}
