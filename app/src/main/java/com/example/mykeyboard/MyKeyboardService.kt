package com.example.mykeyboard

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.widget.Button

class MyKeyboardService : InputMethodService() {

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)

        val keys = mapOf(
            R.id.key_a to "а",
            R.id.key_b to "б",
            R.id.key_space to " "
        )
        keys.forEach { (id, text) ->
            view.findViewById<Button>(id).setOnClickListener {
                currentInputConnection?.commitText(text, 1)
            }
        }
        view.findViewById<Button>(R.id.key_del).setOnClickListener {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
        view.findViewById<Button>(R.id.key_enter).setOnClickListener {
            currentInputConnection?.sendKeyEvent(
                KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)
            )
            currentInputConnection?.sendKeyEvent(
                KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER)
            )
        }
        return view
    }
} 
