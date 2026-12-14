package com.ceroshorts.blocker

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Pantalla principal para configurar permisos en Redmi Note 10 Pro (MIUI).
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val STRICT_PIN = "4829"
        private const val STRICT_MODE_ENABLED = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnMiuiAutostart).setOnClickListener {
            openMiuiAutostart()
        }

        findViewById<Button>(R.id.btnBattery).setOnClickListener {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (_: Exception) {
                openAppDetails()
            }
        }

        findViewById<Button>(R.id.btnUnlockStrict).setOnClickListener {
            if (!STRICT_MODE_ENABLED) {
                Toast.makeText(this, "Modo estricto no activado", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val input = findViewById<EditText>(R.id.inputPin).text.toString().trim()
            if (input == STRICT_PIN) {
                val prefs = getSharedPreferences("ceroshorts_prefs", Context.MODE_PRIVATE)
                val fiveMinutes = System.currentTimeMillis() + 5 * 60 * 1000L
                prefs.edit().putLong("strict_unlocked_until", fiveMinutes).apply()
                Toast.makeText(this, "Ajustes desbloqueados por 5 minutos", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "PIN incorrecto. Sigue firme.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences("ceroshorts_prefs", Context.MODE_PRIVATE)
        val count = prefs.getInt("blocked_count", 0)
        val active = isServiceEnabled()

        findViewById<TextView>(R.id.tvStatus).text =
            if (active) "Escudo ACTIVO en este Redmi Note 10 Pro"
            else "Escudo INACTIVO — Activa Accesibilidad"

        findViewById<TextView>(R.id.tvCount).text = "Shorts interceptados: $count"
    }

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.contains("$packageName/.ShortsBlockerService") ||
            enabled.contains("$packageName/com.ceroshorts.blocker.ShortsBlockerService")
    }

    private fun openMiuiAutostart() {
        try {
            val intent = Intent().apply {
                component = ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            }
            startActivity(intent)
        } catch (_: Exception) {
            openAppDetails()
        }
    }

    private fun openAppDetails() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
        startActivity(intent)
    }
}
