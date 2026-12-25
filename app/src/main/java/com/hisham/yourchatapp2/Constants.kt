package com.hisham.yourchatapp2

@Suppress("unused")
object Constants {
    // Shared Preferences
    const val PREF_NAME = "app_prefs"
    const val KEY_THEME = "theme_mode"
    const val KEY_VIBRATION = "vibration_enabled"
    const val KEY_LANGUAGE = "language_code"
    const val KEY_VOICE_FIRST = "voice_first"

    // Theme Constants
    const val THEME_LIGHT = 1      // The Parchment
    const val THEME_SANCTUM = 2    // The Sanctum Mode
    const val THEME_SYSTEM = 0     // The Reader's Choice
    const val THEME_AUTO = 3       // The Turning Page
}