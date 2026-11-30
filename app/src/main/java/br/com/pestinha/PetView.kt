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
    private var mood = 0
    private var moodSince = System.currentTimeMillis()
    private fun setMood(m: Int) { mood = m; moodSince = System.currentTimeMillis() }
    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
                val scale = width.toFloat() / dp(150f); canvas.save(); canvas.scale(scale, scale)
                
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
        paint.style=Paint.Style.STROKE;paint.strokeWidth=2f;val mouth=Path();when(mood){1->{mouth.moveTo(48f,66f);mouth.lineTo(70f,66f);mouth.lineTo(75f,62f);mouth.lineTo(80f,66f);mouth.lineTo(106f,66f)};2->{mouth.moveTo(48f,64f);for(i in 0 until 7)mouth.lineTo(52f+i*8f,if(i%2==0)58f else 69f);mouth.lineTo(106f,64f)};4->{mouth.moveTo(60f,63f);mouth.lineTo(90f,63f)};5->mouth.addCircle(75f,63f,6f,Path.Direction.CW);3->{mouth.moveTo(55f,64f);mouth.lineTo(88f,64f);mouth.lineTo(95f,58f)};else->{mouth.moveTo(48f,62f);mouth.lineTo(59f,62f);mouth.lineTo(64f,56f);mouth.lineTo(68f,69f);mouth.lineTo(73f,59f);mouth.lineTo(78f,63f);mouth.lineTo(84f,63f);mouth.lineTo(89f,56f);mouth.lineTo(93f,68f);mouth.lineTo(98f,62f);mouth.lineTo(106f,62f)}};canvas.drawPath(mouth,paint);paint.style=Paint.Style.FILL
        if(mood==0||mood==5){val wv=(sin(now/180.0)*6).toFloat();paint.color=Color.BLACK;canvas.drawCircle(126f+wv,100f-abs(wv),9f,paint)}
        paint.color=Color.rgb(0,224,238);canvas.drawCircle(100f,94f,2.5f,paint);paint.color=Color.WHITE;paint.textSize=12f;paint.typeface=Typeface.create("sans-serif-medium",Typeface.NORMAL);paint.textAlign=Paint.Align.CENTER;canvas.drawText(svc.prefs.getString("name","Python")?:"Python",75f,148f,paint);paint.textAlign=Paint.Align.LEFT
        canvas.restore();postInvalidateDelayed(70)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val lp=(layoutParams as? WindowManager.LayoutParams)?:return true
        when(event.action){
            MotionEvent.ACTION_DOWN->{downX=event.rawX;downY=event.rawY;startX=lp.x;startY=lp.y;moved=false;longPress=false;handlerLocal.postDelayed({if(!moved){longPress=true;performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);svc.showMenu()}},550);return true}
            MotionEvent.ACTION_MOVE->{if(abs(event.rawX-downX)>dp(8f)||abs(event.rawY-downY)>dp(8f)){moved=true;handlerLocal.removeCallbacksAndMessages(null)};if(moved){lp.x=startX+(event.rawX-downX).toInt();lp.y=startY+(event.rawY-downY).toInt();svc.px=lp.x;svc.py=lp.y;try{svc.wm.updateViewLayout(this,lp)}catch(_:Exception){}};return true}
            MotionEvent.ACTION_UP,MotionEvent.ACTION_CANCEL->{if(event.action==MotionEvent.ACTION_UP&&!moved&&!longPress)setMood((mood+1)%6);handlerLocal.removeCallbacksAndMessages(null);longPress=false;invalidate();return true}
        };return true
    }
}
