package com.example.ui.components

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Studio-grade cinema audio DSP engine for ExoPlayer audio sessions.
 *
 * Uses Android's multi-band DynamicsProcessing (10-band studio EQ + 4-band compressor + limiter)
 * paired with hardware Virtualizer (3D spatial surround), BassBoost, and LoudnessEnhancer.
 * Falls back cleanly to a tuned hardware Equalizer on Android 7/8 or OEMs lacking DynamicsProcessing.
 */
internal object DolbyAudioEngine {

    private val BAND_CUTOFFS_HZ = floatArrayOf(
        48f, 95f, 190f, 380f, 780f, 1600f, 3200f, 6400f, 12500f, 20000f
    )

    private val MBC_CUTOFFS_HZ = floatArrayOf(180f, 1100f, 4800f, 20000f)

    internal class SessionHandle(
        private val loudness: LoudnessEnhancer?,
        private val dynamics: Any?,
        private val equalizer: Equalizer?,
        private val virtualizer: Virtualizer?,
        private val bassBoost: BassBoost?,
    ) {
        fun release() {
            runCatching { loudness?.release() }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { (dynamics as? DynamicsProcessing)?.release() }
            }
            runCatching { equalizer?.release() }
            runCatching { virtualizer?.release() }
            runCatching { bassBoost?.release() }
        }
    }

    fun attach(
        audioSessionId: Int,
        profile: DolbyAudioProfile,
        boostLevel: AudioBoostLevel,
    ): SessionHandle {
        val loudness = runCatching {
            LoudnessEnhancer(audioSessionId).apply {
                if (boostLevel != AudioBoostLevel.OFF) {
                    setTargetGain(boostLevel.gainMb)
                    enabled = true
                } else {
                    enabled = false
                }
            }
        }.getOrNull()

        val dynamics = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            (profile != DolbyAudioProfile.OFF || boostLevel != AudioBoostLevel.OFF)
        ) {
            runCatching { createDynamicsProcessing(audioSessionId, profile, boostLevel) }.getOrNull()
        } else {
            null
        }

        // Only attach legacy Equalizer when DynamicsProcessing isn't active to prevent OEM effect conflicts
        val equalizer = if (dynamics == null && profile != DolbyAudioProfile.OFF) {
            runCatching { createFallbackEqualizer(audioSessionId, profile) }.getOrNull()
        } else {
            null
        }

        val virtualizerStrength: Short = when (profile) {
            DolbyAudioProfile.OFF -> 0
            DolbyAudioProfile.DOLBY_CINEMA -> 820
            DolbyAudioProfile.DOLBY_ATMOS -> 960
            DolbyAudioProfile.VOICE_CLARITY -> 380
            DolbyAudioProfile.BASS_BOOST -> 640
        }

        val virtualizer = if (virtualizerStrength > 0) {
            runCatching {
                Virtualizer(0, audioSessionId).apply {
                    if (strengthSupported) {
                        setStrength(virtualizerStrength)
                    }
                    runCatching { forceVirtualizationMode(Virtualizer.VIRTUALIZATION_MODE_AUTO) }
                    enabled = true
                }
            }.getOrNull()
        } else {
            null
        }

        val bassStrength: Short = when (profile) {
            DolbyAudioProfile.OFF -> 0
            DolbyAudioProfile.DOLBY_CINEMA -> 460
            DolbyAudioProfile.DOLBY_ATMOS -> 520
            DolbyAudioProfile.VOICE_CLARITY -> 0
            DolbyAudioProfile.BASS_BOOST -> 860
        }

        val bassBoost = if (bassStrength > 0) {
            runCatching {
                BassBoost(0, audioSessionId).apply {
                    if (strengthSupported) {
                        setStrength(bassStrength)
                    }
                    enabled = true
                }
            }.getOrNull()
        } else {
            null
        }

        return SessionHandle(loudness, dynamics, equalizer, virtualizer, bassBoost)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun createDynamicsProcessing(
        audioSessionId: Int,
        profile: DolbyAudioProfile,
        boostLevel: AudioBoostLevel,
    ): DynamicsProcessing {
        val builder = DynamicsProcessing.Config.Builder(
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
            2,
            true,
            BAND_CUTOFFS_HZ.size,
            true,
            MBC_CUTOFFS_HZ.size,
            false,
            0,
            true
        )

        val eqGainsDb: FloatArray = when (profile) {
            DolbyAudioProfile.OFF -> floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
            DolbyAudioProfile.DOLBY_CINEMA -> floatArrayOf(5.0f, 6.2f, 3.8f, 1.0f, -0.5f, 1.5f, 4.2f, 5.8f, 6.5f, 5.2f)
            DolbyAudioProfile.DOLBY_ATMOS -> floatArrayOf(5.8f, 6.8f, 3.4f, 0.4f, -1.0f, 2.2f, 4.8f, 7.0f, 8.2f, 7.5f)
            DolbyAudioProfile.VOICE_CLARITY -> floatArrayOf(-3.5f, -2.5f, -1.5f, 0.8f, 3.2f, 6.0f, 7.2f, 5.5f, 3.0f, 1.5f)
            DolbyAudioProfile.BASS_BOOST -> floatArrayOf(9.5f, 10.5f, 7.5f, 3.5f, 0.5f, 0.8f, 2.4f, 3.8f, 4.2f, 3.5f)
        }

        val eq = DynamicsProcessing.Eq(true, true, BAND_CUTOFFS_HZ.size)
        for (i in BAND_CUTOFFS_HZ.indices) {
            eq.setBand(i, DynamicsProcessing.EqBand(true, BAND_CUTOFFS_HZ[i], eqGainsDb[i]))
        }

        val mbc = DynamicsProcessing.Mbc(true, true, MBC_CUTOFFS_HZ.size)
        val mbcActive = profile != DolbyAudioProfile.OFF
        val mbcSettings = when (profile) {
            DolbyAudioProfile.VOICE_CLARITY -> arrayOf(
                floatArrayOf(2.0f, -24f, 0f, 0f),
                floatArrayOf(2.8f, -26f, 2.0f, 3.0f),
                floatArrayOf(2.5f, -22f, 1.5f, 2.2f),
                floatArrayOf(2.0f, -20f, 0.5f, 1.0f),
            )
            DolbyAudioProfile.BASS_BOOST -> arrayOf(
                floatArrayOf(2.6f, -20f, 2.0f, 3.5f),
                floatArrayOf(2.0f, -22f, 0.5f, 1.0f),
                floatArrayOf(2.2f, -20f, 1.0f, 1.8f),
                floatArrayOf(2.0f, -18f, 0.8f, 1.5f),
            )
            else -> arrayOf(
                // Warm sub-bass lift + tight cinema dynamic compression + crisp air shimmer
                floatArrayOf(2.5f, -22f, 1.5f, 2.8f),
                floatArrayOf(2.4f, -24f, 1.0f, 2.2f),
                floatArrayOf(2.8f, -25f, 1.8f, 3.2f),
                floatArrayOf(2.2f, -21f, 1.2f, 2.4f),
            )
        }

        for (i in MBC_CUTOFFS_HZ.indices) {
            val s = mbcSettings[i]
            mbc.setBand(
                i,
                DynamicsProcessing.MbcBand(
                    mbcActive,
                    MBC_CUTOFFS_HZ[i],
                    6.0f,   // attackMs
                    140.0f, // releaseMs
                    s[0],   // ratio
                    s[1],   // thresholdDb
                    8.0f,   // kneeWidthDb
                    -72.0f, // noiseGateDb
                    1.0f,   // expanderRatio
                    if (mbcActive) s[2] else 0f, // preGainDb
                    if (mbcActive) s[3] else 0f  // postGainDb
                )
            )
        }

        // Brickwall safety limiter prevents distortion even at +150% boost
        val limiterPostGain = when {
            boostLevel != AudioBoostLevel.OFF -> 1.5f
            profile != DolbyAudioProfile.OFF -> 1.2f
            else -> 0f
        }
        val limiter = DynamicsProcessing.Limiter(
            true,
            true,
            0,
            2.0f,   // fast attackMs
            80.0f,  // smooth releaseMs
            12.0f,  // strong brickwall ratio
            -0.8f,  // threshold dBFS
            limiterPostGain
        )

        val config = builder
            .setPreEqAllChannelsTo(eq)
            .setMbcAllChannelsTo(mbc)
            .setLimiterAllChannelsTo(limiter)
            .setInputGainAllChannelsTo(if (profile != DolbyAudioProfile.OFF) 1.5f else 0f)
            .build()

        return DynamicsProcessing(0, audioSessionId, config).apply {
            enabled = true
        }
    }

    private fun createFallbackEqualizer(
        audioSessionId: Int,
        profile: DolbyAudioProfile,
    ): Equalizer {
        return Equalizer(0, audioSessionId).apply {
            val range = bandLevelRange
            val minMb = range?.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range?.getOrNull(1)?.toInt() ?: 1500
            val bands = numberOfBands.toInt()
            for (b in 0 until bands) {
                val freqHz = getCenterFreq(b.toShort()) / 1000
                val targetMb = when (profile) {
                    DolbyAudioProfile.DOLBY_CINEMA -> when {
                        freqHz <= 120 -> 650
                        freqHz <= 400 -> 200
                        freqHz <= 1000 -> 120
                        freqHz <= 4000 -> 580
                        else -> 720
                    }
                    DolbyAudioProfile.DOLBY_ATMOS -> when {
                        freqHz <= 120 -> 720
                        freqHz <= 400 -> 150
                        freqHz <= 1000 -> 200
                        freqHz <= 4000 -> 680
                        else -> 880
                    }
                    DolbyAudioProfile.VOICE_CLARITY -> when {
                        freqHz <= 150 -> -350
                        freqHz in 800..4500 -> 820
                        freqHz > 4500 -> 340
                        else -> 160
                    }
                    DolbyAudioProfile.BASS_BOOST -> when {
                        freqHz <= 150 -> 1050
                        freqHz <= 350 -> 520
                        freqHz > 4000 -> 300
                        else -> 0
                    }
                    DolbyAudioProfile.OFF -> 0
                }
                setBandLevel(b.toShort(), targetMb.coerceIn(minMb, maxMb).toShort())
            }
            enabled = true
        }
    }
}
