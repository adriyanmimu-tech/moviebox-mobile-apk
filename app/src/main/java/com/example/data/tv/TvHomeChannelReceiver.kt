package com.example.data.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.tvprovider.media.tv.TvContractCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles Android TV Home Screen Channel lifecycle broadcasts:
 * - INITIALIZE_PROGRAMS: creates & populates CineNova's default home channel right after install/reboot
 * - PREVIEW_PROGRAM_BROWSABLE_DISABLED: respects user removal of a recommended movie card
 * - WATCH_NEXT_PROGRAM_BROWSABLE_DISABLED: respects user dismissal of a Play Next card
 */
class TvHomeChannelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val appCtx = context?.applicationContext ?: return
        val action = intent?.action ?: return
        if (!TvHomeChannelManager.isSupportedOnDevice(appCtx)) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    TvContractCompat.ACTION_INITIALIZE_PROGRAMS -> {
                        TvHomeChannelManager.initializeDefaultChannelFromCache(appCtx)
                    }
                    TvContractCompat.ACTION_PREVIEW_PROGRAM_BROWSABLE_DISABLED -> {
                        val programId = intent.getLongExtra(TvContractCompat.EXTRA_PREVIEW_PROGRAM_ID, -1L)
                        if (programId > 0L) {
                            TvHomeChannelManager.recordDismissedPreviewProgram(appCtx, programId)
                        }
                    }
                    TvContractCompat.ACTION_WATCH_NEXT_PROGRAM_BROWSABLE_DISABLED -> {
                        val programId = intent.getLongExtra(TvContractCompat.EXTRA_WATCH_NEXT_PROGRAM_ID, -1L)
                        if (programId > 0L) {
                            TvHomeChannelManager.recordDismissedWatchNextProgram(appCtx, programId)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
