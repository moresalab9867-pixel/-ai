package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aiIslamDataStore by preferencesDataStore(name = "ai_islam_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val LANG = stringPreferencesKey("language_code")
        val HAS_SELECTED_LANG = booleanPreferencesKey("has_selected_language")
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val THEME_OVERRIDE = stringPreferencesKey("theme_preset_override")
        val BG_OVERRIDE = stringPreferencesKey("bg_preset_override")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val STRICT_ISLAMIC = booleanPreferencesKey("strict_islamic_scope")
        val DETAILED_CITATIONS = booleanPreferencesKey("detailed_citations")
        val CONCISE_ANSWERS = booleanPreferencesKey("concise_answers")
    }

    val preferencesFlow: Flow<UserPreferences> = context.aiIslamDataStore.data.map { prefs ->
        UserPreferences(
            languageCode = AppLanguages.normalize(prefs[Keys.LANG] ?: "en"),
            hasSelectedLanguage = prefs[Keys.HAS_SELECTED_LANG] ?: false,
            darkMode = DarkModePreference.fromId(prefs[Keys.DARK_MODE]),
            themePresetOverride = prefs[Keys.THEME_OVERRIDE]?.takeIf { it.isNotBlank() }?.let(ThemePreset::fromId),
            backgroundPresetOverride = prefs[Keys.BG_OVERRIDE]?.takeIf { it.isNotBlank() }?.let(BackgroundPreset::fromId),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
            ttsRate = (prefs[Keys.TTS_RATE] ?: 0.95f).coerceIn(0.6f, 1.5f),
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: false,
            strictIslamicScope = prefs[Keys.STRICT_ISLAMIC] ?: true,
            detailedCitations = prefs[Keys.DETAILED_CITATIONS] ?: true,
            conciseAnswers = prefs[Keys.CONCISE_ANSWERS] ?: false,
        )
    }

    suspend fun setLanguage(code: String) {
        context.aiIslamDataStore.edit {
            it[Keys.LANG] = AppLanguages.normalize(code)
            it[Keys.HAS_SELECTED_LANG] = true
        }
    }

    suspend fun setDarkMode(mode: DarkModePreference) {
        context.aiIslamDataStore.edit { it[Keys.DARK_MODE] = mode.id }
    }

    suspend fun setThemePreset(preset: ThemePreset?) {
        context.aiIslamDataStore.edit {
            if (preset == null) it.remove(Keys.THEME_OVERRIDE) else it[Keys.THEME_OVERRIDE] = preset.id
        }
    }

    suspend fun setBackgroundPreset(preset: BackgroundPreset?) {
        context.aiIslamDataStore.edit {
            if (preset == null) it.remove(Keys.BG_OVERRIDE) else it[Keys.BG_OVERRIDE] = preset.id
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.aiIslamDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setTtsRate(rate: Float) {
        context.aiIslamDataStore.edit { it[Keys.TTS_RATE] = rate.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.aiIslamDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setStrictIslamicScope(enabled: Boolean) {
        context.aiIslamDataStore.edit { it[Keys.STRICT_ISLAMIC] = enabled }
    }

    suspend fun setDetailedCitations(enabled: Boolean) {
        context.aiIslamDataStore.edit { it[Keys.DETAILED_CITATIONS] = enabled }
    }

    suspend fun setConciseAnswers(enabled: Boolean) {
        context.aiIslamDataStore.edit { it[Keys.CONCISE_ANSWERS] = enabled }
    }
}
