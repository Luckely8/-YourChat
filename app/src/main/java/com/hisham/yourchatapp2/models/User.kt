package com.hisham.yourchatapp2.models

@Suppress("unused")
data class User(
    var uid: String = "",
    var name: String = "",
    var email: String = "",
    var bio: String = "",
    var quote: String = "",
    var avatarUrl: String = "",
    var status: String = "offline",
    var lastSeen: Long = 0L,
    var fcmToken: String = ""
)