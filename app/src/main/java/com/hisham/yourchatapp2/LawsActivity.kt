package com.hisham.yourchatapp2

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.color.MaterialColors

class LawsActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scrollView = ScrollView(this)
        scrollView.setBackgroundColor(MaterialColors.getColor(scrollView, android.R.attr.colorBackground))

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 64, 48, 64)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

        container.addView(TextView(this).apply {
            text = "⚜️ THE LAWS OF THE SANCTUM ⚜️"
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.accent_gold))
            gravity = Gravity.CENTER
        })

        container.addView(TextView(this).apply { text = "\n\n" })

        val laws = listOf(
            "I.   A narrative may define its own ending.",
            "II.  A moment may be held as a choice.",
            "III. No story shall be forced into solitude."
        )
        for (law in laws) {
            container.addView(TextView(this).apply {
                text = law
                textSize = 18f
                setTypeface(typeface, Typeface.ITALIC)
                setTextColor(MaterialColors.getColor(this, android.R.attr.textColorPrimary))
                gravity = Gravity.CENTER
                setPadding(0, 16, 0, 16)
            })
        }

        container.addView(TextView(this).apply { text = "\n" })

        container.addView(TextView(this).apply {
            text = "“The Infinite Library is open. And it is being read.”"
            textSize = 14f
            setTypeface(typeface, Typeface.ITALIC)
            setTextColor(ContextCompat.getColor(context, R.color.accent_cyan))
            gravity = Gravity.CENTER
        })

        container.addView(TextView(this).apply { text = "\n" })

        container.addView(TextView(this).apply {
            text = "⚜️ Signature Design by Hisham Asaad ⚜️"
            textSize = 11f
            setTextColor(MaterialColors.getColor(this, android.R.attr.textColorSecondary))
            gravity = Gravity.CENTER
            alpha = 0.7f
        })

        scrollView.addView(container)
        setContentView(scrollView)
    }
}