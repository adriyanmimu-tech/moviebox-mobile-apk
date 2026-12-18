package com.example.data.local

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.data.model.MediaItem
import com.example.data.model.StreamOption
import com.example.data.remote.CinePulseApiClient
import com.example.data.remote.MovieBoxDirectClient
import com.example.ui.components.edgePopMediaOkHttpClient
import com.example.ui.components.h2MediaOkHttpClient
import com.example.ui.components.sharedMediaOkHttpClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Zero-permission, Play-policy compliant offline video download manager.
 * Saves videos into app-private external Movies directory (fallback: internal filesDir),
 * supports HTTP Range resume, multi-transport CDN failover, concurrency limiting,
 * immediate call cancellation, and startup reconciliation for interrupted rows.
 */
class VideoDownloadManager(
    context: Context,
    private val repository: LocalLibraryRepository
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val pausedIds = ConcurrentHashMap.newKeySet<String>()
    private val concurrencySemaphore = Semaphore(permits = MAX_CONCURRENT_DOWNLOADS)

    init {
        ensureDownloadNotificationChannel()
        scope.launch {
            reconcileInterruptedDownloads()
        }
    }

    private fun ensureDownloadNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                if (nm != null && nm.getNotificationChannel(DOWNLOAD_CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        DOWNLOAD_CHANNEL_ID,
                        "Offline Downloads",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Shows live download progress for saved movies and series"
                        setShowBadge(false)
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }
    }

    private fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun notifIdFor(downloadId: String): Int = 41000 + (downloadId.hashCode() and 0x0FFF)

    private fun postDownloadProgressNotification(
        downloadId: String,
        title: String,
        downloadedBytes: Long,
        totalBytes: Long
    ) {
        if (!canPostNotifications()) return
        runCatching {
            val pct = if (totalBytes > 0L) ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else -1
            val dlMb = downloadedBytes / (1024.0 * 1024.0)
            val contentText = if (totalBytes > 0L) {
                val totMb = totalBytes / (1024.0 * 1024.0)
                String.format(java.util.Locale.US, "%d%% • %.1f / %.1f MB", pct, dlMb, totMb)
            } else {
                String.format(java.util.Locale.US, "Downloading… %.1f MB", dlMb)
            }
            val builder = NotificationCompat.Builder(appContext, DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(title)
                .setContentText(contentText)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
            if (pct >= 0) {
                builder.setProgress(100, pct, false)
            } else {
                builder.setProgress(0, 0, true)
            }
            NotificationManagerCompat.from(appContext).notify(notifIdFor(downloadId), builder.build())
        }
    }

    private fun postDownloadFinishedNotification(downloadId: String, title: String, succeeded: Boolean, detail: String = "") {
        if (!canPostNotifications()) return
        runCatching {
            val builder = NotificationCompat.Builder(appContext, DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(
                    if (succeeded) android.R.drawable.stat_sys_download_done
                    else android.R.drawable.stat_notify_error
                )
                .setContentTitle(title)
                .setContentText(
                    if (succeeded) "Saved for offline playback in Vault"
                    else detail.ifBlank { "Download failed" }
                )
                .setAutoCancel(true)
                .setOngoing(false)
                .setProgress(0, 0, false)
                .setPriority(NotificationCompat.PRIORITY_LOW)
            NotificationManagerCompat.from(appContext).notify(notifIdFor(downloadId), builder.build())
        }
    }

    private fun cancelDownloadNotification(downloadId: String) {
        runCatching {
            NotificationManagerCompat.from(appContext).cancel(notifIdFor(downloadId))
        }
    }

    private suspend fun reconcileInterruptedDownloads() {
        runCatching {
            val current = repository.observeDownloads().firstOrNull().orEmpty()
            current.filter {
                it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
            }.forEach { orphan ->
                if (!activeJobs.containsKey(orphan.id)) {
                    repository.updateDownloadProgress(
                        id = orphan.id,
                        downloadedBytes = orphan.downloadedBytes,
                        totalBytes = orphan.totalBytes,
                        status = DownloadStatus.PAUSED,
                        errorMessage = ""
                    )
                }
            }
        }
    }

    private val offlineDir: File
        get() {
            val base = appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: appContext.filesDir
            val dir = File(base, "cinedor_offline")
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

    fun getAvailableDeviceBytes(): Long {
        return runCatching {
            val stat = StatFs(offlineDir.absolutePath)
            stat.availableBytes
        }.getOrDefault(0L)
    }

    private fun isOnWifi(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun startDownload(
        media: MediaItem,
        stream: StreamOption,
        isMovie: Boolean,
        season: Int,
        episode: Int,
        wifiOnly: Boolean = false
    ): Result<String> {
        val cleanUrl = stream.url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return Result.failure(IllegalArgumentException("Only direct HTTP/HTTPS videos can be downloaded."))
        }
        if (stream.format.equals("HLS", ignoreCase = true) ||
            stream.format.equals("DASH", ignoreCase = true) ||
            cleanUrl.contains(".m3u8", ignoreCase = true) ||
            cleanUrl.contains(".mpd", ignoreCase = true)
        ) {
            return Result.failure(IllegalArgumentException("Live HLS/DASH streams cannot be saved directly. Choose an MP4 quality."))
        }
        if (wifiOnly && !isOnWifi()) {
            return Result.failure(IllegalStateException("Wi-Fi only downloads enabled. Connect to Wi-Fi or update Settings."))
        }
        val availableBytes = getAvailableDeviceBytes()
        if (availableBytes in 1L until MIN_FREE_BYTES) {
            return Result.failure(IllegalStateException("Not enough storage space free (${formatBytesDisplay(availableBytes)} available)."))
        }

        val downloadId = buildDownloadId(media.id, media.title, isMovie, season, episode)
        val safeFileName = "${sanitizeLocalDocId(downloadId, "video")}.mp4"
        val finalFile = File(offlineDir, safeFileName)
        val referer = stream.headers["Referer"].orEmpty()
        val chosenQuality = stream.quality.ifBlank { "HD" }.take(32)

        val initialRecord = DownloadedMediaItem(
            id = downloadId,
            contentId = media.id.ifBlank { downloadId }.take(128),
            title = media.title.ifBlank { "Untitled Video" }.take(200),
            posterUrl = media.posterUrl.ifBlank { media.backdropUrl }.take(1024),
            mediaType = media.mediaType.wireValue,
            source = media.source.ifBlank { "moviebox" }.take(32),
            season = if (isMovie) 0 else season.coerceAtLeast(1),
            episode = if (isMovie) 0 else episode.coerceAtLeast(1),
            quality = chosenQuality,
            format = stream.format.ifBlank { "MP4" }.take(16),
            streamUrl = cleanUrl,
            refererHeader = referer,
            localFilePath = finalFile.absolutePath,
            totalBytes = 0L,
            downloadedBytes = 0L,
            status = DownloadStatus.QUEUED,
            errorMessage = "",
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis()
        )

        pausedIds.remove(downloadId)
        launchDownloadJob(initialRecord, stream.headers, resetPartIfStreamChanged = true)
        return Result.success(downloadId)
    }

    fun retryDownload(item: DownloadedMediaItem, wifiOnly: Boolean = false): Result<Unit> {
        if (wifiOnly && !isOnWifi()) {
            return Result.failure(IllegalStateException("Wi-Fi only downloads enabled. Connect to Wi-Fi or update Settings."))
        }
        val availableBytes = getAvailableDeviceBytes()
        if (availableBytes in 1L until MIN_FREE_BYTES) {
            return Result.failure(IllegalStateException("Not enough storage space free (${formatBytesDisplay(availableBytes)} available)."))
        }
        pausedIds.remove(item.id)
        val headers = buildMap {
            if (item.refererHeader.isNotBlank()) put("Referer", item.refererHeader)
        }
        launchDownloadJob(
            record = item.copy(
                status = DownloadStatus.QUEUED,
                errorMessage = "",
                updatedAtMillis = System.currentTimeMillis()
            ),
            extraHeaders = headers,
            resetPartIfStreamChanged = false
        )
        return Result.success(Unit)
    }

    fun pauseDownload(downloadId: String) {
        pausedIds.add(downloadId)
        activeCalls.remove(downloadId)?.cancel()
        activeJobs.remove(downloadId)?.cancel()
        scope.launch {
            val existing = repository.getDownloadById(downloadId) ?: return@launch
            if (existing.status != DownloadStatus.COMPLETED) {
                repository.updateDownloadProgress(
                    id = downloadId,
                    downloadedBytes = existing.downloadedBytes,
                    totalBytes = existing.totalBytes,
                    status = DownloadStatus.PAUSED,
                    errorMessage = ""
                )
            }
        }
    }

    fun deleteDownload(downloadId: String) {
        pausedIds.add(downloadId)
        activeCalls.remove(downloadId)?.cancel()
        cancelDownloadNotification(downloadId)
        val oldJob = activeJobs.remove(downloadId)
        oldJob?.cancel()
        scope.launch {
            runCatching { oldJob?.join() }
            val existing = repository.getDownloadById(downloadId)
            if (existing != null && existing.localFilePath.isNotBlank()) {
                val target = File(existing.localFilePath)
                runCatching { target.delete() }
                runCatching { File("${existing.localFilePath}.part").delete() }
            }
            repository.deleteDownloadRecord(downloadId)
            pausedIds.remove(downloadId)
        }
    }

    fun deleteAllDownloads() {
        val jobs = activeJobs.values.toList()
        activeCalls.values.forEach { it.cancel() }
        activeCalls.clear()
        jobs.forEach { it.cancel() }
        activeJobs.clear()
        pausedIds.clear()
        scope.launch {
            jobs.forEach { runCatching { it.join() } }
            runCatching {
                offlineDir.listFiles()?.forEach { file ->
                    if (file.isFile) file.delete()
                }
            }
            repository.clearDownloadRecords()
        }
    }

    private fun launchDownloadJob(
        record: DownloadedMediaItem,
        extraHeaders: Map<String, String>,
        resetPartIfStreamChanged: Boolean
    ) {
        activeCalls.remove(record.id)?.cancel()
        activeJobs.remove(record.id)?.cancel()

        val job = scope.launch {
            val previous = repository.getDownloadById(record.id)
            val partFile = File("${record.localFilePath}.part")
            val finalFile = File(record.localFilePath)
            if (resetPartIfStreamChanged && previous != null &&
                (previous.streamUrl != record.streamUrl || previous.quality != record.quality)
            ) {
                runCatching { partFile.delete() }
                runCatching { finalFile.delete() }
            }

            repository.upsertDownload(record)

            concurrencySemaphore.withPermit {
                if (!isActive || pausedIds.contains(record.id)) return@withPermit

                val existingPartBytes = if (partFile.exists()) partFile.length() else 0L
                val isHakunaCdn = record.streamUrl.contains(".hakunaymatata.com", ignoreCase = true) ||
                    record.streamUrl.contains(".aoneroom.com", ignoreCase = true)

                val clients = if (isHakunaCdn) {
                    listOf(sharedMediaOkHttpClient, edgePopMediaOkHttpClient, h2MediaOkHttpClient)
                } else {
                    listOf(sharedMediaOkHttpClient, h2MediaOkHttpClient)
                }

                var lastError = "Unable to connect to video server"
                var succeeded = false

                for (client in clients) {
                    if (!isActive || pausedIds.contains(record.id)) return@withPermit
                    try {
                        val resumeOffset = if (partFile.exists()) partFile.length() else 0L
                        val reqBuilder = Request.Builder()
                            .url(record.streamUrl)
                            .header("User-Agent", extraHeaders["User-Agent"] ?: MovieBoxDirectClient.CHROME_USER_AGENT)
                            .header("Accept", "*/*")

                        if (isHakunaCdn) {
                            MovieBoxDirectClient.CHROME_VIDEO_HEADERS.forEach { (k, v) ->
                                reqBuilder.header(k, v)
                            }
                            val ref = record.refererHeader.takeIf {
                                it.isNotBlank() && !it.contains("aoneroom.com", ignoreCase = true)
                            } ?: MovieBoxDirectClient.DEFAULT_REFERER
                            reqBuilder.header("Referer", ref)
                        } else if (record.refererHeader.isNotBlank()) {
                            reqBuilder.header("Referer", record.refererHeader)
                        }

                        if (record.streamUrl.startsWith(CinePulseApiClient.BASE_URL, ignoreCase = true)) {
                            val activeKey = CinePulseApiClient.currentActiveApiKey
                            if (activeKey.isNotBlank()) {
                                reqBuilder.header("x-api-key", activeKey)
                            }
                        }

                        extraHeaders.forEach { (k, v) ->
                            if (!k.equals("User-Agent", ignoreCase = true) &&
                                !k.equals("Referer", ignoreCase = true) &&
                                !k.equals("Origin", ignoreCase = true) &&
                                v.isNotBlank()
                            ) {
                                reqBuilder.header(k, v)
                            }
                        }

                        if (resumeOffset > 0L) {
                            reqBuilder.header("Range", "bytes=$resumeOffset-")
                        }

                        val call = client.newCall(reqBuilder.build())
                        activeCalls[record.id] = call
                        try {
                            call.execute().use { response ->
                                if (!response.isSuccessful && response.code != 206) {
                                    lastError = "Server returned HTTP ${response.code}"
                                    if (response.code == 416) {
                                        partFile.delete()
                                    }
                                    return@use
                                }

                                val body = response.body ?: run {
                                    lastError = "Empty video response"
                                    return@use
                                }

                                val isPartial = response.code == 206 && resumeOffset > 0L
                                val contentLen = body.contentLength()
                                val totalBytes = when {
                                    isPartial && contentLen > 0L -> resumeOffset + contentLen
                                    contentLen > 0L -> contentLen
                                    else -> record.totalBytes
                                }
                                var downloaded = if (isPartial) resumeOffset else 0L

                                if (!pausedIds.contains(record.id) && isActive) {
                                    repository.updateDownloadProgress(
                                        id = record.id,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes,
                                        status = DownloadStatus.DOWNLOADING
                                    )
                                }

                                finalFile.parentFile?.mkdirs()
                                FileOutputStream(partFile, isPartial).use { out ->
                                    body.byteStream().use { input ->
                                        val buffer = ByteArray(64 * 1024)
                                        var lastDbEmitMs = System.currentTimeMillis()
                                        var lastNotifEmitMs = 0L
                                        while (isActive && !pausedIds.contains(record.id)) {
                                            val read = input.read(buffer)
                                            if (read == -1) break
                                            out.write(buffer, 0, read)
                                            downloaded += read
                                            val now = System.currentTimeMillis()
                                            if (now - lastDbEmitMs >= 320L && isActive && !pausedIds.contains(record.id)) {
                                                lastDbEmitMs = now
                                                val effTotal = totalBytes.coerceAtLeast(downloaded)
                                                repository.updateDownloadProgress(
                                                    id = record.id,
                                                    downloadedBytes = downloaded,
                                                    totalBytes = effTotal,
                                                    status = DownloadStatus.DOWNLOADING
                                                )
                                                if (now - lastNotifEmitMs >= 950L) {
                                                    lastNotifEmitMs = now
                                                    postDownloadProgressNotification(record.id, record.title, downloaded, effTotal)
                                                }
                                            }
                                        }
                                        out.flush()
                                    }
                                }

                                if (!isActive || pausedIds.contains(record.id)) {
                                    cancelDownloadNotification(record.id)
                                    return@withPermit
                                }

                                if (finalFile.exists()) finalFile.delete()
                                val renamed = partFile.renameTo(finalFile)
                                if (!renamed) {
                                    partFile.copyTo(finalFile, overwrite = true)
                                    partFile.delete()
                                }

                                val finalSize = finalFile.length().coerceAtLeast(downloaded)
                                repository.updateDownloadProgress(
                                    id = record.id,
                                    downloadedBytes = finalSize,
                                    totalBytes = finalSize,
                                    status = DownloadStatus.COMPLETED,
                                    errorMessage = ""
                                )
                                postDownloadFinishedNotification(record.id, record.title, succeeded = true)
                                succeeded = true
                            }
                        } finally {
                            activeCalls.remove(record.id, call)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        if (pausedIds.contains(record.id) || !isActive) return@withPermit
                        lastError = e.localizedMessage ?: "Download interrupted"
                        Log.w(TAG, "Download attempt failed for ${record.title}: $lastError")
                    }

                    if (succeeded) break
                }

                if (!succeeded && isActive && !pausedIds.contains(record.id)) {
                    val partialBytes = if (partFile.exists()) partFile.length() else existingPartBytes
                    repository.updateDownloadProgress(
                        id = record.id,
                        downloadedBytes = partialBytes,
                        totalBytes = record.totalBytes,
                        status = DownloadStatus.FAILED,
                        errorMessage = lastError.take(140)
                    )
                    postDownloadFinishedNotification(record.id, record.title, succeeded = false, detail = lastError.take(80))
                }
            }
            activeJobs.remove(record.id)
        }

        activeJobs[record.id] = job
    }

    private companion object {
        const val TAG = "VideoDownloadMgr"
        const val DOWNLOAD_CHANNEL_ID = "cinenova_downloads"
        const val MAX_CONCURRENT_DOWNLOADS = 2
        const val MIN_FREE_BYTES = 50L * 1024L * 1024L
    }
}
