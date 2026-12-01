package br.com.pestinha

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

class MenuView(private val svc: PetOverlayService, private val onPick: (Int) -> Unit) : LinearLayout(svc) {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private class Cell(ctx: Context, val kind: Int, val label: String, val dim: Boolean) : View(ctx) {
        private val d = ctx.resources.displayMetrics.density
        private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        private val tp = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val w = width.toFloat()
            val h = height.toFloat()
            bg.color = Color.rgb(28, 36, 56)
            c.drawRoundRect(RectF(0f, 0f, w, h), 14f * d, 14f * d, bg)
            val col = if (dim) Color.rgb(110, 125, 150) else Color.rgb(90, 180, 255)
            if (label.isEmpty()) {
                Icons.draw(c, kind, w / 2f, h / 2f, h * 0.42f, col)
            } else {
                Icons.draw(c, kind, w / 2f, h * 0.40f, h * 0.36f, col)
                tp.color = Color.rgb(210, 222, 240)
                tp.textSize = 10.5f * d
                tp.textAlign = Paint.Align.CENTER
                c.drawText(label, w / 2f, h * 0.88f, tp)
            }
        }
    }

    init {
        orientation = VERTICAL
        val g = GradientDrawable()
        g.setColor(Color.rgb(14, 18, 30))
        g.cornerRadius = dp(22).toFloat()
        g.setStroke(dp(2), Color.rgb(80, 175, 255))
        background = g
        setPadding(dp(10), dp(10), dp(10), dp(10))

        val head = LinearLayout(svc)
        head.gravity = Gravity.CENTER_VERTICAL
        val box = LinearLayout(svc)
        box.orientation = VERTICAL
        val name = TextView(svc)
        name.text = svc.petName()
        name.setTextColor(Color.WHITE)
        name.textSize = 16f
        val info = TextView(svc)
        info.text = svc.brain.describe()
        info.setTextColor(Color.rgb(150, 165, 190))
        info.textSize = 11f
        box.addView(name)
        box.addView(info)
        head.addView(box, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        val x = Cell(svc, Icons.CLOSE, "", false)
        x.setOnClickListener { onPick(-1) }
        head.addView(x, LayoutParams(dp(38), dp(38)))
        addView(head, LayoutParams(dp(258), LayoutParams.WRAP_CONTENT))

        val items = listOf(
            Triple(Icons.CHAT, "Conversar", false),
            Triple(Icons.SEARCH, "Pesquisar", false),
            Triple(Icons.POOL, "Sinuca", false),
            Triple(Icons.FOOD, "Comida", false),
            Triple(Icons.HEART, "Carinho", false),
            Triple(Icons.SLEEP, "Dormir", false),
            Triple(Icons.MIC, "Voz", false),
            Triple(Icons.EYE, "Tela", true),
            Triple(Icons.POWER, "Fechar pet", false)
        )
        var row: LinearLayout? = null
        for ((i, item) in items.withIndex()) {
            if (i % 3 == 0) {
                row = LinearLayout(svc)
                addView(row, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
            }
            val cell = Cell(svc, item.first, item.second, item.third)
            val k = item.first
            cell.setOnClickListener { onPick(k) }
            val lp = LayoutParams(dp(78), dp(78))
            lp.setMargins(dp(4), dp(4), dp(4), dp(4))
            row?.addView(cell, lp)
        }
    }
}
