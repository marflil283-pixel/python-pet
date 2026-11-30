package br.com.pestinha

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class Ball(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Int, var active: Boolean = true)

class PetOverlayService : Service() {
    private lateinit var wm: WindowManager
    private var pet: PetView? = null
    private var menu: View? = null
    private var game: PoolGameView? = null
    private var petParams: WindowManager.LayoutParams? = null
    private var px = 40
    private var py = 180
    private var direction = 1
    private var pausedWalk = false
    private val walkHandler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("python_pet", MODE_PRIVATE) }
    private val wander = object : Runnable {
        override fun run() {
            val view = pet
            val params = petParams
            if (view != null && params != null && !pausedWalk && menu == null && game == null) {
                val maxX = (resources.displayMetrics.widthPixels - params.width).coerceAtLeast(0)
                if (px <= 0) direction = 1
                if (px >= maxX) direction = -1
                px = (px + direction * dp(2)).coerceIn(0, maxX)
                if (Random.nextInt(24) == 0) direction *= -1
                params.x = px
                try { wm.updateViewLayout(view, params) } catch (_: Exception) {}
            }
            walkHandler.postDelayed(this, 110)
        }
    }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createChannel()
        startForeground(7, notification())
        walkHandler.postDelayed(wander, 700)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_HIDE -> { removePet(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
            ACTION_UPDATE -> updatePetSizeAndDraw()
            else -> showPet()
        }
        return START_STICKY
    }

    private fun showPet() {
        if (pet != null) { updatePetSizeAndDraw(); return }
        val view = PetView(this)
        pet = view
        val size = (150 * prefs.getFloat("size", 1f)).toInt().coerceIn(90, 300)
        val params = WindowManager.LayoutParams(size, size + dp(24), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = px; y = py }
        petParams = params
        try { wm.addView(view, params) }
        catch (_: Exception) { pet = null; petParams = null; Toast.makeText(this, "Não consegui mostrar o Python. Confira a permissão de sobreposição.", Toast.LENGTH_LONG).show() }
    }

    private fun updatePetSizeAndDraw() {
        pet?.invalidate()
        val view = pet ?: return
        val params = petParams ?: return
        val size = (150 * prefs.getFloat("size", 1f)).toInt().coerceIn(90, 300)
        params.width = size; params.height = size + dp(24)
        try { wm.updateViewLayout(view, params) } catch (_: Exception) {}
    }

    private fun removePet() {
        closeMenu()
        pet?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        pet = null; petParams = null
    }

    private fun showMenu() {
        closeMenu()
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(8)); setBackgroundColor(Color.rgb(27, 32, 46)) }
        val options = listOf("Python", "🎱  Jogar sinuca", "🔎  Pesquisa (próxima etapa)", "👁  Analisar tela (próxima etapa)", "✕  Fechar pet")
        options.forEachIndexed { index, label ->
            val row = TextView(this).apply { text = label; textSize = 15f; setTextColor(Color.WHITE); setPadding(dp(10), dp(10), dp(10), dp(10)) }
            wrap.addView(row)
            row.setOnClickListener {
                when (index) {
                    1 -> { closeMenu(); showGame() }
                    4 -> { removePet(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
                    2, 3 -> Toast.makeText(this, "Essa função fica para uma próxima etapa", Toast.LENGTH_SHORT).show()
                }
                if (index != 4 && index != 1) closeMenu()
            }
        }
        val p = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = (px + dp(75)).coerceAtMost(resources.displayMetrics.widthPixels - dp(220)); y = py.coerceAtLeast(dp(30)) }
        try { wm.addView(wrap, p); menu = wrap } catch (_: Exception) { menu = null }
    }

    private fun closeMenu() { menu?.let { try { wm.removeView(it) } catch (_: Exception) {} }; menu = null }

    private fun showGame() {
        pausedWalk = true
        pet?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        pet = null; petParams = null
        val view = PoolGameView()
        game = view
        val params = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START }
        try { wm.addView(view, params) }
        catch (_: Exception) { game = null; pausedWalk = false; showPet(); Toast.makeText(this, "Não consegui abrir a mesa. Confira a permissão de sobreposição.", Toast.LENGTH_LONG).show() }
    }

    private fun closeGame() {
        game?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        game = null; pausedWalk = false; showPet()
    }

    private inner class PoolGameView : View(this@PetOverlayService) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val balls = mutableListOf<Ball>()
        private var bl = 0f; private var br = 0f; private var bt = 0f; private var bb = 0f
        private var radius = 0f
        private var score = 0
        private var shotCount = 0
        private var playerTurn = true
        private var dragging = false
        private var startX = 0f; private var startY = 0f; private var dragX = 0f; private var dragY = 0f
        private var message = "Puxe da bola branca para mirar e solte para tacar."
        private var lastFrame = System.currentTimeMillis()
        private var aiPending = false

        init { isClickable = true; isFocusable = true }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            bl = w * .09f; br = w * .91f; bt = h * .29f; bb = h * .76f
            radius = (w * .027f).coerceIn(dp(9).toFloat(), dp(17).toFloat())
            resetBalls()
        }

        private fun resetBalls() {
            val cy = (bt + bb) / 2f
            balls.clear()
            balls.add(Ball(bl + (br-bl)*.23f, cy, 0f, 0f, Color.rgb(248,248,240)))
            balls.add(Ball(bl + (br-bl)*.69f, cy, 0f, 0f, Color.rgb(243,173,37)))
            balls.add(Ball(bl + (br-bl)*.73f, cy - radius*2.2f, 0f, 0f, Color.rgb(214,57,63)))
        }

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val now = System.currentTimeMillis()
            c.drawColor(Color.rgb(12, 15, 24))
            p.style = Paint.Style.FILL; p.color = Color.rgb(24, 29, 42)
            c.drawRoundRect(RectF(dp(12).toFloat(), dp(35).toFloat(), width-dp(12).toFloat(), height-dp(12).toFloat()), dp(22).toFloat(), dp(22).toFloat(), p)
            p.color = Color.WHITE; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.create("sans-serif-bold", Typeface.BOLD); p.textSize = dp(23).toFloat()
            c.drawText("Sinuca com Python", width/2f, dp(82).toFloat(), p)
            p.textSize = dp(15).toFloat(); p.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            c.drawText("Você \(score  •  Tacadas \)shotCount  •  Python ${if (playerTurn) "está esperando" else "está jogando"}", width/2f, dp(112).toFloat(), p)
            // Close button
            p.color = Color.rgb(72, 78, 94); c.drawCircle(width-dp(34).toFloat(), dp(66).toFloat(), dp(22).toFloat(), p)
            p.color = Color.WHITE; p.textSize = dp(22).toFloat(); c.drawText("×", width-dp(34).toFloat(), dp(74).toFloat(), p)
            // Wooden rail and green cloth
            p.color = Color.rgb(112, 65, 38); c.drawRoundRect(RectF(bl-dp(15), bt-dp(15), br+dp(15), bb+dp(15)), dp(18).toFloat(), dp(18).toFloat(), p)
            p.color = Color.rgb(22, 111, 76); c.drawRoundRect(RectF(bl, bt, br, bb), dp(8).toFloat(), dp(8).toFloat(), p)
            p.color = 0x553DE5A6; p.style = Paint.Style.STROKE; p.strokeWidth = dp(1).toFloat(); c.drawRect(bl+dp(8), bt+dp(8), br-dp(8), bb-dp(8), p); p.style = Paint.Style.FILL
            // Six pockets
            val pockets = pocketPoints()
            p.color = Color.rgb(6, 10, 10)
            pockets.forEach { c.drawCircle(it.first, it.second, radius*1.55f, p) }
            // Aim cue
            val cue = balls.firstOrNull()
            if (cue != null && cue.active && playerTurn && dragging) {
                p.color = Color.rgb(243, 221, 172); p.strokeWidth = dp(4).toFloat(); p.strokeCap = Paint.Cap.ROUND
                val dx = cue.x - dragX; val dy = cue.y - dragY
                val len = hypot(dx,dy).coerceAtLeast(1f); val ux=dx/len; val uy=dy/len
                c.drawLine(cue.x + ux*radius, cue.y + uy*radius, cue.x + ux*(len*1.3f+radius*2), cue.y + uy*(len*1.3f+radius*2), p)
            }
            balls.filter { it.active }.forEach { b ->
                p.color = Color.argb(55,0,0,0); c.drawCircle(b.x+radius*.14f,b.y+radius*.22f,radius*1.06f,p)
                p.color = b.color; c.drawCircle(b.x,b.y,radius,p)
                p.color = 0x66FFFFFF; c.drawCircle(b.x-radius*.3f,b.y-radius*.3f,radius*.22f,p)
            }
            p.color = Color.rgb(224,232,238); p.textSize = dp(14).toFloat(); p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            c.drawText(message, width/2f, bb+dp(48).toFloat(), p)
            p.color = Color.rgb(0,224,238); p.textSize = dp(13).toFloat()
            c.drawText("Arraste para trás e solte. Acerte as bolas nas caçapas!", width/2f, bb+dp(76).toFloat(), p)
            p.textAlign = Paint.Align.LEFT
            if (balls.any { it.active && (abs(it.vx)>.12f || abs(it.vy)>.12f) }) {
                val dt = ((now-lastFrame).coerceAtMost(40L)).toFloat()/16f
                physics(dt)
                postInvalidateDelayed(16)
            } else if (aiPending && !playerTurn) {
                aiPending = false
                postDelayed({ pythonShot() }, 900)
            }
            lastFrame = now
        }

        private fun pocketPoints() = listOf(bl to bt, (bl+br)/2f to bt, br to bt, bl to bb, (bl+br)/2f to bb, br to bb)

        private fun physics(dt: Float) {
            val friction = .986f
            balls.filter { it.active }.forEach { b ->
                b.x += b.vx*dt; b.y += b.vy*dt; b.vx *= friction; b.vy *= friction
                if (abs(b.vx)<.08f) b.vx=0f; if (abs(b.vy)<.08f) b.vy=0f
                if (b.x < bl+radius) { b.x=bl+radius; b.vx=abs(b.vx)*.78f }
                if (b.x > br-radius) { b.x=br-radius; b.vx=-abs(b.vx)*.78f }
                if (b.y < bt+radius) { b.y=bt+radius; b.vy=abs(b.vy)*.78f }
                if (b.y > bb-radius) { b.y=bb-radius; b.vy=-abs(b.vy)*.78f }
                for (hole in pocketPoints()) if (hypot(b.x-hole.first,b.y-hole.second)<radius*1.5f) {
                    if (b !== balls.first()) { b.active=false; if (playerTurn) score++; message=if(playerTurn) "Boa! Python ficou impressionado 😄" else "O Python encaçapou! Sua vez 😏" }
                    else { b.x=bl+(br-bl)*.23f; b.y=(bt+bb)/2f; b.vx=0f; b.vy=0f; message="A branca caiu! Sem ponto desta vez." }
                }
            }
            for (i in balls.indices) for (j in i+1 until balls.size) {
                val a=balls[i]; val b=balls[j]; if (!a.active || !b.active) continue
                val dx=b.x-a.x; val dy=b.y-a.y; val dist=hypot(dx,dy)
                if (dist in 0.01f..(radius*2)) {
                    val nx=dx/dist; val ny=dy/dist; val overlap=radius*2-dist
                    a.x-=nx*overlap/2; a.y-=ny*overlap/2; b.x+=nx*overlap/2; b.y+=ny*overlap/2
                    val rel=(a.vx-b.vx)*nx+(a.vy-b.vy)*ny
                    if (rel>0) { a.vx-=rel*nx; a.vy-=rel*ny; b.vx+=rel*nx; b.vy+=rel*ny }
                }
            }
        }

        private fun ballsMoving() = balls.any { it.active && (abs(it.vx)>.12f || abs(it.vy)>.12f) }
        private fun playerShot(vx: Float, vy: Float) {
            val cue=balls.firstOrNull() ?: return
            if (!playerTurn || ballsMoving()) return
            val speed=hypot(vx,vy).coerceIn(dp(4).toFloat(), dp(24).toFloat())
            val len=hypot(vx,vy).coerceAtLeast(1f)
            cue.vx=vx/len*speed; cue.vy=vy/len*speed
            playerTurn=false; shotCount++; message="Python está de olho na tacada..."; invalidate()
            aiPending=true
        }

        private fun pythonShot() {
            if (game !== this || ballsMoving()) return
            val cue=balls.firstOrNull { it.active }; val target=balls.drop(1).firstOrNull { it.active }
            if (cue==null || target==null) { resetBalls(); playerTurn=true; message="Vamos de novo! Sua vez."; invalidate(); return }
            val dx=target.x-cue.x; val dy=target.y-cue.y; val len=hypot(dx,dy).coerceAtLeast(1f)
            // Gives the target a small sideways offset: an imperfect but playful shot.
            cue.vx=dx/len*dp(13).toFloat(); cue.vy=(dy/len + Random.nextFloat()*.22f-.11f)*dp(13).toFloat()
            message="Python: agora olha essa tacada! 🎱"; invalidate()
            postDelayed({ if (game===this) { playerTurn=true; message="Sua vez! Puxe da branca e solte."; invalidate() } }, 1900)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.action==MotionEvent.ACTION_DOWN && e.x>width-dp(65) && e.y<dp(105)) { closeGame(); return true }
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { if (playerTurn && !ballsMoving() && e.y in bt..bb) { dragging=true; startX=e.x;startY=e.y;dragX=e.x;dragY=e.y; invalidate() }; return true }
                MotionEvent.ACTION_MOVE -> { if (dragging) { dragX=e.x;dragY=e.y;invalidate() };return true }
                MotionEvent.ACTION_UP -> { if (dragging) { dragging=false;val dx=startX-e.x;val dy=startY-e.y;if(hypot(dx,dy)>dp(12))playerShot(dx*.15f,dy*.15f);invalidate() };return true }
            }
            return true
        }
    }

    inner class PetView(context: android.content.Context) : View(context) {
        var layoutParamsRef: WindowManager.LayoutParams? = null
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var downX = 0f; private var downY = 0f; private var startX = 0; private var startY = 0
        private var moved = false
        private val handlerLocal = Handler(Looper.getMainLooper())
        private var longPress = false
        private var mood = 0
        private var moodSince = System.currentTimeMillis()
        private fun setMood(m: Int) { mood = m; moodSince = System.currentTimeMillis() }
        private val density = resources.displayMetrics.density
        private fun dp(v: Float) = v * density

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val scale = width.toFloat() / dp(150); canvas.save(); canvas.scale(scale, scale)
            val now=System.currentTimeMillis(); val bob=if(longPress)0f else (sin(now/450.0)*2.3).toFloat(); canvas.translate(0f,bob)
            paint.style=Paint.Style.FILL;paint.color=0x5530DDE8;canvas.drawOval(RectF(38f,139f,112f,148f),paint)
            paint.color=Color.rgb(24,27,37); canvas.drawRoundRect(RectF(53f,111f,67f,138f),5f,5f,paint);canvas.drawRoundRect(RectF(83f,111f,97f,138f),5f,5f,paint)
            paint.color=Color.rgb(39,43,56);val torso=Path().apply{moveTo(42f,76f);lineTo(108f,76f);lineTo(118f,119f);lineTo(33f,119f);close()};canvas.drawPath(torso,paint)
            paint.color=Color.rgb(232,233,237);val shirt=Path().apply{moveTo(62f,76f);lineTo(88f,76f);lineTo(75f,101f);close()};canvas.drawPath(shirt,paint)
            paint.color=Color.rgb(174,38,53);val tie=Path().apply{moveTo(70f,82f);lineTo(80f,82f);lineTo(79f,105f);lineTo(75f,111f);lineTo(71f,105f);close()};canvas.drawPath(tie,paint)
            paint.color=Color.rgb(57,62,78);val lap=Path().apply{moveTo(56f,76f);lineTo(69f,88f);lineTo(63f,102f);lineTo(48f,82f);close()};canvas.drawPath(lap,paint);val lap2=Path().apply{moveTo(94f,76f);lineTo(81f,88f);lineTo(87f,102f);lineTo(102f,82f);close()};canvas.drawPath(lap2,paint)
            paint.color=Color.rgb(39,43,56);val arms=Path().apply{moveTo(42f,80f);lineTo(31f,86f);lineTo(22f,113f);lineTo(31f,118f);lineTo(50f,94f);close();moveTo(108f,80f);lineTo(119f,86f);lineTo(128f,113f);lineTo(119f,118f);lineTo(100f,94f);close()};canvas.drawPath(arms,paint);paint.color=Color.BLACK;canvas.drawCircle(26f,117f,9f,paint);canvas.drawCircle(124f,117f,9f,paint)
            paint.color=Color.rgb(35,39,52);canvas.drawRoundRect(RectF(25f,14f,125f,85f),17f,17f,paint);paint.color=Color.rgb(6,12,22);canvas.drawRoundRect(RectF(32f,21f,118f,78f),11f,11f,paint)
            paint.color=Color.rgb(0,224,238);paint.strokeWidth=2.5f;paint.style=Paint.Style.STROKE;paint.strokeCap=Paint.Cap.ROUND
            if(now-moodSince>9000L)setMood(listOf(0,0,3,4,5,1)[((now/9000L)%6).toInt()])
            val blink=now%4700L in 90L..220L;val ex=if(mood==3)(sin(now/500.0)*4).toFloat() else 0f
            val l=RectF(47f+ex,34f,64f+ex,49f);val r=RectF(86f+ex,34f,103f+ex,49f)
            when { mood==4||blink->{canvas.drawLine(l.left,44f,l.right,44f,paint);canvas.drawLine(r.left,44f,r.right,44f,paint)};mood==2->{canvas.drawLine(l.left,36f,l.right,44f,paint);canvas.drawLine(r.right,36f,r.left,44f,paint)};mood==5->{canvas.drawCircle(55f,42f,9f,paint);canvas.drawCircle(95f,42f,9f,paint)};mood==1->{canvas.drawLine(l.left,42f,l.right,47f,paint);canvas.drawLine(r.right,42f,r.left,47f,paint)};else->{canvas.drawRoundRect(l,7f,7f,paint);canvas.drawRoundRect(r,7f,7f,paint)} }
            paint.style=Paint.Style.STROKE;paint.strokeWidth=2f;val mouth=Path();when(mood){1->{mouth.moveTo(48f,66f);mouth.lineTo(70f,66f);mouth.lineTo(75f,62f);mouth.lineTo(80f,66f);mouth.lineTo(106f,66f)};2->{mouth.moveTo(48f,64f);for(i in 0 until 7)mouth.lineTo(52f+i*8f,if(i%2==0)58f else 69f);mouth.lineTo(106f,64f)};4->{mouth.moveTo(60f,63f);mouth.lineTo(90f,63f)};5->mouth.addCircle(75f,63f,6f,Path.Direction.CW);3->{mouth.moveTo(55f,64f);mouth.lineTo(88f,64f);mouth.lineTo(95f,58f)};else->{mouth.moveTo(48f,62f);mouth.lineTo(59f,62f);mouth.lineTo(64f,56f);mo
