package com.simhadri.winentry.utils

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** Light / Dark choice for this phone. Device-local, not synced. */
object ThemePrefs {
    enum class Mode(val nightMode: Int, val label: AppStrings.L) {
        SYSTEM(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppStrings.themeSystem),
        LIGHT(AppCompatDelegate.MODE_NIGHT_NO, AppStrings.themeLight),
        DARK(AppCompatDelegate.MODE_NIGHT_YES, AppStrings.themeDark),
    }

    private const val PREF_FILE = "theme_prefs"
    private const val KEY_MODE = "mode"

    fun get(context: Context): Mode {
        val saved = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE).getString(KEY_MODE, null)
        return Mode.entries.firstOrNull { it.name == saved } ?: Mode.SYSTEM
    }

    /** Call before the activity attaches its context, so the first frame already has the right theme. */
    fun apply(context: Context) {
        val mode = get(context).nightMode
        if (AppCompatDelegate.getDefaultNightMode() != mode) AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun set(context: Context, mode: Mode) {
        context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE).edit().putString(KEY_MODE, mode.name).apply()
        AppCompatDelegate.setDefaultNightMode(mode.nightMode)
    }
}
