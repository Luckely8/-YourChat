package com.hisham.yourchatapp2

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.hisham.yourchatapp2.models.User

class UsersActivity : BaseActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var userAdapter: UserAdapter
    private lateinit var userList: MutableList<User>

    private lateinit var auth: FirebaseAuth
    private lateinit var database: DatabaseReference
    private var currentUserUid: String = ""

    // Store listener so we can remove it on stop/destroy
    private val usersListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            val newUsers = mutableListOf<User>()
            for (userSnapshot in snapshot.children) {
                val user = userSnapshot.getValue(User::class.java)
                if (user != null) {
                    val uidFromKey = userSnapshot.key ?: ""
                    val fixedUser = user.copy(uid = uidFromKey)
                    if (fixedUser.uid != currentUserUid) newUsers.add(fixedUser)
                }
            }
            userAdapter.updateUsers(newUsers)
            if (newUsers.isEmpty()) {
                recyclerView.visibility = View.GONE
                tvEmptyState.visibility = View.VISIBLE
            } else {
                recyclerView.visibility = View.VISIBLE
                tvEmptyState.visibility = View.GONE
            }
        }

        override fun onCancelled(error: DatabaseError) {
            // Avoid showing permission errors when we're logging out
            if (auth.currentUser != null) {
                Toast.makeText(this@UsersActivity, "Failed: ${error.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_users)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)

        initViews()
        initFirebase()
        applyToolbarColor()
    }

    override fun onStart() {
        super.onStart()

        // Guard: if not logged in, bounce to Login
        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        currentUserUid = auth.currentUser?.uid ?: ""
        database.child("users").addValueEventListener(usersListener)
    }

    override fun onStop() {
        super.onStop()
        // Remove listener before possible logout, so no PERMISSION_DENIED fires
        database.child("users").removeEventListener(usersListener)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.users_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_profile -> { openMyProfile(); true }
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.action_laws -> { startActivity(Intent(this, LawsActivity::class.java)); true }
            R.id.action_logout -> { logout(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun openMyProfile() {
        val uid = auth.currentUser?.uid ?: ""
        if (uid.isEmpty()) return
        database.child("users").child(uid).get()
            .addOnSuccessListener { snap ->
                val name = snap.child("name").getValue(String::class.java) ?: ""
                val email = snap.child("email").getValue(String::class.java) ?: ""
                val intent = Intent(this, UserProfileActivity::class.java).apply {
                    putExtra("user_uid", uid)
                    putExtra("user_name", name)
                    putExtra("user_email", email)
                }
                startActivity(intent)
            }
            .addOnFailureListener {
                Toast.makeText(this, R.string.profile_load_failed, Toast.LENGTH_SHORT).show()
            }
    }

    private fun logout() {
        // Remove listener BEFORE signOut, to prevent Permission denied callback
        database.child("users").removeEventListener(usersListener)
        // Go offline under this user while still authenticated
        val uid = auth.currentUser?.uid
        if (uid != null) {
            database.child("users").child(uid).updateChildren(
                mapOf(
                    "status" to "offline",
                    "lastSeen" to System.currentTimeMillis()
                )
            )
        }

        auth.signOut()

        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerView)
        tvEmptyState = findViewById(R.id.tvEmptyState)

        recyclerView.layoutManager = LinearLayoutManager(this)
        userList = mutableListOf()
        userAdapter = UserAdapter(userList) { user -> openChat(user) }
        recyclerView.adapter = userAdapter
    }

    private fun initFirebase() {
        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance(
            "https://yourchatapp-6ea16-default-rtdb.europe-west1.firebasedatabase.app"
        ).reference
        currentUserUid = auth.currentUser?.uid ?: ""
    }

    private fun applyToolbarColor() {
        val prefs = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
        val themeMode = prefs.getInt(Constants.KEY_THEME, Constants.THEME_LIGHT)
        val isSanctum = themeMode == Constants.THEME_SANCTUM
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        val toolbarColor = if (isSanctum) getColor(R.color.accent_cyan) else getColor(R.color.accent_purple)
        toolbar.setBackgroundColor(toolbarColor)

        toolbar.popupTheme = if (isSanctum) {
            androidx.appcompat.R.style.ThemeOverlay_AppCompat_Dark
        } else {
            androidx.appcompat.R.style.ThemeOverlay_AppCompat_Light
        }
    }

    private fun openChat(user: User) {
        val intent = Intent(this, ChatActivity::class.java)
        intent.putExtra("user_name", user.name)
        intent.putExtra("user_email", user.email)
        intent.putExtra("user_uid", user.uid)
        startActivity(intent)
    }
}