package com.hisham.yourchatapp2

import android.app.Application
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessaging

class MyApplication : Application() {

    private val dbUrl = "https://yourchatapp-6ea16-default-rtdb.europe-west1.firebasedatabase.app"

    override fun onCreate() {
        super.onCreate()

        FirebaseAuth.getInstance().addAuthStateListener { auth ->
            val user = auth.currentUser
            if (user != null) {
                user.getIdToken(true).addOnCompleteListener {
                    if (FirebaseAuth.getInstance().currentUser != null) {
                        PresenceManager.goOnline()

                        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                            FirebaseDatabase.getInstance(dbUrl).reference
                                .child("users")
                                .child(user.uid)
                                .child("fcmToken")
                                .setValue(token)
                        }
                    }
                }
            }
            // Do NOT call goOffline here — the user is already signed out,
            // and a DB write now would get PERMISSION_DENIED.
        }
    }
}