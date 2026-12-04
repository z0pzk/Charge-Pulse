package com.example.chargepulse

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0D0D12"))
            setPadding(64, 64, 64, 64)
        }

        val title = TextView(this).apply {
            text = "CHARGE // PULSE"
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            letterSpacing = 0.12f
        }

        statusText = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#A0A0B0"))
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 48)
        }

        val permBtn = createStyledButton("1. Разрешить поверх окон", "#1E1E2A") {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                Toast.makeText(this, "Разрешение уже выдано", Toast.LENGTH_SHORT).show()
            }
        }

        val startBtn = createStyledButton("2. Запустить фоновый сервис", "#2563EB") {
            startMonitorService()
            Toast.makeText(this, "Сервис активен", Toast.LENGTH_SHORT).show()
        }

        val testBtn = createStyledButton("Тест импульса сейчас", "#FFFFFF", Color.BLACK) {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Сначала выдай разрешение поверх окон!", Toast.LENGTH_SHORT).show()
                return@createStyledButton
            }
            val intent = Intent(this, ChargeMonitorService::class.java).apply {
                action = ChargeMonitorService.ACTION_TEST_PULSE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        }

        root.addView(title)
        root.addView(statusText)
        root.addView(permBtn)
        root.addView(startBtn)
        root.addView(testBtn)

        setContentView(root)
        startMonitorService()
    }

    override fun onResume() {
        super.onResume()
        val hasOverlay = Settings.canDrawOverlays(this)
        statusText.text = if (hasOverlay) {
            "Статус: Готов к работе (подключи зарядку)"
        } else {
            "Статус: Нет разрешения 'Поверх других окон'"
        }
    }

    private fun startMonitorService() {
        val intent = Intent(this, ChargeMonitorService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun createStyledButton(
        label: String,
        bgColorHex: String,
        textColor: Int = Color.WHITE,
        onClick: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            setTextColor(textColor)
            textSize = 15f
            isAllCaps = false
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bgColorHex))
                cornerRadius = 32f
            }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 16, 0, 16)
            }
            layoutParams = params
            setPadding(32, 36, 32, 36)
            setOnClickListener { onClick() }
        }
    }
}
