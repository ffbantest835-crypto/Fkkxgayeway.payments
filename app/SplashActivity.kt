package com.example.paymentgateway

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView

class SplashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        val rain = CodeRainView(this)
        root.addView(rain, FrameLayout.LayoutParams(-1, -1))

        val titleTv = TextView(this)
        titleTv.text = "PAYMENT GATEWAY"
        titleTv.textSize = 24f
        titleTv.setTextColor(Color.parseColor("#D4AF37"))
        titleTv.setTypeface(null, Typeface.BOLD)
        titleTv.gravity = Gravity.CENTER
        root.addView(titleTv, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))

        setContentView(root)

        Handler(Looper.getMainLooper()).postDelayed({
            rain.stop()
            val p: SharedPreferences = getSharedPreferences("cfg", MODE_PRIVATE)
            val target = if ((p.getString("api_key", "") ?: "").isEmpty()) AuthActivity::class.java else MainActivity::class.java
            startActivity(Intent(this, target))
            finish()
        }, 8000)
    }
}
