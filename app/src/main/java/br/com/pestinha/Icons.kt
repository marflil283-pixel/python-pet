package br.com.pestinha

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

object Icons {
    const val CHAT = 0
    const val SEARCH = 1
    const val POOL = 2
    const val FOOD = 3
    const val HEART = 4
    const val SLEEP = 5
    const val EYE = 6
    const val CLOSE = 7
    const val POWER = 8
    const val MIC = 9
    
    fun draw(c: Canvas, kind: Int, cx: Float, cy: Float, s: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = color
        p.style = Paint.Style.STROKE
        p.strokeWidth = s * 0.12f
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        val r = s / 2f
        when (kind) {
            CHAT -> {
                c.drawRoundRect(RectF(cx - r, cy - r * 0.8f, cx + r, cy + r * 0.5f), r * 0.35f, r * 0.35f, p)
                val tail = Path()
                tail.moveTo(cx - r * 0.4f, cy + r * 0.5f)
                tail.lineTo(cx - r * 0.6f, cy + r * 0.95f)
                tail.lineTo(cx, cy + r * 0.5f)
                c.drawPath(tail, p)
                p.style = Paint.Style.FILL
                c.drawCircle(cx - r * 0.45f, cy - r * 0.15f, r * 0.1f, p)
                c.drawCircle(cx, cy - r * 0.15f, r * 0.1f, p)
                c.drawCircle(cx + r * 0.45f, cy - r * 0.15f, r * 0.1f, p)
            }
            SEARCH -> {
                c.drawCircle(cx - r * 0.15f, cy - r * 0.15f, r * 0.6f, p)
                c.drawLine(cx + r * 0.3f, cy + r * 0.3f, cx + r * 0.9f, cy + r * 0.9f, p)
            }
            POOL -> {
                c.drawCircle(cx, cy, r * 0.9f, p)
                c.drawCircle(cx, cy - r * 0.1f, r * 0.38f, p)
            }
            FOOD -> {
                p.strokeWidth = s * 0.2f
                c.drawLine(cx - r * 0.6f, cy + r * 0.6f, cx + r * 0.6f, cy - r * 0.6f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(cx - r * 0.85f, cy + r * 0.45f, r * 0.26f, p)
                c.drawCircle(cx - r * 0.45f, cy + r * 0.85f, r * 0.26f, p)
                c.drawCircle(cx + r * 0.85f, cy - r * 0.45f, r * 0.26f, p)
                c.drawCircle(cx + r * 0.45f, cy - r * 0.85f, r * 0.26f, p)
            }
            HEART -> {
                val h = Path()
                h.moveTo(cx, cy + r * 0.8f)
                h.cubicTo(cx - r * 1.3f, cy + r * 0.1f, cx - r * 0.9f, cy - r * 0.9f, cx, cy - r * 0.3f)
                h.cubicTo(cx + r * 0.9f, cy - r * 0.9f, cx + r * 1.3f, cy + r * 0.1f, cx, cy + r * 0.8f)
                h.close()
                c.drawPath(h, p)
            }
            SLEEP -> {
                val outer = Path()
                outer.addCircle(cx, cy, r * 0.85f, Path.Direction.CW)
                val inner = Path()
                inner.addCircle(cx + r * 0.5f, cy - r * 0.3f, r * 0.7f, Path.Direction.CW)
                outer.op(inner, Path.Op.DIFFERENCE)
                p.style = Paint.Style.FILL
                c.drawPath(outer, p)
            }
            EYE -> {
                c.drawOval(RectF(cx - r, cy - r * 0.55f, cx + r, cy + r * 0.55f), p)
                p.style = Paint.Style.FILL
                c.drawCircle(cx, cy, r * 0.28f, p)
            }
            CLOSE -> {
                c.drawLine(cx - r * 0.6f, cy - r * 0.6f, cx + r * 0.6f, cy + r * 0.6f, p)
                c.drawLine(cx + r * 0.6f, cy - r * 0.6f, cx - r * 0.6f, cy + r * 0.6f, p)
            }
            MIC -> {
                c.drawRoundRect(RectF(cx - r * 0.3f, cy - r * 0.9f, cx + r * 0.3f, cy + r * 0.2f), r * 0.3f, r * 0.3f, p)
                c.drawArc(RectF(cx - r * 0.65f, cy - r * 0.5f, cx + r * 0.65f, cy + r * 0.6f), 0f, 180f, false, p)
                c.drawLine(cx, cy + r * 0.6f, cx, cy + r * 0.95f, p)
                c.drawLine(cx - r * 0.35f, cy + r * 0.95f, cx + r * 0.35f, cy + r * 0.95f, p)
            }
            POWER -> {
                c.drawArc(RectF(cx - r * 0.8f, cy - r * 0.7f, cx + r * 0.8f, cy + r * 0.9f), -60f, 300f, false, p)
                c.drawLine(cx, cy - r * 0.9f, cx, cy - r * 0.1f, p)
            }
        }
    }
}
