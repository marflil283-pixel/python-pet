package br.com.pestinha

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var nameInput: EditText
    private lateinit var sizeLabel: TextView
    private var size = 1f
        private lateinit var voiceRateLabel: TextView
    private lateinit var voicePitchLabel: TextView
    

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("python_pet", MODE_PRIVATE)
        size = prefs.getFloat("size", 1f)
        buildScreen()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(24), dp(22), dp(24))
            setBackgroundColor(0xFF10131B.toInt())
        }
        val title = TextView(this).apply { text = "Seu pet de tela"; textSize = 25f; setTextColor(0xFFFFFFFF.toInt()); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(8)) }
        val desc = TextView(this).apply { text = "Personalize o Python e escolha quando ele aparece."; textSize = 15f; setTextColor(0xFFBFC8D8.toInt()); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(22)) }
        nameInput = EditText(this).apply {
            setSingleLine(true); hint = "Nome do pet"; setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF99A4B8.toInt())
            setText(prefs.getString("name", "Python")); setPadding(dp(14), dp(10), dp(14), dp(10)); setBackgroundColor(0xFF252B39.toInt())
        }
        val save = button("Salvar nome") { saveAndUpdate(); Toast.makeText(this, "Nome salvo", Toast.LENGTH_SHORT).show() }
        sizeLabel = TextView(this).apply { setTextColor(0xFFFFFFFF.toInt()); textSize = 16f; setPadding(0, dp(18), 0, 0) }
        val seek = SeekBar(this).apply { max = 150; progress = ((size - .5f) * 100).toInt().coerceIn(0, 150) }
        updateSizeLabel()
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) { size = .5f + progress / 100f; updateSizeLabel(); prefs.edit().putFloat("size", size).apply(); sendUpdate() }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
                voiceRateLabel = TextView(this).apply { setTextColor(0xFFFFFFFF.toInt()); textSize = 16f; setPadding(0, dp(14), 0, 0) }
        val rateSeek = SeekBar(this).apply {
            max = 90
            progress = ((prefs.getFloat("voice_rate", 1f) - .7f) * 100).toInt().coerceIn(0, 90)
        }
        fun updateRate(value: Float) { voiceRateLabel.text = "Velocidade da voz: " + (value * 100).toInt() + "%" }
        updateRate(.7f + rateSeek.progress / 100f)
        rateSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = .7f + progress / 100f
                updateRate(value)
                if (fromUser) prefs.edit().putFloat("voice_rate", value).apply()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        voicePitchLabel = TextView(this).apply { setTextColor(0xFFFFFFFF.toInt()); textSize = 16f; setPadding(0, dp(10), 0, 0) }
        val pitchSeek = SeekBar(this).apply {
            max = 80
            progress = ((prefs.getFloat("voice_pitch", .8f) - .6f) * 100).toInt().coerceIn(0, 80)
        }
        fun updatePitch(value: Float) { voicePitchLabel.text = "Tom da voz: " + (value * 100).toInt() + "%" }
        updatePitch(.6f + pitchSeek.progress / 100f)
        pitchSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = .6f + progress / 100f
                updatePitch(value)
                if (fromUser) prefs.edit().putFloat("voice_pitch", value).apply()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        
        val permission = button("Permitir sobre outros apps") {
            if (Settings.canDrawOverlays(this)) Toast.makeText(this, "A permissão já está liberada", Toast.LENGTH_SHORT).show()
            else startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        val start = button("Mostrar / atualizar o Python") {
            saveAndUpdate()
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Libere a permissão de sobreposição primeiro", Toast.LENGTH_LONG).show()
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else {
                val i = Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_SHOW)
                if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            }
        }
        val stop = button("Esconder o Python") { startService(Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_HIDE)) }
        listOf(title, desc, nameInput, save, sizeLabel, seek, voiceRateLabel, rateSeek, voicePitchLabel, pitchSeek, permission, start, stop).forEach { root.addView(it, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, if (it is Button) dp(50) else ViewGroup.LayoutParams.WRAP_CONTENT).apply { if (it is Button) topMargin = dp(10) }) }
        
                val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
        
        
    }

    private fun button(label: String, action: () -> Unit) = Button(this).apply { text = label; isAllCaps = false; textSize = 15f; setOnClickListener { action() } }
    private fun saveAndUpdate() { prefs.edit().putString("name", nameInput.text.toString().trim().ifBlank { "Python" }).apply(); sendUpdate() }
    private fun sendUpdate() { startService(Intent(this, PetOverlayService::class.java).setAction(PetOverlayService.ACTION_UPDATE)) }
    private fun updateSizeLabel() { sizeLabel.text = "Tamanho: ${((size * 100).toInt())}%" }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
