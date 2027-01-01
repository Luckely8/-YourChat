package com.hisham.yourchatapp2

import java.util.concurrent.TimeUnit

object StatusFormatter {
    fun format(status: String?, lastSeen: Long?): String {
        if (status == "online") return "● Online"
        if (lastSeen == null || lastSeen == 0L) return "Last seen recently"
        val diff = System.currentTimeMillis() - lastSeen
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        return when {
            minutes < 1 -> "Last seen just now"
            minutes < 60 -> "Last seen ${minutes}m ago"
            hours < 24 -> "Last seen ${hours}h ago"
            days < 7 -> "Last seen ${days}d ago"
            else -> "Last seen a while ago"
        }
    }
}