package com.hisham.yourchatapp2

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.hisham.yourchatapp2.models.User

class RegisterActivity : BaseActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val nameInput = findViewById<EditText>(R.id.name)
        val emailInput = findViewById<EditText>(R.id.email)
        val passwordInput = findViewById<EditText>(R.id.password)
        val registerButton = findViewById<Button>(R.id.register_button)
        val loginLink = findViewById<TextView>(R.id.login_link)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance(
            "https://yourchatapp-6ea16-default-rtdb.europe-west1.firebasedatabase.app"
        )

        registerButton.setOnClickListener {
            val name = nameInput.text.toString().trim()
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString().trim()

            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.length < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        val firebaseUser = task.result?.user
                        if (firebaseUser == null) {
                            Toast.makeText(this, "Registration failed: no user", Toast.LENGTH_SHORT).show()
                            return@addOnCompleteListener
                        }

                        // Force refresh so Realtime Database receives the auth token
                        firebaseUser.getIdToken(true)
                            .addOnCompleteListener { tokenTask ->
                                if (!tokenTask.isSuccessful) {
                                    Toast.makeText(
                                        this,
                                        "Token error: ${tokenTask.exception?.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@addOnCompleteListener
                                }

                                val now = System.currentTimeMillis()
                                val user = User(
                                    uid = firebaseUser.uid,
                                    name = name,
                                    email = email,
                                    bio = "",
                                    quote = "",
                                    avatarUrl = "",
                                    status = "online",
                                    lastSeen = now,
                                    fcmToken = ""
                                )

                                database.reference.child("users").child(firebaseUser.uid)
                                    .setValue(user)
                                    .addOnSuccessListener {
                                        Toast.makeText(this, "Registration successful", Toast.LENGTH_SHORT).show()
                                        startActivity(Intent(this, UsersActivity::class.java))
                                        finish()
                                    }
                                    .addOnFailureListener { e ->
                                        // If DB write fails, don't break Auth account:
                                        // Auth user is already created. Log and still proceed.
                                        Toast.makeText(
                                            this,
                                            "Account created, but profile save failed: ${e.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        startActivity(Intent(this, UsersActivity::class.java))
                                        finish()
                                    }
                            }
                    } else {
                        Toast.makeText(
                            this,
                            "Registration failed: ${task.exception?.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
        }

        loginLink.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}