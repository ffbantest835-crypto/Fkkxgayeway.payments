package com.example.paymentgateway

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    lateinit var p: SharedPreferences
    val BG = Color.parseColor("#000000")
    val CARD = Color.parseColor("#0D0D10")
    val TXT = Color.parseColor("#F5F5F7")
    val DIM = Color.parseColor("#8A8A99")
    val GOLD = Color.parseColor("#D4AF37")
    val GREEN = Color.parseColor("#34D399")
    val RED = Color.parseColor("#F87171")
    val BLUE = Color.parseColor("#7EC8FF")

    fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    fun box(c: Int, r: Int = 16) = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat() }
    fun tv(t: String, s: Float = 14f, c: Int = TXT, b: Boolean = false): TextView {
        val t2 = TextView(this)
        t2.text = t; t2.textSize = s; t2.setTextColor(c)
        if (b) t2.setTypeface(null, Typeface.BOLD)
        return t2
    }
    fun btn(t: String, bg: Int, fg: Int, f: () -> Unit): Button {
        val b = Button(this)
        b.text = t; b.isAllCaps = false; b.background = box(bg, 12); b.setTextColor(fg)
        b.setOnClickListener { f() }
        return b
    }
    fun col(): LinearLayout {
        val l = LinearLayout(this)
        l.orientation = LinearLayout.VERTICAL
        l.setPadding(dp(20), dp(44), dp(20), dp(24))
        return l
    }
    fun add(parent: LinearLayout, v: View, top: Int = 12) {
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.topMargin = dp(top)
        parent.addView(v, lp)
    }
    fun apiKey(): String = p.getString("api_key", "") ?: ""

    fun api(method: String, path: String, body: String?, cb: (Int, JSONObject) -> Unit) {
        Thread {
            var code = 0
            var js: JSONObject
            try {
                val c = URL(Config.SERVER_URL + path).openConnection() as HttpURLConnection
                c.requestMethod = method
                c.connectTimeout = 60000
                c.readTimeout = 60000
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("X-API-Key", apiKey())
                if (body != null) {
                    c.doOutput = true
                    c.outputStream.use { it.write(body.toByteArray()) }
                }
                code = c.responseCode
                val stream = if (code < 400) c.inputStream else c.errorStream
                val s = stream?.bufferedReader()?.readText() ?: "{}"
                js = JSONObject(s)
            } catch (e: Exception) {
                js = JSONObject()
                js.put("error", e.message ?: "Network error")
            }
            runOnUiThread { cb(code, js) }
        }.start()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        p = getSharedPreferences("cfg", MODE_PRIVATE)
        if (apiKey().isEmpty()) {
            startActivity(Intent(this, AuthActivity::class.java))
            finish()
            return
        }
        showDashboard()
    }

    fun showDashboard() {
        val root = col()
        root.setBackgroundColor(BG)
        val sv = ScrollView(this)
        sv.setBackgroundColor(BG)
        sv.addView(root)

        val titleTv = tv("PAYMENT GATEWAY", 22f, GOLD, true)
        add(root, titleTv, 0)

        val userId = p.getString("user_id", "-") ?: "-"
        val bank = p.getString("bank_name", "-") ?: "-"
        val infoCard = LinearLayout(this)
        infoCard.orientation = LinearLayout.VERTICAL
        infoCard.background = box(CARD)
        infoCard.setPadding(dp(16), dp(14), dp(16), dp(14))
        infoCard.addView(tv("ACCOUNT", 11f, DIM))
        infoCard.addView(tv(userId, 16f, TXT, true))
        val bankTv = tv("Bank: $bank", 12f, DIM)
        bankTv.setPadding(0, dp(4), 0, 0)
        infoCard.addView(bankTv)
        add(root, infoCard, 20)

        val keyCard = LinearLayout(this)
        keyCard.orientation = LinearLayout.VERTICAL
        keyCard.background = box(CARD)
        keyCard.setPadding(dp(16), dp(14), dp(16), dp(14))
        keyCard.addView(tv("YOUR API KEY", 11f, DIM))
        val keyTv = tv(apiKey(), 13f, TXT)
        keyTv.setTextIsSelectable(true)
        keyCard.addView(keyTv)

        val keyRow = LinearLayout(this)
        val copyBtn = btn("Copy", CARD, GOLD) {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("api_key", keyTv.text.toString()))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }
        keyRow.addView(copyBtn, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(6), 0) })
        val genBtn = btn("Generate New", GOLD, Color.BLACK) {
            api("POST", "/api/key/regenerate", "{}") { code, j ->
                if (code == 200 && j.has("api_key")) {
                    p.edit().putString("api_key", j.optString("api_key", "")).apply()
                    Toast.makeText(this, "New key generated", Toast.LENGTH_SHORT).show()
                    showDashboard()
                } else {
                    Toast.makeText(this, j.optString("error", "Failed"), Toast.LENGTH_LONG).show()
                }
            }
        }
        keyRow.addView(genBtn, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(6), 0, dp(6), 0) })
        val revBtn = btn("Revoke", RED, Color.WHITE) {
            api("POST", "/api/key/revoke", "{}") { code, _ ->
                if (code == 200) Toast.makeText(this, "Revoked", Toast.LENGTH_LONG).show()
            }
        }
        keyRow.addView(revBtn, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(6), 0, 0, 0) })
        keyCard.addView(keyRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        add(root, keyCard, 14)

        val statRow = LinearLayout(this)
        fun statCard(label: String): TextView {
            val c = LinearLayout(this)
            c.orientation = LinearLayout.VERTICAL
            c.background = box(CARD)
            c.setPadding(dp(14), dp(12), dp(14), dp(12))
            c.addView(tv(label, 10f, DIM))
            val v = tv("-", 20f, GOLD, true)
            c.addView(v)
            val lp = LinearLayout.LayoutParams(0, -2, 1f)
            lp.setMargins(dp(4), 0, dp(4), 0)
            statRow.addView(c, lp)
            return v
        }
        val vTotal = statCard("TOTAL")
        val vPending = statCard("PENDING")
        val vCompleted = statCard("COMPLETED")
        add(root, statRow, 20)

        val refreshBtn = btn("Refresh Stats", GOLD, Color.BLACK) {
            api("GET", "/api/stats", null) { code, j ->
                if (code == 200) {
                    vTotal.text = j.optInt("total_orders", 0).toString()
                    vPending.text = j.optInt("pending_orders", 0).toString()
                    vCompleted.text = j.optInt("completed_orders", 0).toString()
                } else {
                    Toast.makeText(this, j.optString("error", "Could not load stats"), Toast.LENGTH_LONG).show()
                }
            }
        }
        add(root, refreshBtn, 16)

        val telegramBtn = btn("Telegram Support", Color.parseColor("#13202E"), BLUE) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/${Config.TELEGRAM_USERNAME}")))
        }
        add(root, telegramBtn, 20)

        setContentView(sv)
        refreshBtn.performClick()
    }
}
