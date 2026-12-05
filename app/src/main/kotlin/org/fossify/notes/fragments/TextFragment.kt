package org.fossify.notes.fragments

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.Selection
import android.text.TextWatcher
import android.text.format.DateFormat
import android.text.style.SuggestionSpan
import android.text.style.UnderlineSpan
import android.text.util.Linkify
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewbinding.ViewBinding
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.FontHelper
import org.fossify.notes.R
import org.fossify.notes.activities.MainActivity
import org.fossify.notes.databinding.FragmentTextBinding
import org.fossify.notes.databinding.NoteViewHorizScrollableBinding
import org.fossify.notes.databinding.NoteViewStaticBinding
import org.fossify.notes.extensions.config
import org.fossify.notes.extensions.enforcePlainText
import org.fossify.notes.extensions.getPercentageFontSize
import org.fossify.notes.extensions.maybeRequestIncognito
import org.fossify.notes.helpers.DpadLists
import org.fossify.notes.helpers.MyMovementMethod
import org.fossify.notes.helpers.NOTE_ID
import org.fossify.notes.helpers.NotesHelper
import org.fossify.notes.models.Note
import org.fossify.notes.models.TextHistory
import org.fossify.notes.models.TextHistoryItem
import org.fossify.notes.views.DpadNoteEditText
import java.io.File
import java.util.Date

// text history handling taken from https://gist.github.com/zeleven/0cfa738c1e8b65b23ff7df1fc30c9f7e
class TextFragment : NoteFragment() {
    private val TEXT = "text"

    private var textHistory = TextHistory()
    private var isUndoOrRedo = false
    private var skipTextUpdating = false
    private var noteId = 0L
    private var touchDownX = 0f
    private var moveXThreshold = 0      // make sure swiping across notes works well, do not swallow the gestures

    private lateinit var binding: FragmentTextBinding
    private lateinit var innerBinding: ViewBinding
    private lateinit var noteEditText: DpadNoteEditText

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentTextBinding.inflate(inflater, container, false)
        noteId = requireArguments().getLong(NOTE_ID, 0L)
        moveXThreshold = resources.getDimension(org.fossify.commons.R.dimen.activity_margin).toInt()
        retainInstance = true

        innerBinding = if (config!!.enableLineWrap) {
            NoteViewStaticBinding.inflate(inflater, binding.notesRelativeLayout, true).apply {
                noteEditText = textNoteView
            }
        } else {
            NoteViewHorizScrollableBinding.inflate(inflater, binding.notesRelativeLayout, true).apply {
                noteEditText = textNoteView
            }
        }

        noteEditText.enforcePlainText()
        // reading until OK is pressed, see startTyping()
        noteEditText.isFocusable = false
        if (config!!.clickableLinks) {
            noteEditText.apply {
                linksClickable = true
                autoLinkMask = Linkify.WEB_URLS or Linkify.EMAIL_ADDRESSES
                movementMethod = MyMovementMethod.getInstance()
            }
        }

        if (innerBinding is NoteViewHorizScrollableBinding) {
            val casted = innerBinding as NoteViewHorizScrollableBinding
            casted.notesHorizontalScrollview.onGlobalLayout {
                casted.textNoteView.minWidth = casted.notesHorizontalScrollview.width
            }
        }

        return binding.root
    }

    override fun onResume() {
        super.onResume()

        NotesHelper(requireActivity()).getNoteWithId(noteId) {
            if (it != null) {
                note = it
                setupFragment()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (config!!.autosaveNotes) {
            saveText(false)
        }

        removeTextWatcher()
    }

    override fun setMenuVisibility(menuVisible: Boolean) {
        super.setMenuVisibility(menuVisible)
        if (!menuVisible && noteId != 0L && config?.autosaveNotes == true) {
            saveText(false)
        }

        if (menuVisible && noteId != 0L) {
            val currentText = getCurrentNoteViewText()
            if (currentText != null) {
                (activity as MainActivity).currentNoteTextChanged(currentText, isUndoAvailable(), isRedoAvailable())
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (note != null) {
            outState.putString(TEXT, getCurrentNoteViewText())
        }
    }

    override fun onViewStateRestored(savedInstanceState: Bundle?) {
        super.onViewStateRestored(savedInstanceState)
        if (savedInstanceState != null && note != null && savedInstanceState.containsKey(TEXT)) {
            skipTextUpdating = true
            val newText = savedInstanceState.getString(TEXT) ?: ""
            innerBinding.root.findViewById<TextView>(R.id.text_note_view).text = newText
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupFragment() {
        val config = config ?: return
        noteEditText.apply {
            typeface = if (config.monospacedFont) Typeface.MONOSPACE else FontHelper.getTypeface(context)

            val fileContents = note!!.getNoteStoredValue(context)
            if (fileContents == null) {
                (activity as MainActivity).deleteNote(false, note!!)
                return
            }

            val adjustedPrimaryColor = context.getProperPrimaryColor()
            setColors(context.getProperTextColor(), adjustedPrimaryColor, context.getProperBackgroundColor())
            setTextSize(TypedValue.COMPLEX_UNIT_PX, context.getPercentageFontSize())
            highlightColor = adjustedPrimaryColor.adjustAlpha(.4f)

            gravity = config.getTextGravity()
            if (text.toString() != fileContents) {
                if (!skipTextUpdating) {
                    removeTextWatcher()
                    setText(fileContents)
                    setTextWatcher()
                }
                skipTextUpdating = false
                setSelection(if (config.placeCursorToEnd) text!!.length else 0)
            }

            maybeRequestIncognito()
        }

        noteEditText.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> touchDownX = event.x
                MotionEvent.ACTION_MOVE -> {
                    val diffX = Math.abs(event.x - touchDownX)
                    if (diffX > moveXThreshold) {
                        binding.root.requestDisallowInterceptTouchEvent(false)
                    }
                }
            }
            false
        }

        if (config.showWordCount) {
            binding.notesCounter.setTextColor(requireContext().getProperTextColor())
            setWordCounter(noteEditText.text.toString())
        }

        checkLockState()
        setTextWatcher()
        applyTypingState()
    }

    // ---- DumberKit: reading and typing ----

    /**
     * A note opens for reading: the text can't take the focus (the phone's keyboard stays off, ↑/↓ scroll the text).
     * OK starts typing at the end of the text, Menu → Done, ↓ at the end or holding Back stops it again and saves.
     */
    var isTyping = false
        private set

    fun startTyping() {
        val note = note
        if (note != null && note.isLocked() && !shouldShowLockedContent) {
            handleUnlocking { startTyping() }
            return
        }

        isTyping = true
        applyTypingState()
    }

    fun stopTyping() {
        isTyping = false
        applyTypingState()
        saveText(false)
    }

    /** The cursor's line of the note being typed gets a bullet or loses it (the bottom bar), typing goes on. */
    fun toggleBullet() = editAtCursor { DpadLists.toggleBullet(it, noteEditText.selectionEnd) }

    /** The cursor's line gets a number or loses it. */
    fun toggleNumber() = editAtCursor { DpadLists.toggleNumber(it, noteEditText.selectionEnd) }

    /** Today's date and the time at the cursor, in the phone's formats. */
    fun insertDateTime() = editAtCursor {
        val now = Date()
        val dateTime = "${DateFormat.getDateFormat(requireContext()).format(now)} ${DateFormat.getTimeFormat(requireContext()).format(now)}"
        val start = minOf(noteEditText.selectionStart, noteEditText.selectionEnd).coerceAtLeast(0)
        val end = maxOf(noteEditText.selectionStart, noteEditText.selectionEnd).coerceAtLeast(0)
        // not stuck to the word before it
        val space = if (start > 0 && !it[start - 1].isWhitespace()) " " else ""
        it.replace(start, end, space + dateTime)
    }

    private fun editAtCursor(edit: (Editable) -> Unit) {
        if (!isTyping) {
            return
        }
        noteEditText.text?.let(edit)
        focusTyping()
    }

    /** The focus back in the text field from the bottom bar, the phone's keyboard takes it again. */
    fun focusTyping() {
        if (!isTyping) {
            return
        }
        noteEditText.requestFocus()
        noteEditText.post {
            if (isTyping && activity?.isDestroyed == false) {
                val inputManager = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                inputManager.showSoftInput(noteEditText, InputMethodManager.SHOW_IMPLICIT)
            }
        }
    }

    /** The cursor is on the last line of the text, ↓ goes to the bottom bar then. */
    fun isCursorOnLastLine(): Boolean {
        val layout = noteEditText.layout ?: return true
        return layout.getLineForOffset(noteEditText.selectionEnd.coerceAtLeast(0)) == layout.lineCount - 1
    }

    /** The focus for the open note: the text field when typing, otherwise the scrolling text (or "Show content"). */
    /** Search in a note being read: the text scrolls to the match (the field itself can't take the focus then). */
    fun scrollToOffset(offset: Int) {
        val layout = noteEditText.layout ?: return
        val line = layout.getLineForOffset(offset.coerceIn(0, noteEditText.length()))
        val top = noteEditText.top + noteEditText.totalPaddingTop + layout.getLineTop(line)
        binding.notesScrollview.smoothScrollTo(0, (top - binding.notesScrollview.height / 3).coerceAtLeast(0))
    }

    override fun focusNote() {
        // the note screens stay laid out (invisible) under the list, they mustn't take its focus
        if (!::binding.isInitialized || !binding.root.isShown) {
            return
        }

        when {
            binding.noteLockedLayout.visibility == View.VISIBLE -> binding.noteLockedShow.requestFocus()
            isTyping -> noteEditText.requestFocus()
            else -> binding.notesScrollview.requestFocus()
        }
    }

    private fun applyTypingState() {
        if (!::binding.isInitialized || !isMenuVisible) {
            return
        }

        val inputManager = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        noteEditText.isFocusable = isTyping
        noteEditText.onBackHeld = if (isTyping) ({ stopTyping() }) else null
        (activity as? MainActivity)?.onTypingChanged(isTyping)
        noteEditText.isFocusableInTouchMode = isTyping
        binding.notesScrollview.isFocusable = !isTyping
        if (isTyping && note != null) {
            noteEditText.requestFocus()
            noteEditText.setSelection(noteEditText.text?.length ?: 0)
            // the keyboard (e.g. Traditional T9) connects once the field has the window's focus
            noteEditText.post {
                if (isTyping && activity?.isDestroyed == false) {
                    inputManager.showSoftInput(noteEditText, InputMethodManager.SHOW_IMPLICIT)
                }
            }
        } else if (!isTyping) {
            inputManager.hideSoftInputFromWindow(noteEditText.windowToken, 0)
            // the keyboard's spell check and composing underlines don't belong to the text being read
            noteEditText.text?.let { text ->
                text.getSpans(0, text.length, SuggestionSpan::class.java).forEach { text.removeSpan(it) }
                BaseInputConnection.removeComposingSpans(text)
            }
            focusNote()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupKeyboardListener()
    }

    private fun setupKeyboardListener() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            if (insets.isVisible(WindowInsetsCompat.Type.ime())) {
                noteEditText.post {
                    noteEditText.bringPointIntoView(noteEditText.selectionEnd)
                }
            }
            insets
        }
    }

    fun setTextWatcher() {
        noteEditText.apply {
            removeTextChangedListener(textWatcher)
            addTextChangedListener(textWatcher)
        }
    }

    fun removeTextWatcher() = noteEditText.removeTextChangedListener(textWatcher)

    override fun checkLockState() {
        if (note == null) {
            return
        }

        binding.apply {
            notesCounter.beVisibleIf((!note!!.isLocked() || shouldShowLockedContent) && config!!.showWordCount)
            notesScrollview.beVisibleIf(!note!!.isLocked() || shouldShowLockedContent)
            setupLockedViews(this.toCommonBinding(), note!!)
        }
        // after unlocking the text takes the focus from "Show content"
        if (isMenuVisible) {
            focusNote()
        }
    }

    fun getNotesView() = noteEditText

    fun saveText(force: Boolean, callback: ((note: Note) -> Unit)? = null) {
        if (note == null) {
            return
        }

        if (note!!.path.isNotEmpty() && !note!!.path.startsWith("content://") && !File(note!!.path).exists()) {
            return
        }

        if (context == null || activity == null) {
            return
        }

        val newText = getCurrentNoteViewText()
        val oldText = note!!.getNoteStoredValue(requireContext())
        if (newText != null && (newText != oldText || force)) {
            note!!.value = newText
            saveNoteValue(note!!, newText, callback)
        }
    }

    fun hasUnsavedChanges() = note != null && getCurrentNoteViewText() != note!!.getNoteStoredValue(requireContext())

    fun focusEditText() {
        noteEditText.requestFocus()
    }

    fun getCurrentNoteViewText() = noteEditText.text?.toString()

    private fun setWordCounter(text: String) {
        val words = text.replace("\n", " ").split(" ")
        binding.notesCounter.text = words.count { it.isNotEmpty() }.toString()
    }

    fun undo() {
        val edit = textHistory.getPrevious() ?: return

        val text = noteEditText.editableText
        val start = edit.start
        val end = start + if (edit.after != null) edit.after.length else 0

        isUndoOrRedo = true
        try {
            text.replace(start, end, edit.before)
        } catch (e: Exception) {
            activity?.showErrorToast(e)
            return
        }

        isUndoOrRedo = false

        for (span in text.getSpans(0, text.length, UnderlineSpan::class.java)) {
            text.removeSpan(span)
        }

        Selection.setSelection(
            text, if (edit.before == null) {
                start
            } else {
                start + edit.before.length
            }
        )
    }

    fun redo() {
        val edit = textHistory.getNext() ?: return

        val text = noteEditText.editableText
        val start = edit.start
        val end = start + if (edit.before != null) edit.before.length else 0

        isUndoOrRedo = true
        text.replace(start, end, edit.after)
        isUndoOrRedo = false

        for (o in text.getSpans(0, text.length, UnderlineSpan::class.java)) {
            text.removeSpan(o)
        }

        Selection.setSelection(
            text, if (edit.after == null) {
                start
            } else {
                start + edit.after.length
            }
        )
    }

    fun isUndoAvailable() = textHistory.position > 0

    fun isRedoAvailable() = textHistory.position < textHistory.history.size

    private var textWatcher: TextWatcher = object : TextWatcher {
        private var beforeChange: CharSequence? = null
        private var afterChange: CharSequence? = null
        // a new line typed in a list, it's continued once the change is done (DpadLists)
        private var newlineAt = -1
        private var isListEdit = false

        override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
            if (!isUndoOrRedo) {
                beforeChange = s.subSequence(start, start + count)
            }
        }

        override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
            if (!isUndoOrRedo) {
                afterChange = s.subSequence(start, start + count)
                textHistory.add(TextHistoryItem(start, beforeChange!!, afterChange!!))
            }
            if (isTyping && !isUndoOrRedo && !isListEdit && before == 0 && count == 1 && s[start] == '\n') {
                newlineAt = start
            }
        }

        override fun afterTextChanged(editable: Editable) {
            if (newlineAt != -1) {
                val position = newlineAt
                newlineAt = -1
                isListEdit = true
                DpadLists.continueList(editable, position)
                isListEdit = false
            }

            val text = editable.toString()
            setWordCounter(text)
            (activity as MainActivity).currentNoteTextChanged(text, isUndoAvailable(), isRedoAvailable())
        }
    }

    private fun FragmentTextBinding.toCommonBinding(): CommonNoteBinding = this.let {
        object : CommonNoteBinding {
            override val root: View = it.root
            override val noteLockedLayout: View = it.noteLockedLayout
            override val noteLockedImage: ImageView = it.noteLockedImage
            override val noteLockedLabel: TextView = it.noteLockedLabel
            override val noteLockedShow: TextView = it.noteLockedShow
        }
    }
}
