package br.com.pestinha

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.Color
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.sin

class PetOverlayService : Service() {
    private lateinit var wm: WindowManager
    private var pet: PetView? = null
    private var menu: View? = null
    private var px = 40
    private var py = 180
    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("python_pet", MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createChannel()
        startForeground(7, notification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_HIDE -> { removePet(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
            ACTION_UPDATE -> pet?.invalidate()
            else -> showPet()
        }
        return START_STICKY
    }

    private fun showPet() {
        if (pet != null) { pet?.invalidate(); return }
        val view = PetView(this)
        pet = view
        val size = (150 * prefs.getFloat("size", 1f)).toInt().coerceIn(90, 300)
        val params = WindowManager.LayoutParams(size, size + dp(24), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = px; y = py }
        try { wm.addView(view, params); view.layoutParamsRef = params }
        catch (_: Exception) { Toast.makeText(this, "Não consegui mostrar o Python. Confira a permissão de sobreposição.", Toast.LENGTH_LONG).show(); pet = null }
    }

    private fun removePet() {
        closeMenu()
        pet?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        pet = null
    }

    private fun showMenu() {
        closeMenu()
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(8)); setBackgroundColor(Color.rgb(27, 32, 46)) }
        val options = listOf("Python", "🎮  Jogos (próxima etapa)", "🔎  Pesquisa (próxima etapa)", "👁  Analisar tela (próxima etapa)", "✕  Fechar pet")
        options.forEachIndexed { index, label ->
            val row = TextView(this).apply { text = label; textSize = 15f; setTextColor(Color.WHITE); setPadding(dp(10), dp(10), dp(10), dp(10)) }
            wrap.addView(row)
            row.setOnClickListener {
                when (index) {
                    4 -> { removePet(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
                    1, 2, 3 -> Toast.makeText(this, "Essa função fica para uma próxima etapa", Toast.LENGTH_SHORT).show()
                    else -> {}
                }
                if (index != 4) closeMenu()
            }
        }
        val p = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = (px + dp(75)).coerceAtMost(resources.displayMetrics.widthPixels - dp(220)); y = py.coerceAtLeast(dp(30)) }
        try { wm.addView(wrap, p); menu = wrap } catch (_: Exception) { menu = null }
    }

    private fun closeMenu() { menu?.let { try { wm.removeView(it) } catch (_: Exception) {} }; menu = null }

    inner class PetView(context: android.content.Context) : View(context) {
        var layoutParamsRef: WindowManager.LayoutParams? = null
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var downX = 0f; private var downY = 0f; private var startX = 0; private var startY = 0
        private var moved = false
        private val handlerLocal = Handler(Looper.getMainLooper())
        private var longPress = false
        private var mood = 0 // 0 feliz,1 triste,2 bravo,3 pensando,4 sono,5 surpreso
        private var moodSince = System.currentTimeMillis()
        private fun setMood(m: Int) { mood = m; moodSince = System.currentTimeMillis() }
        private val density = resources.displayMetrics.density
        private fun dp(v: Float) = v * density

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat(); val scale = w / dp(150)
            canvas.save(); canvas.scale(scale, scale)
            val t = System.currentTimeMillis() / 450.0
            val bob = if (longPress) 0f else (sin(t) * 2.3).toFloat()
            canvas.translate(0f, bob)
            // shadow and legs
            paint.color = 0x5530DDE8; paint.style = Paint.Style.FILL
            canvas.drawOval(RectF(38f, 139f, 112f, 148f), paint)
            paint.color = Color.rgb(24, 27, 37)
            canvas.drawRoundRect(RectF(53f, 111f, 67f, 138f), 5f, 5f, paint)
            canvas.drawRoundRect(RectF(83f, 111f, 97f, 138f), 5f, 5f, paint)
            // suit torso
            paint.color = Color.rgb(39, 43, 56)
            val torso = Path().apply { moveTo(42f, 76f); lineTo(108f, 76f); lineTo(118f, 119f); lineTo(33f, 119f); close() }
            canvas.drawPath(torso, paint)
            // shirt and lapels
            paint.color = Color.rgb(232, 233, 237)
            val shirt = Path().apply { moveTo(62f, 76f); lineTo(88f, 76f); lineTo(75f, 101f); close() }
            canvas.drawPath(shirt, paint)
            paint.color = Color.rgb(174, 38, 53)
            val tie = Path().apply { moveTo(70f, 82f); lineTo(80f, 82f); lineTo(79f, 105f); lineTo(75f, 111f); lineTo(71f, 105f); close() }
            canvas.drawPath(tie, paint)
            paint.color = Color.rgb(57, 62, 78)
            val lapel = Path().apply { moveTo(56f, 76f); lineTo(69f, 88f); lineTo(63f, 102f); lineTo(48f, 82f); close() }
            canvas.drawPath(lapel, paint)
            val lapel2 = Path().apply { moveTo(94f, 76f); lineTo(81f, 88f); lineTo(87f, 102f); lineTo(102f, 82f); close() }
            canvas.drawPath(lapel2, paint)
            // arms and gloves
            paint.color = Color.rgb(39, 43, 56)
            val arms = Path().apply { moveTo(42f, 80f); lineTo(31f, 86f); lineTo(22f, 113f); lineTo(31f, 118f); lineTo(50f, 94f); close(); moveTo(108f, 80f); lineTo(119f, 86f); lineTo(128f, 113f); lineTo(119f, 118f); lineTo(100f, 94f); close() }
            canvas.drawPath(arms, paint)
            paint.color = Color.BLACK
            canvas.drawCircle(26f, 117f, 9f, paint); canvas.drawCircle(124f, 117f, 9f, paint)
            // CRT casing and screen
            paint.color = Color.rgb(35, 39, 52)
            canvas.drawRoundRect(RectF(25f, 14f, 125f, 85f), 17f, 17f, paint)
            paint.color = Color.rgb(6, 12, 22)
            canvas.drawRoundRect(RectF(32f, 21f, 118f, 78f), 11f, 11f, paint)
            // cyan screen glow line
            paint.color = Color.rgb(0, 224, 238); paint.strokeWidth = 2.5f; paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND
            val now = System.currentTimeMillis()
            if (now - moodSince > 9000L) setMood(listOf(0, 0, 3, 4, 5, 1)[((now / 9000L) % 6).toInt()])
            val blink = (now % 4700L) in 90L..220L
            var ex = 0f
            var ey = 0f
            if (mood == 3) ex = (sin(now / 500.0) * 4).toFloat()
            val L = RectF(47f + ex, 34f + ey, 64f + ex, 49f + ey)
            val R = RectF(86f + ex, 34f + ey, 103f + ex, 49f + ey)
            when {
                mood == 4 || blink -> { canvas.drawLine(L.left, 44f, L.right, 44f, paint); canvas.drawLine(R.left, 44f, R.right, 44f, paint) }
                mood == 2 -> { canvas.drawLine(L.left, 36f, L.right, 44f, paint); canvas.drawLine(R.right, 36f, R.left, 44f, paint); canvas.drawLine(L.left + 2, 47f, L.right - 2, 47f, paint); canvas.drawLine(R.left + 2, 47f, R.right - 2, 47f, paint) }
                mood == 5 -> { canvas.drawCircle(55f, 42f, 9f, paint); canvas.drawCircle(95f, 42f, 9f, paint) }
                mood == 1 -> { canvas.drawLine(L.left, 42f, L.right, 47f, paint); canvas.drawLine(R.right, 42f, R.left, 47f, paint); canvas.drawLine(L.left, 47f, L.right, 47f, paint); canvas.drawLine(R.left, 47f, R.right, 47f, paint) }
                else -> { canvas.drawRoundRect(L, 7f, 7f, paint); canvas.drawRoundRect(R, 7f, 7f, paint) }
            }
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f
            val mouth = Path()
            when (mood) {
                1 -> { mouth.moveTo(48f, 66f); mouth.lineTo(70f, 66f); mouth.lineTo(75f, 62f); mouth.lineTo(80f, 66f); mouth.lineTo(106f, 66f) }
                2 -> { mouth.moveTo(48f, 64f); for (i in 0 until 7) { mouth.lineTo(52f + i * 8f, if (i % 2 == 0) 58f else 69f) }; mouth.lineTo(106f, 64f) }
                4 -> { mouth.moveTo(60f, 63f); mouth.lineTo(90f, 63f) }
                5 -> { mouth.addCircle(75f, 63f, 6f, Path.Direction.CW) }
                3 -> { mouth.moveTo(55f, 64f); mouth.lineTo(88f, 64f); mouth.lineTo(95f, 58f) }
                else -> { mouth.moveTo(48f, 62f); mouth.lineTo(59f, 62f); mouth.lineTo(64f, 56f); mouth.lineTo(68f, 69f); mouth.lineTo(73f, 59f); mouth.lineTo(78f, 63f); mouth.lineTo(84f, 63f); mouth.lineTo(89f, 56f); mouth.lineTo(93f, 68f); mouth.lineTo(98f, 62f); mouth.lineTo(106f, 62f) }
            }
            canvas.drawPath(mouth, paint); paint.style = Paint.Style.FILL
            // animated glove (waves when happy/surprised)
            if (mood == 0 || mood == 5) {
                val wv = (sin(now / 180.0) * 6).toFloat()
                paint.color = Color.BLACK; canvas.drawCircle(126f + wv, 100f - kotlin.math.abs(wv), 9f, paint)
            }
            // chest button / badge
            paint.color = Color.rgb(0, 224, 238); canvas.drawCircle(100f, 94f, 2.5f, paint)
            // name label
            paint.color = Color.WHITE; paint.textSize = 12f; paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            val n = prefs.getString("name", "Python") ?: "Python"
            paint.textAlign = Paint.Align.CENTER; canvas.drawText(n, 75f, 148f, paint); paint.textAlign = Paint.Align.LEFT
            canvas.restore()
            if (System.currentTimeMillis() % 3000L < 100L) invalidate() else postInvalidateDelayed(70)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val lp = layoutParamsRef ?: return true
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY; startX = lp.x; startY = lp.y; moved = false; longPress = false
                    handlerLocal.postDelayed({ if (!moved) { longPress = true; performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); showMenu() } }, 550)
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (kotlin.math.abs(event.rawX - downX) > dp(8) || kotlin.math.abs(event.rawY - downY) > dp(8)) { moved = true; handlerLocal.removeCallbacksAndMessages(null) }
                    if (moved) { lp.x = startX + (event.rawX - downX).toInt(); lp.y = startY + (event.rawY - downY).toInt(); px = lp.x; py = lp.y; try { wm.updateViewLayout(this, lp) } catch (_: Exception) {} }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { if (event.action == MotionEvent.ACTION_UP && !moved && !longPress) setMood((mood + 1) % 6); handlerLocal.removeCallbacksAndMessages(null); longPress = false; invalidate(); return true }
            }
            return true
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("pet_overlay", "Python na tela", NotificationManager.IMPORTANCE_LOW).apply { description = "Mantém o pet flutuante ativo" }
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }
    private fun notification(): Notification {
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "pet_overlay") else Notification.Builder(this)
        return b.setContentTitle("Python está na tela").setContentText("Toque em Esconder o Python no app para removê-lo.").setSmallIcon(android.R.drawable.ic_menu_view).setOngoing(true).build()
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SHOW = "br.com.pestinha.SHOW"
        const val ACTION_HIDE = "br.com.pestinha.HIDE"
        const val ACTION_UPDATE = "br.com.pestinha.UPDATE"
    }
}
