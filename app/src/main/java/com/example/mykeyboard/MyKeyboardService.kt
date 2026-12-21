package com.example.mykeyboard

import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout

class MyKeyboardService : InputMethodService() {

    private var isEnglish = false
    private var isShifted = false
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

        addActionKey(thirdKeyboardRow, if (isShifted) "⇧" else "⬆", 1.5f) {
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
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
            )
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
            textSize = when (label) {
                "Пробел" -> 12f
                "⌫", "⇧", "⬆", "↵" -> 20f
                else -> 17f
            }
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
