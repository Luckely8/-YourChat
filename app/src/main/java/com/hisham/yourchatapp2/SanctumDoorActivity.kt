package com.hisham.yourchatapp2

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.edit
import com.google.android.material.color.MaterialColors
import com.google.firebase.auth.FirebaseAuth

@Suppress("DEPRECATION")
class SanctumDoorActivity : BaseActivity() {

    private lateinit var btnSanctum: Button
    private lateinit var btnParchment: Button
    private lateinit var ivIconBg: ImageView
    private lateinit var ivIconCrown: ImageView
    private lateinit var auth: FirebaseAuth
    private var isProcessing = false

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
        val isSanctum = prefs.getInt(Constants.KEY_THEME, Constants.THEME_LIGHT) == Constants.THEME_SANCTUM

        val scrollView = ScrollView(this)
        scrollView.setBackgroundColor(
            MaterialColors.getColor(scrollView, android.R.attr.colorBackground)
        )

        val mainLayout = LinearLayout(this)
        mainLayout.orientation = LinearLayout.VERTICAL
        mainLayout.setPadding(dp(32), dp(32), dp(32), dp(32))

        val topSpacer = View(this)
        topSpacer.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        mainLayout.addView(topSpacer)

        // ---- Icon: background + rotating crown ----
        val iconContainer = FrameLayout(this)
        val iconParams = LinearLayout.LayoutParams(dp(120), dp(120))
        iconParams.gravity = Gravity.CENTER_HORIZONTAL
        iconParams.bottomMargin = dp(32)
        iconContainer.layoutParams = iconParams

        ivIconBg = ImageView(this)
        ivIconBg.layoutParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        // Use the background-only image
        ivIconBg.setImageResource(R.drawable.ic_sanctum_bg)
        ivIconBg.contentDescription = "Sanctum background"

        ivIconCrown = ImageView(this)
        val crownSize = dp(88) // size of crown relative to 120dp background
        val crownParams = FrameLayout.LayoutParams(crownSize, crownSize)
        crownParams.gravity = Gravity.CENTER
        ivIconCrown.layoutParams = crownParams
        // Use the crown-only image
        ivIconCrown.setImageResource(R.drawable.ic_sanctum_crown)
        ivIconCrown.contentDescription = "Sanctum crown"

        iconContainer.addView(ivIconBg)
        iconContainer.addView(ivIconCrown)
        mainLayout.addView(iconContainer)

        val tvTitle = TextView(this)
        tvTitle.setText(R.string.sanctum_title)
        tvTitle.textSize = 28f
        tvTitle.setTypeface(tvTitle.typeface, android.graphics.Typeface.BOLD)
        tvTitle.setTextColor(getColor(R.color.accent_gold))
        val titleParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        titleParams.gravity = Gravity.CENTER_HORIZONTAL
        titleParams.bottomMargin = dp(8)
        tvTitle.layoutParams = titleParams
        mainLayout.addView(tvTitle)

        val tvSubtitle = TextView(this)
        tvSubtitle.setText(R.string.sanctum_subtitle)
        tvSubtitle.textSize = 16f
        tvSubtitle.setTextColor(getColor(R.color.accent_purple))
        val subtitleParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        subtitleParams.gravity = Gravity.CENTER_HORIZONTAL
        subtitleParams.bottomMargin = dp(48)
        tvSubtitle.layoutParams = subtitleParams
        mainLayout.addView(tvSubtitle)

        btnSanctum = Button(this)
        btnSanctum.setText(R.string.enter_sanctum)
        btnSanctum.textSize = 18f
        btnSanctum.setTextColor(Color.WHITE)
        btnSanctum.isAllCaps = false
        val sanctumDrawable = GradientDrawable().apply {
            setColor(getColor(R.color.accent_purple))
            cornerRadius = dp(28).toFloat()
        }
        btnSanctum.background = sanctumDrawable
        val sanctumParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(56)
        )
        sanctumParams.bottomMargin = dp(24)
        btnSanctum.layoutParams = sanctumParams
        mainLayout.addView(btnSanctum)

        btnParchment = Button(this)
        btnParchment.setText(R.string.enter_parchment)
        btnParchment.textSize = 18f
        btnParchment.setTextColor(getColor(R.color.accent_cyan))
        btnParchment.isAllCaps = false
        val parchmentBg = if (isSanctum) getColor(R.color.surface_dark) else Color.LTGRAY
        val borderDrawable = GradientDrawable().apply {
            setColor(parchmentBg)
            setStroke(dp(2), getColor(R.color.accent_cyan))
            cornerRadius = dp(28).toFloat()
        }
        btnParchment.background = borderDrawable
        val parchmentParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(56)
        )
        btnParchment.layoutParams = parchmentParams
        mainLayout.addView(btnParchment)

        val tvSignature = TextView(this)
        tvSignature.setText(R.string.designer_signature_full)
        tvSignature.textSize = 12f
        tvSignature.setTextColor(
            MaterialColors.getColor(tvSignature, android.R.attr.textColorSecondary)
        )
        tvSignature.gravity = Gravity.CENTER
        tvSignature.setPadding(0, dp(48), 0, dp(16))
        val signatureParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        signatureParams.gravity = Gravity.CENTER_HORIZONTAL
        tvSignature.layoutParams = signatureParams
        mainLayout.addView(tvSignature)

        val bottomSpacer = View(this)
        bottomSpacer.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        )
        mainLayout.addView(bottomSpacer)

        scrollView.addView(
            mainLayout,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        setContentView(scrollView)

        auth = FirebaseAuth.getInstance()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        isProcessing = false
        ivIconCrown.rotation = 0f
    }

    private fun setupListeners() {
        btnSanctum.setOnClickListener { selectMode(Constants.THEME_SANCTUM) }
        btnParchment.setOnClickListener { selectMode(Constants.THEME_LIGHT) }
    }

    private fun selectMode(theme: Int) {
        if (isProcessing) return
        isProcessing = true
        saveTheme(theme)

        // Rotate ONLY the crown
        ivIconCrown.animate()
            .rotation(360f)
            .setDuration(500)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .start()

        Handler(Looper.getMainLooper()).postDelayed({ navigateToNext() }, 500)
    }

    private fun saveTheme(theme: Int) {
        getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE).edit {
            putInt(Constants.KEY_THEME, theme)
        }
        VoiceFirstPrefs(this).setVoiceFirstEnabled(theme == Constants.THEME_SANCTUM)
        val message = if (theme == Constants.THEME_SANCTUM) {
            R.string.welcome_sanctum
        } else {
            R.string.parchment_awaits
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun navigateToNext() {
        val intent = if (auth.currentUser != null) {
            Intent(this, UsersActivity::class.java)
        } else {
            Intent(this, LoginActivity::class.java)
        }
        startActivity(intent)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        super.onBackPressed()
        finishAffinity()
    }
}