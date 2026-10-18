package org.fossify.notes.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.beGoneIf
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.views.MyTextView
import org.fossify.notes.R
import org.fossify.notes.extensions.parseChecklistItems
import org.fossify.notes.helpers.applyDpadFocusHighlight
import org.fossify.notes.models.Note
import org.fossify.notes.models.NoteType

/** A note in the start screen's list, [preview] is read beforehand (a note linked to a file reads the file). */
data class DpadNoteRow(val note: Note, val preview: String)

private const val PREVIEW_LENGTH = 200

/** The beginning of the text, or for a checklist the done / all count and the tasks still to do. Not for locked notes. */
fun Note.dpadPreview(context: Context): String {
    if (isLocked()) {
        return ""
    }

    val value = getNoteStoredValue(context) ?: return ""
    if (type == NoteType.TYPE_CHECKLIST) {
        val tasks = value.parseChecklistItems() ?: return ""
        if (tasks.isEmpty()) {
            return ""
        }
        val todo = tasks.filter { !it.isDone }.joinToString(", ") { it.title }
        val count = "✓ ${tasks.count { it.isDone }}/${tasks.size}"
        return if (todo.isEmpty()) count else "$count · $todo".take(PREVIEW_LENGTH)
    }

    // lines joined, so two short lines don't leave the second preview line empty; a first line that is the title
    // already (a new note is named after it) isn't repeated
    val lines = value.take(PREVIEW_LENGTH * 2).lines().map { it.trim() }.filter { it.isNotEmpty() }
    return lines.drop(if (lines.firstOrNull() == title) 1 else 0).joinToString(" · ").take(PREVIEW_LENGTH)
}

class DpadNotesAdapter(
    private val onClick: (Note) -> Unit,
    private val onLongClick: (Note) -> Unit
) : ListAdapter<DpadNoteRow, RecyclerView.ViewHolder>(DIFF) {

    override fun getItemViewType(position: Int) = R.layout.item_dpad_note

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_dpad_note, parent, false)
        view.applyDpadFocusHighlight()
        return object : RecyclerView.ViewHolder(view) {}
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val row = getItem(position)
        val view = holder.itemView
        val textColor = view.context.getProperTextColor()
        view.findViewById<MyTextView>(R.id.dpad_note_title).apply {
            text = row.note.title
            setTextColor(textColor)
        }
        view.findViewById<MyTextView>(R.id.dpad_note_preview).apply {
            text = row.preview
            setTextColor(textColor)
            beGoneIf(row.preview.isEmpty())
        }
        view.findViewById<ImageView>(R.id.dpad_note_lock).apply {
            beVisibleIf(row.note.isLocked())
            applyColorFilter(textColor)
        }
        view.setOnClickListener { onClick(row.note) }
        // held OK (or the center key): Android turns it into a long click
        view.setOnLongClickListener {
            onLongClick(row.note)
            true
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<DpadNoteRow>() {
            override fun areItemsTheSame(oldItem: DpadNoteRow, newItem: DpadNoteRow) = oldItem.note.id == newItem.note.id
            override fun areContentsTheSame(oldItem: DpadNoteRow, newItem: DpadNoteRow) = oldItem == newItem
        }
    }
}
