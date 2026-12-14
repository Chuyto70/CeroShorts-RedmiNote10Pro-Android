package com.ceroshorts.blocker

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class BlockedActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_blocked)

        val why = intent.getStringExtra("PERSONAL_WHY")
            ?: "Quiero recuperar mi atención, dejar de perder horas en scroll infinito y dormir mejor."
        val source = intent.getStringExtra("BLOCK_SOURCE") ?: "YouTube Shorts"

        findViewById<TextView>(R.id.tvBlockedSource).text = "Bloqueado: $source"
        findViewById<TextView>(R.id.tvPersonalWhy).text = why
        findViewById<Button>(R.id.btnBackFocus).setOnClickListener {
            finish()
        }
    }
}
