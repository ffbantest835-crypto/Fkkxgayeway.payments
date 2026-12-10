package com.example.paymentgateway

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView

class SplashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        val rain = CodeRainView(this)
        root.addView(rain, FrameLayout.LayoutParams(-1, -1))
        val density = resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val glowRing = FrameLayout(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#332D1A")) }
            alpha = 0f
        }
        root.addView(glowRing, FrameLayout.LayoutParams(dp(170), dp(170), Gravity.CENTER))

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_logo)
            alpha = 0f; scaleX = 0.5f; scaleY = 0.5f
        }
        root.addView(logo, FrameLayout.LayoutParams(dp(110), dp(110), Gravity.CENTER))
        setContentView(root)

        glowRing.animate().alpha(1f).setStartDelay(100).setDuration(800).start()
        logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(300).setDuration(900)
            .setInterpolator(OvershootInterpolator()).start()

        val pulse = ValueAnimator.ofFloat(0.9f, 1.08f).apply {
            duration = 1100; repeatMode = ValueAnimator.REVERSE; repeatCount = ValueAnimator.INFINITE
            addUpdateListener { val v = it.animatedValue as Float; logo.scaleX = v; logo.scaleY = v }
        }
        Handler(Looper.getMainLooper()).postDelayed({ pulse.start() }, 1200)

        val rotate = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 6000; repeatCount = ValueAnimator.INFINITE
            addUpdateListener { glowRing.rotation = it.animatedValue as Float }
        }
        rotate.start()

        Handler(Looper.getMainLooper()).postDelayed({
            rain.stop()
            val p: SharedPreferences = getSharedPreferences("cfg", MODE_PRIVATE)
            val target = if ((p.getString("api_key", "") ?: "").isEmpty()) AuthActivity::class.java else MainActivity::class.java
            startActivity(Intent(this, target)); finish()
        }, 8000)
    }
}
