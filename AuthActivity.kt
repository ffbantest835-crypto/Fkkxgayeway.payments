package com.example.paymentgateway

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*

class AuthActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Agar API key pehle se save hai, toh direct MainActivity kholo
        val p = getSharedPreferences("cfg", MODE_PRIVATE)
        if (!p.getString("api_key", "").isNullOrEmpty()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        // Screen Layout
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(60, 60, 60, 60)
            setBackgroundColor(Color.parseColor("#000000"))
        }

        val title = TextView(this).apply {
            text = "PAYMENT GATEWAY\nLOGIN"
            textSize = 26f
            setTextColor(Color.parseColor("#D4AF37")) // Gold Color
            gravity = Gravity.CENTER
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        layout.addView(title)

        val apiKeyInput = EditText(this).apply {
            hint = "Enter your API Key"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            inputType = InputType.TYPE_CLASS_TEXT
            setPadding(20, 40, 20, 40)
        }
        layout.addView(apiKeyInput)

        val saveBtn = Button(this).apply {
            text = "LOGIN / SAVE KEY"
            setBackgroundColor(Color.parseColor("#D4AF37"))
            setTextColor(Color.BLACK)
            setOnClickListener {
                val key = apiKeyInput.text.toString().trim()
                if (key.isNotEmpty()) {
                    p.edit().putString("api_key", key).apply()
                    startActivity(Intent(this@AuthActivity, MainActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this@AuthActivity, "API Key required!", Toast.LENGTH_SHORT).show()
                }
            }
        }
        layout.addView(saveBtn)

        setContentView(layout)
    }
}
