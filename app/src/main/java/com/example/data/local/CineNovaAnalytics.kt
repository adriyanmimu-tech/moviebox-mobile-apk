package com.example.data.local

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.messaging.FirebaseMessaging

/**
 * Lightweight, crash-safe Firebase Analytics wrapper for tracking:
 * - Real-time online active users & session countries
 * - Unique app installs / app opens & version adoption
 * - Popular movies, series, anime, searches, and offline downloads
 */
object CineNovaAnalytics {
    private const val TAG = "CineNovaAnalytics"

    @Volatile
    private var analytics: FirebaseAnalytics? = null

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        runCatching {
            val googleAppIdRes = appCtx.resources.getIdentifier(
                "google_app_id",
                "string",
                appCtx.packageName
            )
            if (googleAppIdRes == 0) {
                Log.w(TAG, "google_app_id resource missing; analytics disabled for this build.")
                return
            }
            val fa = FirebaseAnalytics.getInstance(appCtx)
            fa.setAnalyticsCollectionEnabled(true)
            fa.setUserProperty("app_version", BuildConfig.VERSION_NAME.take(36))
            analytics = fa
            fa.logEvent(FirebaseAnalytics.Event.APP_OPEN, Bundle().apply {
                putString("version_name", BuildConfig.VERSION_NAME)
                putLong("version_code", BuildConfig.VERSION_CODE.toLong())
            })
            runCatching {
                FirebaseMessaging.getInstance().subscribeToTopic("cinenova_all")
            }
        }.onFailure { err ->
            Log.w(TAG, "Firebase Analytics init skipped: ${err.message}")
        }
    }

    fun logTabView(tabName: String) {
        val fa = analytics ?: return
        runCatching {
            fa.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, tabName.take(80))
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, "CineNovaMain")
            })
        }
    }

    fun logMediaOpen(title: String, mediaType: String, source: String) {
        val fa = analytics ?: return
        runCatching {
            fa.logEvent(FirebaseAnalytics.Event.SELECT_CONTENT, Bundle().apply {
                putString(FirebaseAnalytics.Param.ITEM_NAME, title.take(96))
                putString(FirebaseAnalytics.Param.CONTENT_TYPE, mediaType.take(40))
                putString("content_source", source.take(40))
            })
        }
    }

    fun logSearch(query: String) {
        val fa = analytics ?: return
        val clean = query.trim().take(80)
        if (clean.isBlank()) return
        runCatching {
            fa.logEvent(FirebaseAnalytics.Event.SEARCH, Bundle().apply {
                putString(FirebaseAnalytics.Param.SEARCH_TERM, clean)
            })
        }
    }

    fun logDownloadStarted(title: String, quality: String) {
        val fa = analytics ?: return
        runCatching {
            fa.logEvent("download_started", Bundle().apply {
                putString(FirebaseAnalytics.Param.ITEM_NAME, title.take(96))
                putString("quality", quality.ifBlank { "HD" }.take(24))
            })
        }
    }
}
