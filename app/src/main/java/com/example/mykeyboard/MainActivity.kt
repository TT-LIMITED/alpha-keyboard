package com.example.mykeyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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
    private var dark = false
    private val backgroundColor get() = if (dark) Color.rgb(19, 22, 28) else Color.rgb(242, 245, 250)
    private val cardColor get() = if (dark) Color.rgb(32, 37, 46) else Color.WHITE
    private val primaryText get() = if (dark) Color.WHITE else Color.rgb(28, 36, 49)
    private val secondaryText get() = if (dark) Color.rgb(183, 192, 207) else Color.rgb(91, 103, 120)
    private val accent get() = Color.rgb(67, 123, 220)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dark = prefs.getBoolean("dark_theme", false)
        buildSettings()
    }

    private fun buildSettings() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(22), dp(18), dp(28))
            setBackgroundColor(backgroundColor)
        }

        page.addView(TextView(this).apply {
            text = "Alpha Keyboard"
            textSize = 29f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(primaryText)
        })
        page.addView(TextView(this).apply {
            text = "Персонализируй ввод под себя"
            textSize = 14f
            setTextColor(secondaryText)
            setPadding(0, dp(4), 0, dp(18))
        })

        val preview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(cardColor, 16)
        }
        preview.addView(TextView(this).apply {
            text = "ПРЕДПРОСМОТР"
            textSize = 11f
            setTextColor(secondaryText)
        })
        preview.addView(TextView(this).apply {
            text = "q  w  e  r  t  y  u  i  o  p\na  s  d  f  g  h  j  k  l\n⇧   z  x  c  v  b  n  m   ⌫"
            textSize = 18f
            setLineSpacing(dp(5).toFloat(), 1f)
            setTextColor(primaryText)
            setPadding(0, dp(10), 0, 0)
        })
        page.addView(preview, fullWidthParams())

        addSection(page, "ВНЕШНИЙ ВИД")
        addSetting(page, "Тёмная тема", "dark_theme", false)
        addKeyboardStyleSetting(page)
        addPaletteSetting(page)
        addSeekSetting(page, "Высота клавиш", "key_height", 36, 72, 48, " dp")
        addSeekSetting(page, "Размер текста на клавишах", "key_text_size", 12, 24, 16, " sp")
        addSeekSetting(page, "Расстояние между клавишами", "key_spacing", 0, 8, 2, " dp")
        addSeekSetting(page, "Скругление клавиш", "key_radius", 0, 20, 7, " dp")

        addSection(page, "ЭЛЕМЕНТЫ КЛАВИАТУРЫ")
        addSetting(page, "Показывать кнопку буфера обмена", "show_clipboard", true)
        addSetting(page, "Показывать кнопку эмодзи", "show_emoji", true)
        addSetting(page, "Показывать кнопку настроек", "show_settings", true)
        addSetting(page, "Показывать переключатель языка", "show_language", true)

        addSection(page, "УДОБСТВО ВВОДА")
        addSetting(page, "Ряд цифр", "number_row", true)
        addSetting(page, "Подсказки слов", "suggestions", true)
        addSetting(page, "Английский по умолчанию", "default_english", false)

        addSection(page, "ОТКЛИК КЛАВИШ")
        addSetting(page, "Звук клавиш", "key_sound", false)
        addSetting(page, "Вибрация при нажатии", "key_vibration", false)

        addSection(page, "НАСТРОЙКА ANDROID")
        page.addView(actionButton("Включить Alpha Keyboard") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }, buttonParams())
        page.addView(actionButton("Выбрать клавиатуру") {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }, buttonParams())

        page.addView(TextView(this).apply {
            text = "Конфиденциальность\nAlpha Keyboard не отправляет набираемый текст на сервер. Подсказки формируются локально на устройстве. Содержимое буфера обмена читается только после нажатия кнопки 📋."
            textSize = 12f
            setTextColor(secondaryText)
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(dp(2), dp(22), dp(2), 0)
        })

        setContentView(ScrollView(this).apply {
            isFillViewport = true
            addView(page)
        })
    }

    private fun addSection(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 11f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(accent)
            setPadding(dp(2), dp(22), 0, dp(7))
        })
    }

    private fun addKeyboardStyleSetting(parent: LinearLayout) {
        val names = listOf("Samsung One UI", "iOS", "Android")
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(10), dp(8))
            background = rounded(cardColor, 12)
        }
        val label = TextView(this).apply {
            text = "Стиль клавиатуры"
            textSize = 15f
            setTextColor(primaryText)
        }
        val button = Button(this).apply {
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(accent, 10)
        }
        fun refresh() {
            val index = prefs.getInt("keyboard_style", 0).coerceIn(0, names.lastIndex)
            button.text = names[index]
        }
        button.setOnClickListener {
            val next = (prefs.getInt("keyboard_style", 0) + 1) % names.size
            prefs.edit().putInt("keyboard_style", next).apply()
            refresh()
        }
        row.addView(label, LinearLayout.LayoutParams(0, dp(48), 1f))
        row.addView(button)
        refresh()
        parent.addView(row, fullWidthParams().apply { bottomMargin = dp(6) })
    }

    private fun addPaletteSetting(parent: LinearLayout) {
        val names = listOf("Классическая", "Океан", "Мята", "Розовая", "Фиолетовая")
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(10), dp(8))
            background = rounded(cardColor, 12)
        }
        val label = TextView(this).apply {
            textSize = 15f
            setTextColor(primaryText)
        }
        val button = Button(this).apply {
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(accent, 10)
        }
        fun refresh() {
            val index = prefs.getInt("color_theme", 0).coerceIn(0, names.lastIndex)
            label.text = "Цветовая схема"
            button.text = names[index]
        }
        button.setOnClickListener {
            val next = (prefs.getInt("color_theme", 0) + 1) % names.size
            prefs.edit().putInt("color_theme", next).apply()
            refresh()
        }
        row.addView(label, LinearLayout.LayoutParams(0, dp(48), 1f))
        row.addView(button)
        refresh()
        parent.addView(row, fullWidthParams().apply { bottomMargin = dp(6) })
    }

    private fun addSetting(parent: LinearLayout, title: String, key: String, defaultValue: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(5), dp(10), dp(5))
            background = rounded(cardColor, 12)
        }
        row.addView(TextView(this).apply {
            text = title
            textSize = 15f
            setTextColor(primaryText)
        }, LinearLayout.LayoutParams(0, dp(48), 1f))
        row.addView(Switch(this).apply {
            isChecked = prefs.getBoolean(key, defaultValue)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(key, checked).apply()
                if (key == "default_english") prefs.edit().remove("current_english").apply()
                if (key == "dark_theme") {
                    dark = checked
                    buildSettings()
                }
            }
        })
        parent.addView(row, fullWidthParams().apply { bottomMargin = dp(6) })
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
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(8))
            background = rounded(cardColor, 12)
        }
        val label = TextView(this).apply {
            text = "$title: $value$suffix"
            textSize = 15f
            setTextColor(primaryText)
        }
        card.addView(label)
        card.addView(SeekBar(this).apply {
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
        parent.addView(card, fullWidthParams())
    }

    private fun actionButton(title: String, action: () -> Unit) = Button(this).apply {
        text = title
        isAllCaps = false
        textSize = 15f
        setTextColor(Color.WHITE)
        background = rounded(accent, 12)
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun fullWidthParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun buttonParams() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, dp(52)
    ).apply { topMargin = dp(5) }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
