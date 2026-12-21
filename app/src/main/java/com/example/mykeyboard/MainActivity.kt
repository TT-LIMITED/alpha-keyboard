package com.example.mykeyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private val prefs by lazy {
        getSharedPreferences("alpha_keyboard_settings", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildSettings()
    }

    private fun buildSettings() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(Color.rgb(245, 246, 250))
        }

        page.addView(TextView(this).apply {
            text = "Alpha Keyboard"
            textSize = 28f
            setTextColor(Color.rgb(25, 35, 55))
        })
        page.addView(TextView(this).apply {
            text = "Настройки клавиатуры"
            textSize = 16f
            setTextColor(Color.DKGRAY)
            setPadding(0, dp(4), 0, dp(16))
        })

        addSection(page, "Внешний вид")
        addSetting(page, "Тёмная тема", "dark_theme", false)
        addSeekSetting(page, "Высота клавиш", "key_height", 40, 64, 48, " dp")

        addSection(page, "Ввод")
        addSetting(page, "Ряд цифр", "number_row", true)
        addSetting(page, "Подсказки слов", "suggestions", true)
        addSetting(page, "Английский по умолчанию", "default_english", false)

        addSection(page, "Звук и тактильная отдача")
        addSetting(page, "Звук клавиш", "key_sound", false)
        addSetting(page, "Вибрация при нажатии", "key_vibration", false)

        page.addView(Button(this).apply {
            text = "Включить Alpha Keyboard"
            setOnClickListener { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        }, buttonParams())
        page.addView(Button(this).apply {
            text = "Выбрать клавиатуру"
            setOnClickListener {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        }, buttonParams())

        page.addView(TextView(this).apply {
            text = "Дополнительно: ?123 открывает символы, 😊 — панель эмодзи, 📋 — вставляет текущий текст из буфера обмена. Изменения применяются при следующем открытии клавиатуры."
            textSize = 13f
            setTextColor(Color.DKGRAY)
            setPadding(0, dp(18), 0, 0)
        })

        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun addSection(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 14f
            setTextColor(Color.rgb(45, 95, 155))
            setPadding(0, dp(18), 0, dp(4))
        })
    }

    private fun addSetting(parent: LinearLayout, title: String, key: String, defaultValue: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(7), 0, dp(7))
        }
        row.addView(TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(Color.BLACK)
        }, LinearLayout.LayoutParams(0, dp(50), 1f))
        row.addView(Switch(this).apply {
            isChecked = prefs.getBoolean(key, defaultValue)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(key, checked).apply()
            }
        })
        parent.addView(row)
    }

    private fun addSeekSetting(
        parent: LinearLayout,
        title: String,
        key: String,
        min: Int,
        max: Int,
        defaultValue: Int,
        suffix: String
    ) {
        val value = prefs.getInt(key, defaultValue).coerceIn(min, max)
        val label = TextView(this).apply {
            text = "$title: $value$suffix"
            textSize = 16f
            setTextColor(Color.BLACK)
        }
        parent.addView(label)
        parent.addView(SeekBar(this).apply {
            this.max = max - min
            progress = value - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val selected = min + progress
                    label.text = "$title: $selected$suffix"
                    if (fromUser) prefs.edit().putInt(key, selected).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
    }

    private fun buttonParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
    ).apply { topMargin = dp(8) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}