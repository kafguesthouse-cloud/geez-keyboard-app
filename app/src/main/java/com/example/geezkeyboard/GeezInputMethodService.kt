package com.example.geezkeyboard

import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class GeezInputMethodService : InputMethodService() {

    private val geezOrders: Map<Int, List<String>> = mapOf(
        R.id.key_ha to listOf("ሀ", "ሁ", "ሂ", "ሃ", "ሄ", "ህ", "ሆ"),
        R.id.key_le to listOf("ለ", "ሉ", "ሊ", "ላ", "ሌ", "ል", "ሎ"),
        R.id.key_hha to listOf("ሐ", "ሑ", "ሒ", "ሓ", "ሔ", "ሕ", "ሐ"),
        R.id.key_me to listOf("መ", "ሙ", "ሚ", "ማ", "ሜ", "ም", "ሞ"),
        R.id.key_se to listOf("ሠ", "ሡ", "ሢ", "ሤ", "ሤ", "ሥ", "ሡ"),
        R.id.key_re to listOf("ረ", "ሩ", "ሪ", "ራ", "ሬ", "ር", "ሮ"),
        R.id.key_sa to listOf("ሰ", "ሱ", "ሲ", "ሳ", "ሴ", "ስ", "ሶ"),
        R.id.key_sha to listOf("ሸ", "ሹ", "ሺ", "ሻ", "ሼ", "ሽ", "ሾ")
    )

    private lateinit var vowelButtons: List<Button>

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
                val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(
                    v.paddingLeft,
                    v.paddingTop,
                    v.paddingRight,
                    systemBars.bottom.coerceAtLeast(12)
                )
                insets
            }
        }

        vowelButtons = listOf(
            view.findViewById(R.id.v0),
            view.findViewById(R.id.v1),
            view.findViewById(R.id.v2),
            view.findViewById(R.id.v3),
            view.findViewById(R.id.v4),
            view.findViewById(R.id.v5),
            view.findViewById(R.id.v6)
        )

        geezOrders.forEach { (buttonId, forms) ->
            view.findViewById<Button>(buttonId)?.setOnClickListener {
                showVowelForms(forms)
            }
        }

        view.findViewById<Button>(R.id.key_space)?.setOnClickListener {
            currentInputConnection?.commitText(" ", 1)
            clearVowelForms()
        }

        view.findViewById<Button>(R.id.key_backspace)?.setOnClickListener {
            val ic = currentInputConnection ?: return@setOnClickListener
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.deleteSurroundingText(1, 0)
            }
            clearVowelForms()
        }

        view.findViewById<Button>(R.id.key_enter)?.setOnClickListener {
            val ic = currentInputConnection ?: return@setOnClickListener
            val info = currentInputEditorInfo
            val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: 0
            if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(action)
            } else {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
            clearVowelForms()
        }

        return view
    }

    private fun showVowelForms(forms: List<String>) {
        vowelButtons.forEachIndexed { index, button ->
            val glyph = forms.getOrElse(index) { "" }
            button.text = glyph
            button.setOnClickListener {
                if (glyph.isNotEmpty()) {
                    currentInputConnection?.commitText(glyph, 1)
                }
                clearVowelForms()
            }
        }
    }

    private fun clearVowelForms() {
        vowelButtons.forEach { button ->
            button.text = ""
            button.setOnClickListener(null)
        }
    }
}
