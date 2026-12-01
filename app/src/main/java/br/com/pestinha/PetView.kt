package br.com.pestinha

import android.graphics.*
import android.os.*
import android.view.*
import kotlin.math.*

class PetView(private val svc: PetOverlayService) : View(svc) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var downX = 0f; private var downY = 0f; private var startX = 0; private var startY = 0
    private var moved = false
    private val handlerLocal = Handler(Looper.getMainLooper())
    private var longPress = false
    private val density = resources.displayMetrics.density
    private val blue = Color.rgb(80, 175, 255)
    private fun dp(v: Float) = v * density

    private fun statusColor(): Int {
        val b = svc.brain
        if (b.sleeping) return Color.rgb(150, 130, 255)
        if (b.hunger < 25f) return Color.rgb(255, 170, 60)
        if (b.love < 25f) return Color.rgb(255, 95, 120)
        if (b.joy < 25f) return Color.rgb(150, 160, 185)
        if (b.love > 75f) return Color.rgb(90, 225, 150)
        return blue
    }

    private fun line(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float) { c.drawLine(x1, y1, x2, y2, paint) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = width.toFloat() / dp(150f)
        canvas.save(); canvas.scale(scale, scale)
        val now = System.currentTimeMillis()
        val bob = if (longPress) 0f else (sin(now / 450.0) * 2.3).toFloat()
        canvas.translate(0f, bob)
        val mood = svc.brain.mood()
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND

        paint.style = Paint.Style.FILL; paint.color = Color.argb(70, 60, 160, 255)
        canvas.drawOval(RectF(38f, 139f, 112f, 148f), paint)
        paint.color = Color.rgb(20, 22, 32)
        canvas.drawRoundRect(RectF(53f, 111f, 67f, 138f), 5f, 5f, paint)
        canvas.drawRoundRect(RectF(83f, 111f, 97f, 138f), 5f, 5f, paint)
        paint.color = Color.rgb(34, 38, 52)
        val torso = Path(); torso.moveTo(42f, 84f); torso.lineTo(108f, 84f); torso.lineTo(118f, 119f); torso.lineTo(33f, 119f); torso.close()
        canvas.drawPath(torso, paint)
        paint.color = Color.rgb(232, 233, 237)
        val shirt = Path(); shirt.moveTo(62f, 84f); shirt.lineTo(88f, 84f); shirt.lineTo(75f, 104f); shirt.close()
        canvas.drawPath(shirt, paint)
        paint.color = Color.rgb(174, 38, 53)
        val tie = Path(); tie.moveTo(70f, 88f); tie.lineTo(80f, 88f); tie.lineTo(79f, 106f); tie.lineTo(75f, 112f); tie.lineTo(71f, 106f); tie.close()
        canvas.drawPath(tie, paint)
        paint.color = Color.rgb(52, 58, 76)
        val lap1 = Path(); lap1.moveTo(56f, 84f); lap1.lineTo(69f, 92f); lap1.lineTo(63f, 104f); lap1.lineTo(48f, 90f); lap1.close()
        canvas.drawPath(lap1, paint)
        val lap2 = Path(); lap2.moveTo(94f, 84f); lap2.lineTo(81f, 92f); lap2.lineTo(87f, 104f); lap2.lineTo(102f, 90f); lap2.close()
        canvas.drawPath(lap2, paint)
        paint.color = Color.rgb(34, 38, 52)
        val arms = Path()
        arms.moveTo(42f, 88f); arms.lineTo(31f, 92f); arms.lineTo(22f, 113f); arms.lineTo(31f, 118f); arms.lineTo(50f, 98f); arms.close()
        arms.moveTo(108f, 88f); arms.lineTo(119f, 92f); arms.lineTo(128f, 113f); arms.lineTo(119f, 118f); arms.lineTo(100f, 98f); arms.close()
        canvas.drawPath(arms, paint)
        paint.color = Color.BLACK
        canvas.drawCircle(26f, 117f, 9f, paint); canvas.drawCircle(124f, 117f, 9f, paint)
        if (mood == 0 || mood == 5) {
            val wv = (sin(now / 180.0) * 6).toFloat()
            canvas.drawCircle(126f + wv, 100f - abs(wv), 9f, paint)
        }

        val head = RectF(22f, 6f, 128f, 90f)
        paint.style = Paint.Style.FILL; paint.color = Color.rgb(9, 13, 24)
        canvas.drawRoundRect(head, 26f, 26f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 10f; paint.color = Color.argb(70, 60, 160, 255)
        canvas.drawRoundRect(head, 26f, 26f, paint)
        paint.strokeWidth = 4.5f; paint.color = blue
        canvas.drawRoundRect(head, 26f, 26f, paint)

        val blink = now % 4700L in 90L..220L
        val ex = if (mood == 3) (sin(now / 500.0) * 4).toFloat() else 0f
        val top = if (mood == 2) 36f else if (mood == 1) 34f else 28f
        val eyeL = RectF(44f + ex, top, 66f + ex, 58f)
        val eyeR = RectF(84f + ex, top, 106f + ex, 58f)
        paint.strokeWidth = 3.5f; paint.color = blue
        if (mood == 4) {
            paint.style = Paint.Style.STROKE
            canvas.drawArc(RectF(44f, 38f, 66f, 56f), 20f, 140f, false, paint)
            canvas.drawArc(RectF(84f, 38f, 106f, 56f), 20f, 140f, false, paint)
            paint.style = Paint.Style.FILL
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 13f; canvas.drawText("z", 112f, 30f, paint)
            paint.textSize = 17f; canvas.drawText("z", 120f, 18f, paint)
        } else if (blink) {
            paint.style = Paint.Style.STROKE
            line(canvas, 44f, 46f, 66f, 46f); line(canvas, 84f, 46f, 106f, 46f)
        } else if (mood == 5) {
            paint.style = Paint.Style.FILL
                        canvas.drawCircle(55f, 43f, 12f, paint); canvas.drawCircle(95f, 43f, 12f, paint)
            paint.color = Color.WHITE
            canvas.drawCircle(51f, 38f, 3.5f, paint); canvas.drawCircle(91f, 38f, 3.5f, paint)
        } else {
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(eyeL, 11f, 11f, paint); canvas.drawRoundRect(eyeR, 11f, 11f, paint)
            paint.color = Color.WHITE
            canvas.drawCircle(eyeL.left + 7f, eyeL.top + 8f, 3.4f, paint)
            canvas.drawCircle(eyeR.left + 7f, eyeR.top + 8f, 3.4f, paint)
            paint.style = Paint.Style.STROKE; paint.color = blue
            if (mood == 1) { line(canvas, 44f, 30f, 64f, 23f); line(canvas, 86f, 23f, 106f, 30f) }
            if (mood == 2) { line(canvas, 44f, 22f, 66f, 33f); line(canvas, 84f, 33f, 106f, 22f) }
        }

        paint.style = Paint.Style.STROKE; paint.strokeWidth = 3f; paint.color = blue
        val mouth = Path()
        when (mood) {
            1 -> { mouth.moveTo(55f, 78f); mouth.quadTo(75f, 65f, 95f, 78f) }
            2 -> { mouth.moveTo(48f, 72f); for (i in 0 until 7) { mouth.lineTo(52f + i * 8f, if (i % 2 == 0) 66f else 77f) }; mouth.lineTo(106f, 72f) }
            3 -> { mouth.moveTo(58f, 72f); mouth.lineTo(88f, 72f); mouth.lineTo(94f, 67f) }
            4 -> { mouth.moveTo(66f, 72f); mouth.lineTo(84f, 72f) }
            5 -> { mouth.addCircle(75f, 72f, 6f, Path.Direction.CW) }
            else -> {
                mouth.moveTo(46f, 70f); mouth.lineTo(58f, 70f); mouth.lineTo(63f, 63f); mouth.lineTo(68f, 77f)
                mouth.lineTo(74f, 66f); mouth.lineTo(79f, 71f); mouth.lineTo(86f, 71f); mouth.lineTo(91f, 64f)
                mouth.lineTo(95f, 76f); mouth.lineTo(100f, 70f); mouth.lineTo(106f, 70f)
            }
        }
        canvas.drawPath(mouth, paint)

        paint.style = Paint.Style.FILL; paint.color = statusColor()
        canvas.drawCircle(124f, 11f, 6.5f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.8f; paint.color = Color.WHITE
        canvas.drawCircle(124f, 11f, 6.5f, paint)

        paint.style = Paint.Style.FILL; paint.color = Color.WHITE
        paint.textSize = 12f; paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(svc.prefs.getString("name", "Python") ?: "Python", 75f, 148f, paint)
        paint.textAlign = Paint.Align.LEFT
        canvas.restore()
        postInvalidateDelayed(70)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val lp = (layoutParams as? WindowManager.LayoutParams) ?: return true
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX; downY = event.rawY; startX = lp.x; startY = lp.y; moved = false; longPress = false
                handlerLocal.postDelayed({ if (!moved) { longPress = true; performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); svc.showMenu() } }, 550)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(event.rawX - downX) > dp(8f) || abs(event.rawY - downY) > dp(8f)) { moved = true; handlerLocal.removeCallbacksAndMessages(null) }
                if (moved) {
                    lp.x = startX + (event.rawX - downX).toInt(); lp.y = startY + (event.rawY - downY).toInt()
                    svc.px = lp.x; svc.py = lp.y
                    try { svc.wm.updateViewLayout(this, lp) } catch (_: Exception) {}
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (event.action == MotionEvent.ACTION_UP && !moved && !longPress) svc.brain.pet()
                handlerLocal.removeCallbacksAndMessages(null); longPress = false; invalidate(); return true
            }
        }
        return true
    }
}

