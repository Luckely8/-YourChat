package com.hisham.yourchatapp2

import android.content.Context

class VoiceFirstPrefs(context: Context) {
    private val prefs = context.getSharedPreferences(Constants.PREF_NAME, Context.MODE_PRIVATE)

    fun setVoiceFirstEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(Constants.KEY_VOICE_FIRST, enabled).apply()
    }

    fun isVoiceFirstEnabled(): Boolean =
        prefs.getBoolean(Constants.KEY_VOICE_FIRST, false)
}