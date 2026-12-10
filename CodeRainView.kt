package com.example.paymentgateway

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.View
import kotlin.random.Random

class CodeRainView(context: Context) : View(context) {
    private val chars = "01{}()[]<>/\\#$%;=+-*PGATEWAY".toCharArray()
    private val columns = mutableListOf<Column>()
    private val paint = Paint().apply { isAntiAlias = true; textSize = 32f }
    private val handler = Handler(Looper.getMainLooper())
    private var running = true

    data class Column(var x: Float, var y: Float, var speed: Float, var text: String)

    init {
        setBackgroundColor(Color.parseColor("#000000"))
        post {
            val w = width.takeIf { it > 0 } ?: 1080
            val h = height.takeIf { it > 0 } ?: 2000
            repeat((w / 55)) {
                columns.add(Column(
                    x = (it * 55).toFloat(),
                    y = Random.nextInt(-h, 0).toFloat(),
                    speed = Random.nextInt(7, 20).toFloat(),
                    text = chars.random().toString()
                ))
            }
            startLoop()
        }
    }

    private fun startLoop() {
        val r = object : Runnable {
            override fun run() {
                if (!running) return
                invalidate()
                handler.postDelayed(this, 40)
            }
        }
        handler.post(r)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.parseColor("#000000"))
        for (c in columns) {
            c.y += c.speed
            if (c.y > height + 40) { c.y = -40f; c.text = chars.random().toString() }
            paint.color = Color.parseColor("#D4AF37"); paint.alpha = 230
            canvas.drawText(c.text, c.x, c.y, paint)
            paint.color = Color.parseColor("#F0D77A"); paint.alpha = 80
            canvas.drawText(c.text, c.x, c.y - 32, paint)
        }
    }

    fun stop() { running = false }
}
