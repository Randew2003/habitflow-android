package com.example.habbit

import android.app.Application
import android.content.Context
import com.example.habbit.data.DataManager

class HabbitApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        migrateLegacyThemeDefault()
        ThemeManager.applySavedTheme(this)
    }

    /**
     * Older project versions used System mode as an implicit default. Migrate that
     * value to Light once, while still allowing the user to select System later.
     */
    private fun migrateLegacyThemeDefault() {
        val migrationPrefs = getSharedPreferences(THEME_MIGRATION_PREFS, Context.MODE_PRIVATE)
        if (migrationPrefs.getBoolean(KEY_MIGRATED, false)) return

        val dataManager = DataManager(this)
        val settings = dataManager.getSettings()
        if (settings.theme.equals(ThemeManager.THEME_SYSTEM, ignoreCase = true)) {
            dataManager.saveSettings(settings.copy(theme = ThemeManager.THEME_LIGHT))
        }

        migrationPrefs.edit().putBoolean(KEY_MIGRATED, true).apply()
    }

    companion object {
        private const val THEME_MIGRATION_PREFS = "theme_migration_prefs"
        private const val KEY_MIGRATED = "legacy_system_default_migrated"
    }
}
