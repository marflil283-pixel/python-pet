package br.com.pestinha

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class ScreenAnalysisActivity : Activity() {
    private lateinit var question: EditText
    private lateinit var manager: MediaProjectionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(0xFF10131B.toInt())
        }
        val title = TextView(this).apply {
            text = "O que o Python deve fazer?"
            textSize = 20f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        question = EditText(this).apply {
            hint = "Ou escreva sua própria pergunta"
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF99A4B8.toInt())
            setBackgroundColor(0xFF252B39.toInt())
        }
        root.addView(title, LinearLayout.LayoutParams(-1, -2))
        root.addView(question, LinearLayout.LayoutParams(-1, -2))

        root.addView(makeButton("Traduzir") {
            capture("Traduza para português o texto visível na tela e explique avisos ou botões.")
        })
        root.addView(makeButton("Ajuda com código") {
            capture("Analise o código ou erro visível e sugira, passo a passo, o próximo comando ou correção. Não execute nada.")
        })
        root.addView(makeButton("Pesquisar") {
            capture("Explique o assunto que aparece na tela e responda à pergunta do usuário: " + question.text)
        })
        root.addView(makeButton("Analisar minha pergunta") {
            capture(question.text.toString().ifBlank { "Explique o que aparece na tela." })
        })

        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 56
            ).apply { topMargin = 10 }
        }

    private fun capture(prompt: String) {
        question.setText(prompt)
        startActivityForResult(manager.createScreenCaptureIntent(), 501)
    }

    @Deprecated("Deprecated in Android, still supported")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 501 || resultCode != RESULT_OK || data == null) {
            finish()
            return
        }
        val i = Intent(this, ScreenCaptureService::class.java)
            .putExtra("resultCode", resultCode)
            .putExtra("data", data)
            .putExtra("question", question.text.toString())
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
        finish()
    }
}
