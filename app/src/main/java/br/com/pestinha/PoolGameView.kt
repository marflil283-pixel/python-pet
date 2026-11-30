package br.com.pestinha

import android.graphics.*
import android.view.*
import kotlin.math.*
import kotlin.random.Random

private data class Ball(var x: Float, var y: Float, var vx: Float, var vy: Float, val color: Int, var active: Boolean = true)

class PoolGameView(private val svc: PetOverlayService) : View(svc) {
    private val density = resources.displayMetrics.density
    private fun dp(v: Int) = (v * density).toInt()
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
        c.drawText("Você " + score + "  •  Tacadas " + shotCount + "  •  Python " + (if (playerTurn) "está esperando" else "está jogando"), width/2f, dp(112).toFloat(), p)
        p.color = Color.rgb(72, 78, 94); c.drawCircle(width-dp(34).toFloat(), dp(66).toFloat(), dp(22).toFloat(), p)
        p.color = Color.WHITE; p.textSize = dp(22).toFloat(); c.drawText("×", width-dp(34).toFloat(), dp(74).toFloat(), p)
        p.color = Color.rgb(112, 65, 38); c.drawRoundRect(RectF(bl-dp(15), bt-dp(15), br+dp(15), bb+dp(15)), dp(18).toFloat(), dp(18).toFloat(), p)
        p.color = Color.rgb(22, 111, 76); c.drawRoundRect(RectF(bl, bt, br, bb), dp(8).toFloat(), dp(8).toFloat(), p)
        p.color = 0x553DE5A6; p.style = Paint.Style.STROKE; p.strokeWidth = dp(1).toFloat(); c.drawRect(bl+dp(8), bt+dp(8), br-dp(8), bb-dp(8), p); p.style = Paint.Style.FILL
        val pockets = pocketPoints()
        p.color = Color.rgb(6, 10, 10)
        pockets.forEach { c.drawCircle(it.first, it.second, radius*1.55f, p) }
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
        if (svc.game !== this || ballsMoving()) return
        val cue=balls.firstOrNull { it.active }; val target=balls.drop(1).firstOrNull { it.active }
        if (cue==null || target==null) { resetBalls(); playerTurn=true; message="Vamos de novo! Sua vez."; invalidate(); return }
        val dx=target.x-cue.x; val dy=target.y-cue.y; val len=hypot(dx,dy).coerceAtLeast(1f)
        cue.vx=dx/len*dp(13).toFloat(); cue.vy=(dy/len + Random.nextFloat()*.22f-.11f)*dp(13).toFloat()
        message="Python: agora olha essa tacada! 🎱"; invalidate()
        postDelayed({ if (svc.game===this) { playerTurn=true; message="Sua vez! Puxe da branca e solte."; invalidate() } }, 1900)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action==MotionEvent.ACTION_DOWN && e.x>width-dp(65) && e.y<dp(105)) { svc.closeGame(); return true }
        when (e.action) {
            MotionEvent.ACTION_DOWN -> { if (playerTurn && !ballsMoving() && e.y in bt..bb) { dragging=true; startX=e.x;startY=e.y;dragX=e.x;dragY=e.y; invalidate() }; return true }
            MotionEvent.ACTION_MOVE -> { if (dragging) { dragX=e.x;dragY=e.y;invalidate() };return true }
            MotionEvent.ACTION_UP -> { if (dragging) { dragging=false;val dx=startX-e.x;val dy=startY-e.y;if(hypot(dx,dy)>dp(12))playerShot(dx*.15f,dy*.15f);invalidate() };return true }
        }
        return true
    }
}
