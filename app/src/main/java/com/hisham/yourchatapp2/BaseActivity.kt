package com.hisham.yourchatapp2

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

abstract class BaseActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        applyTheme()
        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        if (FirebaseAuth.getInstance().currentUser != null) {
            PresenceManager.goOnline()
        }
    }

    override fun onPause() {
        super.onPause()
        if (FirebaseAuth.getInstance().currentUser != null) {
            PresenceManager.goOffline()
        }
    }

    private fun applyTheme() {
        val prefs = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
        val themeMode = prefs.getInt(Constants.KEY_THEME, Constants.THEME_LIGHT)
        if (themeMode == Constants.THEME_SANCTUM) {
            setTheme(R.style.SanctumTheme)
        } else {
            setTheme(R.style.Theme_YourChatApp)
        }
    }
}