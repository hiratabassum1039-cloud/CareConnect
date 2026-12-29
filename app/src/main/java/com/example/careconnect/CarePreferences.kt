package com.example.careconnect

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object CarePreferences {
    const val LIGHT = "light"
    const val DARK = "dark"
    const val ENGLISH = "en"
    const val URDU = "ur"

    private const val PREFS = "careconnect_preferences"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_LANGUAGE = "language_code"

    fun initialize(context: Context) {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val theme = preferences.getString(KEY_THEME, LIGHT) ?: LIGHT
        val language = preferences.getString(KEY_LANGUAGE, ENGLISH) ?: ENGLISH
        AppCompatDelegate.setDefaultNightMode(
            if (theme == DARK) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language))
    }

    fun theme(context: Context): String = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY_THEME, LIGHT) ?: LIGHT

    fun language(context: Context): String = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY_LANGUAGE, ENGLISH) ?: ENGLISH

    fun setTheme(context: Context, theme: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_THEME, theme).apply()
        AppCompatDelegate.setDefaultNightMode(
            if (theme == DARK) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    fun setLanguage(context: Context, language: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LANGUAGE, language).apply()
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language))
    }
}
