package com.hisham.yourchatapp2

object ActiveChatTracker {
    @Volatile
    var currentChatId: String? = null
}