package com.hisham.yourchatapp2

import android.widget.ImageView
import com.bumptech.glide.Glide

object AvatarLoader {

    fun load(imageView: ImageView, url: String?) {
        if (url.isNullOrEmpty()) {
            imageView.setImageResource(R.drawable.avatar_default)
        } else {
            Glide.with(imageView.context)
                .load(url)
                .circleCrop()
                .placeholder(R.drawable.avatar_default)
                .error(R.drawable.avatar_default)
                .into(imageView)
        }
    }
}