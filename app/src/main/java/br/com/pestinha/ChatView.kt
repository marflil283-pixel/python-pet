package br.com.pestinha

import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ChatView(private val svc: PetOverlayService, private val search: Boolean) : LinearLayout(svc) {
    private val history = mutableListOf<Pair<String, String>>()
    private val ui = Handler(Looper.getMainLooper())
    private val log = TextView(svc)
    private val scroll = ScrollView(svc)
    private val input = EditText(svc)
    private val text = StringBuilder()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun petName() = svc.prefs.getString("name", "Python") ?: "Python"

    init {
        orientation = VERTICAL
        setBackgroundColor(Color.rgb(16, 19, 27))
        setPadding(dp(12), dp(28), dp(12), dp(10))

        val bar = LinearLayout(svc)
        bar.gravity = Gravity.CENTER_VERTICAL
        val title = TextView(svc)
        title.text = petName() + (if (search) "  •  pesquisa" else "  •  papo")
        title.setTextColor(Color.WHITE)
        title.textSize = 17f
        val close = Button(svc)
        close.text = "×"
        close.setOnClickListener { svc.closeChat() }
        bar.addView(title, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(close, LayoutParams(dp(56), dp(44)))
        addView(bar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        log.setTextColor(Color.rgb(224, 232, 238))
        log.textSize = 15f
        log.setPadding(dp(4), dp(8), dp(4), dp(8))
        scroll.addView(log)
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

        val row = LinearLayout(svc)
        row.gravity = Gravity.CENTER_VERTICAL
        input.setTextColor(Color.WHITE)
        input.setHintTextColor(Color.rgb(140, 150, 170))
        input.hint = "Escreva aqui"
        input.setSingleLine(true)
        input.imeOptions = EditorInfo.IME_ACTION_SEND
        input.setOnEditorActionListener { _, _, _ -> send(); true }
        val sendBtn = Button(svc)
        sendBtn.text = "Enviar"
        sendBtn.isAllCaps = false
        sendBtn.setOnClickListener { send() }
        row.addView(input, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        row.addView(sendBtn, LayoutParams(LayoutParams.WRAP_CONTENT, dp(46)))
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val key = svc.prefs.getString("gemini_key", "") ?: ""
        if (key.isBlank()) {
            append("Cole aqui embaixo a sua chave do Gemini e toque em Enviar. Ela fica guardada só no seu celular.")
        } else if (search) {
            append(petName() + ": manda o que você quer pesquisar.")
        } else {
            append(petName() + ": e aí! Manda.")
        }
    }

    private fun append(line: String) {
        text.append(line).append("\n\n")
        log.text = text.toString()
        scroll.post { scroll.fullScroll(FOCUS_DOWN) }
    }

    private fun send() {
        val msg = input.text.toString().trim()
        if (msg.isEmpty()) return
        input.setText("")
        val key = svc.prefs.getString("gemini_key", "") ?: ""
        if (key.isBlank() || msg.startsWith("/chave ")) {
            val k = msg.removePrefix("/chave ").trim()
            svc.prefs.edit().putString("gemini_key", k).apply()
            append("Chave salva! Pode falar comigo.")
            return
        }
        append("Você: " + msg)
        history.add("user" to msg)
        while (history.size > 12) history.removeAt(0)
        val mark = text.length
        append(petName() + " está pensando...")
        val name = petName()
                val state = svc.brain.describe()
        val snapshot = history.toMutableList()
        val lastIdx = snapshot.size - 1
        snapshot[lastIdx] = Pair("user", msg + "\n\n(Nota secreta: seu estado interno agora é: " + state + ". Deixe isso influenciar seu humor e o jeito de falar, sem citar esta nota.)")
        svc.brain.talk()
        
        Thread {
            val answer = try {
                GeminiClient.ask(key, name, snapshot, search)
            } catch (e: Exception) {
                "Erro de conexão. Confere a internet e tenta de novo."
            }
            ui.post {
                text.setLength(mark)
                if (answer.startsWith("Erro")) {
                    history.removeAt(history.size - 1)
                    append(answer)
                } else {
                    history.add("model" to answer)
                    append(name + ": " + answer)
                }
            }
        }.start()
    }
}
