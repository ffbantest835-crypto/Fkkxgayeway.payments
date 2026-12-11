package com.example.paymentgateway

import android.animation.ObjectAnimator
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
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {
    lateinit var p: SharedPreferences
    val BG = Color.parseColor("#000000")
    val CARD = Color.parseColor("#0D0D10")
    val CODE_BG = Color.parseColor("#07070A")
    val TXT = Color.parseColor("#F5F5F7")
    val DIM = Color.parseColor("#8A8A99")
    val GOLD = Color.parseColor("#D4AF37")
    val GREEN = Color.parseColor("#34D399")
    val RED = Color.parseColor("#F87171")
    val BLUE = Color.parseColor("#7EC8FF")

    fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    fun box(c: Int, r: Int = 16) = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat() }
    fun borderBox(c: Int, bc: Int, r: Int = 16) = GradientDrawable().apply {
        setColor(c); cornerRadius = dp(r).toFloat(); setStroke(dp(1), bc)
    }
    fun tv(t: String, s: Float = 14f, c: Int = TXT, b: Boolean = false) = TextView(this).apply {
        text = t; textSize = s; setTextColor(c); if (b) setTypeface(null, Typeface.BOLD)
    }
    fun btn(t: String, bg: Int, fg: Int, f: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; background = box(bg, 12); setTextColor(fg)
        setOnClickListener { f() }
    }
    fun col() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(44), dp(20), dp(24))
    }
    fun add(parent: LinearLayout, v: View, top: Int = 12) {
        parent.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })
    }
    fun apiKey(): String = p.getString("api_key", "") ?: ""

    fun api(method: String, path: String, body: String? = null, cb: (Int, JSONObject) -> Unit) {
        Thread {
            var code = 0
            var js: JSONObject
            try {
                val c = URL(Config.SERVER_URL + path).openConnection() as HttpURLConnection
                c.requestMethod = method
                c.connectTimeout = 60000; c.readTimeout = 60000
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("X-API-Key", apiKey())
                if (body != null) { c.doOutput = true; c.outputStream.use { it.write(body.toByteArray()) } }
                code = c.responseCode
                val s = (if (code < 400) c.inputStream else c.errorStream).bufferedReader().readText()
                js = JSONObject(s)
            } catch (e: Exception) {
                js = JSONObject().put("error", e.message ?: "Network error")
            }
            runOnUiThread { cb(code, js) }
        }.start()
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        p = getSharedPreferences("cfg", MODE_PRIVATE)
        if (apiKey().isEmpty()) {
            startActivity(Intent(this, AuthActivity::class.java)); finish(); return
        }
        showDashboard()
    }

    fun wrapWithCorners(content: View): FrameLayout {
        val frame = FrameLayout(this)
        frame.setBackgroundColor(BG)
        frame.addView(content, FrameLayout.LayoutParams(-1, -1))
        fun dot(g: Int): View {
            val d = View(this)
            d.background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(GOLD) }
            val size = dp(8)
            val lp = FrameLayout.LayoutParams(size, size, g); lp.setMargins(dp(14), dp(14), dp(14), dp(14))
            frame.addView(d, lp)
            ObjectAnimator.ofFloat(d, "alpha", 0.1f, 0.6f).apply {
                duration = 1500 + (Math.random() * 600).toLong()
                repeatMode = ObjectAnimator.REVERSE; repeatCount = ObjectAnimator.INFINITE
                interpolator = LinearInterpolator(); start()
            }
            return d
        }
        dot(Gravity.TOP or Gravity.START); dot(Gravity.TOP or Gravity.END)
        dot(Gravity.BOTTOM or Gravity.START); dot(Gravity.BOTTOM or Gravity.END)
        return frame
    }

    fun telegramFloating(): FrameLayout {
        val fab = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = borderBox(Color.parseColor("#0B1A26"), BLUE, 30)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setOnClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/${Config.TELEGRAM_USERNAME}")))
            }
        }
        // FIX: Image ki jagah Text Icon use kiya hai
        val icon = tv("✈️", 24f, BLUE, true).apply { gravity = Gravity.CENTER }
        fab.addView(icon, LinearLayout.LayoutParams(dp(44), dp(44)))
        ObjectAnimator.ofFloat(fab, "scaleX", 1f, 1.1f).apply {
            duration = 900; repeatMode = ObjectAnimator.REVERSE; repeatCount = ObjectAnimator.INFINITE; start()
        }
        ObjectAnimator.ofFloat(fab, "scaleY", 1f, 1.1f).apply {
            duration = 900; repeatMode = ObjectAnimator.REVERSE; repeatCount = ObjectAnimator.INFINITE; start()
        }
        val frame = FrameLayout(this)
        frame.addView(fab, FrameLayout.LayoutParams(dp(64), dp(64), Gravity.CENTER_VERTICAL or Gravity.END).apply {
            marginEnd = dp(10)
        })
        return frame
    }

    fun jsonTextView(pretty: String): TextView {
        val sp = SpannableStringBuilder(pretty)
        for (m in Regex("\"[^\"]+\"\\s*:").findAll(pretty))
            sp.setSpan(ForegroundColorSpan(GOLD), m.range.first, m.range.last + 1, 0)
        for (m in Regex(":\\s*\"[^\"]*\"").findAll(pretty)) {
            val seg = pretty.substring(m.range.first, m.range.last + 1)
            val start = m.range.first + seg.indexOf("\"")
            sp.setSpan(ForegroundColorSpan(BLUE), start, m.range.last + 1, 0)
        }
        for (m in Regex("\\btrue\\b").findAll(pretty)) sp.setSpan(ForegroundColorSpan(GREEN), m.range.first, m.range.last + 1, 0)
        for (m in Regex("\\bfalse\\b|\\bnull\\b").findAll(pretty)) sp.setSpan(ForegroundColorSpan(RED), m.range.first, m.range.last + 1, 0)
        return TextView(this).apply {
            text = sp; textSize = 12f; setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE; setTextIsSelectable(true)
        }
    }

    fun codeCard(title: String, sample: String, note: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = box(CODE_BG, 14)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        val hr = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        hr.addView(tv(title, 13f, GOLD, true), LinearLayout.LayoutParams(0, -2, 1f))
        val copyBtn = tv("Copy", 12f, GREEN, true)
        copyBtn.setPadding(dp(10), dp(4), dp(10), dp(4))
        copyBtn.setOnClickListener {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText("code", sample))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }
        hr.addView(copyBtn)
        card.addView(hr)
        card.addView(jsonTextView(sample), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        card.addView(tv(note, 11f, DIM).apply { setPadding(0, dp(8), 0, 0) })
        return card
    }

    fun showMenu() {
        val l = col()
        l.addView(btn("<- Back", CARD, TXT) { showDashboard() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        add(l, tv("ACCOUNT OVERVIEW", 20f, GOLD, true), 24)
        val statsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        add(l, statsBox, 20)
        api("GET", "/api/stats", null) { code, j ->
            statsBox.removeAllViews()
            if (code != 200) { statsBox.addView(tv(j.optString("error", "Error"), 13f, RED)); return@api }
            fun statCard(label: String, value: String, color: Int): LinearLayout {
                val c = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; background = box(CARD); setPadding(dp(18), dp(16), dp(18), dp(16))
                }
                c.addView(tv(label, 12f, DIM))
                c.addView(tv(value, 28f, color, true))
                return c
            }
            add(statsBox, statCard("TOTAL ORDERS", j.optInt("total_orders", 0).toString(), GOLD), 0)
            add(statsBox, statCard("TOTAL PAID", j.optInt("completed_orders", 0).toString(), GREEN), 12)
            add(statsBox, statCard("TOTAL PENDING", j.optInt("pending_orders", 0).toString(), RED), 12)
        }
        setContentView(wrapWithCorners(ScrollView(this).apply { setBackgroundColor(BG); addView(l) }))
    }

    fun showHistory() {
        val l = col()
        l.addView(btn("<- Back", CARD, TXT) { showDashboard() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        add(l, tv("ORDER HISTORY", 20f, GOLD, true), 24)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        add(l, list, 14)
        api("GET", "/api/history", null) { code, j ->
            list.removeAllViews()
            if (code != 200) { list.addView(tv(j.optString("error", "Error"), 13f, RED)); return@api }
            val arr = j.getJSONArray("orders")
            if (arr.length() == 0) list.addView(tv("No orders yet.", 13f, DIM))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val status = o.optString("status", "-")
                val c = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; background = box(CARD, 12)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                val color = when (status) { "paid" -> GREEN; "pending" -> GOLD; else -> DIM }
                c.addView(tv("Rs ${o.optDouble("amount", 0.0)}   ${status.uppercase()}", 15f, color, true))
                c.addView(tv("Order: ${o.optString("order_id")}", 11f, DIM))
                c.addView(tv("Platform: ${o.optString("platform", "unknown")}", 11f, DIM))
                val ts = o.optLong("created", 0) * 1000
                c.addView(tv("Time: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(ts))}", 11f, DIM))
                add(list, c, 10)
            }
        }
        setContentView(wrapWithCorners(ScrollView(this).apply { setBackgroundColor(BG); addView(l) }))
    }

    fun showUsage() {
        val l = col()
        l.addView(btn("<- Back", CARD, TXT) { showDashboard() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        add(l, tv("WHERE IS MY API USED", 20f, GOLD, true), 24)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        add(l, box, 14)
        api("GET", "/api/usage", null) { code, j ->
            box.removeAllViews()
            if (code != 200) { box.addView(tv(j.optString("error", "Error"), 13f, RED)); return@api }
            box.addView(jsonTextView(j.toString(2)))
        }
        setContentView(wrapWithCorners(ScrollView(this).apply { setBackgroundColor(BG); addView(l) }))
    }

    fun showDashboard() {
        val root = col()
        val sv = ScrollView(this).apply { setBackgroundColor(BG); addView(root) }

        val topRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val menuBtn = tv("☰", 26f, GOLD, true)
        menuBtn.setOnClickListener { showMenu() }
        topRow.addView(menuBtn)
        
        // FIX: Image ki jagah Text Icon use kiya hai
        val logo = tv("💳", 28f, GOLD, true)
        topRow.addView(logo, LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginStart = dp(12) })
        
        val titleTv = tv("  PAYMENT GATEWAY", 19f, GOLD, true)
        ObjectAnimator.ofFloat(titleTv, "alpha", 0.6f, 1f).apply {
            duration = 1400; repeatMode = ObjectAnimator.REVERSE; repeatCount = ObjectAnimator.INFINITE
            interpolator = LinearInterpolator(); start()
        }
        topRow.addView(titleTv)
        add(root, topRow, 0)

        val userId = p.getString("user_id", "-") ?: "-"
        val bank = p.getString("bank_name", "-") ?: "-"
        val infoCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = box(CARD); setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        infoCard.addView(tv("ACCOUNT", 11f, DIM))
        infoCard.addView(tv(userId, 16f, TXT, true))
        infoCard.addView(tv("Bank: $bank", 12f, DIM).apply { setPadding(0, dp(4), 0, 0) })
        add(root, infoCard, 24)

        val keyCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = box(CARD); setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        keyCard.addView(tv("YOUR API KEY", 11f, DIM))
        val keyTv = tv(apiKey(), 13f, TXT).apply { setTextIsSelectable(true) }
        keyCard.addView(keyTv)
        val keyRow = LinearLayout(this)
        keyRow.addView(btn("Copy", CARD, GOLD) {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText("api_key", keyTv.text.toString()))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(6), 0) })
        keyRow.addView(btn("Generate New", GOLD, Color.BLACK) {
            api("POST", "/api/key/regenerate", "{}") { code, j ->
                if (code == 200 && j.has("api_key")) {
                    p.edit().putString("api_key", j.getString("api_key")).apply()
                    Toast.makeText(this, "New key generated", Toast.LENGTH_SHORT).show()
                    showDashboard()
                } else Toast.makeText(this, j.optString("error", "Failed"), Toast.LENGTH_LONG).show()
            }
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(6), 0, dp(6), 0) })
        keyRow.addView(btn("Revoke", RED, Color.WHITE) {
            api("POST", "/api/key/revoke", "{}") { code, _ ->
                if (code == 200) Toast.makeText(this, "Revoked. Generate New to restore.", Toast.LENGTH_LONG).show()
            }
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(6), 0, 0, 0) })
        keyCard.addView(keyRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        add(root, keyCard, 14)

        val urlCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = box(CARD); setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        urlCard.addView(tv("SERVER URL", 11f, DIM))
        val urlTv = tv(Config.SERVER_URL, 13f, TXT).apply { setTextIsSelectable(true) }
        urlCard.addView(urlTv)
        urlCard.addView(btn("Copy Server URL", CARD, GOLD) {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                .setPrimaryClip(ClipData.newPlainText("url", urlTv.text.toString()))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        add(root, urlCard, 14)

        val actionsRow = LinearLayout(this)
        actionsRow.addView(btn("Check All History", GOLD, Color.BLACK) { showHistory() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(0, 0, dp(6), 0) })
        actionsRow.addView(btn("API Usage", CARD, GOLD) { showUsage() },
            LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(6), 0, 0, 0) })
        add(root, actionsRow, 18)

        add(root, tv("API INSTRUCTIONS", 13f, DIM, true), 26)
        add(root, codeCard("To Create Order",
            "POST ${Config.SERVER_URL}/api/order\nHeader: X-API-Key: ${apiKey()}\n{\n  \"order_id\": \"A101\",\n  \"amount\": 100\n}",
            "Returns pay_amount - exact amount the customer must pay."), 10)
        add(root, codeCard("To Verify Order",
            "GET ${Config.SERVER_URL}/api/verify/A101\nHeader: X-API-Key: ${apiKey()}",
            "Status becomes true (paid) automatically once SMS is detected."), 12)
        add(root, codeCard("To Check Status",
            "GET ${Config.SERVER_URL}/api/stats\nHeader: X-API-Key: ${apiKey()}",
            "Returns total_orders, pending_orders, completed_orders."), 12)

        val container = FrameLayout(this)
        container.addView(sv, FrameLayout.LayoutParams(-1, -1))
        container.addView(telegramFloating(), FrameLayout.LayoutParams(-1, -1))
        setContentView(wrapWithCorners(container))
    }
}
