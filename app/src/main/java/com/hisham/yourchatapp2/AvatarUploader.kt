package com.hisham.yourchatapp2

import android.content.Context
import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

object AvatarUploader {

    private const val CLOUD_NAME = "crabmx31"
    private const val UPLOAD_PRESET = "chatapp_unsigned_999"
    private const val DB_URL =
        "https://yourchatapp-6ea16-default-rtdb.europe-west1.firebasedatabase.app"

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance(DB_URL).reference

    fun uploadAvatar(
        context: Context,
        uri: Uri,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            onError("Not signed in")
            return
        }

        val bytes: ByteArray? = try {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }

        if (bytes == null) {
            onError("Could not read image")
            return
        }

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", UPLOAD_PRESET)
            .addFormDataPart("file", "avatar.jpg", bytes.toRequestBody("image/jpeg".toMediaType()))
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$CLOUD_NAME/image/upload")
            .post(requestBody)
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                e.printStackTrace()
                onError(e.message ?: "Upload failed")
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: ""
                val json = try { JSONObject(body) } catch (e: Exception) { JSONObject() }
                val secureUrl = json.optString("secure_url")
                val errorMsg = json.optString("error")

                if (secureUrl.isNotEmpty()) {
                    // Save avatarUrl to users/{uid}
                    db.child("users").child(uid).child("avatarUrl").setValue(secureUrl)
                        .addOnSuccessListener { onSuccess(secureUrl) }
                        .addOnFailureListener { e -> onError(e.message ?: "DB save failed") }
                } else {
                    val reason = errorMsg.ifEmpty { "HTTP ${response.code}" }
                    onError(reason)
                }
            }
        })
    }
}