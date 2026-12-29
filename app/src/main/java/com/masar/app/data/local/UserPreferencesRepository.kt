package com.masar.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.masar.app.domain.model.BufferProfile
import com.masar.app.domain.model.SupportedCountries
import com.masar.app.domain.model.ThemeMode
import com.masar.app.domain.model.UserSettings
import com.masar.app.domain.model.VideoQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.masarDataStore: DataStore<Preferences> by preferencesDataStore(name = "masar_settings")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_PLAY = booleanPreferencesKey("auto_play_enabled")
        val BUFFER_PROFILE = stringPreferencesKey("buffer_profile")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val DEFAULT_COUNTRY = stringPreferencesKey("default_country_code")
        val LAST_PLAYED_TYPE = stringPreferencesKey("last_played_type")
        val LAST_PLAYED_ID = stringPreferencesKey("last_played_id")
        val LAST_PLAYED_COUNTRY = stringPreferencesKey("last_played_country")
    }

    val settings: Flow<UserSettings> = context.masarDataStore.data.map { prefs ->
        UserSettings(
            videoQuality = VideoQuality.fromLabel(prefs[Keys.VIDEO_QUALITY]),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            autoPlayEnabled = prefs[Keys.AUTO_PLAY] ?: false,
            bufferProfile = BufferProfile.fromKey(prefs[Keys.BUFFER_PROFILE]),
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            defaultCountryCode = prefs[Keys.DEFAULT_COUNTRY] ?: SupportedCountries.SAUDI_ARABIA.code,
            lastPlayedType = prefs[Keys.LAST_PLAYED_TYPE] ?: "",
            lastPlayedId = prefs[Keys.LAST_PLAYED_ID] ?: "",
            lastPlayedCountry = prefs[Keys.LAST_PLAYED_COUNTRY] ?: SupportedCountries.SAUDI_ARABIA.code
        )
    }

    suspend fun setVideoQuality(quality: VideoQuality) {
        context.masarDataStore.edit { it[Keys.VIDEO_QUALITY] = quality.label }
    }

    suspend fun setFontScale(scale: Float) {
        context.masarDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.masarDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setAutoPlay(enabled: Boolean) {
        context.masarDataStore.edit { it[Keys.AUTO_PLAY] = enabled }
    }

    suspend fun setBufferProfile(profile: BufferProfile) {
        context.masarDataStore.edit { it[Keys.BUFFER_PROFILE] = profile.key }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.masarDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setDefaultCountry(countryCode: String) {
        context.masarDataStore.edit {
            it[Keys.DEFAULT_COUNTRY] = SupportedCountries.fromCode(countryCode).code
        }
    }

    suspend fun saveLastPlayed(type: String, id: String, countryCode: String) {
        context.masarDataStore.edit {
            it[Keys.LAST_PLAYED_TYPE] = type
            it[Keys.LAST_PLAYED_ID] = id
            it[Keys.LAST_PLAYED_COUNTRY] = countryCode
        }
    }
}
