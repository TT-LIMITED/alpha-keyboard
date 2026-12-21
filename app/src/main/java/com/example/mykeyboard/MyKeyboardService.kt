package com.example.mykeyboard

import android.graphics.Color
import android.content.res.ColorStateList
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.KeyEvent
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Button
import android.widget.LinearLayout

class MyKeyboardService : InputMethodService() {

    private var isEnglish = false
    private var isShifted = false
    private var darkTheme = false
    private var keySound = false
    private var keyVibration = false
    private lateinit var keyboardRoot: LinearLayout

    override fun onCreateInputView(): View {
        val prefs = getSharedPreferences("alpha_keyboard_settings", MODE_PRIVATE)
        isEnglish = prefs.getBoolean("default_english", false)
        darkTheme = prefs.getBoolean("dark_theme", false)
        keySound = prefs.getBoolean("key_sound", false)
        keyVibration = prefs.getBoolean("key_vibration", false)
        keyboardRoot = layoutInflater.inflate(R.layout.keyboard_view, null) as LinearLayout
        renderKeyboard()
        return keyboardRoot
    }

    private fun renderKeyboard() {
        keyboardRoot.removeAllViews()
        keyboardRoot.setBackgroundColor(if (darkTheme) Color.rgb(32, 33, 36) else Color.rgb(225, 228, 233))

        val firstRow = if (isEnglish) {
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
        } else {
            listOf("й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х", "ъ")
        }

        val secondRow = if (isEnglish) {
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
        } else {
            listOf("ф", "ы", "в", "а", "п", "р", "о", "л", "д", "ж", "э")
        }

        val thirdRow = if (isEnglish) {
            listOf("z", "x", "c", "v", "b", "n", "m")
        } else {
            listOf("я", "ч", "с", "м", "и", "т", "ь", "б", "ю")
        }

        addLetterRow(firstRow)
        addLetterRow(secondRow)

        val thirdKeyboardRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        addActionKey(thirdKeyboardRow, "⇧", 1.5f) {
            isShifted = !isShifted
            renderKeyboard()
        }

        thirdRow.forEach { key ->
            val displayedKey = if (isShifted) key.uppercase() else key
            addActionKey(thirdKeyboardRow, displayedKey, 1f) {
                commit(displayedKey)
                if (isShifted) {
                    isShifted = false
                    renderKeyboard()
                }
            }
        }

        addActionKey(thirdKeyboardRow, "⌫", 1.6f) {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }

        keyboardRoot.addView(
            thirdKeyboardRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52))
        )

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        addActionKey(bottomRow, if (isEnglish) "EN" else "RU", 1.25f) {
            isEnglish = !isEnglish
            isShifted = false
            renderKeyboard()
        }
        addActionKey(bottomRow, ",", 0.8f) { commit(",") }
        addActionKey(bottomRow, "Пробел", 4f) { commit(" ") }
        addActionKey(bottomRow, ".", 0.8f) { commit(".") }
        addActionKey(bottomRow, "↵", 1.25f) { sendEnter() }

        keyboardRoot.addView(
            bottomRow,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52))
        )
    }

    private fun addLetterRow(keys: List<String>) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        keys.forEach { key ->
            val displayedKey = if (isShifted) key.uppercase() else key
            addActionKey(row, displayedKey, 1f) {
                commit(displayedKey)
                if (isShifted) {
                    isShifted = false
                    renderKeyboard()
                }
            }
        }

        keyboardRoot.addView(
            row,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52))
        )
    }

    private fun addActionKey(row: LinearLayout, label: String, weight: Float, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            textSize = when (label) {
                "Пробел" -> 12f
                "⌫", "⇧", "↵" -> 20f
                else -> 17f
            }
            isAllCaps = false
            setPadding(0, 0, 0, 0)
            setTextColor(if (darkTheme) Color.WHITE else Color.BLACK)
            backgroundTintList = ColorStateList.valueOf(
                if (darkTheme) Color.rgb(66, 68, 72) else Color.WHITE
            )
            setOnClickListener {
                provideKeyFeedback(this)
                action()
            }
        }

        row.addView(
            button,
            LinearLayout.LayoutParams(0, dp(48), weight).apply {
                setMargins(dp(1), dp(1), dp(1), dp(1))
            }
        )
    }

    private fun provideKeyFeedback(keyView: View) {
        if (keySound) keyView.playSoundEffect(android.view.SoundEffectConstants.CLICK)
        if (keyVibration) keyView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    private fun commit(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun sendEnter() {
        currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}