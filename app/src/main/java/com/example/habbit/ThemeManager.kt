package com.example.habbit

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import com.example.habbit.data.DataManager

/**
 * Centralized theme handling for the whole application.
 * The saved preference is applied before any Activity UI is created.
 */
object ThemeManager {

    const val THEME_LIGHT = "light"
    const val THEME_DARK = "dark"
    const val THEME_SYSTEM = "system"

    fun applySavedTheme(context: Context) {
        val savedTheme = runCatching {
            DataManager(context.applicationContext).getSettings().theme
        }.getOrDefault(THEME_LIGHT)

        applyTheme(savedTheme)
    }

    fun applyTheme(theme: String) {
        AppCompatDelegate.setDefaultNightMode(toNightMode(theme))
    }

    fun normalize(theme: String): String {
        return when (theme.lowercase()) {
            THEME_DARK -> THEME_DARK
            THEME_SYSTEM -> THEME_SYSTEM
            else -> THEME_LIGHT
        }
    }

    private fun toNightMode(theme: String): Int {
        return when (normalize(theme)) {
            THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            THEME_SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            else -> AppCompatDelegate.MODE_NIGHT_NO
        }
    }
}
