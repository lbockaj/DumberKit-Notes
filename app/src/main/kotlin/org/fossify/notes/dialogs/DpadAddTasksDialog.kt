package org.fossify.notes.dialogs

import android.app.Activity
import android.content.DialogInterface.BUTTON_POSITIVE
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import org.fossify.commons.extensions.getAlertDialogBuilder
import org.fossify.commons.extensions.setupDialogStuff
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.value
import org.fossify.notes.R
import org.fossify.notes.databinding.DialogRenameChecklistItemBinding
import org.fossify.notes.extensions.maybeRequestIncognito

/**
 * "+ Add items" of a checklist, one field: OK in it adds the item and empties the field for the next one; OK on an empty
 * field, the OK button or Back close the dialog (OK button: with the typed item added).
 */
class DpadAddTasksDialog(val activity: Activity, val callback: (title: String) -> Unit) {
    init {
        val binding = DialogRenameChecklistItemBinding.inflate(activity.layoutInflater)
        val field = binding.checklistItemTitle
        field.imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        field.maybeRequestIncognito()

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupDialogStuff(binding.root, this, R.string.dpad_add_items) { alertDialog ->
                    alertDialog.showKeyboard(field)

                    fun addTyped(): Boolean {
                        val title = field.value.trim()
                        if (title.isEmpty()) {
                            return false
                        }
                        callback(title)
                        field.setText("")
                        return true
                    }

                    alertDialog.getButton(BUTTON_POSITIVE).setOnClickListener {
                        addTyped()
                        alertDialog.dismiss()
                    }

                    field.setOnEditorActionListener { _, actionId, _ ->
                        if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_NULL) {
                            if (!addTyped()) {
                                alertDialog.dismiss()
                            }
                            true
                        } else {
                            false
                        }
                    }

                    // the keypad's OK, when the keyboard doesn't turn it into the editor action
                    field.setOnKeyListener { _, keyCode, event ->
                        val isOk = keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_DPAD_CENTER
                        if (isOk && event.action == KeyEvent.ACTION_UP) {
                            if (!addTyped()) {
                                alertDialog.dismiss()
                            }
                        }
                        isOk
                    }
                }
            }
    }
}
