package com.example.paymentgateway

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class AuthActivity : Activity() {
    lateinit var p: SharedPreferences
    val BG = Color.parseColor("#000000")
    val CARD = Color.parseColor("#111114")
    val TXT = Color.parseColor("#F5F5F7")
    val DIM = Color.parseColor("#9690A8")
    val GOLD = Color.parseColor("#D4AF37")
    var isLoginMode = true

    fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    fun box(c: Int, r: Int = 16) = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat() }
    fun tv(t: String, s: Float = 14f, c: Int = TXT, b: Boolean = false) = TextView(this).apply {
        text = t; textSize = s; setTextColor(c); if (b) setTypeface(null, Typeface.BOLD)
    }
    fun btn(t: String, bg: Int, fg: Int, f: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; background = box(bg, 12); setTextColor(fg)
        setOnClickListener { f() }
    }
    fun input(hint: String, password: Boolean = false) = EditText(this).apply {
        this.hint = hint
        background = box(CARD, 12)
        setTextColor(TXT); setHintTextColor(DIM)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        if (password) inputType = 129
    }
    fun add(parent: LinearLayout, v: View, top: Int = 12) {
        parent.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })
    }

    lateinit var root: LinearLayout
    lateinit var bankRow: LinearLayout
    lateinit var bankInput: EditText
    lateinit var userInput: EditText
    lateinit var passInput: EditText
    lateinit var statusTv: TextView
    lateinit var modeBtn: Button
    lateinit var actionBtn: Button
    lateinit var titleTv: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        p = getSharedPreferences("cfg", MODE_PRIVATE)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(24), dp(40), dp(24), dp(24))
            setBackgroundColor(BG)
        }
        val sv = ScrollView(this).apply { setBackgroundColor(BG); addView(root) }

        val logo = ImageView(this).apply { setImageResource(R.drawable.ic_logo) }
        root.addView(logo, LinearLayout.LayoutParams(dp(70), dp(70)).apply { gravity = Gravity.CENTER_HORIZONTAL })

        titleTv = tv("PAYMENT GATEWAY", 22f, GOLD, true).apply { gravity = Gravity.CENTER }
        add(root, titleTv, 16)
        add(root, tv("Login", 13f, DIM).apply { gravity = Gravity.CENTER }.also { it.tag = "subtitle" }, 2)

        userInput = input("User ID (email)")
        add(root, userInput, 30)
        passInput = input("Password", true)
        add(root, passInput, 14)

        bankRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        bankInput = input("Bank SMS sender name (e.g. HDFCBK)")
        bankRow.addView(tv("Which bank do you receive payments from?", 12f, DIM))
        bankRow.addView(bankInput, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        bankRow.visibility = View.GONE
        add(root, bankRow, 14)

        statusTv = tv("", 13f, DIM)
        add(root, statusTv, 10)

        actionBtn = btn("Login", GOLD, Color.BLACK) { submit() }
        add(root, actionBtn, 16)

        modeBtn = btn("New here? Create Account", CARD, GOLD) { toggleMode() }
        add(root, modeBtn, 10)

        setContentView(sv)
    }

    fun toggleMode() {
        isLoginMode = !isLoginMode
        actionBtn.text = if (isLoginMode) "Login" else "Create Account"
        modeBtn.text = if (isLoginMode) "New here? Create Account" else "Already have an account? Login"
        bankRow.visibility = if (isLoginMode) View.GONE else View.VISIBLE
        statusTv.text = ""
    }

    fun api(method: String, path: String, body: String, cb: (Int, JSONObject) -> Unit) {
        Thread {
            var code = 0
            var js: JSONObject
            try {
                val c = URL(Config.SERVER_URL + path).openConnection() as HttpURLConnection
                c.requestMethod = method
                c.connectTimeout = 60000; c.readTimeout = 60000
                c.setRequestProperty("Content-Type", "application/json")
                c.doOutput = true
                c.outputStream.use { it.write(body.toByteArray()) }
                code = c.responseCode
                val s = (if (code < 400) c.inputStream else c.errorStream).bufferedReader().readText()
                js = JSONObject(s)
            } catch (e: Exception) {
                js = JSONObject().put("error", e.message ?: "Network error")
            }
            runOnUiThread { cb(code, js) }
        }.start()
    }

    fun submit() {
        val userId = userInput.text.toString().trim()
        val pass = passInput.text.toString()
        if (userId.isEmpty() || pass.isEmpty()) {
            statusTv.text = "Please fill all fields."; return
        }
        if (isLoginMode) {
            statusTv.text = "Logging in..."
            val payload = JSONObject().put("user_id", userId).put("password", pass).toString()
            api("POST", "/auth/login", payload) { code, j ->
                if (code == 200 && j.has("api_key")) {
                    p.edit().putString("api_key", j.getString("api_key"))
                        .putString("user_id", j.getString("user_id"))
                        .putString("bank_name", j.getString("bank_name")).apply()
                    startActivity(Intent(this, MainActivity::class.java)); finish()
                } else {
                    statusTv.text = j.optString("error", "Login failed")
                }
            }
        } else {
            val bank = bankInput.text.toString().trim().uppercase()
            if (bank.isEmpty()) { statusTv.text = "Please enter your bank sender name."; return }
            statusTv.text = "Creating account..."
            val payload = JSONObject().put("user_id", userId).put("password", pass).put("bank_name", bank).toString()
            api("POST", "/auth/signup", payload) { code, j ->
                if (code == 200 && j.has("api_key")) {
                    p.edit().putString("api_key", j.getString("api_key"))
                        .putString("user_id", userId)
                        .putString("bank_name", j.getString("bank_name")).apply()
                    startActivity(Intent(this, MainActivity::class.java)); finish()
                } else {
                    statusTv.text = j.optString("error", "Signup failed")
                }
            }
        }
    }
}
