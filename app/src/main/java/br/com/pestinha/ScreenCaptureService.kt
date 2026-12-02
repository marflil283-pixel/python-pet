package br.com.pestinha

import android.speech.tts.TextToSpeech
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.widget.Toast
import java.io.ByteArrayOutputStream

class ScreenCaptureService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var captured = false
        private var speaker: TextToSpeech? = null
    

    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        val code = i?.getIntExtra("resultCode", 0) ?: 0
        val data = i?.getParcelableExtra<Intent>("data")
        val question = i?.getStringExtra("question") ?: "Explique o que aparece na tela."
        if (data == null) { stopSelf(); return START_NOT_STICKY }

        val channel = NotificationChannel("screen_capture", "Análise de tela", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        val note = Notification.Builder(this, "screen_capture")
            .setContentTitle("Python analisando a tela")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(9, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(9, note)
        }

        try {
            val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mgr.getMediaProjection(code, data)
            val metrics = resources.displayMetrics
            val w = metrics.widthPixels
            val h = metrics.heightPixels
            reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
            projection?.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() { stopSelf() }
            }, main)
            display = projection?.createVirtualDisplay(
                "PythonCapture", w, h, metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader?.surface, null, main
            )
            main.postDelayed({
                reader?.setOnImageAvailableListener({ source ->
                    if (!captured) {
                        captured = true
                        val image = source.acquireLatestImage()
                        if (image != null) analyze(image, question, startId)
                    }
                }, main)
            }, 700)
        } catch (_: Exception) {
            Toast.makeText(this, "Não consegui capturar a tela.", Toast.LENGTH_LONG).show()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun analyze(image: Image, question: String, startId: Int) {
        val bytes = imageBytes(image)
        image.close()
        if (bytes == null) { stopSelf(); return }
        val key = getSharedPreferences("python_pet", MODE_PRIVATE).getString("gemini_key", "") ?: ""
        if (key.isBlank()) {
            Toast.makeText(this, "Falta configurar a chave do Gemini no papo do Python.", Toast.LENGTH_LONG).show()
            stopSelf()
            return
        }
        Thread {
            val result = try {
                ScreenGemini.ask(key, getSharedPreferences("python_pet", MODE_PRIVATE).getString("name", "Python") ?: "Python", question, bytes)
            } catch (_: Exception) {
                "Não consegui analisar a tela. Confere a internet e tenta de novo."
            }
            main.post {
                Toast.makeText(this, "Análise pronta. O Python vai falar a resposta.", Toast.LENGTH_LONG).show()
                          speaker = TextToSpeech(this) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val tts = speaker
                        tts?.language = java.util.Locale.forLanguageTag("pt-BR")
                        tts?.setSpeechRate(getSharedPreferences("python_pet", MODE_PRIVATE).getFloat("voice_rate", 1f))
                        tts?.setPitch(getSharedPreferences("python_pet", MODE_PRIVATE).getFloat("voice_pitch", 0.8f))
                        tts?.speak(result, TextToSpeech.QUEUE_FLUSH, null, "screen_result")
                        main.postDelayed({
                            speaker?.shutdown()
                            speaker = null
                            stopSelf(startId)
                        }, 25000)
                    } else {
                        stopSelf(startId)
                    }
                          }
                          
                        main.postDelayed({
                            speaker?.shutdown()
                            speaker = null
                            stopSelf(startId)
                        }, 25000)
                    } else {
                        stopSelf(startId)
                    }
                                }
                                
                
            }
        }.start()
    }

    private fun imageBytes(image: Image): ByteArray? {
        return try {
            val plane = image.planes[0]
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val extra = rowStride - pixelStride * image.width
            val paddedWidth = image.width + extra / pixelStride
            val bitmap = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
            bitmap.copyPixelsFromBuffer(plane.buffer)
            val cropped = Bitmap.createBitmap(bitmap, 0, 0, image.width, image.height)
            val out = ByteArrayOutputStream()
            cropped.compress(Bitmap.CompressFormat.JPEG, 75, out)
            bitmap.recycle()
            cropped.recycle()
            out.toByteArray()
        } catch (_: Exception) { null }
    }

    override fun onDestroy() {
        reader?.close()
        display?.release()
        projection?.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}
