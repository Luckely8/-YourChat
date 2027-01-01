package com.hisham.yourchatapp2

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.firebase.auth.FirebaseAuth

class SettingsActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val deleteButton = findViewById<Button>(R.id.btnDeleteAccount)

        deleteButton.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete account?")
                .setMessage("This will permanently delete your account and profile. This cannot be undone.")
                .setPositiveButton("Delete") { _, _ ->
                    AccountDeleter.deleteAccount { success, error ->
                        if (success) {
                            onAccountDeleted()
                        } else if (error == "REAUTH_REQUIRED") {
                            showReauthDialog()
                        } else {
                            Toast.makeText(this, "Failed: $error", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun showReauthDialog() {
        val passwordInput = EditText(this).apply {
            hint = "Enter your password"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        AlertDialog.Builder(this)
            .setTitle("Confirm your password")
            .setMessage("For security, please re-enter your password to delete the account.")
            .setView(passwordInput)
            .setPositiveButton("Confirm") { _, _ ->
                val password = passwordInput.text.toString().trim()
                if (password.isEmpty()) {
                    Toast.makeText(this, "Password required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                AccountDeleter.reauthAndDelete(password) { success, error ->
                    if (success) onAccountDeleted()
                    else Toast.makeText(this, "Failed: $error", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun onAccountDeleted() {
        Toast.makeText(this, "Account deleted", Toast.LENGTH_SHORT).show()
        FirebaseAuth.getInstance().signOut()
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}