package com.hisham.yourchatapp2

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

object PresenceManager {

    private const val DB_URL = "https://yourchatapp-6ea16-default-rtdb.europe-west1.firebasedatabase.app"

    private val db = FirebaseDatabase.getInstance(DB_URL).reference
    private val auth = FirebaseAuth.getInstance()

    fun goOnline() {
        val uid = auth.currentUser?.uid ?: return
        db.child("users").child(uid).updateChildren(
            mapOf(
                "status" to "online",
                "lastSeen" to System.currentTimeMillis()
            )
        )
    }

    fun goOffline() {
        val uid = auth.currentUser?.uid ?: return
        db.child("users").child(uid).updateChildren(
            mapOf(
                "status" to "offline",
                "lastSeen" to System.currentTimeMillis()
            )
        )
    }
}