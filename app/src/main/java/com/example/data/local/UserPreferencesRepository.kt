package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ContentLanguage
import com.example.data.model.ContentSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cinePulseDataStore by preferencesDataStore(name = "cinepulse_prefs")

data class UserPreferences(
    val source: ContentSource = ContentSource.ALL,
    val language: ContentLanguage = ContentLanguage.EN,
    val safeMode: Boolean = false,
    val customApiKey: String = "",
    val remoteConfigUrl: String = "",
    val hasLocalSourceOverride: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val preferredQuality: String = "Auto",
    val wifiOnlyDownloads: Boolean = false,
    val autoPlayNextEpisode: Boolean = true,
    val subtitleScale: Float = 1.0f
)

data class ResumeAudioHint(
    val detailPath: String = "",
    val audioLabel: String = "",
    val dubSubjectId: String = "",
    val dubDetailPath: String = ""
)

class UserPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.cinePulseDataStore
    private val resumeHintsPrefs = context.applicationContext.getSharedPreferences(
        "cinepulse_resume_audio_hints",
        Context.MODE_PRIVATE
    )

    private object Keys {
        val SOURCE = stringPreferencesKey("content_source")
        val LANGUAGE = stringPreferencesKey("content_language")
        val SAFE_MODE = booleanPreferencesKey("safe_mode")
        val CUSTOM_API_KEY = stringPreferencesKey("custom_cinepulse_api_key")
        val REMOTE_CONFIG_URL = stringPreferencesKey("remote_config_url")
        val HAS_LOCAL_SOURCE_OVERRIDE = booleanPreferencesKey("has_local_source_override")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_list")
        val PREFERRED_QUALITY = stringPreferencesKey("preferred_quality")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next_episode")
        val SUBTITLE_SCALE = floatPreferencesKey("subtitle_scale")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        val rawRecent = prefs[Keys.RECENT_SEARCHES].orEmpty()
        val parsedRecent = if (rawRecent.isBlank()) {
            emptyList()
        } else {
            rawRecent.split("\u001F").map { it.trim() }.filter { it.isNotBlank() }
        }
        UserPreferences(
            source = ContentSource.ALL,
            language = ContentLanguage.fromCode(prefs[Keys.LANGUAGE]),
            safeMode = prefs[Keys.SAFE_MODE] ?: false,
            customApiKey = prefs[Keys.CUSTOM_API_KEY].orEmpty(),
            remoteConfigUrl = prefs[Keys.REMOTE_CONFIG_URL].orEmpty(),
            hasLocalSourceOverride = prefs[Keys.HAS_LOCAL_SOURCE_OVERRIDE] ?: false,
            recentSearches = parsedRecent,
            preferredQuality = prefs[Keys.PREFERRED_QUALITY].orEmpty().ifBlank { "Auto" },
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
            autoPlayNextEpisode = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            subtitleScale = (prefs[Keys.SUBTITLE_SCALE] ?: 1.0f).coerceIn(0.75f, 1.5f)
        )
    }

    suspend fun setSource(source: ContentSource, markLocalOverride: Boolean = true) {
        dataStore.edit {
            it[Keys.SOURCE] = source.apiValue
            it[Keys.HAS_LOCAL_SOURCE_OVERRIDE] = markLocalOverride
        }
    }

    suspend fun clearLocalSourceOverride() {
        dataStore.edit { it[Keys.HAS_LOCAL_SOURCE_OVERRIDE] = false }
    }

    suspend fun setLanguage(language: ContentLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSafeMode(enabled: Boolean) {
        dataStore.edit { it[Keys.SAFE_MODE] = enabled }
    }

    suspend fun setPreferredQuality(quality: String) {
        dataStore.edit { it[Keys.PREFERRED_QUALITY] = quality.ifBlank { "Auto" } }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        dataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = enabled }
    }

    suspend fun setAutoPlayNextEpisode(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setSubtitleScale(scale: Float) {
        dataStore.edit { it[Keys.SUBTITLE_SCALE] = scale.coerceIn(0.75f, 1.5f) }
    }

    suspend fun setCustomApiKey(apiKey: String) {
        dataStore.edit { it[Keys.CUSTOM_API_KEY] = apiKey.trim() }
    }

    suspend fun setRemoteConfigUrl(url: String) {
        dataStore.edit { it[Keys.REMOTE_CONFIG_URL] = url.trim() }
    }

    suspend fun addRecentSearch(query: String) {
        val cleaned = query
            .replace(Regex("^[#*\\s\\d.]+"), "")
            .replace("*", "")
            .trim()
        if (cleaned.isBlank() || cleaned.length > 60) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_SEARCHES]
                .orEmpty()
                .split("\u001F")
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.equals(cleaned, ignoreCase = true) }
            val updated = (listOf(cleaned) + current).take(10)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("\u001F")
        }
    }

    suspend fun clearRecentSearches() {
        dataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }

    fun saveResumeAudioHint(
        contentId: String,
        title: String,
        detailPath: String = "",
        audioLabel: String = "",
        dubSubjectId: String = "",
        dubDetailPath: String = ""
    ) {
        val cleanId = contentId.trim()
        if (cleanId.isBlank()) return
        val k = "id_$cleanId"
        val prev = readHintByKey(k)
        val merged = ResumeAudioHint(
            detailPath = detailPath.trim().ifBlank { prev?.detailPath.orEmpty() },
            audioLabel = audioLabel.trim().ifBlank { prev?.audioLabel.orEmpty() },
            dubSubjectId = dubSubjectId.trim().ifBlank { prev?.dubSubjectId.orEmpty() },
            dubDetailPath = dubDetailPath.trim().ifBlank { prev?.dubDetailPath.orEmpty() }
        )
        val packed = listOf(
            merged.detailPath,
            merged.audioLabel,
            merged.dubSubjectId,
            merged.dubDetailPath
        ).joinToString("\u001F")
        resumeHintsPrefs.edit().putString(k, packed).apply()
    }

    fun getResumeAudioHint(contentId: String, title: String): ResumeAudioHint? {
        val cleanId = contentId.trim()
        if (cleanId.isBlank()) return null
        return readHintByKey("id_$cleanId")
    }

    private fun readHintByKey(key: String): ResumeAudioHint? {
        val raw = resumeHintsPrefs.getString(key, null) ?: return null
        val parts = raw.split("\u001F")
        return ResumeAudioHint(
            detailPath = parts.getOrNull(0).orEmpty(),
            audioLabel = parts.getOrNull(1).orEmpty(),
            dubSubjectId = parts.getOrNull(2).orEmpty(),
            dubDetailPath = parts.getOrNull(3).orEmpty()
        )
    }
}
