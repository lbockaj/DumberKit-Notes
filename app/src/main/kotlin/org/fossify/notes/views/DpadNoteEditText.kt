package org.fossify.notes.views

import android.content.Context
import android.util.AttributeSet
import android.view.KeyEvent
import org.fossify.commons.views.MyEditText

/**
 * The text of a note. Traditional T9 deletes with Back as long as there's text, so a short Back can't stop typing:
 * holding it does ([onBackHeld]). The key is seen here before the keyboard gets it, the character the keyboard deleted
 * on the first press comes back and the rest of the hold doesn't reach it.
 */
class DpadNoteEditText(context: Context, attrs: AttributeSet) : MyEditText(context, attrs) {
    var onBackHeld: (() -> Unit)? = null

    private var textBeforeBack: String? = null
    private var selectionBeforeBack = 0
    private var isBackHeld = false

    override fun onKeyPreIme(keyCode: Int, event: KeyEvent): Boolean {
        val callback = onBackHeld
        if (keyCode != KeyEvent.KEYCODE_BACK || callback == null) {
            return super.onKeyPreIme(keyCode, event)
        }

        when {
            event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 -> {
                isBackHeld = false
                textBeforeBack = text?.toString()
                selectionBeforeBack = selectionEnd
            }

            event.action == KeyEvent.ACTION_DOWN -> {
                if (!isBackHeld) {
                    isBackHeld = true
                    restoreTextBeforeBack()
                    callback()
                }
                return true
            }

            event.action == KeyEvent.ACTION_UP && isBackHeld -> {
                isBackHeld = false
                return true
            }
        }
        return super.onKeyPreIme(keyCode, event)
    }

    private fun restoreTextBeforeBack() {
        val before = textBeforeBack ?: return
        val editable = text ?: return
        if (editable.toString() != before) {
            editable.replace(0, editable.length, before)
            setSelection(selectionBeforeBack.coerceIn(0, editable.length))
        }
    }
}
