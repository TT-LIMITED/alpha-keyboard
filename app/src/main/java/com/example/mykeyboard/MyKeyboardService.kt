package com.example.mykeyboard

import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout

class MyKeyboardService : InputMethodService() {

    private var isEnglish = false
    private lateinit var keyboardRoot: LinearLayout

    override fun onCreateInputView(): View {
        keyboardRoot = layoutInflater.inflate(R.layout.keyboard_view, null) as LinearLayout
        renderKeyboard()
        return keyboardRoot
    }

    private fun renderKeyboard() {
        keyboardRoot.removeAllViews()

        val firstRow = if (isEnglish) {
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
        } else {
            listOf("й", "ц", "у", "к", "е", "н", "г", "ш", "щ", "з", "х")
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
        addLetterRow(thirdRow)

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        addActionKey(bottomRow, if (isEnglish) "EN" else "RU", 1.2f) {
            isEnglish = !isEnglish
            renderKeyboard()
        }
        addActionKey(bottomRow, ",", 0.9f) { commit(",") }
        addActionKey(bottomRow, "Пробел", 3.8f) { commit(" ") }
        addActionKey(bottomRow, ".", 0.9f) { commit(".") }
        addActionKey(bottomRow, "⌫", 1.2f) {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
        addActionKey(bottomRow, "↵", 1.2f) { sendEnter() }

        keyboardRoot.addView(
            bottomRow,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )
        )
    }

    private fun addLetterRow(keys: List<String>) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        keys.forEach { key ->
            addActionKey(row, key, 1f) { commit(key) }
        }
        keyboardRoot.addView(
            row,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )
        )
    }

    private fun addActionKey(
        row: LinearLayout,
        label: String,
        weight: Float,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = label
            textSize = if (label == "Пробел") 12f else 17f
            isAllCaps = false
            setPadding(0, 0, 0, 0)
            setOnClickListener { action() }
        }
        row.addView(
            button,
            LinearLayout.LayoutParams(0, dp(48), weight).apply {
                setMargins(dp(1), dp(1), dp(1), dp(1))
            }
        )
    }

    private fun commit(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun sendEnter() {
        currentInputConnection?.sendKeyEvent(
            KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)
        )
        currentInputConnection?.sendKeyEvent(
            KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER)
        )
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
