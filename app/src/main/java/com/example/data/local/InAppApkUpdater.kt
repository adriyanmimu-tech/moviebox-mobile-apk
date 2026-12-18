package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

enum class InstallLaunchResult {
    LAUNCHED,
    NEEDS_PERMISSION,
    FAILED
}

object InAppApkUpdater {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun isDirectApkUrl(url: String): Boolean {
        val clean = url.trim().lowercase().substringBefore("?")
        return clean.startsWith("https://") && clean.endsWith(".apk")
    }

    fun getDownloadedApkFile(context: Context): File {
        val dir = File(context.cacheDir, "updates").apply { if (!exists()) mkdirs() }
        return File(dir, "CineNova-update.apk")
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { if (!exists()) mkdirs() }
            val tempFile = File(dir, "CineNova-update.apk.tmp")
            val finalFile = File(dir, "CineNova-update.apk")
            if (tempFile.exists()) tempFile.delete()

            val request = Request.Builder()
                .url(apkUrl)
                .header("User-Agent", "CineNova-Updater/1.0")
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: throw IllegalStateException("Empty APK response")
                val total = body.contentLength()
                var downloaded = 0L
                var lastReportMs = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 80L || (total > 0L && downloaded >= total)) {
                                lastReportMs = now
                                onProgress(downloaded, total)
                            }
                        }
                        output.flush()
                    }
                }
                if (downloaded < 500_000L) {
                    tempFile.delete()
                    throw IllegalStateException("Downloaded file looks incomplete (${downloaded / 1024} KB)")
                }
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            // Guard against server metadata mismatch: never reinstall the same or older APK in a loop
            val apkVersionCode = readApkVersionCode(context, finalFile)
            if (apkVersionCode != null && apkVersionCode <= BuildConfig.VERSION_CODE.toLong()) {
                finalFile.delete()
                throw IllegalStateException("Already up to date (v${BuildConfig.VERSION_NAME}).")
            }

            finalFile
        }
    }

    @Suppress("DEPRECATION")
    private fun readApkVersionCode(context: Context, apkFile: File): Long? {
        return runCatching {
            val info = context.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
                ?: return@runCatching null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                info.versionCode.toLong()
            }
        }.getOrNull()
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun launchApkInstall(context: Context, apkFile: File): InstallLaunchResult {
        if (!apkFile.exists() || apkFile.length() < 500_000L) return InstallLaunchResult.FAILED
        if (!canInstallPackages(context)) {
            return InstallLaunchResult.NEEDS_PERMISSION
        }
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.LAUNCHED
        }.getOrDefault(InstallLaunchResult.FAILED)
    }
}
