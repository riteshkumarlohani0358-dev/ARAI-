package com.example.data.local

import android.content.Context
import com.example.data.model.AppSettings
import com.example.data.model.AraiMode
import com.example.data.model.ResponseStyle
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val themeName = prefs.getString(KEY_THEME, ThemePreference.DARK.name) ?: ThemePreference.DARK.name
        val theme = ThemePreference.entries.find { it.name == themeName } ?: ThemePreference.DARK
        val modeId = prefs.getString(KEY_DEFAULT_MODE, AraiMode.CLASSIC.id) ?: AraiMode.CLASSIC.id
        val styleId = prefs.getString(KEY_RESPONSE_STYLE, ResponseStyle.BALANCED.id) ?: ResponseStyle.BALANCED.id
        val rate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.75f, 1.5f)
        val userName = prefs.getString(KEY_USER_NAME, "").orEmpty()
        return AppSettings(
            themePreference = theme,
            defaultMode = AraiMode.fromId(modeId),
            responseStyle = ResponseStyle.fromId(styleId),
            speechRate = rate,
            userName = userName
        )
    }

    fun setTheme(theme: ThemePreference) {
        prefs.edit().putString(KEY_THEME, theme.name).apply()
        _settings.value = _settings.value.copy(themePreference = theme)
    }

    fun setDefaultMode(mode: AraiMode) {
        prefs.edit().putString(KEY_DEFAULT_MODE, mode.id).apply()
        _settings.value = _settings.value.copy(defaultMode = mode)
    }

    fun setResponseStyle(style: ResponseStyle) {
        prefs.edit().putString(KEY_RESPONSE_STYLE, style.id).apply()
        _settings.value = _settings.value.copy(responseStyle = style)
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.75f, 1.5f)
        prefs.edit().putFloat(KEY_SPEECH_RATE, clamped).apply()
        _settings.value = _settings.value.copy(speechRate = clamped)
    }

    fun setUserName(name: String) {
        val clean = name.trim().take(30)
        prefs.edit().putString(KEY_USER_NAME, clean).apply()
        _settings.value = _settings.value.copy(userName = clean)
    }

    companion object {
        private const val PREFS_NAME = "arai_plus_plus_prefs"
        private const val KEY_THEME = "theme_preference"
        private const val KEY_DEFAULT_MODE = "default_mode"
        private const val KEY_RESPONSE_STYLE = "response_style"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_USER_NAME = "user_name"
    }
}
