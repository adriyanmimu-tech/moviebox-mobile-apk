package com.example.ui.components

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import android.util.Log
import com.example.data.model.StreamOption
import com.example.data.remote.ServerHealthScorer

/**
 * Inspects device hardware decoders via MediaCodecList once at startup to determine:
 * - Maximum smooth hardware-decoded video resolution (2160p / 1440p / 1080p / 720p)
 * - Hardware support for HEVC (H.265), VP9, AV1, and Dolby/DTS audio formats
 * Used by both Media3 DefaultTrackSelector and smart quality selection so playback
 * picks the sharpest quality the device can decode smoothly without dropped frames.
 */
object HardwareCodecCapabilities {
    private const val TAG = "HardwareCodecs"

    data class DeviceProfile(
        val maxHardwareHeight: Int,
        val maxHardwareWidth: Int,
        val supportsHevcHardware: Boolean,
        val supportsVp9Hardware: Boolean,
        val supportsAv1Hardware: Boolean,
        val supportsAc3Hardware: Boolean,
        val supportsEac3Hardware: Boolean,
        val supportsDtsHardware: Boolean
    )

    val profile: DeviceProfile by lazy { inspectDeviceCodecs() }

    private fun inspectDeviceCodecs(): DeviceProfile {
        var maxH = 720
        var maxW = 1280
        var hevcHw = false
        var vp9Hw = false
        var av1Hw = false
        var ac3Hw = false
        var eac3Hw = false
        var dtsHw = false

        runCatching {
            val codecInfos = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            for (info in codecInfos) {
                if (info.isEncoder) continue
                val isHw = isHardwareDecoder(info)
                for (rawType in info.supportedTypes) {
                    val mime = rawType.lowercase()
                    when (mime) {
                        "video/avc", "video/hevc", "video/x-vnd.on2.vp9", "video/av01" -> {
                            if (isHw) {
                                if (mime == "video/hevc") hevcHw = true
                                if (mime == "video/x-vnd.on2.vp9") vp9Hw = true
                                if (mime == "video/av01") av1Hw = true
                                val caps = runCatching { info.getCapabilitiesForType(rawType)?.videoCapabilities }.getOrNull()
                                if (caps != null) {
                                    when {
                                        caps.isSizeSupported(3840, 2160) -> {
                                            if (maxH < 2160) {
                                                maxH = 2160
                                                maxW = 3840
                                            }
                                        }
                                        caps.isSizeSupported(2560, 1440) -> {
                                            if (maxH < 1440) {
                                                maxH = 1440
                                                maxW = 2560
                                            }
                                        }
                                        caps.isSizeSupported(1920, 1080) -> {
                                            if (maxH < 1080) {
                                                maxH = 1080
                                                maxW = 1920
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        "audio/ac3" -> if (isHw) ac3Hw = true
                        "audio/eac3", "audio/eac3-joc" -> if (isHw) eac3Hw = true
                        "audio/vnd.dts", "audio/vnd.dts.hd" -> if (isHw) dtsHw = true
                    }
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "MediaCodecList inspection fallback: ${err.message}")
            maxH = 1080
            maxW = 1920
        }

        val result = DeviceProfile(
            maxHardwareHeight = maxH,
            maxHardwareWidth = maxW,
            supportsHevcHardware = hevcHw,
            supportsVp9Hardware = vp9Hw,
            supportsAv1Hardware = av1Hw,
            supportsAc3Hardware = ac3Hw,
            supportsEac3Hardware = eac3Hw,
            supportsDtsHardware = dtsHw
        )
        Log.d(
            TAG,
            "Hardware profile: max=${result.maxHardwareWidth}x${result.maxHardwareHeight}, HEVC=$hevcHw, VP9=$vp9Hw, AV1=$av1Hw, AC3=$ac3Hw, EAC3=$eac3Hw, DTS=$dtsHw"
        )
        return result
    }

    fun isHardwareDecoder(info: MediaCodecInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return info.isHardwareAccelerated && !info.isSoftwareOnly
        }
        val name = info.name.lowercase()
        val isSoftware = name.startsWith("omx.google.") ||
            name.startsWith("c2.android.") ||
            name.contains(".sw.") ||
            name.contains("ffmpeg") ||
            name.contains("libav")
        return !isSoftware
    }

    /** Extracts vertical resolution height (e.g. 2160, 1080, 720, 480) from a stream's metadata. */
    fun extractStreamHeight(opt: StreamOption): Int {
        val text = "${opt.quality} ${opt.label}".lowercase()
        return when {
            text.contains("2160") || text.contains("4k") || text.contains("uhd") -> 2160
            text.contains("1440") || text.contains("2k") -> 1440
            text.contains("1080") || text.contains("fhd") -> 1080
            text.contains("720") -> 720
            text.contains("540") -> 540
            text.contains("480") || text.contains("sd") -> 480
            text.contains("360") -> 360
            text.contains("hd") -> 720
            else -> 720
        }
    }

    /** Checks if stream codec/resolution is smoothly supported by the device's hardware decoders. */
    fun isHardwareSmooth(opt: StreamOption): Boolean {
        val p = profile
        val h = extractStreamHeight(opt)
        if (h > p.maxHardwareHeight) return false
        val combined = "${opt.label} ${opt.format} ${opt.url}".lowercase()
        if ((combined.contains("av1") || combined.contains("av01")) && !p.supportsAv1Hardware) return false
        if ((combined.contains("hevc") || combined.contains("h265") || combined.contains("x265")) && !p.supportsHevcHardware && h >= 1080) {
            return false
        }
        return true
    }

    /**
     * Ranks candidate streams by hardware compatibility, crisp resolution (prefers 1080p on 1080p+ hardware,
     * 4K when preferred & supported, safely caps to 720p on older devices), HLS/adaptive efficiency,
     * and persistent ServerHealthScorer score.
     */
    fun rankStreamsForDevice(
        streams: List<StreamOption>,
        preferredQuality: String,
        isTvDevice: Boolean
    ): List<StreamOption> {
        if (streams.size <= 1) return streams
        val p = profile
        val pref = preferredQuality.trim().lowercase()
        val isAuto = pref.isBlank() || pref == "auto"
        val targetHeight = when {
            pref == "4k" || pref.contains("2160") -> minOf(2160, p.maxHardwareHeight)
            pref.contains("1080") -> minOf(1080, p.maxHardwareHeight)
            pref.contains("720") -> 720
            pref.contains("480") -> 480
            pref.contains("360") -> 360
            isAuto -> when {
                isTvDevice && p.maxHardwareHeight >= 2160 -> 1080
                p.maxHardwareHeight >= 1080 -> 1080
                else -> 720
            }
            else -> minOf(1080, p.maxHardwareHeight)
        }

        return streams.sortedByDescending { opt ->
            val h = extractStreamHeight(opt)
            val smooth = isHardwareSmooth(opt)
            val health = ServerHealthScorer.getScore(opt.url)
            val isHlsOrDash = opt.format.equals("HLS", ignoreCase = true) ||
                opt.format.equals("DASH", ignoreCase = true) ||
                opt.url.contains(".m3u8", ignoreCase = true) ||
                opt.url.contains(".mpd", ignoreCase = true)

            var score = health.toDouble()
            if (smooth) score += 60.0 else score -= 80.0
            // Strong match for target crisp resolution without overshooting hardware limits
            score += when {
                h == targetHeight -> 48.0
                h in 720..targetHeight -> 34.0
                h > targetHeight && smooth -> 24.0
                h >= 480 -> 12.0
                else -> 0.0
            }
            // Adaptive HLS/DASH streams start fast & scale smoothly on fluctuating networks
            if (isHlsOrDash) score += 10.0
            score
        }
    }
}
