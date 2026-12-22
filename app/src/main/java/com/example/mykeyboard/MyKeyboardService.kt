package com.example.mykeyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.SuperscriptSpan
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.icu.text.BreakIterator
import android.widget.Button
import android.widget.LinearLayout

class MyKeyboardService : InputMethodService() {
    private var isEnglish = false
    private var isShifted = false
    private var shiftManuallySet = false
    private var darkTheme = false
    private var keySound = false
    private var keyVibration = false
    private var numberRow = true
    private var suggestionsEnabled = true
    private var symbolsMode = false
    private var emojiOpen = false
    private var numericMode = false
    private var keyHeight = 48
    private var keyTextSize = 16
    private var keySpacing = 2
    private var keyRadius = 7
    private var colorTheme = 0
    private var keyboardStyle = 0
    private var showClipboard = true
    private var showEmoji = true
    private var showSettings = true
    private var showLanguage = true
    private lateinit var keyboardRoot: LinearLayout
    private val letterButtons = mutableListOf<Pair<Button, String>>()
    private var shiftButton: Button? = null
    private var shiftManuallySet = false
    private val longSymbols = "е:ё a:@ s:# d:₽ f:_ g:& h:- j:+ k:( l:) z:* x:\" c:' v:: b:; n:! m:? ф:@ ы:# в:₽ а:_ п:& р:- о:+ л:( д:) ж:/ э:\" я:* ч:\" с:' м:: и:; т:! ь:?"
        .split(" ").associate { it.substring(0, 1) to it.substring(2) }

    private val russianWords = listOf(
        "а", "автор", "автоматически", "адрес", "аккуратно", "алло", "апельсин",
        "бабушка", "бежать", "без", "белый", "большой", "будет", "буду", "быстро",
        "важно", "ваш", "ведь", "весело", "вместе", "вода", "вопрос", "время", "всё",
        "вы", "где", "главный", "говорить", "год", "город", "да", "давай", "даже",
        "делать", "дело", "день", "добрый", "дом", "друг", "другой", "думать",
        "если", "есть", "ещё", "жизнь", "за", "завтра", "здесь", "знать", "и",
        "игра", "из", "или", "имя", "интересно", "как", "какой", "когда", "конечно",
        "который", "красивый", "кто", "куда", "ладно", "любить", "люди", "магазин",
        "маленький", "мама", "мне", "много", "можно", "мой", "мы", "на", "надо",
        "наш", "не", "недавно", "нет", "новый", "ну", "нужно", "обязательно", "он",
        "она", "они", "оно", "очень", "папа", "первый", "пожалуйста", "позже",
        "пока", "помочь", "почему", "понятно", "после", "посмотреть", "потом",
        "правильно", "привет", "просто", "работа", "работать", "раз", "разве",
        "рассказать", "ребёнок", "русский", "с", "сам", "сейчас", "сделать",
        "сегодня", "семья", "слово", "смотреть", "спасибо", "спокойной", "стать",
        "так", "такой", "там", "твой", "тебе", "теперь", "то", "тоже", "только",
        "ты", "у", "уже", "хороший", "хорошо", "хотеть", "человек", "что",
        "чтобы", "это", "этот", "я"
    )

    private val englishWords = listOf(
        "a", "about", "after", "again", "all", "also", "and", "any", "are", "as",
        "at", "back", "be", "because", "before", "best", "better", "book", "but",
        "by", "can", "come", "day", "do", "down", "each", "even", "every", "find",
        "first", "for", "friend", "from", "get", " give", "go", "good", "great",
        " had", "has", "have", "he", "hello", "help", "her", "here", "him", "his",
        "how", "I", "if", "in", "into", "is", "it", "just", "know", "like", "little",
        "look", "love", "make", "me", "more", "most", "my", "new", "no", "not",
        "now", "of", "on", "one", "only", "or", "other", "our", "out", "people",
        "please", "right", "say", "see", "she", "so", "some", "thank", "thanks",
        "that", "the", "their", "them", "there", "these", "they", "think", "this",
        "time", "to", "today", "too", "up", "us", "very", "want", "was", "way",
        "we", "well", "what", "when", "where", "which", "who", "why", "will",
        "with", "work", "would", "yes", "you", "your"
    ).map { it.trim() }.filter { it.isNotEmpty() }

    override fun onCreateInputView(): View {
        loadSettings()
        keyboardRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        renderKeyboard()
        return keyboardRoot
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        loadSettings()
        val inputClass = info?.inputType?.and(InputType.TYPE_MASK_CLASS)
        numericMode = inputClass == InputType.TYPE_CLASS_NUMBER || inputClass == InputType.TYPE_CLASS_PHONE
        isShifted = shouldAutoCapitalize()
        shiftManuallySet = false
        renderKeyboard()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (!::keyboardRoot.isInitialized) return
        if (!shiftManuallySet) setShift(shouldAutoCapitalize())
        refreshSuggestionRow()
    }

    private fun setShift(value: Boolean) {
        isShifted = value
        shiftButton?.text = if (value) "⇧" else "↑"
        letterButtons.forEach { (button, key) -> button.text = if (value) key.uppercase() else key }
    }

    private fun loadSettings() {
        val prefs = getSharedPreferences("alpha_keyboard_settings", MODE_PRIVATE)
        isEnglish = prefs.getBoolean("default_english", false)
        darkTheme = prefs.getBoolean("dark_theme", false)
        keySound = prefs.getBoolean("key_sound", false)
        keyVibration = prefs.getBoolean("key_vibration", false)
        numberRow = prefs.getBoolean("number_row", true)
        suggestionsEnabled = prefs.getBoolean("suggestions", true)
        keyHeight = prefs.getInt("key_height", 48).coerceIn(36, 72)
        keyTextSize = prefs.getInt("key_text_size", 16).coerceIn(12, 24)
        keySpacing = prefs.getInt("key_spacing", 2).coerceIn(0, 8)
        keyRadius = prefs.getInt("key_radius", 7).coerceIn(0, 20)
        colorTheme = prefs.getInt("color_theme", 0).coerceIn(0, 4)
        keyboardStyle = prefs.getInt("keyboard_style", 0).coerceIn(0, 2)
        showClipboard = prefs.getBoolean("show_clipboard", true)
        showEmoji = prefs.getBoolean("show_emoji", true)
        showSettings = prefs.getBoolean("show_settings", true)
        showLanguage = prefs.getBoolean("show_language", true)
    }

    private fun shiftActive(): Boolean = if (shiftManuallySet) isShifted else shouldAutoCapitalize()

    private fun renderKeyboard() {
        if (!::keyboardRoot.isInitialized) return
        keyboardRoot.removeAllViews()
        letterButtons.clear()
        shiftButton = null
        val glassStyle = keyboardStyle == 1 && colorTheme == 0
        val panelColor = keyboardBackgroundColor()
        keyboardRoot.setPadding(
            dp(if (glassStyle) 9 else 4),
            dp(if (glassStyle) 9 else 4),
            dp(if (glassStyle) 9 else 4),
            dp(if (glassStyle) 10 else 4)
        )
        keyboardRoot.background = GradientDrawable().apply {
            setColor(panelColor)
            cornerRadius = dp(if (glassStyle) 26 else 12).toFloat()
            setStroke(
                dp(1),
                if (glassStyle) Color.argb(75, 255, 255, 255)
                else Color.TRANSPARENT
            )
        }
        keyboardRoot.clipToOutline = true
        addToolbar()
        if (suggestionsEnabled && !symbolsMode && !emojiOpen && !numericMode) addSuggestionRow()
        if (emojiOpen) {
            addKeyRow(listOf("😀", "😂", "🥰", "😍", "👍", "❤️", "🔥", "🎉", "😊", "😭"), 1f)
            addKeyRow(listOf("😉", "😎", "🙏", "👏", "✨", "💯", "🤔", "🙌", "😴", "💙"), 1f)
            addBottomRow()
            return
        }
        if (numericMode) {
            addNumericKeyboard()
            return
        }
        if (symbolsMode) {
            addKeyRow(listOf("1","2","3","4","5","6","7","8","9","0"), 1f)
            addKeyRow(listOf("@","#","$","%","&","-","+","(",")","/"), 1f)
            addKeyRow(listOf("*","\"","'",":",";","!","?"), 1f)
        } else {
            addAlphabetRows()
        }
        addBottomRow()
    }

    private fun addAlphabetRows() {
        val firstLetters = if (isEnglish) listOf("q","w","e","r","t","y","u","i","o","p","[","]") else listOf("й","ц","у","к","е","н","г","ш","щ","з","х")
        val secondLetters = if (isEnglish) listOf("a","s","d","f","g","h","j","k","l",";","'") else listOf("ф","ы","в","а","п","р","о","л","д","ж","э")
        val thirdLetters = if (isEnglish) listOf("z","x","c","v","b","n","m",",",".") else listOf("я","ч","с","м","и","т","ь","б","ю")
        val marks=listOf("¹","²","³","⁴","⁵","⁶","⁷","⁸","⁹","⁰")
        val digits=listOf("1","2","3","4","5","6","7","8","9","0")
        val first=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER}
        firstLetters.forEachIndexed{i,key->
            val letter=key.length==1&&key[0].isLetter()
            val shown=if(isShifted&&letter)key.uppercase() else key
            val label=when{!isEnglish&&i==10->shown+"[";numberRow&&i<marks.size->shown+marks[i];else->shown}
            val hold:(()->Unit)?=when{i<digits.size->({commit(digits[i])});!isEnglish&&i==10->({commit("[")});else->null}
            val b=addKey(first,label,1f,longAction=hold){commit(shown);if(letter&&shiftManuallySet){shiftManuallySet=false;setShift(shouldAutoCapitalize())};refreshSuggestionRow()}
            if(letter)letterButtons.add(b to key)
        }
        keyboardRoot.addView(first,rowParams(keyHeight))
        val second=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER}
        secondLetters.forEach{key->
            val letter=key.length==1&&key[0].isLetter();val shown=if(isShifted&&letter)key.uppercase() else key
            val b=addKey(second,shown,1f){commit(shown);if(letter&&shiftManuallySet){shiftManuallySet=false;setShift(shouldAutoCapitalize())};refreshSuggestionRow()}
            if(letter)letterButtons.add(b to key)
        }
        keyboardRoot.addView(second,rowParams(keyHeight,0.35f))
        val third=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER}
        shiftButton=addKey(third,if(isShifted)"⇧" else "↑",1.35f){shiftManuallySet=true;setShift(!isShifted)}
        thirdLetters.forEach{key->
            val letter=key.length==1&&key[0].isLetter();val shown=if(isShifted&&letter)key.uppercase() else key
            val b=addKey(third,shown,1f){commit(shown);if(letter&&shiftManuallySet){shiftManuallySet=false;setShift(shouldAutoCapitalize())};refreshSuggestionRow()}
            if(letter)letterButtons.add(b to key)
        }
        addKey(third,"⌫",1.45f){deleteBackward()}
        keyboardRoot.addView(third,rowParams(keyHeight))
    }

    private fun addToolbar() {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        if (showSettings) addKey(row, "⚙", 1f) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        if (showClipboard) addKey(row, "📋", 1f) { pasteClipboard() }
        if (showEmoji) addKey(row, "😊", 1f) { emojiOpen = !emojiOpen; symbolsMode = false; renderKeyboard() }
        if (showLanguage) addKey(row, if (isEnglish) "EN" else "RU", 1f,
            longAction = { toggleLanguage() }) { toggleLanguage() }
        addKey(row, "⌄", 1f) { requestHideSelf(0) }
        keyboardRoot.addView(row, rowParams(38))
    }

    private fun toggleLanguage() {
        isEnglish = !isEnglish
        getSharedPreferences("alpha_keyboard_settings", MODE_PRIVATE).edit()
            .putBoolean("default_english", isEnglish).apply()
        shiftManuallySet = false
        setShift(shouldAutoCapitalize())
        renderKeyboard()
    }

    private fun addSuggestionRow() {
        val word=currentWord()
        val dictionary=if(isEnglish)englishWords else russianWords
        val matches=if(word.isNotEmpty())dictionary.asSequence().filter{it.startsWith(word,ignoreCase=true)&&!it.equals(word,true)}.distinct().take(3).toList() else emptyList()
        if(matches.isEmpty())return
        val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER}
        matches.forEach{candidate->addKey(row,candidate,1f,compact=true){
            currentInputConnection?.deleteSurroundingText(word.length,0)
            val replacement=if(word.firstOrNull()?.isUpperCase()==true)candidate.replaceFirstChar{it.uppercase()}else candidate
            commit(replacement);commit(" ");shiftManuallySet=false;setShift(shouldAutoCapitalize());refreshSuggestionRow()
        }}
        keyboardRoot.addView(row,1,rowParams(34))
    }

    private fun refreshSuggestionRow() {
        if (!suggestionsEnabled || symbolsMode || emojiOpen || numericMode) return
        if (keyboardRoot.childCount > 1) keyboardRoot.removeViewAt(1)
        addSuggestionRow()
    }

    private fun currentWord(): String =
        currentInputConnection?.getTextBeforeCursor(48, 0)?.toString()
            .orEmpty().takeLastWhile { it.isLetter() }

    private fun shouldAutoCapitalize(): Boolean {
        val connection=currentInputConnection ?: return false
        val type=currentInputEditorInfo?.inputType ?: return false
        if(type and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT)return false
        return connection.getCursorCapsMode(type)!=0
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
        if (includeShift) addKey(row, if (shiftActive()) "⇧" else "↑", 1.35f) {
            isShifted = !shiftActive()
            shiftManuallySet = true
            renderKeyboard()
        }
        val autoCapsAtRender = !symbolsMode && shiftActive()
        keys.forEach { key ->
            val shown = if ((isShifted || autoCapsAtRender) && key.length == 1 && key[0].isLetter())
                key.uppercase() else key
            addKey(row, shown, weight) {
                commit(shown)
                val wasShifted = shiftActive()
                if (wasShifted) { isShifted = false; shiftManuallySet = false }
                if (wasShifted || autoCapsAtRender) renderKeyboard()
                else refreshSuggestionRow()
            }
        }
        if (includeShift) addKey(row, "⌫", 1.45f) {
            currentInputConnection?.deleteSurroundingText(1, 0)
            refreshSuggestionRow()
        }
        keyboardRoot.addView(row, rowParams(keyHeight, inset))
    }

    private fun addNumericKeyboard() {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("-", "0", ".")
        ).forEach { keys ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            keys.forEach { key -> addKey(row, key, 1f) { commit(key) } }
            keyboardRoot.addView(row, rowParams(keyHeight))
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        addKey(controls, "⌫", 1f) {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
        addKey(controls, "↵", 1f) { sendEnter() }
        keyboardRoot.addView(controls, rowParams(keyHeight))
    }

    private fun addBottomRow() {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        addKey(row, if (symbolsMode) "ABC" else "?123", 1.15f) {
            symbolsMode = !symbolsMode
            emojiOpen = false
            renderKeyboard()
        }
        addKey(row, if (isEnglish) "EN" else "RU", 1.05f, longAction = { toggleLanguage() }) {
            toggleLanguage()
        }
        addKey(row, "😊", 1.0f) {
            emojiOpen = !emojiOpen
            symbolsMode = false
            renderKeyboard()
        }
        addKey(row, "Пробел", 3.8f, longAction = { toggleLanguage() }) { commit(" ") }
        addKey(row, "↵", 1.1f) { sendEnter() }
        keyboardRoot.addView(row, rowParams(keyHeight))
    }

    private fun addKey(
        row: LinearLayout,
        label: String,
        weight: Float,
        compact: Boolean = false,
        longAction: (() -> Unit)? = null,
        action: () -> Unit
    ): Button {
        val special = label in listOf("⌫", "⇧", "↑", "↵", "?123", "ABC", "EN", "RU", "📋", "😊", "⌄", "⚙")
        val keyColor = keyBackgroundColor(special)
        val textColor = when {
            darkTheme -> Color.WHITE
            colorTheme != 0 -> if (colorTheme == 1 || colorTheme == 4) Color.WHITE else Color.rgb(25, 31, 42)
            else -> Color.rgb(35, 39, 47)
        }
        val button = Button(this).apply {
            text = if (!isEnglish && label.endsWith("[") && label.length >= 2) {
                SpannableString(label).apply {
                    setSpan(RelativeSizeSpan(0.62f), label.length - 1, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(SuperscriptSpan(), label.length - 1, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            } else label
            textSize = when {
                compact -> 12f
                label == "Пробел" -> (keyTextSize - 4).coerceAtLeast(10).toFloat()
                special -> (keyTextSize + 1).toFloat()
                else -> keyTextSize.toFloat()
            }
            isAllCaps = false
            minWidth = 0
            minHeight = 0
            stateListAnimator = null
            setPadding(0, 0, 0, 0)
            setTextColor(textColor)
            background = GradientDrawable().apply {
                setColor(keyColor)
                val presetRadius = when (keyboardStyle) { 0 -> 11; 1 -> 15; else -> 9 }
                cornerRadius = dp(if (compact) 12 else if (colorTheme == 0) presetRadius else keyRadius).toFloat()
                val stroke = when {
                    keyboardStyle == 1 && colorTheme == 0 ->
                        if (darkTheme) Color.argb(95, 255, 255, 255) else Color.argb(135, 255, 255, 255)
                    darkTheme -> Color.rgb(64, 70, 82)
                    colorTheme != 0 -> Color.rgb(213, 219, 228)
                    keyboardStyle == 0 -> Color.rgb(224, 227, 233)
                    else -> Color.rgb(205, 211, 221)
                }
                setStroke(dp(1), stroke)
            }
            setOnClickListener {
                if (keySound) playSoundEffect(android.view.SoundEffectConstants.CLICK)
                if (keyVibration) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                action()
            }
            if (label == "⌫") {
                val deleteHandler = android.os.Handler(mainLooper)
                var repeatStarted = false
                val repeatDelete = object : Runnable {
                    override fun run() {
                        repeatStarted = true
                        if (keyVibration) performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        action()
                        deleteHandler.postDelayed(this, 55L)
                    }
                }
                setOnTouchListener { view, event ->
                    when (event.actionMasked) {
                        android.view.MotionEvent.ACTION_DOWN -> {
                            repeatStarted = false
                            deleteHandler.postDelayed(repeatDelete, 380L)
                            false
                        }
                        android.view.MotionEvent.ACTION_UP,
                        android.view.MotionEvent.ACTION_CANCEL -> {
                            deleteHandler.removeCallbacks(repeatDelete)
                            if (repeatStarted) true else false
                        }
                        else -> false
                    }
                }
            } else if (longAction != null) {
                setOnLongClickListener {
                    if (keyVibration) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    longAction()
                    true
                }
            }
        }
        row.addView(button, LinearLayout.LayoutParams(0, dp(if (compact) 32 else keyHeight), weight).apply {
            val gap = if (compact) 2 else keySpacing
            setMargins(dp(gap), dp(gap), dp(gap), dp(gap))
        })
        return button
    }

    private fun deletePreviousWord() {
        val before = currentInputConnection?.getTextBeforeCursor(100, 0)?.toString().orEmpty()
        val trimmed = before.dropLastWhile { it.isWhitespace() }
        val wordLength = trimmed.takeLastWhile { it.isLetterOrDigit() || it == '_' }.length
        val deleteCount = if (wordLength > 0) before.length - trimmed.length + wordLength else 1
        currentInputConnection?.deleteSurroundingText(deleteCount.coerceAtLeast(1), 0)
        refreshSuggestionRow()
    }

    private fun keyboardBackgroundColor(): Int = when {
        darkTheme && keyboardStyle == 1 && colorTheme == 0 -> Color.argb(205, 24, 28, 37)
        darkTheme -> Color.rgb(27, 30, 36)
        colorTheme != 0 -> when (colorTheme) {
            1 -> Color.rgb(24, 55, 82)
            2 -> Color.rgb(220, 241, 232)
            3 -> Color.rgb(247, 222, 232)
            else -> Color.rgb(54, 43, 82)
        }
        keyboardStyle == 0 -> Color.rgb(232, 234, 239)
        keyboardStyle == 1 -> Color.argb(190, 220, 226, 237)
        else -> Color.rgb(216, 222, 232)
    }

    private fun keyBackgroundColor(special: Boolean): Int {
        if (darkTheme && keyboardStyle == 1 && colorTheme == 0) {
            return if (special) Color.argb(190, 91, 101, 119)
            else Color.argb(215, 54, 62, 76)
        }
        if (darkTheme) return if (special) Color.rgb(76, 84, 98) else Color.rgb(48, 53, 63)
        if (colorTheme != 0) return when (colorTheme) {
            1 -> if (special) Color.rgb(47, 105, 145) else Color.rgb(37, 77, 111)
            2 -> if (special) Color.rgb(139, 190, 166) else Color.rgb(246, 255, 249)
            3 -> if (special) Color.rgb(220, 145, 177) else Color.rgb(255, 239, 246)
            else -> if (special) Color.rgb(113, 91, 157) else Color.rgb(77, 62, 112)
        }
        return when (keyboardStyle) {
            0 -> if (special) Color.rgb(213, 218, 227) else Color.WHITE
            1 -> if (special) Color.argb(165, 255, 255, 255) else Color.argb(218, 255, 255, 255)
            else -> if (special) Color.rgb(194, 207, 229) else Color.rgb(250, 250, 255)
        }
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
