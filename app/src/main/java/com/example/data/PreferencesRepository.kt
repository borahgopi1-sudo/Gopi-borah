package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.ThemeMode
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaaniDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vaani_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
    }

    val preferencesFlow: Flow<UserPreferences> = context.vaaniDataStore.data.map { prefs ->
        val language = prefs[Keys.LANGUAGE]
            ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.HINGLISH
        val theme = prefs[Keys.THEME_MODE]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.DARK
        val autoSpeak = prefs[Keys.AUTO_SPEAK] ?: false
        val speed = (prefs[Keys.VOICE_SPEED] ?: 1.0f).coerceIn(0.75f, 1.35f)

        UserPreferences(
            language = language,
            themeMode = theme,
            autoSpeak = autoSpeak,
            voiceSpeed = speed
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.vaaniDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.vaaniDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.vaaniDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setVoiceSpeed(speed: Float) {
        context.vaaniDataStore.edit { it[Keys.VOICE_SPEED] = speed.coerceIn(0.75f, 1.35f) }
    }
}
