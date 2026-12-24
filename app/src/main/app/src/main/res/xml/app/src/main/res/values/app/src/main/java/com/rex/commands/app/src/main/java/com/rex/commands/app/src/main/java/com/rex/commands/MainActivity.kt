package com.rex.commands

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 64, 40, 40)
        }

        val title = TextView(this).apply {
            text = "Rex Commands"
            textSize = 24f
        }

        val info = TextView(this).apply {
            text = "1. Включи «Поверх других окон»\n2. Включи Rex Commands в «Специальных возможностях»\n3. Запусти плавающую кнопку"
            setPadding(0, 24, 0, 32)
        }

        val overlayBtn = Button(this).apply {
            text = "Разрешить поверх других окон"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                }
            }
        }

        val a11yBtn = Button(this).apply {
            text = "Открыть Специальные возможности"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }

        val startBtn = Button(this).apply {
            text = "Запустить кнопку CMD"
            setOnClickListener {
                val intent = Intent(this@MainActivity, FloatingOverlayService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
                else startService(intent)
            }
        }

        root.addView(title)
        root.addView(info)
        root.addView(overlayBtn)
        root.addView(a11yBtn)
        root.addView(startBtn)
        setContentView(root)
    }
}
