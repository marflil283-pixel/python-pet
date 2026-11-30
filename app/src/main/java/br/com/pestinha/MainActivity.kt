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
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var nameInput: EditText
    private lateinit var sizeLabel: TextView
    private var size = 1f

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
        val permission = button("Permitir sobre outros apps") {
            if (Settings.canDrawOverlays(this)) Toast.makeText(this, "A permissão já está liberada", Toast.LENGTH_SHORT).show()
            else startAct
