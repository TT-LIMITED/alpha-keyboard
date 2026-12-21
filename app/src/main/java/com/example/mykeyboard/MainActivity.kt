package com.example.mykeyboard

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    private val prefs by lazy {
        getSharedPreferences("alpha_keyboard_settings", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(Color.rgb(245, 246, 250))
        }

        val title = TextView(this).apply {
            text = "Alpha Keyboard"
            textSize = 28f
            setTextColor(Color.rgb(25, 35, 55))
        }
        page.addView(title)

        val subtitle = TextView(this).apply {
            text = "Настройки клавиатуры"
            textSize = 16f
            setTextColor(Color.DKGRAY)
            setPadding(0, dp(4), 0, dp(20))
        }
        page.addView(subtitle)

        addSetting(page, "Тёмная тема", "dark_theme", false)
        addSetting(page, "Звук клавиш", "key_sound", false)
        addSetting(page, "Вибрация при нажатии", "key_vibration", false)
        addSetting(page, "Английский язык по умолчанию", "default_english", false)

        val enableButton = Button(this).apply {
            text = "Включить Alpha Keyboard"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }
        page.addView(enableButton, buttonParams())

        val chooseButton = Button(this).apply {
            text = "Выбрать клавиатуру"
            setOnClickListener {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        }
        page.addView(chooseButton, buttonParams())

        val note = TextView(this).apply {
            text = "Изменения сохраняются автоматически. Чтобы применить новый язык по умолчанию или тему, закрой и снова открой клавиатуру."
            textSize = 13f
            setTextColor(Color.DKGRAY)
            setPadding(0, dp(18), 0, 0)
        }
        page.addView(note)

        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(scroll)
    }

    private fun addSetting(parent: LinearLayout, title: String, key: String, defaultValue: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }

        val label = TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(Color.BLACK)
        }
        row.addView(label, LinearLayout.LayoutParams(0, dp(52), 1f))

        val toggle = Switch(this).apply {
            isChecked = prefs.getBoolean(key, defaultValue)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(key, checked).apply()
            }
        }
        row.addView(toggle)
        parent.addView(row)
    }

    private fun buttonParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        dp(52)
    ).apply {
        topMargin = dp(8)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}