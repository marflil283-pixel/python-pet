package br.com.pestinha

import android.app.*
import android.content.Intent
import android.graphics.Color
import android.os.*
import android.view.*
import android.widget.*
import kotlin.random.Random

class PetOverlayService : Service() {
    internal lateinit var wm: WindowManager
    private var pet: PetView? = null
    private var menu: View? = null
    internal var game: PoolGameView? = null
    private var chat: ChatView? = null
    private var petParams: WindowManager.LayoutParams? = null
    internal var px = 40
    internal var py = 180
    private var direction = 1
    private var pausedWalk = false
    private val walkHandler = Handler(Looper.getMainLooper())
    internal val prefs by lazy { getSharedPreferences("python_pet", MODE_PRIVATE) }
    internal val brain by lazy { PetBrain(this) }
    private var hungerToastAt = 0L
    private val lifeTick = object : Runnable {
        override fun run() {
            brain.tick()
            val now = System.currentTimeMillis()
            if (brain.hunger < 20f && !brain.sleeping && now - hungerToastAt > 180000L) {
                hungerToastAt = now
                Toast.makeText(this@PetOverlayService, petName() + ": tô com fome!! 🍖", Toast.LENGTH_SHORT).show()
            }
            walkHandler.postDelayed(this, 5000)
        }
    }
    internal fun petName(): String = prefs.getString("name", "Python") ?: "Python"
    private val wander = object : Runnable {
        override fun run() {
            val view = pet
            val params = petParams
            if (view != null && params != null && !pausedWalk && !brain.sleeping && menu == null && game == null && chat == null) {
                val maxX = (resources.displayMetrics.widthPixels - params.width).coerceAtLeast(0)
                if (px <= 0) direction = 1
                if (px >= maxX) direction = -1
                val step = if (brain.hunger < 25f || brain.energy < 25f) 1 else 2
                px = (px + direction * dp(step)).coerceIn(0, maxX)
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
        walkHandler.postDelayed(lifeTick, 2000)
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
        chat?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        chat = null
        pet?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        pet = null; petParams = null
    }

        internal fun showMenu() {
        closeMenu()
        val view = MenuView(this) { kind -> onMenuPick(kind) }
        val p = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (px + dp(60)).coerceAtMost(resources.displayMetrics.widthPixels - dp(290)).coerceAtLeast(0)
            y = py.coerceAtLeast(dp(30))
        }
        try { wm.addView(view, p); menu = view } catch (_: Exception) { menu = null }
    }

    private fun onMenuPick(kind: Int) {
        closeMenu()
        when (kind) {
            Icons.CHAT -> showChat(false)
            Icons.SEARCH -> showChat(true)
            Icons.POOL -> showGame()
            Icons.FOOD -> { brain.feed(); Toast.makeText(this, petName() + ": nham nham!", Toast.LENGTH_SHORT).show() }
            Icons.HEART -> { brain.pet(); Toast.makeText(this, petName() + ": hihi, carinho!", Toast.LENGTH_SHORT).show() }
            Icons.SLEEP -> { brain.toggleSleep(); Toast.makeText(this, if (brain.sleeping) "Zzz..." else "Acordei!", Toast.LENGTH_SHORT).show() }
            Icons.EYE -> Toast.makeText(this, "Essa função fica para uma próxima etapa", Toast.LENGTH_SHORT).show()
            Icons.POWER -> { removePet(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
        }
    }

    private fun closeMenu() { menu?.let { try { wm.removeView(it) } catch (_: Exception) {} }; menu = null }
    
        closeMenu()
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), dp(8), dp(10), dp(8)); setBackgroundColor(Color.rgb(27, 32, 46)) }
        val options = listOf(petName() + ": " + brain.describe(), "💬  Conversar", "🔎  Pesquisar", "🎱  Jogar sinuca", "🍖  Dar comida", "🤗  Fazer carinho", "😴  Dormir / acordar", "👁  Analisar tela (próxima etapa)", "✕  Fechar pet")
        options.forEachIndexed { index, label ->
            val row = TextView(this).apply { text = label; textSize = 15f; maxWidth = dp(250); setTextColor(Color.WHITE); setPadding(dp(10), dp(10), dp(10), dp(10)) }
            wrap.addView(row)
            row.setOnClickListener {
                closeMenu()
                when (index) {
                    1 -> showChat(false)
                    2 -> showChat(true)
                    3 -> showGame()
                    4 -> { brain.feed(); Toast.makeText(this, petName() + ": nham nham! 🍖", Toast.LENGTH_SHORT).show() }
                    5 -> { brain.pet(); Toast.makeText(this, petName() + ": hihi, carinho! 💕", Toast.LENGTH_SHORT).show() }
                    6 -> { brain.toggleSleep(); Toast.makeText(this, if (brain.sleeping) "Zzz..." else "Acordei!", Toast.LENGTH_SHORT).show() }
                    7 -> Toast.makeText(this, "Essa função fica para uma próxima etapa", Toast.LENGTH_SHORT).show()
                    8 -> { removePet(); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf() }
                }
            }
        }
        val p = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; x = (px + dp(75)).coerceAtMost(resources.displayMetrics.widthPixels - dp(220)); y = py.coerceAtLeast(dp(30)) }
        try { wm.addView(wrap, p); menu = wrap } catch (_: Exception) { menu = null }
    }

    private fun closeMenu() { menu?.let { try { wm.removeView(it) } catch (_: Exception) {} }; menu = null }

    private fun hidePetForOverlay() {
        pausedWalk = true
        pet?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        pet = null; petParams = null
    }

    private fun showChat(search: Boolean) {
        hidePetForOverlay()
        val view = ChatView(this, search)
        chat = view
        val height = resources.displayMetrics.heightPixels / 2
        val params = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START; softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN }
        try { wm.addView(view, params) }
        catch (_: Exception) { chat = null; pausedWalk = false; showPet(); Toast.makeText(this, "Não consegui abrir o papo. Confira a permissão de sobreposição.", Toast.LENGTH_LONG).show() }
    }

    internal fun closeChat() {
        chat?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        chat = null; pausedWalk = false; showPet()
    }

    private fun showGame() {
        hidePetForOverlay()
        val view = PoolGameView(this)
        game = view
        val params = WindowManager.LayoutParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            android.graphics.PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.START }
        try { wm.addView(view, params) }
        catch (_: Exception) { game = null; pausedWalk = false; showPet(); Toast.makeText(this, "Não consegui abrir a mesa. Confira a permissão de sobreposição.", Toast.LENGTH_LONG).show() }
    }

    internal fun closeGame() {
        game?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        game = null; pausedWalk = false; brain.play(); showPet()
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
