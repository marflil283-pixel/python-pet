package br.com.pestinha

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import java.util.Locale

class VoiceHelper(private val svc: PetOverlayService) {
    private val ui = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var rec: SpeechRecognizer? = null
    private val history = mutableListOf<Pair<String, String>>()

    init {
        tts = TextToSpeech(svc) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.forLanguageTag("pt-BR")
                tts?.setPitch(0.8f)
                ttsReady = true
            }
        }
    }

    private fun toast(t: String) { Toast.makeText(svc, t, Toast.LENGTH_SHORT).show() }

    fun speak(t: String) {
        val clean = t.replace("*", "").replace("#", "")
                if (ttsReady) {
            tts?.setSpeechRate(svc.prefs.getFloat("voice_rate", 1f))
            tts?.setPitch(svc.prefs.getFloat("voice_pitch", 0.8f))
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "py")
                }
                
    }

    fun listen() {
        if (svc.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            val i = Intent(svc, PermActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            svc.startActivity(i)
            toast("Permita o microfone e toque em Voz de novo")
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(svc)) {
            toast("Este celular não tem reconhecimento de voz")
            return
        }
        rec?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(svc)
        rec = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { toast("Pode falar...") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(e: Int) { toast("Não ouvi direito. Tenta de novo") }
            override fun onPartialResults(b: Bundle?) {}
            override fun onEvent(t: Int, b: Bundle?) {}
            override fun onResults(b: Bundle?) {
                val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (t.isNullOrBlank()) toast("Não ouvi direito. Tenta de novo") else answer(t)
            }
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        r.startListening(i)
    }

    private fun answer(msg: String) {
        toast("Você: " + msg)
        val key = svc.prefs.getString("gemini_key", "") ?: ""
        if (key.isBlank()) { speak("Antes preciso da minha chave. Cola ela no papo com barra chave."); return }
        history.add("user" to msg)
        while (history.size > 8) history.removeAt(0)
        val name = svc.petName()
        val snap = history.toMutableList()
        val last = snap.size - 1
        snap[last] = Pair("user", msg + "\n\n(Nota secreta: seu estado interno agora é: " + svc.brain.describe() + ". Isto é uma conversa falada: responda em 1 ou 2 frases curtas, sem emoji, sem símbolos, sem citar esta nota.)")
        svc.brain.talk()
        Thread {
            val fast = try { GeminiClient.askFast(key, name, snap) } catch (e: Exception) { "Erro de conexão" }
            val a = if (fast.startsWith("Erro")) try { GeminiClient.ask(key, name, snap, false) } catch (e: Exception) { "Erro de conexão" } else fast
            
            
            ui.post {
                if (a.startsWith("Erro")) {
                    history.removeAt(history.size - 1)
                    toast(a)
                } else {
                    history.add("model" to a)
                    speak(a)
                }
            }
        }.start()
    }
}
