package com.hisham.yourchatapp2.models

data class Message(
    val senderId: String = "",
    val text: String = "",
    val imageUrl: String = "",
    val videoUrl: String = "",
    val audioUrl: String = "",
    val timestamp: Long = 0L,
    var key: String = "",
    var isPinned: Boolean = false,
    var editedText: String = ""
)