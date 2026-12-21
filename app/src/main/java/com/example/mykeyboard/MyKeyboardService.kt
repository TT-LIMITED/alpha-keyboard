package com.example.mykeyboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout

class MyKeyboardService : InputMethodService() {
    private var isEnglish = false
    private var isShifted = false
    private var darkTheme = false
    private var keySound = false
    private var keyVibration = false
    private var numberRow = true
    private var suggestionsEnabled = true
    private var symbolsMode = false
    private var emojiOpen = false
    private var keyHeight = 48
    private lateinit var keyboardRoot: LinearLayout

    private val suggestions = mapOf(
        "п" to listOf("привет", "пожалуйста", "почему"),
        "пр" to listOf("привет", "просто", "правильно"),
        "сп" to listOf("спасибо", "спокойно"),
        "как" to listOf("как", "какой", "какая"),
        "д" to listOf("да", "дела", "добрый"),
        "н" to listOf("нет", "нужно", "новый"),
        "h" to listOf("hello", "hey", "how"),
        "th" to listOf("thanks", "the", "this"),
        "he" to listOf("hello", "help", "here"),
        "w" to listOf("we", "what", "with"),
        "y" to listOf("you", "yes", "your")
    )

    override fun onCreateInputView(): View {
        loadSettings()
        keyboardRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3), dp(3), dp(3), dp(3))
        }
        renderKeyboard()
        return keyboardRoot
    }

    private fun loadSettings() {
        val prefs = getSharedPreferences("alpha_keyboard_settings", MODE_PRIVATE)
        isEnglish = prefs.getBoolean("default_english", false)
        darkTheme = prefs.getBoolean("dark_theme", false)
        keySound = prefs.getBoolean("key_sound", false)
        keyVibration = prefs.getBoolean("key_vibration", false)
        numberRow = prefs.getBoolean("number_row", true)
        suggestionsEnabled = prefs.getBoolean("suggestions", true)
        keyHeight = prefs.getInt("key_height", 48).coerceIn(40, 64)
    }

    private fun renderKeyboard() {
        keyboardRoot.removeAllViews()
        keyboardRoot.setBackgroundColor(if (darkTheme) Color.rgb(30, 32, 36) else Color.rgb(220, 224, 230))
        addToolbar()

        if (suggestionsEnabled && !symbolsMode && !emojiOpen) addSuggestionRow()
        if (emojiOpen) {
            addKeyRow(listOf("😀", "😂", "🥰", "😍", "👍", "❤️", "🔥", "🎉", "😊", "😭"), 1f)
            addKeyRow(listOf("😉", "😎", "🙏", "👏", "✨", "💯", "🤔", "🙌", "😴", "💙"), 1f)
            addBottomRow()
            return
        }

        if (symbolsMode) {
            addKeyRow(listOf("1","2","3","4","5","6","7","8","9","0"), 1f)
            addKeyRow(listOf("@","#","$","%","&","-","+","(",")","/"), 1f)
            addKeyRow(listOf("*","\"","'",":",";","!","?"), 1f, includeShift = false)
        } else {
            if (numberRow) addKeyRow(listOf("1","2","3","4","5","6","7","8","9","0"), 1f)
            val first = if (isEnglish) listOf("q","w","e","r","t","y","u","i","o","p")
                else listOf("й","ц","у","к","е","н","г","ш","щ","з","х","ъ")
            val second = if (isEnglish) listOf("a","s","d","f","g","h","j","k","l")
                else listOf("ф","ы","в","а","п","р","о","л","д","ж","э")
            val third = if (isEnglish) listOf("z","x","c","v","b","n","m")
                else listOf("я","ч","с","м","и","т","ь","б","ю")
            addKeyRow(first, 1f)
            addKeyRow(second, 1f, inset = 0.45f)
            addKeyRow(third, 1f, includeShift = true)
        }
        addBottomRow()
    }

    private fun addToolbar() {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        addKey(row, "⚙", 1f) {\n            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))\n        }
        addKey(row, "📋", 1f) { pasteClipboard() }
        addKey(row, "😊", 1f) { emojiOpen = !emojiOpen; symbolsMode = false; renderKeyboard() }
        addKey(row, if (isEnglish) "EN" else "RU", 1f) {
            isEnglish = !isEnglish
            getSharedPreferences("alpha_keyboard_settings", MODE_PRIVATE).edit()
                .putBoolean("default_english", isEnglish).apply()
            isShifted = false
            renderKeyboard()
        }
        addKey(row, "⌄", 1f) { requestHideSelf(0) }
        keyboardRoot.addView(row, rowParams(38))
    }

    private fun addSuggestionRow() {
        val word = currentWord()
        val matches = if (word.length >= 1) {
            suggestions.entries.firstOrNull { word.startsWith(it.key) }?.value
                ?.filter { it.startsWith(word, ignoreCase = true) }
                ?.distinct()?.take(3).orEmpty()
        } else emptyList()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        if (matches.isEmpty()) {
            addKey(row, "Alpha Keyboard", 1f, compact = true) { }
        } else {
            matches.forEach { candidate ->
                addKey(row, candidate, 1f, compact = true) {
                    currentInputConnection?.deleteSurroundingText(word.length, 0)
                    commit(candidate)
                    commit(" ")
                    renderKeyboard()
                }
            }
        }
        keyboardRoot.addView(row, rowParams(34))
    }

    private fun currentWord(): String {
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        return before.takeLastWhile { it.isLetter() }
    }

    private fun addKeyRow(
        keys: List<String>,
        weight: Float,
        inset: Float = 0f,
        includeShift: Boolean = false
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        if (includeShift) addKey(row, if (isShifted) "⇧" else "↑", 1.45f) {
            isShifted = !isShifted
            renderKeyboard()
        }
        keys.forEach { key ->
            val shown = if (isShifted && key.length == 1 && key[0].isLetter()) key.uppercase() else key
            addKey(row, shown, weight) {
                commit(shown)
                if (isShifted) isShifted = false
                renderKeyboard()
            }
        }
        if (includeShift) addKey(row, "⌫", 1.55f) {
            currentInputConnection?.deleteSurroundingText(1, 0)
            renderKeyboard()
        }
        keyboardRoot.addView(row, rowParams(keyHeight, inset))
    }

    private fun addBottomRow() {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        addKey(row, if (symbolsMode) "ABC" else "?123", 1.45f) {
            symbolsMode = !symbolsMode
            emojiOpen = false
            renderKeyboard()
        }
        addKey(row, ",", 0.8f) { commit(",") }
        addKey(row, "Пробел", 4.2f) { commit(" ") }
        addKey(row, ".", 0.8f) { commit(".") }
        addKey(row, "↵", 1.35f) { sendEnter() }
        keyboardRoot.addView(row, rowParams(keyHeight))
    }

    private fun addKey(
        row: LinearLayout,
        label: String,
        weight: Float,
        compact: Boolean = false,
        action: () -> Unit
    ) {
        val special = label in listOf("⌫", "⇧", "↑", "↵", "?123", "ABC", "EN", "RU", "📋", "😊", "☷", "⌄")
        val button = Button(this).apply {
            text = label
            textSize = when {
                compact -> 12f
                label == "Пробел" -> 12f
                special -> 17f
                else -> 16f
            }
            isAllCaps = false
            minWidth = 0
            minHeight = 0
            setPadding(0, 0, 0, 0)
            setTextColor(if (darkTheme) Color.WHITE else Color.rgb(25, 28, 33))
            backgroundTintList = ColorStateList.valueOf(
                when {
                    darkTheme && special -> Color.rgb(75, 79, 87)
                    darkTheme -> Color.rgb(54, 57, 64)
                    special -> Color.rgb(190, 199, 211)
                    else -> Color.WHITE
                }
            )
            setOnClickListener {
                if (keySound) playSoundEffect(android.view.SoundEffectConstants.CLICK)
                if (keyVibration) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                action()
            }
        }
        row.addView(button, LinearLayout.LayoutParams(0, dp(if (compact) 32 else keyHeight), weight).apply {
            setMargins(dp(1), dp(1), dp(1), dp(1))
        })
    }

    private fun rowParams(height: Int, inset: Float = 0f) =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(height)).apply {
            if (inset > 0) {
                leftMargin = dp((inset * 10).toInt())
                rightMargin = dp((inset * 10).toInt())
            }
        }

    private fun pasteClipboard() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = if (clipboard.hasPrimaryClip()) clipboard.primaryClip
            ?.getItemAt(0)?.coerceToText(this)?.toString() else null
        if (!text.isNullOrEmpty()) commit(text)
    }

    private fun commit(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun sendEnter() {
        currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}