package com.hisham.yourchatapp2

import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.FirebaseDatabase

object AccountDeleter {

    private const val DB_URL =
        "https://yourchatapp-6ea16-default-rtdb.europe-west1.firebasedatabase.app"

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance(DB_URL).reference

    /**
     * Deletes the current user's profile from Realtime Database,
     * then deletes the Firebase Auth account.
     */
    fun deleteAccount(onComplete: (Boolean, String?) -> Unit) {
        val user = auth.currentUser ?: return onComplete(false, "Not signed in")
        val uid = user.uid

        // 1) Remove user profile node
        db.child("users").child(uid).removeValue()
            .addOnSuccessListener {
                // 2) Delete Auth account
                user.delete()
                    .addOnSuccessListener { onComplete(true, null) }
                    .addOnFailureListener { e ->
                        if (e is FirebaseAuthRecentLoginRequiredException) {
                            onComplete(false, "REAUTH_REQUIRED")
                        } else {
                            onComplete(false, "Auth deletion failed: ${e.message}")
                        }
                    }
            }
            .addOnFailureListener { e ->
                onComplete(false, "Database deletion failed: ${e.message}")
            }
    }

    /**
     * Re-authenticates the user with their email + password,
     * then deletes the account.
     */
    fun reauthAndDelete(password: String, onComplete: (Boolean, String?) -> Unit) {
        val user: FirebaseUser = auth.currentUser
            ?: return onComplete(false, "Not signed in")
        val email = user.email ?: return onComplete(false, "No email on account")

        val credential = EmailAuthProvider.getCredential(email, password)

        user.reauthenticate(credential)
            .addOnSuccessListener {
                user.delete()
                    .addOnSuccessListener { onComplete(true, null) }
                    .addOnFailureListener { e ->
                        onComplete(false, "Auth deletion failed: ${e.message}")
                    }
            }
            .addOnFailureListener { e ->
                onComplete(false, "Re-authentication failed: ${e.message}")
            }
    }
}