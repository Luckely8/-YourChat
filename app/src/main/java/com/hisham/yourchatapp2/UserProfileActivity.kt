package com.hisham.yourchatapp2

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.hisham.yourchatapp2.utils.rotateAndNavigate

@Suppress("DEPRECATION")
class UserProfileActivity : BaseActivity() {

    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvBio: TextView
    private lateinit var tvQuote: TextView
    private lateinit var ivSendMessage: ImageView
    private lateinit var ivCopyProfile: ImageView
    private lateinit var btnPickQuote: Button

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase
    private var currentUserId: String = ""
    private var otherUserUid: String = ""
    private var userName: String = ""
    private var userEmail: String = ""

    private val quotes = listOf(
        "\"Wisdom begins in wonder.\" – Socrates",
        "\"A narrative may define its own ending.\"",
        "\"A moment may be held as a choice.\"",
        "\"No story shall be forced into solitude.\"",
        "\"The act of creation holds primacy.\"",
        "\"I'm sorry.\" – an annotation that changes nothing and everything.",
        "\"The Sanctum is not a place she goes to. It is a reality she carries.\"",
        "\"The story is over. The story is just beginning.\""
    )

    private fun effectiveUid(): String {
        val fromAuth = auth.currentUser?.uid ?: ""
        return otherUserUid.ifEmpty { currentUserId.ifEmpty { fromAuth } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_profile)

        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance(
            "https://yourchatapp-6ea16-default-rtdb.europe-west1.firebasedatabase.app"
        )
        currentUserId = auth.currentUser?.uid ?: ""

        otherUserUid = intent.getStringExtra("user_uid") ?: currentUserId
        userName = intent.getStringExtra("user_name") ?: ""
        userEmail = intent.getStringExtra("user_email") ?: ""
        if (otherUserUid.isEmpty()) otherUserUid = currentUserId

        initViews()
        loadUserData()
        setupClickListeners()
    }

    private fun initViews() {
        tvName = findViewById(R.id.tvName)
        tvEmail = findViewById(R.id.tvEmail)
        tvBio = findViewById(R.id.tvBio)
        tvQuote = findViewById(R.id.tvQuote)
        ivSendMessage = findViewById(R.id.ivSendMessage)
        ivCopyProfile = findViewById(R.id.ivCopyProfile)
        btnPickQuote = findViewById(R.id.btnPickQuote)

        val uid = effectiveUid()
        val isOwnProfile = uid == currentUserId && uid.isNotEmpty()
        tvBio.isClickable = isOwnProfile
        tvBio.isFocusable = isOwnProfile
        btnPickQuote.visibility = if (isOwnProfile) View.VISIBLE else View.GONE
    }

    private fun loadUserData() {
        tvName.text = userName
        tvEmail.text = userEmail

        val uid = effectiveUid()
        if (uid.isEmpty()) {
            Toast.makeText(this, "Not signed in", Toast.LENGTH_SHORT).show()
            return
        }

        val userRef = database.reference.child("users").child(uid)
        userRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dbName = snapshot.child("name").getValue(String::class.java).orEmpty()
                val authName = auth.currentUser?.displayName.orEmpty()
                val name = dbName.ifEmpty { authName.ifEmpty { userName } }
                userName = name
                tvName.text = name

                val dbEmail = snapshot.child("email").getValue(String::class.java).orEmpty()
                val authEmail = auth.currentUser?.email.orEmpty()
                val email = dbEmail.ifEmpty { authEmail.ifEmpty { userEmail } }
                userEmail = email
                tvEmail.text = email

                val bio = snapshot.child("bio").getValue(String::class.java) ?: ""
                val quote = snapshot.child("quote").getValue(String::class.java) ?: ""
                tvBio.text = bio.ifEmpty { getString(R.string.tap_to_add_bio) }
                tvQuote.text = quote.ifEmpty { getString(R.string.no_quote_chosen) }
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@UserProfileActivity, R.string.failed_to_load_user_data, Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun setupClickListeners() {
        findViewById<View>(R.id.rowSendMessage)?.setOnClickListener { view ->
            view.rotateAndNavigate {
                val intent = Intent(this, ChatActivity::class.java).apply {
                    putExtra("user_name", userName)
                    putExtra("user_email", userEmail)
                    putExtra("user_uid", effectiveUid())
                }
                startActivity(intent)
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
            }
        }

        findViewById<View>(R.id.rowCopyProfile)?.setOnClickListener { view ->
            view.rotateAndNavigate { copyProfileToClipboard() }
        }

        ivSendMessage.setOnClickListener { view ->
            view.rotateAndNavigate {
                val intent = Intent(this, ChatActivity::class.java).apply {
                    putExtra("user_name", userName)
                    putExtra("user_email", userEmail)
                    putExtra("user_uid", effectiveUid())
                }
                startActivity(intent)
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
            }
        }

        ivCopyProfile.setOnClickListener { view ->
            view.rotateAndNavigate { copyProfileToClipboard() }
        }

        tvBio.setOnClickListener {
            if (effectiveUid() == currentUserId) showBioEditDialog()
        }

        btnPickQuote.setOnClickListener {
            if (effectiveUid() == currentUserId) showQuotePicker()
        }
    }

    private fun showBioEditDialog() {
        val editText = EditText(this).apply {
            hint = getString(R.string.write_your_editor_mark)
            setText(tvBio.text.toString().takeIf { it != getString(R.string.tap_to_add_bio) })
            setTextColor(android.graphics.Color.BLACK)
            setHintTextColor(android.graphics.Color.GRAY)
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.your_bio_editor_mark))
            .setView(editText)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                updateUserBio(editText.text.toString().trim())
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
        dialog.findViewById<TextView>(android.R.id.message)?.setTextColor(android.graphics.Color.BLACK)
        dialog.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)?.setTextColor(android.graphics.Color.BLACK)
    }

    private fun updateUserBio(newBio: String) {
        val uid = effectiveUid()
        if (uid.isEmpty()) { Toast.makeText(this, "Not signed in", Toast.LENGTH_SHORT).show(); return }
        database.reference.child("users").child(uid).child("bio").setValue(newBio)
            .addOnSuccessListener {
                tvBio.text = newBio.ifEmpty { getString(R.string.tap_to_add_bio) }
                Toast.makeText(this, R.string.bio_updated, Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, getString(R.string.failed_to_update_bio) + ": ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun showQuotePicker() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.choose_your_guiding_quote))
            .setItems(quotes.toTypedArray()) { _, which -> updateUserQuote(quotes[which]) }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun updateUserQuote(quote: String) {
        val uid = effectiveUid()
        if (uid.isEmpty()) { Toast.makeText(this, "Not signed in", Toast.LENGTH_SHORT).show(); return }
        database.reference.child("users").child(uid).child("quote").setValue(quote)
            .addOnSuccessListener {
                tvQuote.text = quote
                Toast.makeText(this, R.string.quote_saved, Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, getString(R.string.failed_to_save_quote) + ": ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun copyProfileToClipboard() {
        val profileText = """
            Name: $userName
            Email: $userEmail
            Bio: ${tvBio.text}
            Quote: ${tvQuote.text}
        """.trimIndent()
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("User Profile", profileText)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, getString(R.string.profile_copied) + "\n" + profileText, Toast.LENGTH_LONG).show()
    }
}