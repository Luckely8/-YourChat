package com.hisham.yourchatapp2.utils

import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

fun View.rotateAndNavigate(action: () -> Unit) {
    animate()
        .rotation(360f)
        .setDuration(350)
        .setInterpolator(AccelerateDecelerateInterpolator())
        .withEndAction { action() }
        .start()
}