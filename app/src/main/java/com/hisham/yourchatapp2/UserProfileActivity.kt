package com.hisham.yourchatapp2

import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class UserProfileActivity : BaseActivity() {

    private lateinit var avatarView: ImageView
    private lateinit var nameView: TextView
    private lateinit var emailView: TextView
    private lateinit var changeAvatarBtn: Button

    private lateinit var userUid: String
    private var currentAvatarUrl: String = ""

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance(
        "https://yourchatapp-6ea16-default-rtdb.europe-west1.firebasedatabase.app"
    ).reference

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) uploadAvatar(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_profile)

        avatarView = findViewById(R.id.profileAvatar)
        nameView = findViewById(R.id.profileName)
        emailView = findViewById(R.id.profileEmail)
        changeAvatarBtn = findViewById(R.id.btnChangeAvatar)

        userUid = intent.getStringExtra("user_uid") ?: auth.currentUser?.uid ?: ""
        val name = intent.getStringExtra("user_name") ?: ""
        val email = intent.getStringExtra("user_email") ?: ""

        nameView.text = name
        emailView.text = email

        // Load avatar URL from Realtime Database
        if (userUid.isNotEmpty()) {
            db.child("users").child(userUid).get()
                .addOnSuccessListener { snap ->
                    currentAvatarUrl = snap.child("avatarUrl").getValue(String::class.java) ?: ""
                    AvatarLoader.load(avatarView, currentAvatarUrl)
                }
        }

        val isOwnProfile = userUid == auth.currentUser?.uid
        changeAvatarBtn.visibility = if (isOwnProfile) Button.VISIBLE else Button.GONE

        avatarView.setOnClickListener {
            if (isOwnProfile) openPicker()
        }
        changeAvatarBtn.setOnClickListener {
            if (isOwnProfile) openPicker()
        }
    }

    private fun openPicker() {
        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    private fun uploadAvatar(uri: Uri) {
        Toast.makeText(this, "Uploading avatar...", Toast.LENGTH_SHORT).show()
        AvatarUploader.uploadAvatar(
            context = this,
            uri = uri,
            onSuccess = { url ->
                currentAvatarUrl = url
                AvatarLoader.load(avatarView, url)
                Toast.makeText(this, "Avatar updated", Toast.LENGTH_SHORT).show()
            },
            onError = { error ->
                Toast.makeText(this, "Upload failed: $error", Toast.LENGTH_LONG).show()
            }
        )
    }
}