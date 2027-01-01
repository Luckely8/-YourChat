package com.hisham.yourchatapp2

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.hisham.yourchatapp2.adapters.MessageAdapter
import com.hisham.yourchatapp2.models.Message
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

@Suppress("DEPRECATION", "SpellCheckingInspection")
class ChatActivity : BaseActivity() {

    private lateinit var rvMessages: RecyclerView
    private lateinit var etMessage: EditText
    private lateinit var btnSend: Button
    private lateinit var btnGallery: ImageButton
    private lateinit var btnVideo: ImageButton
    private lateinit var btnMic: ImageButton
    private lateinit var tvPinnedBanner: TextView
    private lateinit var messageAdapter: MessageAdapter
    private val messages = mutableListOf<Message>()
    private val messageKeys = mutableListOf<String>()
    private var pinnedMessageKey: String? = null

    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference
    private lateinit var chatRoomId: String
    private lateinit var currentUserId: String
    private lateinit var otherUserName: String
    private lateinit var otherUid: String

    private val cloudName = "crabmx31"
    private val uploadPreset = "chatapp_unsigned_999"

    private var mediaRecorder: MediaRecorder? = null
    private var audioFile: File? = null
    private var isRecording = false

    // Listeners kept for proper removal in onStop
    private var messagesListener: ChildEventListener? = null
    private var statusListener: ValueEventListener? = null

    // Shared client with longer timeouts for large media uploads
    private val uploadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(180, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .build()
    }

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? -> if (uri != null) uploadAndSendImage(uri) }

    private val pickVideo = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? -> if (uri != null) uploadAndSendVideo(uri) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        initViews()
        initFirebase()
        getIntentData()

        // Guard: if session expired, go back to the login screen
        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setupChatRoom()
        setupRecyclerView()
        setupSendButton()
        setupGalleryButton()
        setupVideoButton()
        setupMicButton()

        ActiveChatTracker.currentChatId = chatRoomId
    }

    override fun onStart() {
        super.onStart()
        if (auth.currentUser == null) return

        listenForMessages()
        listenForStatus()
    }

    override fun onStop() {
        super.onStop()
        removeListeners()
        ActiveChatTracker.currentChatId = null
    }

    private fun removeListeners() {
        messagesListener?.let {
            database.child("messages").child(chatRoomId).removeEventListener(it)
        }
        statusListener?.let {
            database.child("users").child(otherUid).removeEventListener(it)
        }
        messagesListener = null
        statusListener = null
    }

    private fun initViews() {
        rvMessages = findViewById(R.id.rvMessages)
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        btnGallery = findViewById(R.id.btnGallery)
        btnVideo = findViewById(R.id.btnVideo)
        btnMic = findViewById(R.id.btnMic)
        tvPinnedBanner = findViewById(R.id.tvPinnedBanner)

        // Polish: dark input pill in Sanctum mode
        val prefs = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
        val isSanctum = prefs.getInt(Constants.KEY_THEME, Constants.THEME_LIGHT) == Constants.THEME_SANCTUM
        if (isSanctum) {
            etMessage.setBackgroundResource(R.drawable.edit_text_bg_dark)
            etMessage.setTextColor(Color.WHITE)
            etMessage.setHintTextColor("#888888".toColorInt())
        }
    }

    private fun initFirebase() {
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance(
            "https://yourchatapp-6ea16-default-rtdb.europe-west1.firebasedatabase.app"
        ).reference
        currentUserId = auth.currentUser?.uid ?: ""
    }

    private fun getIntentData() {
        otherUid = intent.getStringExtra("user_uid") ?: ""
        otherUserName = intent.getStringExtra("user_name") ?: getString(R.string.title_users)
        supportActionBar?.title = otherUserName

        chatRoomId = if (currentUserId < otherUid) {
            "$currentUserId-$otherUid"
        } else {
            "$otherUid-$currentUserId"
        }
    }

    private fun setupChatRoom() {
        database.child("chats").child(chatRoomId).setValue(true)
    }

    private fun setupRecyclerView() {
        rvMessages.layoutManager = LinearLayoutManager(this)
        messageAdapter = MessageAdapter(
            messages,
            currentUserId,
            onDeleteRequest = { message, position -> confirmDeleteMessage(message, position) },
            onPinRequest = { message, position -> pinMessage(message, position) }
        )
        messageAdapter.onEditRequest = { message, position -> editMessage(message, position) }
        rvMessages.adapter = messageAdapter
    }

    private fun listenForStatus() {
        statusListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val status = snapshot.child("status").getValue(String::class.java)
                val lastSeen = snapshot.child("lastSeen").getValue(Long::class.java)
                supportActionBar?.subtitle = StatusFormatter.format(status, lastSeen)
            }

            override fun onCancelled(error: DatabaseError) {
                // ignore
            }
        }
        database.child("users").child(otherUid).addValueEventListener(statusListener!!)
    }

    private fun listenForMessages() {
        messagesListener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                val message = snapshot.getValue(Message::class.java)
                if (message != null) {
                    message.key = snapshot.key ?: ""
                    messages.add(message)
                    messageKeys.add(snapshot.key ?: "")
                    messageAdapter.notifyItemInserted(messages.size - 1)
                    rvMessages.scrollToPosition(messages.size - 1)

                    if (message.isPinned) {
                        pinnedMessageKey = message.key
                        tvPinnedBanner.visibility = View.VISIBLE
                        val preview = message.text.ifEmpty { getString(R.string.pinned_banner_media) }
                        tvPinnedBanner.text = getString(R.string.pinned_banner_format, preview)
                    }
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                val updated = snapshot.getValue(Message::class.java) ?: return
                val key = snapshot.key ?: return
                val idx = messageKeys.indexOf(key)
                if (idx >= 0) {
                    messages[idx] = updated
                    messageAdapter.notifyItemChanged(idx)
                    if (updated.isPinned) {
                        pinnedMessageKey = key
                        tvPinnedBanner.visibility = View.VISIBLE
                        val preview = updated.text.ifEmpty { getString(R.string.pinned_banner_media) }
                        tvPinnedBanner.text = getString(R.string.pinned_banner_format, preview)
                    }
                }
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {
                val removedKey = snapshot.key ?: return
                val idx = messageKeys.indexOf(removedKey)
                if (idx >= 0) {
                    messageKeys.removeAt(idx)
                    messages.removeAt(idx)
                    messageAdapter.notifyItemRemoved(idx)
                }
                if (removedKey == pinnedMessageKey) {
                    pinnedMessageKey = null
                    tvPinnedBanner.visibility = View.GONE
                }
            }

            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}

            override fun onCancelled(error: DatabaseError) {
                if (auth.currentUser != null) {
                    Toast.makeText(this@ChatActivity, R.string.failed_load_messages, Toast.LENGTH_SHORT).show()
                }
            }
        }
        database.child("messages").child(chatRoomId).addChildEventListener(messagesListener!!)
    }

    private fun setupSendButton() {
        btnSend.setOnClickListener {
            val text = etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                sendMessage(text)
                etMessage.text.clear()
            }
        }
    }

    private fun setupGalleryButton() {
        btnGallery.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    private fun setupVideoButton() {
        btnVideo.setOnClickListener {
            pickVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        }
    }

    private fun setupMicButton() {
        btnMic.setOnClickListener {
            if (isRecording) {
                stopRecordingAndSend()
            } else {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 1001)
                } else {
                    startRecording()
                }
            }
        }
    }

    private fun startRecording() {
        try {
            audioFile = File(
                getExternalFilesDir(Environment.DIRECTORY_MUSIC),
                "voice_${System.currentTimeMillis()}.m4a"
            )
            mediaRecorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(audioFile!!.absolutePath)
                prepare()
                start()
            }
            isRecording = true
            Toast.makeText(this, R.string.record_start_toast, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, R.string.record_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecordingAndSend() {
        try {
            mediaRecorder?.stop()
            mediaRecorder?.release()
            mediaRecorder = null
            isRecording = false
            val file = audioFile ?: return
            if (file.exists()) uploadAndSendAudio(file)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, R.string.record_stop_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendMessage(text: String) {
        val values = mapOf(
            "senderId" to currentUserId,
            "text" to text,
            "imageUrl" to "",
            "videoUrl" to "",
            "audioUrl" to "",
            "timestamp" to System.currentTimeMillis(),
            "isPinned" to false,
            "editedText" to ""
        )
        database.child("messages").child(chatRoomId).push().setValue(values)
    }

    private fun pinMessage(message: Message, position: Int) {
        val key = message.key.ifEmpty { messageKeys.getOrNull(position) ?: "" }
        if (key.isEmpty()) return

        database.child("messages").child(chatRoomId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                for (child in snapshot.children) {
                    if (child.key != key && child.child("isPinned").getValue(Boolean::class.java) == true) {
                        child.ref.child("isPinned").setValue(false)
                    }
                }
                database.child("messages").child(chatRoomId).child(key).child("isPinned").setValue(true)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@ChatActivity, error.message, Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun editMessage(message: Message, position: Int) {
        val key = message.key.ifEmpty { messageKeys.getOrNull(position) ?: "" }
        if (key.isEmpty()) return

        val editText = EditText(this).apply {
            setText(message.text)
            setTextColor(Color.BLACK)
            setHintTextColor(Color.GRAY)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.red_pen_title)
            .setMessage(R.string.red_pen_message)
            .setView(editText)
            .setPositiveButton(R.string.red_pen_save) { _, _ ->
                val newText = editText.text.toString().trim()
                if (newText.isNotEmpty() && newText != message.text) {
                    database.child("messages").child(chatRoomId).child(key)
                        .updateChildren(
                            mapOf(
                                "editedText" to message.text,
                                "text" to newText
                            )
                        )
                }
            }
            .setNegativeButton(R.string.cancel_button, null)
            .show()

        dialog.findViewById<TextView>(android.R.id.message)?.setTextColor(Color.BLACK)
        dialog.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)?.setTextColor(Color.BLACK)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor("#9B59B6".toColorInt())
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor("#9B59B6".toColorInt())
    }

    private fun uploadAndSendImage(uri: Uri) {
        val inputStream = contentResolver.openInputStream(uri)
        val bytes: ByteArray? = inputStream?.use { it.readBytes() }
        if (bytes == null) {
            Toast.makeText(this, R.string.read_image_failed, Toast.LENGTH_SHORT).show()
            return
        }
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset)
            .addFormDataPart("file", "image.jpg", bytes.toRequestBody("image/jpeg".toMediaType()))
            .build()
        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
            .post(requestBody)
            .build()
        uploadClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@ChatActivity, getString(R.string.upload_failed) + ": ${e.message}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: ""
                val json = try { JSONObject(body) } catch (e: Exception) { e.printStackTrace(); JSONObject() }
                val imageUrl = json.optString("secure_url")
                val errorMsg = json.optString("error")
                if (imageUrl.isNotEmpty()) {
                    val values = mapOf(
                        "senderId" to currentUserId,
                        "text" to "",
                        "imageUrl" to imageUrl,
                        "videoUrl" to "",
                        "audioUrl" to "",
                        "timestamp" to System.currentTimeMillis(),
                        "isPinned" to false,
                        "editedText" to ""
                    )
                    database.child("messages").child(chatRoomId).push().setValue(values)
                } else {
                    val reason = errorMsg.ifEmpty { "HTTP ${response.code}" }
                    runOnUiThread {
                        Toast.makeText(this@ChatActivity, getString(R.string.upload_failed) + ": $reason", Toast.LENGTH_LONG).show()
                    }
                }
            }
        })
    }

    private fun uploadAndSendVideo(uri: Uri) {
        val inputStream = contentResolver.openInputStream(uri)
        val bytes: ByteArray? = inputStream?.use { it.readBytes() }
        if (bytes == null) {
            Toast.makeText(this, R.string.read_video_failed, Toast.LENGTH_SHORT).show()
            return
        }
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset)
            .addFormDataPart("file", "video.mp4", bytes.toRequestBody("video/mp4".toMediaType()))
            .build()
        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cloudName/video/upload")
            .post(requestBody)
            .build()
        uploadClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@ChatActivity, getString(R.string.video_upload_failed) + ": ${e.message}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: ""
                val json = try { JSONObject(body) } catch (e: Exception) { e.printStackTrace(); JSONObject() }
                val videoUrl = json.optString("secure_url")
                val errorMsg = json.optString("error")
                if (videoUrl.isNotEmpty()) {
                    val values = mapOf(
                        "senderId" to currentUserId,
                        "text" to "",
                        "imageUrl" to "",
                        "videoUrl" to videoUrl,
                        "audioUrl" to "",
                        "timestamp" to System.currentTimeMillis(),
                        "isPinned" to false,
                        "editedText" to ""
                    )
                    database.child("messages").child(chatRoomId).push().setValue(values)
                } else {
                    val reason = errorMsg.ifEmpty { "HTTP ${response.code}" }
                    runOnUiThread {
                        Toast.makeText(this@ChatActivity, getString(R.string.video_upload_failed) + ": $reason", Toast.LENGTH_LONG).show()
                    }
                }
            }
        })
    }

    private fun uploadAndSendAudio(file: File) {
        val bytes: ByteArray? = try { file.readBytes() } catch (e: Exception) { e.printStackTrace(); null }
        if (bytes == null) {
            Toast.makeText(this, R.string.read_audio_failed, Toast.LENGTH_SHORT).show()
            return
        }
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset)
            .addFormDataPart("file", file.name, bytes.toRequestBody("audio/mp4".toMediaType()))
            .build()
        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cloudName/video/upload")
            .post(requestBody)
            .build()
        uploadClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                e.printStackTrace()
                runOnUiThread {
                    Toast.makeText(this@ChatActivity, getString(R.string.audio_upload_failed) + ": ${e.message}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: ""
                val json = try { JSONObject(body) } catch (e: Exception) { e.printStackTrace(); JSONObject() }
                val audioUrl = json.optString("secure_url")
                val errorMsg = json.optString("error")
                if (audioUrl.isNotEmpty()) {
                    val values = mapOf(
                        "senderId" to currentUserId,
                        "text" to "",
                        "imageUrl" to "",
                        "videoUrl" to "",
                        "audioUrl" to audioUrl,
                        "timestamp" to System.currentTimeMillis(),
                        "isPinned" to false,
                        "editedText" to ""
                    )
                    database.child("messages").child(chatRoomId).push().setValue(values)
                } else {
                    val reason = errorMsg.ifEmpty { "HTTP ${response.code}" }
                    runOnUiThread {
                        Toast.makeText(this@ChatActivity, getString(R.string.audio_upload_failed) + ": $reason", Toast.LENGTH_LONG).show()
                    }
                }
            }
        })
    }

    private fun confirmDeleteMessage(message: Message, position: Int) {
        val key = message.key.ifEmpty { messageKeys.getOrNull(position) ?: "" }
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.delete_message_title)
            .setMessage(R.string.delete_message_confirm)
            .setPositiveButton(R.string.delete_button) { _, _ ->
                if (key.isNotEmpty()) {
                    database.child("messages").child(chatRoomId).child(key)
                        .removeValue()
                        .addOnSuccessListener {
                            if (position in messages.indices) {
                                messages.removeAt(position)
                                if (position in messageKeys.indices) messageKeys.removeAt(position)
                                messageAdapter.notifyItemRemoved(position)
                            }
                        }
                } else {
                    Toast.makeText(this, R.string.key_missing_error, Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel_button, null)
            .show()
        dialog.findViewById<TextView>(android.R.id.message)?.setTextColor(Color.BLACK)
        dialog.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)?.setTextColor(Color.BLACK)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor("#9B59B6".toColorInt())
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor("#9B59B6".toColorInt())
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_chat, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_report -> { showReportDialog(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showReportDialog() {
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.report_user_title)
            .setMessage(getString(R.string.report_user_message, otherUserName))
            .setPositiveButton(R.string.delete_button) { _, _ ->
                Toast.makeText(this, R.string.report_user_thanks, Toast.LENGTH_LONG).show()
                finish()
            }
            .setNegativeButton(R.string.cancel_button, null)
            .show()
        dialog.findViewById<TextView>(android.R.id.message)?.setTextColor(Color.BLACK)
        dialog.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)?.setTextColor(Color.BLACK)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor("#9B59B6".toColorInt())
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor("#9B59B6".toColorInt())
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}