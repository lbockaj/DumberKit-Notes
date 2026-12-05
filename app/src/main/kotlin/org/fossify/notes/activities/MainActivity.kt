package org.fossify.notes.activities

import android.accounts.NetworkErrorException
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
import android.content.Intent.FLAG_ACTIVITY_NEW_TASK
import android.content.Intent.FLAG_ACTIVITY_NO_HISTORY
import android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
import android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.method.ArrowKeyMovementMethod
import android.text.method.LinkMovementMethod
import android.view.ActionMode
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.view.MenuItem
import android.view.inputmethod.EditorInfo
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.net.toUri
import androidx.core.view.doOnNextLayout
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager.widget.ViewPager
import org.fossify.commons.dialogs.ConfirmationAdvancedDialog
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.FilePickerDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.dialogs.SecurityDialog
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.adjustAlpha
import org.fossify.commons.extensions.appLockManager
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.clearBackgroundSpans
import org.fossify.commons.extensions.convertToBitmap
import org.fossify.commons.extensions.deleteFile
import org.fossify.commons.extensions.fadeIn
import org.fossify.commons.extensions.fadeOut
import org.fossify.commons.extensions.getContrastColor
import org.fossify.commons.extensions.getDocumentFile
import org.fossify.commons.extensions.getFilenameFromContentUri
import org.fossify.commons.extensions.getFilenameFromPath
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperStatusBarColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.isAutoTheme
import org.fossify.commons.extensions.isSystemInDarkMode
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.extensions.setSystemBarsAppearance
import org.fossify.commons.extensions.getRealPathFromURI
import org.fossify.commons.extensions.handleDeletePasswordProtection
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.highlightText
import org.fossify.commons.extensions.isMediaFile
import org.fossify.commons.extensions.launchMoreAppsFromUsIntent
import org.fossify.commons.extensions.needsStupidWritePermissions
import org.fossify.commons.extensions.onPageChangeListener
import org.fossify.commons.extensions.onTextChangeListener
import org.fossify.commons.extensions.performSecurityCheck
import org.fossify.commons.extensions.searchMatches
import org.fossify.commons.extensions.shortcutManager
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.showKeyboard
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.value
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.PERMISSION_READ_STORAGE
import org.fossify.commons.helpers.PERMISSION_WRITE_STORAGE
import org.fossify.commons.helpers.PROTECTION_NONE
import org.fossify.commons.helpers.REAL_FILE_PATH
import org.fossify.commons.helpers.SHOW_ALL_TABS
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.models.FileDirItem
import org.fossify.commons.models.RadioItem
import org.fossify.commons.views.MyEditText
import org.fossify.notes.BuildConfig
import org.fossify.notes.R
import org.fossify.notes.adapters.DpadAddRowAdapter
import org.fossify.notes.adapters.DpadNoteRow
import org.fossify.notes.adapters.DpadNotesAdapter
import org.fossify.notes.adapters.NotesPagerAdapter
import org.fossify.notes.adapters.dpadPreview
import org.fossify.notes.databases.NotesDatabase
import org.fossify.notes.databinding.ActivityMainBinding
import org.fossify.notes.dialogs.DPAD_OTHER_LETTER
import org.fossify.notes.dialogs.DeleteNoteDialog
import org.fossify.notes.dialogs.DpadLetterDialog
import org.fossify.notes.dialogs.ExportFileDialog
import org.fossify.notes.dialogs.ImportFolderDialog
import org.fossify.notes.dialogs.NewNoteDialog
import org.fossify.notes.dialogs.OpenFileDialog
import org.fossify.notes.dialogs.RenameNoteDialog
import org.fossify.notes.dialogs.SortChecklistDialog
import org.fossify.notes.extensions.checklistToPlainText
import org.fossify.notes.extensions.config
import org.fossify.notes.extensions.notesDB
import org.fossify.notes.extensions.parseChecklistItems
import org.fossify.notes.extensions.safeSetSelection
import org.fossify.notes.fragments.TasksFragment
import org.fossify.notes.fragments.TextFragment
import org.fossify.notes.helpers.MIME_TEXT_PLAIN
import org.fossify.notes.helpers.MyMovementMethod
import org.fossify.notes.helpers.NEW_CHECKLIST
import org.fossify.notes.helpers.NEW_TEXT_NOTE
import org.fossify.notes.helpers.DpadLists
import org.fossify.notes.helpers.NotesHelper
import org.fossify.notes.helpers.OPEN_NOTE_ID
import org.fossify.notes.helpers.SHORTCUT_NEW_CHECKLIST
import org.fossify.notes.helpers.SHORTCUT_NEW_TEXT_NOTE
import org.fossify.notes.helpers.applyDpadButtonFocusHighlight
import org.fossify.notes.helpers.dpadPopupMenu
import org.fossify.notes.helpers.focusItem
import org.fossify.notes.helpers.focusedAdapterPosition
import org.fossify.notes.models.Note
import org.fossify.notes.models.NoteType
import java.io.File
import java.nio.charset.Charset

// the automatic title of a new note: its first line, at most this long
private const val AUTO_TITLE_LENGTH = 40

class MainActivity : SimpleActivity() {
    private val EXPORT_FILE_SYNC = 1
    private val EXPORT_FILE_NO_SYNC = 2

    private val IMPORT_FILE_SYNC = 1
    private val IMPORT_FILE_NO_SYNC = 2

    private val PICK_OPEN_FILE_INTENT = 1
    private val PICK_EXPORT_FILE_INTENT = 2

    private lateinit var mCurrentNote: Note
    private var mNotes = listOf<Note>()
    private var mAdapter: NotesPagerAdapter? = null
    private var noteViewWithTextSelected: MyEditText? = null
    private var saveNoteButton: MenuItem? = null

    private var wasInit = false
    private var storedEnableLineWrap = true
    private var showSaveButton = false
    private var showUndoButton = false
    private var showRedoButton = false
    private var searchIndex = 0
    private var searchMatches = emptyList<Int>()
    private var isSearchActive = false
    private var wasNoteTextEmpty: Boolean = false

    private lateinit var searchQueryET: MyEditText
    private lateinit var searchPrevBtn: ImageView
    private lateinit var searchNextBtn: ImageView
    private lateinit var searchClearBtn: ImageView

    private val binding by viewBinding(ActivityMainBinding::inflate)

    // DumberKit: the start screen is a list of the notes, a note opens over it (see "note list" below)
    private val isNoteOpen get() = binding.mainLinearLayout.visibility == View.VISIBLE
    private val isListSearchOpen get() = binding.dpadSearchBar.visibility == View.VISIBLE
    private val toolbarButtons get() = listOf(binding.dpadLetters, binding.dpadSearch, binding.dpadMore)
    private val notesListAdapter by lazy { DpadNotesAdapter(onClick = { openNote(it) }, onLongClick = { showNoteActions(it) }) }
    private val addRowAdapter by lazy { DpadAddRowAdapter(getString(R.string.dpad_new_note)) { showNewNoteTypes() } }
    private var allNoteRows = listOf<DpadNoteRow>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        useAutoThemeColors()
        setContentView(binding.root)
        appLaunched(BuildConfig.APPLICATION_ID)
        setupOptionsMenu()
        refreshMenuItems()

        setupEdgeToEdge(
            padTopSystem = listOf(binding.mainTopBar),
            // the open note together with its bottom bar, the bar stays above the keyboard's strip
            padBottomImeAndSystem = listOf(binding.mainLinearLayout, binding.dpadNotesList)
        )
        setupDpadToolbar()
        setupTypingBar()
        binding.dpadNotesList.adapter = ConcatAdapter(addRowAdapter, notesListAdapter)
        keepFocusInList()
        focusListAtStart()
        searchQueryET = findViewById(org.fossify.commons.R.id.search_query)
        searchPrevBtn = findViewById(org.fossify.commons.R.id.search_previous)
        searchNextBtn = findViewById(org.fossify.commons.R.id.search_next)
        searchClearBtn = findViewById(org.fossify.commons.R.id.search_clear)

        val noteToOpen = intent.getLongExtra(OPEN_NOTE_ID, -1L)
        initViewPager(noteToOpen)
        // a widget or a home screen shortcut opens its note right away, Back then shows the list
        if (noteToOpen != -1L) {
            openNoteWithId(noteToOpen)
        }
        (binding.pagerTabStrip.layoutParams as ViewPager.LayoutParams).isDecor = true

        checkIntents(intent)

        storeStateVariables()

        wasInit = true

        checkAppOnSDCard()
        setupSearchButtons()
    }

    override fun onResume() {
        super.onResume()
        if (storedEnableLineWrap != config.enableLineWrap) {
            initViewPager()
        }

        NotesHelper(this).getNotes { latestNotes ->
            if (mNotes.size != latestNotes.size) {
                initViewPager()
            }
        }

        refreshMenuItems()
        updateTextColors(binding.viewPager)
        updateDpadColors()
        refreshNoteList()

        checkShortcuts()

        binding.searchWrapper.setBackgroundColor(getProperStatusBarColor())
        val contrastColor = getProperPrimaryColor().getContrastColor()
        arrayListOf(searchPrevBtn, searchNextBtn, searchClearBtn).forEach {
            it.applyColorFilter(contrastColor)
        }
    }

    override fun onPause() {
        super.onPause()
        storeStateVariables()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            NotesDatabase.destroyInstance()
        }
    }

    private fun refreshMenuItems() {
        if (isNoteOpen && ::mCurrentNote.isInitialized) {
            binding.dpadTitle.text = mCurrentNote.title
        }
        val isTextNote = ::mCurrentNote.isInitialized && mCurrentNote.type == NoteType.TYPE_TEXT
        val isCurrentItemChecklist = isCurrentItemChecklist()

        binding.mainToolbar.menu.apply {
            findItem(R.id.undo).apply {
                isVisible = showUndoButton && isTextNote
                icon?.alpha = if (isEnabled) 255 else 127
            }

            findItem(R.id.redo).apply {
                isVisible = showRedoButton && isTextNote
                icon?.alpha = if (isEnabled) 255 else 127
            }

            // any note can be renamed and deleted, also the last one: the list can be empty
            findItem(R.id.rename_note).isVisible = mNotes.isNotEmpty()
            findItem(R.id.open_search).isVisible = !isCurrentItemChecklist
            findItem(R.id.remove_done_items).isVisible = isCurrentItemChecklist
            findItem(R.id.uncheck_all_items).isVisible = isCurrentItemChecklist
            findItem(R.id.sort_checklist).isVisible = isCurrentItemChecklist
            findItem(R.id.import_folder).isVisible = !isQPlus()
            findItem(R.id.lock_note).isVisible =
                mNotes.isNotEmpty() && (::mCurrentNote.isInitialized && !mCurrentNote.isLocked())
            findItem(R.id.unlock_note).isVisible =
                mNotes.isNotEmpty() && (::mCurrentNote.isInitialized && mCurrentNote.isLocked())
            findItem(R.id.more_apps_from_us).isVisible =
                resources.getBoolean(org.fossify.commons.R.bool.is_google_play_build)
            findItem(R.id.delete_note).isVisible = mNotes.isNotEmpty()

            saveNoteButton = findItem(R.id.save_note)
            saveNoteButton!!.isVisible =
                !config.autosaveNotes && showSaveButton && (::mCurrentNote.isInitialized && mCurrentNote.type == NoteType.TYPE_TEXT)
        }
    }

    private fun setupOptionsMenu() {
        binding.mainToolbar.setOnMenuItemClickListener { menuItem -> onNoteMenuItem(menuItem.itemId) }
    }

    /** An item of the note's menu (Menu key, held OK on a note in the list) or of the list's own menu. */
    private fun onNoteMenuItem(itemId: Int): Boolean {
            if (config.autosaveNotes && itemId != R.id.undo && itemId != R.id.redo) {
                saveCurrentNote(false) {
                    mCurrentNote = it
                }
            }

            val fragment = getCurrentFragment()
            when (itemId) {
                R.id.dpad_done -> stopTyping()
                R.id.dpad_new_note -> showNewNoteTypes()
                R.id.open_search -> fragment?.handleUnlocking { openSearch() }
                R.id.save_note -> fragment?.handleUnlocking { saveNote() }
                R.id.undo -> undo()
                R.id.redo -> redo()
                R.id.rename_note -> fragment?.handleUnlocking { displayRenameDialog() }
                R.id.share -> fragment?.handleUnlocking { shareText() }
                R.id.cab_create_shortcut -> createShortcut()
                R.id.lock_note -> lockNote()
                R.id.unlock_note -> unlockNote()
                R.id.open_file -> tryOpenFile()
                R.id.import_folder -> openFolder()
                R.id.export_as_file -> fragment?.handleUnlocking { tryExportAsFile() }
                R.id.print -> fragment?.handleUnlocking { printText() }
                R.id.delete_note -> fragment?.handleUnlocking { displayDeleteNotePrompt() }
                R.id.more_apps_from_us -> launchMoreAppsFromUsIntent()
                R.id.settings -> launchSettings()
                R.id.about -> launchAbout()
                R.id.remove_done_items -> fragment?.handleUnlocking { removeDoneItems() }
                R.id.uncheck_all_items -> fragment?.handleUnlocking { uncheckAllItems() }
                R.id.sort_checklist -> fragment?.handleUnlocking { displaySortChecklistDialog() }
                else -> return false
            }
            return true
    }

    // https://code.google.com/p/android/issues/detail?id=191430 quickfix
    override fun onActionModeStarted(mode: ActionMode?) {
        super.onActionModeStarted(mode)
        if (wasInit) {
            currentNotesView()?.apply {
                if (config.clickableLinks || movementMethod is LinkMovementMethod || movementMethod is MyMovementMethod) {
                    movementMethod = ArrowKeyMovementMethod.getInstance()
                    noteViewWithTextSelected = this
                }
            }
        }
    }

    override fun onActionModeFinished(mode: ActionMode?) {
        super.onActionModeFinished(mode)
        if (config.clickableLinks) {
            noteViewWithTextSelected?.movementMethod = MyMovementMethod.getInstance()
        }
    }

    override fun onBackPressedCompat(): Boolean {
        if (isNoteOpen) {
            if (isSearchActive) {
                closeSearch()
            } else {
                closeNote()
            }
            return true
        }

        if (isListSearchOpen) {
            closeListSearch()
            return true
        }

        // anywhere else than on the first note (under "+ New note"), Back first jumps there, only then it leaves the app
        val list = binding.dpadNotesList
        val first = if (notesListAdapter.itemCount > 0) 1 else 0
        if (list.focusedAdapterPosition() != first) {
            focusRowAt(list, first)
            return true
        }

        return if (!config.autosaveNotes && mAdapter?.anyHasUnsavedChanges() == true) {
            ConfirmationAdvancedDialog(
                activity = this,
                message = "",
                messageId = R.string.unsaved_changes_warning,
                positive = org.fossify.commons.R.string.save,
                negative = org.fossify.commons.R.string.discard
            ) {
                if (it) {
                    mAdapter?.saveAllFragmentTexts()
                }
                appLockManager.lock()
                performDefaultBack()
            }
            true
        } else if (isSearchActive) {
            closeSearch()
            true
        } else {
            appLockManager.lock()
            false
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val wantedNoteId = intent.getLongExtra(OPEN_NOTE_ID, -1L)
        binding.viewPager.currentItem = getWantedNoteIndex(wantedNoteId)
        // a widget or shortcut of a note: that note opens, whatever was on the screen
        if (wantedNoteId != -1L) {
            mNotes.firstOrNull { it.id == wantedNoteId }?.let { showNote(it, false) }
        }
        checkIntents(intent)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (resultCode != RESULT_OK || resultData?.data == null) return

        val dataUri = resultData.data!!
        when (requestCode) {
            PICK_OPEN_FILE_INTENT -> importUri(dataUri)
            PICK_EXPORT_FILE_INTENT -> if (mNotes.isNotEmpty()) {
                applicationContext.contentResolver.takePersistableUriPermission(
                    dataUri, FLAG_GRANT_READ_URI_PERMISSION or FLAG_GRANT_WRITE_URI_PERMISSION
                )
                showExportFilePickUpdateDialog(resultData.dataString!!, getCurrentNoteValue())
            }
        }
    }

    private fun isCurrentItemChecklist(): Boolean {
        return if (::mCurrentNote.isInitialized) {
            mCurrentNote.type == NoteType.TYPE_CHECKLIST
        } else {
            false
        }
    }

    @SuppressLint("NewApi")
    private fun checkShortcuts() {
        val appIconColor = config.appIconColor
        if (config.lastHandledShortcutColor != appIconColor) {
            val newTextNote = getNewTextNoteShortcut(appIconColor)
            val newChecklist = getNewChecklistShortcut(appIconColor)

            try {
                shortcutManager.dynamicShortcuts = listOf(newTextNote, newChecklist)
                config.lastHandledShortcutColor = appIconColor
            } catch (_: Exception) {
            }
        }
    }

    @SuppressLint("NewApi")
    private fun getNewTextNoteShortcut(appIconColor: Int): ShortcutInfo {
        val shortLabel = getString(R.string.text_note)
        val longLabel = getString(R.string.new_text_note)
        val drawable = AppCompatResources.getDrawable(
            this, org.fossify.commons.R.drawable.shortcut_plus
        )

        (drawable as LayerDrawable).findDrawableByLayerId(R.id.shortcut_plus_background)
            .applyColorFilter(appIconColor)
        val bmp = drawable.convertToBitmap()

        val intent = Intent(this, MainActivity::class.java)
        intent.action = Intent.ACTION_VIEW
        intent.putExtra(NEW_TEXT_NOTE, true)
        return ShortcutInfo.Builder(this, SHORTCUT_NEW_TEXT_NOTE)
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(Icon.createWithBitmap(bmp))
            .setIntent(intent)
            .build()
    }

    @SuppressLint("NewApi")
    private fun getNewChecklistShortcut(appIconColor: Int): ShortcutInfo {
        val shortLabel = getString(R.string.checklist)
        val longLabel = getString(R.string.new_checklist)
        val drawable = AppCompatResources.getDrawable(this, R.drawable.shortcut_check)
        (drawable as LayerDrawable).findDrawableByLayerId(R.id.shortcut_plus_background)
            .applyColorFilter(appIconColor)
        val bmp = drawable.convertToBitmap()

        val intent = Intent(this, MainActivity::class.java)
        intent.action = Intent.ACTION_VIEW
        intent.putExtra(NEW_CHECKLIST, true)
        return ShortcutInfo.Builder(this, SHORTCUT_NEW_CHECKLIST)
            .setShortLabel(shortLabel)
            .setLongLabel(longLabel)
            .setIcon(Icon.createWithBitmap(bmp))
            .setIntent(intent)
            .build()
    }

    private fun checkIntents(intent: Intent) {
        intent.apply {
            if (action == Intent.ACTION_SEND && type == MIME_TEXT_PLAIN) {
                getStringExtra(Intent.EXTRA_TEXT)?.let {
                    handleTextIntent(it)
                    intent.removeExtra(Intent.EXTRA_TEXT)
                }
            }

            if (action == Intent.ACTION_VIEW) {
                val realPath = intent.getStringExtra(REAL_FILE_PATH)
                val isFromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
                if (!isFromHistory) {
                    if (realPath != null && hasPermission(PERMISSION_READ_STORAGE)) {
                        val file = File(realPath)
                        handleUri(Uri.fromFile(file))
                    } else if (intent.getBooleanExtra(NEW_TEXT_NOTE, false)) {
                        // like "+ New note": named after its first line later
                        createNote(NoteType.TYPE_TEXT)
                    } else if (intent.getBooleanExtra(NEW_CHECKLIST, false)) {
                        createNote(NoteType.TYPE_CHECKLIST)
                    } else {
                        handleUri(data!!)
                    }
                }
                intent.removeCategory(Intent.CATEGORY_DEFAULT)
                intent.action = null
                intent.removeExtra(NEW_CHECKLIST)
                intent.removeExtra(NEW_TEXT_NOTE)
            }
        }
    }

    private fun storeStateVariables() {
        config.apply {
            storedEnableLineWrap = enableLineWrap
        }
    }

    private fun handleTextIntent(text: String) {
        NotesHelper(this).getNotes {
            val notes = it
            val list = arrayListOf<RadioItem>().apply {
                add(RadioItem(0, getString(R.string.create_new_note)))
                notes.forEachIndexed { index, note ->
                    add(RadioItem(index + 1, note.title))
                }
            }

            RadioGroupDialog(this, list, -1, R.string.add_to_note) {
                if (it as Int == 0) {
                    displayNewNoteDialog(text)
                } else {
                    updateSelectedNote(notes[it - 1].id!!)
                    addTextToCurrentNote(if (mCurrentNote.value.isEmpty()) text else "\n$text")
                }
            }
        }
    }

    private fun handleUri(uri: Uri) {
        NotesHelper(this).getNoteIdWithPath(uri.path!!) {
            if (it != null && it > 0L) {
                updateSelectedNote(it)
                return@getNoteIdWithPath
            }

            NotesHelper(this).getNotes {
                mNotes = it
                importUri(uri)
            }
        }
    }

    private fun initViewPager(wantedNoteId: Long? = null) {
        NotesHelper(this).getNotes { notes ->
            if (isFinishing || isDestroyed) {
                return@getNotes
            }

            notes.filter { it.shouldBeUnlocked(this) }
                .forEach(::removeProtection)

            mNotes = notes
            mAdapter = NotesPagerAdapter(supportFragmentManager, mNotes, this)
            if (notes.isEmpty()) {
                // no notes (the last one was deleted): only the list with "+ New note"
                binding.viewPager.adapter = mAdapter
                refreshMenuItems()
                refreshNoteList()
                if (isNoteOpen) {
                    showList()
                }
                return@getNotes
            }

            mCurrentNote = mNotes[0]
            wasNoteTextEmpty = mCurrentNote.value.isEmpty()
            binding.viewPager.apply {
                adapter = mAdapter
                currentItem = getWantedNoteIndex(wantedNoteId)
                config.currentNoteId = mCurrentNote.id!!

                onPageChangeListener {
                    mCurrentNote = mNotes[it]
                    config.currentNoteId = mCurrentNote.id!!
                    refreshMenuItems()
                }
            }

            refreshMenuItems()
            refreshNoteList()
            val pending = pendingOpenNote
            if (pending != null) {
                pendingOpenNote = null
                mNotes.firstOrNull { it.id == pending.first }?.let { showNote(it, pending.second) }
            } else if (isNoteOpen) {
                // new note screens (after renaming…): the focus into the open note again
                focusOpenNote(false)
            }
        }
    }

    private fun setupSearchButtons() {
        searchQueryET.onTextChangeListener {
            searchTextChanged(it)
        }

        searchPrevBtn.setOnClickListener {
            goToPrevSearchResult()
        }

        searchNextBtn.setOnClickListener {
            goToNextSearchResult()
        }

        searchClearBtn.setOnClickListener {
            closeSearch()
        }

        binding.viewPager.onPageChangeListener {
            searchIndex = 0
            searchMatches = emptyList()

            currentTextFragment?.removeTextWatcher()
            currentNotesView()?.let { noteView ->
                noteView.text!!.clearBackgroundSpans()
            }

            // Commons' hideKeyboard() in there would take the focus away from the note being opened
            if (isSearchActive) {
                closeSearch()
            }
            currentTextFragment?.setTextWatcher()
        }

        searchQueryET.setOnEditorActionListener(TextView.OnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchNextBtn.performClick()
                return@OnEditorActionListener true
            }

            false
        })
    }

    private fun searchTextChanged(text: String) {
        currentNotesView()?.let { noteView ->
            currentTextFragment?.removeTextWatcher()
            noteView.text!!.clearBackgroundSpans()

            if (text.isNotBlank() && text.length > 1) {
                searchMatches = noteView.value.searchMatches(text)
                noteView.highlightText(text, getProperPrimaryColor())
            }

            currentTextFragment?.setTextWatcher()

            if (searchMatches.isNotEmpty()) {
                showSearchMatch(noteView)
            }

            searchQueryET.postDelayed({
                searchQueryET.requestFocus()
            }, 50)
        }
    }

    private fun goToPrevSearchResult() {
        currentNotesView()?.let { noteView ->
            if (searchIndex > 0) {
                searchIndex--
            } else {
                searchIndex = searchMatches.lastIndex
            }

            selectSearchMatch(noteView)
        }
    }

    private fun goToNextSearchResult() {
        currentNotesView()?.let { noteView ->
            if (searchIndex < searchMatches.lastIndex) {
                searchIndex++
            } else {
                searchIndex = 0
            }

            selectSearchMatch(noteView)
        }
    }

    private fun getCurrentFragment() = mAdapter?.getFragment(binding.viewPager.currentItem)

    private val currentTextFragment: TextFragment? get() = mAdapter?.textFragment(binding.viewPager.currentItem)

    private fun selectSearchMatch(editText: MyEditText) {
        if (searchMatches.isNotEmpty()) {
            showSearchMatch(editText)
            // the search field keeps the focus, OK in it goes to the next match
            searchQueryET.requestFocus()
        } else {
            hideKeyboardKeepingFocus()
        }
    }

    private fun openSearch() {
        isSearchActive = true
        binding.searchWrapper.fadeIn()
        showKeyboard(searchQueryET)

        currentNotesView()?.let { noteView ->
            noteView.requestFocus()
            noteView.safeSetSelection(0)
        }

        searchQueryET.postDelayed({
            searchQueryET.requestFocus()
        }, 250)
    }

    private fun closeSearch() {
        searchQueryET.text?.clear()
        isSearchActive = false
        binding.searchWrapper.fadeOut()
        hideKeyboardKeepingFocus()
        // the focus back into the note from the search field
        if (isNoteOpen) {
            getCurrentFragment()?.focusNote()
        }
    }

    /** While typing the cursor goes to the match; while reading the text scrolls to it. */
    private fun showSearchMatch(noteView: MyEditText) {
        val offset = searchMatches.getOrNull(searchIndex) ?: 0
        val textFragment = currentTextFragment
        if (textFragment?.isTyping == true) {
            noteView.requestFocus()
            noteView.safeSetSelection(offset)
        } else {
            textFragment?.scrollToOffset(offset)
        }
    }

    private fun getWantedNoteIndex(wantedNoteId: Long?): Int {
        intent.removeExtra(OPEN_NOTE_ID)
        val noteIdToOpen =
            if (wantedNoteId == null || wantedNoteId == -1L) config.currentNoteId else wantedNoteId
        return getNoteIndexWithId(noteIdToOpen)
    }

    private fun currentNotesView(): MyEditText? {
        return mAdapter?.getCurrentNotesView(binding.viewPager.currentItem)
    }

    private fun displayRenameDialog() {
        RenameNoteDialog(this, mCurrentNote, getCurrentNoteText()) {
            // a title given by hand stays
            config.dpadAutoTitleIds -= it.id.toString()
            mCurrentNote = it
            initViewPager(mCurrentNote.id)
        }
    }

    private fun updateSelectedNote(id: Long) {
        config.currentNoteId = id
        if (mNotes.isEmpty()) {
            NotesHelper(this).getNotes {
                mNotes = it
                updateSelectedNote(id)
            }
        } else {
            val index = getNoteIndexWithId(id)
            binding.viewPager.currentItem = index
            mCurrentNote = mNotes[index]
        }
    }

    private fun displayNewNoteDialog(
        value: String = "",
        title: String? = null,
        path: String = "",
        setChecklistAsDefault: Boolean = false,
    ) {
        NewNoteDialog(this, title, setChecklistAsDefault) {
            it.value = value
            it.path = path
            addNewNote(it)
        }
    }

    private fun addNewNote(note: Note) {
        NotesHelper(this).insertOrUpdateNote(note) {
            val newNoteId = it
            showSaveButton = false
            showUndoButton = false
            showRedoButton = false
            initViewPager(newNoteId)
            // a new note opens ready for typing (a checklist: on its "+" row)
            openNoteWithId(newNoteId, startTyping = true)
        }
    }

    private fun launchSettings() {
        hideKeyboard()
        startActivity(Intent(applicationContext, SettingsActivity::class.java))
    }

    private fun launchAbout() {
        hideKeyboardKeepingFocus()
        startActivity(Intent(applicationContext, DpadAboutActivity::class.java))
    }

    private fun tryOpenFile() {
        hideKeyboard()
        if (hasPermission(PERMISSION_READ_STORAGE)) {
            openFile()
        } else {
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"

                try {
                    val mimetypes = arrayOf("text/*", "application/json")
                    putExtra(Intent.EXTRA_MIME_TYPES, mimetypes)
                    startActivityForResult(this, PICK_OPEN_FILE_INTENT)
                } catch (e: ActivityNotFoundException) {
                    toast(org.fossify.commons.R.string.system_service_disabled, Toast.LENGTH_LONG)
                } catch (e: Exception) {
                    showErrorToast(e)
                }
            }
        }
    }

    private fun openFile() {
        FilePickerDialog(this, canAddShowHiddenButton = true) {
            checkFile(it, true) {
                ensureBackgroundThread {
                    val fileText = it.readText().trim()
                    val checklistItems = fileText.parseChecklistItems()
                    if (checklistItems != null) {
                        val title = it.absolutePath.getFilenameFromPath().substringBeforeLast('.')
                        val note = Note(
                            id = null,
                            title = title,
                            value = fileText,
                            type = NoteType.TYPE_CHECKLIST,
                            path = "",
                            protectionType = PROTECTION_NONE,
                            protectionHash = ""
                        )
                        runOnUiThread {
                            OpenFileDialog(this, it.path) {
                                displayNewNoteDialog(
                                    note.value,
                                    title = it.title,
                                    it.path,
                                    setChecklistAsDefault = true
                                )
                            }
                        }
                    } else {
                        runOnUiThread {
                            OpenFileDialog(this, it.path) {
                                displayNewNoteDialog(
                                    value = it.value,
                                    title = it.title,
                                    path = it.path
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun checkFile(
        path: String,
        checkTitle: Boolean,
        onChecksPassed: (file: File) -> Unit,
    ) {
        val file = File(path)
        if (path.isMediaFile()) {
            toast(org.fossify.commons.R.string.invalid_file_format)
        } else if (file.length() > 1000 * 1000) {
            toast(R.string.file_too_large)
        } else if (checkTitle && mNotes.any { it.title.equals(path.getFilenameFromPath(), true) }) {
            toast(R.string.title_taken)
        } else {
            onChecksPassed(file)
        }
    }

    private fun checkUri(uri: Uri, onChecksPassed: () -> Unit) {
        try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                if (inputStream.available() > 1000 * 1000) {
                    toast(R.string.file_too_large)
                } else {
                    onChecksPassed()
                }
            } ?: return
        } catch (e: Exception) {
            showErrorToast(e)
        }
    }

    private fun openFolder(path: String, onChecksPassed: (file: File) -> Unit) {
        val file = File(path)
        if (file.isDirectory) {
            onChecksPassed(file)
        }
    }

    private fun importUri(uri: Uri) {
        when (uri.scheme) {
            "file" -> openPath(uri.path!!)
            "content" -> {
                val realPath = getRealPathFromURI(uri)
                if (hasPermission(PERMISSION_READ_STORAGE)) {
                    if (realPath != null) {
                        openPath(realPath)
                    } else {
                        org.fossify.commons.R.string.unknown_error_occurred
                    }
                } else if (realPath != null && realPath != "") {
                    checkFile(realPath, false) {
                        addNoteFromUri(uri, realPath.getFilenameFromPath())
                    }
                } else {
                    checkUri(uri) {
                        addNoteFromUri(uri)
                    }
                }
            }
        }
    }

    private fun addNoteFromUri(uri: Uri, filename: String? = null) {
        val noteTitle = when {
            filename?.isEmpty() == false -> filename
            uri.toString().startsWith("content://") -> getFilenameFromContentUri(uri)
                ?: getNewNoteTitle()

            else -> getNewNoteTitle()
        }

        val inputStream = contentResolver.openInputStream(uri)
        val content = inputStream?.bufferedReader().use { it!!.readText() }
        val checklistItems = content.parseChecklistItems()

        // if we got here by some other app invoking the file open intent, we have no permission for updating the original file itself
        // we can do it only after using "Export as file" or "Open file" from our app
        val canSyncNoteWithFile = if (hasPermission(PERMISSION_WRITE_STORAGE)) {
            true
        } else {
            try {
                val takeFlags = FLAG_GRANT_READ_URI_PERMISSION or FLAG_GRANT_WRITE_URI_PERMISSION
                applicationContext.contentResolver.takePersistableUriPermission(uri, takeFlags)
                true
            } catch (e: Exception) {
                false
            }
        }

        val noteType = if (checklistItems != null) NoteType.TYPE_CHECKLIST else NoteType.TYPE_TEXT
        if (!canSyncNoteWithFile) {
            val note = Note(
                id = null,
                title = noteTitle,
                value = content,
                type = noteType,
                path = "",
                protectionType = PROTECTION_NONE,
                protectionHash = ""
            )

            displayNewNoteDialog(note.value, title = noteTitle, "")
        } else {
            val items = arrayListOf(
                RadioItem(IMPORT_FILE_SYNC, getString(R.string.update_file_at_note)),
                RadioItem(IMPORT_FILE_NO_SYNC, getString(R.string.only_import_file_content))
            )

            RadioGroupDialog(this, items) {
                val syncFile = it as Int == IMPORT_FILE_SYNC
                val path = if (syncFile) uri.toString() else ""
                val note = Note(
                    id = null,
                    title = noteTitle,
                    value = content,
                    type = noteType,
                    path = "",
                    protectionType = PROTECTION_NONE,
                    protectionHash = ""
                )
                displayNewNoteDialog(value = note.value, title = noteTitle, path = path)
            }
        }
    }

    private fun openPath(path: String) {
        checkFile(path, false) {
            val title = path.getFilenameFromPath()
            try {
                val fileText = it.readText().trim()
                val checklistItems = fileText.parseChecklistItems()
                val note = if (checklistItems != null) {
                    Note(
                        id = null,
                        title = title.substringBeforeLast('.'),
                        value = fileText,
                        type = NoteType.TYPE_CHECKLIST,
                        path = "",
                        protectionType = PROTECTION_NONE,
                        protectionHash = ""
                    )
                } else {
                    Note(
                        id = null,
                        title = title,
                        value = "",
                        type = NoteType.TYPE_TEXT,
                        path = path,
                        protectionType = PROTECTION_NONE,
                        protectionHash = ""
                    )
                }

                if (mNotes.any { it.title.equals(note.title, true) }) {
                    note.title += " (file)"
                }

                addNewNote(note)
            } catch (e: Exception) {
                showErrorToast(e)
            }
        }
    }

    private fun openFolder() {
        handlePermission(PERMISSION_READ_STORAGE) { hasPermission ->
            if (hasPermission) {
                FilePickerDialog(this, pickFile = false, canAddShowHiddenButton = true) {
                    openFolder(it) {
                        ImportFolderDialog(this, it.path) {
                            NotesHelper(this).getNotes {
                                mNotes = it
                                showSaveButton = false
                                initViewPager()
                            }
                        }
                    }
                }
            } else {
                toast(org.fossify.commons.R.string.no_storage_permissions)
            }
        }
    }

    private fun getNewNoteTitle(): String {
        val base = getString(R.string.text_note)
        var i = 1
        while (true) {
            val tryTitle = "$base $i"
            if (mNotes.none { it.title == tryTitle }) {
                return tryTitle
            }
            i++
        }
    }

    private fun tryExportAsFile() {
        hideKeyboard()
        if (hasPermission(PERMISSION_WRITE_STORAGE)) {
            exportAsFile()
        } else {
            Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                type = "text/*"
                putExtra(Intent.EXTRA_TITLE, "${mCurrentNote.title.removeSuffix(".txt")}.txt")
                addCategory(Intent.CATEGORY_OPENABLE)

                try {
                    startActivityForResult(this, PICK_EXPORT_FILE_INTENT)
                } catch (e: ActivityNotFoundException) {
                    toast(org.fossify.commons.R.string.system_service_disabled, Toast.LENGTH_LONG)
                } catch (e: NetworkErrorException) {
                    toast(getString(R.string.cannot_load_over_internet), Toast.LENGTH_LONG)
                } catch (e: Exception) {
                    showErrorToast(e)
                }
            }
        }
    }

    private fun exportAsFile() {
        ExportFileDialog(this, mCurrentNote) {
            val textToExport = if (mCurrentNote.type == NoteType.TYPE_TEXT) {
                getCurrentNoteText()
            } else {
                mCurrentNote.value
            }

            if (textToExport == null || textToExport.isEmpty()) {
                toast(org.fossify.commons.R.string.unknown_error_occurred)
            } else if (mCurrentNote.type == NoteType.TYPE_TEXT) {
                showExportFilePickUpdateDialog(it, textToExport)
            } else {
                tryExportNoteValueToFile(
                    path = it,
                    title = mCurrentNote.title,
                    content = textToExport,
                    showSuccessToasts = true
                )
            }
        }
    }

    private fun showExportFilePickUpdateDialog(exportPath: String, textToExport: String) {
        val items = arrayListOf(
            RadioItem(EXPORT_FILE_SYNC, getString(R.string.update_file_at_note)),
            RadioItem(EXPORT_FILE_NO_SYNC, getString(R.string.only_export_file_content))
        )

        RadioGroupDialog(this, items) {
            val syncFile = it as Int == EXPORT_FILE_SYNC
            tryExportNoteValueToFile(
                path = exportPath,
                title = mCurrentNote.title,
                content = textToExport,
                showSuccessToasts = true
            ) { exportedSuccessfully ->
                if (exportedSuccessfully) {
                    if (syncFile) {
                        mCurrentNote.path = exportPath
                        mCurrentNote.value = ""
                    } else {
                        mCurrentNote.path = ""
                        mCurrentNote.value = textToExport
                    }

                    getPagerAdapter().updateCurrentNoteData(
                        position = binding.viewPager.currentItem,
                        path = mCurrentNote.path,
                        value = mCurrentNote.value
                    )
                    NotesHelper(this).insertOrUpdateNote(mCurrentNote)
                }
            }
        }
    }

    fun tryExportNoteValueToFile(
        path: String,
        title: String,
        content: String,
        showSuccessToasts: Boolean,
        callback: ((success: Boolean) -> Unit)? = null,
    ) {
        if (path.startsWith("content://")) {
            exportNoteValueToUri(
                uri = path.toUri(),
                title = title,
                content = content,
                showSuccessToasts = showSuccessToasts,
                callback = callback
            )
        } else {
            handlePermission(PERMISSION_WRITE_STORAGE) {
                if (it) {
                    exportNoteValueToFile(path, content, showSuccessToasts, callback)
                }
            }
        }
    }

    private fun exportNoteValueToFile(
        path: String,
        content: String,
        showSuccessToasts: Boolean,
        callback: ((success: Boolean) -> Unit)? = null,
    ) {
        try {
            if (File(path).isDirectory) {
                toast(org.fossify.commons.R.string.name_taken)
                return
            }

            if (needsStupidWritePermissions(path)) {
                handleSAFDialog(path) {
                    val document = if (File(path).exists()) {
                        getDocumentFile(path) ?: return@handleSAFDialog
                    } else {
                        val parent = getDocumentFile(File(path).parent) ?: return@handleSAFDialog
                        parent.createFile("", path.getFilenameFromPath())!!
                    }

                    contentResolver.openOutputStream(document.uri)!!.apply {
                        val byteArray = content.toByteArray(Charset.forName("UTF-8"))
                        write(byteArray, 0, byteArray.size)
                        flush()
                        close()
                    }

                    if (showSuccessToasts) {
                        noteExportedSuccessfully(path.getFilenameFromPath())
                    }
                    callback?.invoke(true)
                }
            } else {
                val file = File(path)
                file.writeText(content)

                if (showSuccessToasts) {
                    noteExportedSuccessfully(path.getFilenameFromPath())
                }
                callback?.invoke(true)
            }
        } catch (e: Exception) {
            showErrorToast(e)
            callback?.invoke(false)
        }
    }

    private fun exportNoteValueToUri(
        uri: Uri,
        title: String,
        content: String,
        showSuccessToasts: Boolean,
        callback: ((success: Boolean) -> Unit)? = null,
    ) {
        try {
            val outputStream = contentResolver.openOutputStream(uri, "rwt")
            outputStream!!.bufferedWriter().use { out ->
                out.write(content)
            }
            if (showSuccessToasts) {
                noteExportedSuccessfully(title)
            }
            callback?.invoke(true)
        } catch (e: Exception) {
            showErrorToast(e)
            callback?.invoke(false)
        }
    }

    private fun noteExportedSuccessfully(title: String) {
        val message = String.format(getString(R.string.note_exported_successfully), title)
        toast(message)
    }

    fun noteSavedSuccessfully(title: String) {
        if (config.displaySuccess) {
            val message = String.format(getString(R.string.note_saved_successfully), title)
            toast(message)
        }
    }

    private fun printText() {
        try {
            val webView = WebView(this)
            webView.webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                    false

                override fun onPageFinished(view: WebView, url: String) {
                    createWebPrintJob(view)
                }
            }

            webView.loadData(getPrintableText().replace("#", "%23"), "text/plain", "UTF-8")
        } catch (e: Exception) {
            showErrorToast(e)
        }
    }

    private fun createWebPrintJob(webView: WebView) {
        val jobName = mCurrentNote.title
        val printAdapter = webView.createPrintDocumentAdapter(jobName)

        (getSystemService(PRINT_SERVICE) as? PrintManager)?.apply {
            try {
                print(jobName, printAdapter, PrintAttributes.Builder().build())
            } catch (e: IllegalStateException) {
                showErrorToast(e)
            }
        }
    }

    private fun getPagerAdapter() = binding.viewPager.adapter as NotesPagerAdapter

    private fun getCurrentNoteText(): String? {
        return getPagerAdapter().getCurrentNoteViewText(binding.viewPager.currentItem)
    }

    private fun getCurrentNoteValue(): String {
        return if (mCurrentNote.type == NoteType.TYPE_TEXT) {
            getCurrentNoteText() ?: ""
        } else {
            getPagerAdapter().getNoteChecklistItems(binding.viewPager.currentItem) ?: ""
        }
    }

    private fun getPrintableText(): String {
        return if (mCurrentNote.type == NoteType.TYPE_TEXT) {
            getCurrentNoteText() ?: ""
        } else {
            var printableText = ""
            getPagerAdapter().getNoteChecklistRawItems(binding.viewPager.currentItem)?.forEach {
                printableText += "${it.title}\n\n"
            }
            printableText
        }
    }

    private fun addTextToCurrentNote(text: String) {
        getPagerAdapter().appendText(binding.viewPager.currentItem, text)
    }

    private fun saveCurrentNote(force: Boolean, callback: ((note: Note) -> Unit)? = null) {
        // no notes (the list can be empty): nothing to save
        if (mNotes.isEmpty() || !::mCurrentNote.isInitialized) {
            return
        }

        getPagerAdapter().saveCurrentNote(binding.viewPager.currentItem, force, callback)
        if (mCurrentNote.type == NoteType.TYPE_CHECKLIST) {
            mCurrentNote.value = getPagerAdapter()
                .getNoteChecklistItems(binding.viewPager.currentItem) ?: ""
        }
    }

    private fun displayDeleteNotePrompt() {
        DeleteNoteDialog(this, mCurrentNote) {
            if (config.isDeletePasswordProtectionOn) {
                handleDeletePasswordProtection {
                    deleteNote(it, mCurrentNote)
                }
            } else {
                deleteNote(it, mCurrentNote)
            }
        }
    }

    fun deleteNote(deleteFile: Boolean, note: Note) {
        if (mNotes.isEmpty() || note != mCurrentNote) {
            return
        }

        if (!deleteFile) {
            doDeleteNote(mCurrentNote, deleteFile)
        } else {
            handleSAFDialog(mCurrentNote.path) {
                doDeleteNote(mCurrentNote, deleteFile)
            }
        }

        val noteId = note.id
        if (note.type == NoteType.TYPE_CHECKLIST && noteId != null) {
            config.removeOwnSorting(noteId)
        }
    }

    private fun doDeleteNote(note: Note, deleteFile: Boolean) {
        ensureBackgroundThread {
            val currentNoteIndex = mNotes.indexOf(note)

            val noteToRefresh = if (mNotes.size == 1) {
                 null
            } else {
                mNotes[if (currentNoteIndex > 0) currentNoteIndex - 1 else currentNoteIndex + 1]
            }

            notesDB.deleteNote(note)

            // the deleted note's own file (Fossify deleted the file of the note shown next instead)
            if (deleteFile) {
                runOnUiThread {
                    deleteFile(FileDirItem(note.path, note.title)) {
                        if (!it) {
                            toast(org.fossify.commons.R.string.unknown_error_occurred)
                        }
                    }
                }
            }

            refreshNotes(noteToRefresh)
        }
    }

    private fun refreshNotes(note: Note?) {
        NotesHelper(this).getNotes {
            mNotes = it
            val currentNote = note ?: mNotes.firstOrNull()
            currentNote?.id?.let { noteId -> updateSelectedNote(noteId) }

            initViewPager()

            // a deleted open note: back to the list, on the next note
            if (isNoteOpen) {
                showList()
            }
        }
    }

    private fun saveNote() {
        saveCurrentNote(true)
        showSaveButton = false
        refreshMenuItems()
    }

    private fun undo() {
        mAdapter?.undo(binding.viewPager.currentItem)
    }

    private fun redo() {
        mAdapter?.redo(binding.viewPager.currentItem)
    }

    private fun getNoteIndexWithId(id: Long): Int {
        for (i in 0 until mNotes.count()) {
            if (mNotes[i].id == id) {
                mCurrentNote = mNotes[i]
                return i
            }
        }
        return 0
    }

    private fun shareText() {
        val text = if (mCurrentNote.type == NoteType.TYPE_TEXT) {
            getCurrentNoteText()
        } else {
            mCurrentNote.value.checklistToPlainText(config.moveDoneChecklistItems) ?: mCurrentNote.value
        }

        if (text.isNullOrEmpty()) {
            toast(R.string.cannot_share_empty_text)
            return
        }

        val res = resources
        val shareTitle = res.getString(org.fossify.commons.R.string.share_via)
        Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, mCurrentNote.title)
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
            startActivity(Intent.createChooser(this, shareTitle))
        }
    }

    @SuppressLint("NewApi")
    private fun createShortcut() {
        val manager = getSystemService(ShortcutManager::class.java)
        if (manager.isRequestPinShortcutSupported) {
            val note = mCurrentNote
            val drawable = AppCompatResources.getDrawable(this, R.drawable.shortcut_note)?.mutate()
            val appIconColor = baseConfig.appIconColor
            (drawable as LayerDrawable).findDrawableByLayerId(R.id.shortcut_plus_background)
                .applyColorFilter(appIconColor)

            val intent = Intent(this, MainActivity::class.java)
            intent.action = Intent.ACTION_VIEW
            intent.putExtra(OPEN_NOTE_ID, note.id)
            intent.flags =
                intent.flags or FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_CLEAR_TASK or FLAG_ACTIVITY_NO_HISTORY

            val shortcut = ShortcutInfo.Builder(this, note.hashCode().toString())
                .setShortLabel(mCurrentNote.title)
                .setIcon(Icon.createWithBitmap(drawable.convertToBitmap()))
                .setIntent(intent)
                .build()

            manager.requestPinShortcut(shortcut, null)
        }
    }

    private fun lockNote() {
        ConfirmationDialog(
            activity = this,
            message = "",
            messageId = R.string.locking_warning,
            positive = org.fossify.commons.R.string.ok,
            negative = org.fossify.commons.R.string.cancel
        ) {
            SecurityDialog(this, "", SHOW_ALL_TABS) { hash, type, success ->
                if (success) {
                    mCurrentNote.protectionHash = hash
                    mCurrentNote.protectionType = type
                    getCurrentFragment()?.setProtection(hash, type)
                    NotesHelper(this).insertOrUpdateNote(mCurrentNote) {
                        refreshMenuItems()
                        // the list hides the locked note's text and shows its lock
                        refreshNoteList()
                    }
                }
            }
        }
    }

    private fun unlockNote() {
        performSecurityCheck(
            protectionType = mCurrentNote.protectionType,
            requiredHash = mCurrentNote.protectionHash,
            successCallback = { _, _ -> removeProtection(mCurrentNote) }
        )
    }

    private fun removeProtection(note: Note) {
        note.protectionHash = ""
        note.protectionType = PROTECTION_NONE
        if (note == mCurrentNote) {
            getCurrentFragment()?.setProtection("", PROTECTION_NONE)
        }
        NotesHelper(this).insertOrUpdateNote(note) {
            if (note == mCurrentNote) {
                getCurrentFragment()?.apply {
                    shouldShowLockedContent = true
                    checkLockState()
                }
                refreshMenuItems()
                refreshNoteList()
            }
        }
    }

    fun currentNoteTextChanged(newText: String, showUndo: Boolean, showRedo: Boolean) {
        if (!isSearchActive) {
            var shouldRecreateMenu = false
            if (showUndo != showUndoButton) {
                showUndoButton = showUndo
                shouldRecreateMenu = true
            }

            if (showRedo != showRedoButton) {
                showRedoButton = showRedo
                shouldRecreateMenu = true
            }

            if (!config.autosaveNotes) {
                showSaveButton = newText != mCurrentNote.value
                if (showSaveButton != saveNoteButton?.isVisible) {
                    shouldRecreateMenu = true
                }
            }

            if (getCurrentNoteText().isNullOrEmpty()) {
                wasNoteTextEmpty = true
                shouldRecreateMenu = true
            } else if (wasNoteTextEmpty) {
                wasNoteTextEmpty = false
                shouldRecreateMenu = true
            }

            if (shouldRecreateMenu) {
                refreshMenuItems()
            }
        }
    }

    private fun removeDoneItems() {
        getPagerAdapter().removeDoneCheckListItems(binding.viewPager.currentItem)
    }

    private fun uncheckAllItems() {
        getPagerAdapter().uncheckAllItems(binding.viewPager.currentItem)
    }

    private fun displaySortChecklistDialog() {
        SortChecklistDialog(this, mCurrentNote.id) {
            getPagerAdapter().refreshChecklist(binding.viewPager.currentItem)
        }
    }

    // ---- DumberKit: note list ----

    /** A note to open once initViewPager() has the notes: a new one, or the one of a widget / shortcut. */
    private var pendingOpenNote: Pair<Long, Boolean>? = null

    private fun openNoteWithId(id: Long, startTyping: Boolean = false) {
        pendingOpenNote = id to startTyping
    }

    private val firstNotePosition get() = if (addRowAdapter.isShown && notesListAdapter.itemCount > 0) 1 else 0

    private val listOffset get() = if (addRowAdapter.isShown) 1 else 0

    private fun refreshNoteList() {
        NotesHelper(this).getNotes { notes ->
            ensureBackgroundThread {
                // a note linked to a file reads the file, not on the main thread
                val rows = notes.map { DpadNoteRow(it, it.dpadPreview(this)) }
                runOnUiThread {
                    if (!isDestroyed) {
                        allNoteRows = rows
                        showNoteRows()
                    }
                }
            }
        }
    }

    private fun showNoteRows() {
        val query = if (isListSearchOpen) binding.dpadSearchInput.text.toString().trim() else ""
        val rows = if (query.isEmpty()) allNoteRows else allNoteRows.filter { it.matches(query) }
        addRowAdapter.isShown = !isListSearchOpen
        binding.dpadNoResults.beVisibleIf(query.isNotEmpty() && rows.isEmpty())
        notesListAdapter.submitList(rows) {
            if (startFocusPending) {
                binding.dpadNotesList.post { focusListAtStart() }
            }
        }
    }

    /** Title or text (not of locked notes), without accents and case. */
    private fun DpadNoteRow.matches(query: String): Boolean {
        val wanted = query.normalizeString().lowercase()
        val content = if (note.isLocked()) "" else note.value
        return note.title.normalizeString().lowercase().contains(wanted) || content.normalizeString().lowercase().contains(wanted)
    }

    private fun openNote(note: Note) = showNote(note, false)

    private fun showNote(note: Note, startTyping: Boolean) {
        val index = mNotes.indexOfFirst { it.id == note.id }
        if (index < 0) {
            return
        }

        if (isListSearchOpen) {
            closeListSearch(refocus = false)
        }

        hideKeyboardKeepingFocus()
        updateSelectedNote(note.id!!)
        mCurrentNote = mNotes[index]
        binding.dpadTitle.text = mCurrentNote.title
        binding.mainLinearLayout.beVisible()
        refreshMenuItems()
        focusOpenNote(startTyping)
        // only now: the focused row would throw the focus to the top bar while the note isn't focusable yet
        binding.dpadListHolder.beGone()
        toolbarButtons.forEach { it.beGone() }
    }

    private fun focusOpenNote(startTyping: Boolean, attemptsLeft: Int = 20) {
        val fragment = getCurrentFragment()
        if (fragment?.view == null) {
            binding.mainLinearLayout.requestFocus()
            if (attemptsLeft > 0) {
                binding.viewPager.postDelayed({ focusOpenNote(startTyping, attemptsLeft - 1) }, 30)
            }
            return
        }

        if (startTyping) {
            (fragment as? TextFragment)?.startTyping()
            (fragment as? TasksFragment)?.startAdding()
        }
        fragment.focusNote()
    }

    private fun closeNote() {
        if (!config.autosaveNotes && mAdapter?.anyHasUnsavedChanges() == true) {
            ConfirmationAdvancedDialog(
                activity = this,
                message = "",
                messageId = R.string.unsaved_changes_warning,
                positive = org.fossify.commons.R.string.save,
                negative = org.fossify.commons.R.string.discard
            ) { save ->
                if (save) {
                    mAdapter?.saveAllFragmentTexts()
                } else {
                    // the typed text is still in the note's field, read the note again
                    initViewPager(mCurrentNote.id)
                }
                showList()
            }
            return
        }

        if (config.autosaveNotes) {
            saveCurrentNote(false) { refreshNoteList() }
        }
        val removed = applyAutoTitle()
        showList(focusAddRow = removed)
    }

    /** "+ New note": the type, then the new note opens ready for typing. */
    private fun showNewNoteTypes() {
        val anchor = currentFocus ?: binding.dpadNotesList
        dpadPopupMenu(anchor).apply {
            menu.add(0, 1, 0, R.string.text_note)
            menu.add(0, 2, 1, R.string.checklist)
            setOnMenuItemClickListener {
                createNote(if (it.itemId == 2) NoteType.TYPE_CHECKLIST else NoteType.TYPE_TEXT)
                true
            }
            show()
        }
    }

    /** Named "New note" (2, 3…) until it's closed, then after its first line, see applyAutoTitle(). */
    private fun createNote(type: NoteType) {
        val base = getString(R.string.dpad_new_note)
        ensureBackgroundThread {
            val title = uniqueTitle(base, null)
            val note = Note(null, title, "", type, "", PROTECTION_NONE, "")
            val id = notesDB.insertOrUpdate(note)
            config.dpadAutoTitleIds += id.toString()
            runOnUiThread {
                config.lastCreatedNoteType = type.value
                initViewPager(id)
                openNoteWithId(id, startTyping = true)
            }
        }
    }

    /** [base], or with " 2", " 3"… when another note has that title already. Not on the main thread. */
    private fun uniqueTitle(base: String, ownId: Long?): String {
        var title = base
        var number = 2
        while (notesDB.getNoteIdWithTitle(title).let { it != null && it != ownId }) {
            title = "$base $number"
            number++
        }
        return title
    }

    /**
     * A new note being closed: named after its first line (a checklist after its first task) as long as it wasn't
     * renamed by hand; still empty, it's deleted. Returns true when it was deleted.
     */
    private fun applyAutoTitle(): Boolean {
        val note = mCurrentNote
        val id = note.id ?: return false
        if (id.toString() !in config.dpadAutoTitleIds) {
            return false
        }

        val value = getCurrentNoteValue()
        val firstLine = if (note.type == NoteType.TYPE_TEXT) {
            // a list's bullet or number isn't part of the name
            value.lines().map { DpadLists.withoutPrefix(it) }.firstOrNull { it.isNotBlank() }
        } else {
            value.parseChecklistItems()?.firstOrNull { it.title.isNotBlank() }?.title
        }?.trim()?.take(AUTO_TITLE_LENGTH)

        val fragment = getCurrentFragment()
        ensureBackgroundThread {
            if (firstLine.isNullOrEmpty()) {
                notesDB.deleteNote(note)
                config.dpadAutoTitleIds -= id.toString()
                runOnUiThread { initViewPager() }
                return@ensureBackgroundThread
            }

            val title = uniqueTitle(firstLine, id)
            if (title != note.title) {
                note.title = title
                note.value = value
                notesDB.insertOrUpdate(note)
                runOnUiThread {
                    // the note's screen saves its own copy of the note later, with the new title too
                    fragment?.updateNoteTitle(title)
                    refreshNoteList()
                }
            }
        }
        return firstLine.isNullOrEmpty()
    }

    private fun showList(focusAddRow: Boolean = false) {
        currentTextFragment?.stopTyping()
        hideKeyboardKeepingFocus()
        binding.dpadTitle.setText(R.string.app_launcher_name)
        binding.dpadTypingHint.beGone()
        binding.dpadTypingBar.beGone()
        toolbarButtons.forEach { it.beVisible() }
        binding.dpadListHolder.beVisible()
        val id = mCurrentNote.id
        val position = notesListAdapter.currentList.indexOfFirst { it.note.id == id }
        focusRowAt(binding.dpadNotesList, if (position >= 0 && !focusAddRow) position + listOffset else 0)
        binding.mainLinearLayout.visibility = View.INVISIBLE
        refreshNoteList()
    }

    private fun stopTyping() {
        currentTextFragment?.stopTyping()
    }

    /** The open note started or stopped typing: the bottom bar and the top bar's hint how to stop. */
    fun onTypingChanged(isTyping: Boolean) {
        binding.dpadTypingHint.setText(R.string.dpad_typing_hint)
        binding.dpadTypingHint.beVisibleIf(isTyping && isNoteOpen)
        binding.dpadTypingBar.beVisibleIf(isTyping && isNoteOpen)
    }

    private val typingBarButtons
        get() = binding.run {
            listOf(dpadTypingSave, dpadTypingBullets, dpadTypingNumbers, dpadTypingDateTime, dpadTypingUndo, dpadTypingMore)
        }

    private fun setupTypingBar() = binding.apply {
        dpadTypingSave.setOnClickListener { stopTyping() }
        dpadTypingBullets.setOnClickListener { currentTextFragment?.toggleBullet() }
        dpadTypingNumbers.setOnClickListener { currentTextFragment?.toggleNumber() }
        dpadTypingDateTime.setOnClickListener { currentTextFragment?.insertDateTime() }
        // undo can be pressed again and again, the focus stays
        dpadTypingUndo.setOnClickListener { undo() }
        dpadTypingMore.setOnClickListener {
            refreshMenuItems()
            showNoteActionsMenu(dpadTypingMore)
        }
        typingBarButtons.forEach { button ->
            button.applyDpadButtonFocusHighlight()
            // the top bar names the selected button, the icons alone are small
            button.setOnFocusChangeListener { view, hasFocus ->
                if (hasFocus) {
                    dpadTypingHint.text = view.contentDescription
                } else {
                    dpadTypingHint.setText(R.string.dpad_typing_hint)
                }
            }
        }
    }

    /** Held OK (on a note, a task): its actions are shown when OK is released, see dispatchKeyEvent. */
    private var onOkReleaseAction: (() -> Unit)? = null

    fun onOkReleased(action: () -> Unit) {
        onOkReleaseAction = action
    }

    private fun showNoteActions(note: Note) = onOkReleased { showNoteActionsNow(note) }

    private fun showNoteActionsNow(note: Note) {
        if (mNotes.none { it.id == note.id }) {
            return
        }

        val anchor = currentFocus ?: binding.dpadNotesList
        updateSelectedNote(note.id!!)
        whenCurrentNoteLoaded {
            refreshMenuItems()
            showNoteActionsMenu(anchor)
        }
    }

    /** The current note's actions as a popup: from the list (held OK) and from ⋮ in the bottom bar while typing. */
    private fun showNoteActionsMenu(anchor: View) {
        dpadPopupMenu(anchor).apply {
            val actions = listOf(
                R.id.rename_note, R.id.share, R.id.cab_create_shortcut,
                if (mCurrentNote.isLocked()) R.id.unlock_note else R.id.lock_note,
                R.id.export_as_file, R.id.print, R.id.delete_note
            )
            val source = binding.mainToolbar.menu
            actions.forEachIndexed { order, id ->
                source.findItem(id)?.let { menu.add(0, id, order, it.title) }
            }
            setOnMenuItemClickListener { onNoteMenuItem(it.itemId) }
            show()
        }
    }

    /** The note's actions read its text from the note's screen, which loads it in the background. */
    private fun whenCurrentNoteLoaded(attemptsLeft: Int = 40, action: () -> Unit) {
        if (getCurrentFragment()?.isNoteLoaded == true || attemptsLeft == 0) {
            action()
        } else {
            binding.viewPager.postDelayed({ whenCurrentNoteLoaded(attemptsLeft - 1, action) }, 25)
        }
    }

    /**
     * The launcher opens this screen right after Commons' splash screen: what it did, the light or dark colors of the
     * "Auto light / dark" theme, is done here too, so a widget or shortcut opening this screen directly gets them.
     */
    private fun useAutoThemeColors() {
        if (isAutoTheme()) {
            val dark = isSystemInDarkMode()
            baseConfig.textColor = getColor(if (dark) org.fossify.commons.R.color.theme_dark_text_color else org.fossify.commons.R.color.theme_light_text_color)
            baseConfig.backgroundColor = getColor(
                if (dark) org.fossify.commons.R.color.theme_dark_background_color else org.fossify.commons.R.color.theme_light_background_color
            )
        }
    }

    // ---- top bar ----

    private fun setupDpadToolbar() {
        (toolbarButtons + binding.dpadSearchClose).forEach { it.applyDpadButtonFocusHighlight() }
        binding.dpadLetters.setOnClickListener { showLetterDialog() }
        binding.dpadSearch.setOnClickListener { openListSearch() }
        binding.dpadMore.setOnClickListener { showListMenu() }
        binding.dpadSearchClose.setOnClickListener { closeListSearch() }
        binding.dpadSearchInput.doAfterTextChanged {
            if (isListSearchOpen) {
                showNoteRows()
            }
        }
    }

    private fun updateDpadColors() {
        val textColor = getProperTextColor()
        val backgroundColor = getProperBackgroundColor()
        binding.root.setBackgroundColor(backgroundColor)
        binding.mainTopBar.setBackgroundColor(backgroundColor)
        binding.dpadTitle.setTextColor(textColor)
        binding.dpadTypingHint.setTextColor(textColor)
        binding.dpadTypingBar.setBackgroundColor(backgroundColor)
        binding.dpadTypingBarDivider.setBackgroundColor(textColor.adjustAlpha(0.2f))
        typingBarButtons.forEach { it.applyColorFilter(textColor) }
        binding.dpadSearchInput.setTextColor(textColor)
        binding.dpadSearchInput.setHintTextColor(textColor.adjustAlpha(0.5f))
        binding.dpadNoResults.setTextColor(textColor)
        (toolbarButtons + binding.dpadSearchClose).forEach { it.applyColorFilter(textColor) }
        window.setSystemBarsAppearance(backgroundColor)
    }

    /** The list's Menu: new note, opening a file, settings, about. */
    private fun showListMenu() {
        dpadPopupMenu(binding.dpadMore).apply {
            menu.add(0, R.id.dpad_new_note, 0, R.string.dpad_new_note)
            menu.add(0, R.id.open_file, 1, R.string.open_file)
            if (!isQPlus()) {
                menu.add(0, R.id.import_folder, 2, R.string.import_folder)
            }
            menu.add(0, R.id.settings, 3, org.fossify.commons.R.string.settings)
            menu.add(0, R.id.about, 4, org.fossify.commons.R.string.about)
            setOnMenuItemClickListener { onNoteMenuItem(it.itemId) }
            show()
        }
    }

    /** The open note's Menu: Fossify's toolbar items for it, "Done" first while typing. */
    private fun showOpenNoteMenu() {
        val hidden = setOf(
            R.id.save_note, R.id.more_apps_from_us, R.id.settings,
            R.id.about, R.id.open_file, R.id.import_folder
        )
        dpadPopupMenu(binding.dpadTitle).apply {
            if (currentTextFragment?.isTyping == true) {
                menu.add(0, R.id.dpad_done, 0, R.string.dpad_done)
            }
            if (!config.autosaveNotes && showSaveButton) {
                menu.add(0, R.id.save_note, 1, org.fossify.commons.R.string.save)
            }
            val source = binding.mainToolbar.menu
            for (i in 0 until source.size()) {
                val item = source.getItem(i)
                if (item.isVisible && item.itemId !in hidden) {
                    menu.add(0, item.itemId, i + 2, item.title)
                }
            }
            if (source.findItem(R.id.rename_note)?.isVisible == false) {
                menu.add(0, R.id.rename_note, 2, R.string.rename_note)
            }
            setOnMenuItemClickListener { onNoteMenuItem(it.itemId) }
            show()
        }
    }

    /** The note focused when the search opened, it gets the focus back when the search closes. */
    private var positionBeforeSearch = -1

    private fun openListSearch() {
        if (isNoteOpen) {
            return
        }

        if (!isListSearchOpen) {
            positionBeforeSearch = binding.dpadNotesList.focusedAdapterPosition() - listOffset
            binding.dpadToolbar.beGone()
            binding.dpadSearchBar.beVisible()
        }

        binding.dpadSearchInput.apply {
            setText("")
            requestFocus()
            showSearchKeyboard(this)
        }
        showNoteRows()
    }

    /** Connects the phone's keyboard (e.g. Traditional T9) right away, so it's active before the first key press. */
    private fun showSearchKeyboard(input: EditText, attemptsLeft: Int = 10) {
        input.postDelayed({
            if (!isListSearchOpen || isDestroyed) {
                return@postDelayed
            }

            val inputMethodManager = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            if (!input.hasWindowFocus() || !inputMethodManager.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)) {
                if (attemptsLeft > 0) {
                    showSearchKeyboard(input, attemptsLeft - 1)
                }
            }
        }, 50)
    }

    private fun closeListSearch(refocus: Boolean = true) {
        if (!isListSearchOpen) {
            return
        }

        hideKeyboardKeepingFocus()
        binding.dpadSearchInput.setText("")
        binding.dpadSearchBar.beGone()
        binding.dpadToolbar.beVisible()
        showNoteRows()
        if (refocus) {
            binding.root.post {
                val position = if (positionBeforeSearch >= 0) positionBeforeSearch + listOffset else firstNotePosition
                if (!binding.dpadNotesList.focusItem(position)) {
                    binding.dpadSearch.requestFocus()
                }
            }
        }
    }

    /** Unlike Commons' hideKeyboard() this keeps the focus, which would otherwise flash on the top bar. */
    private fun hideKeyboardKeepingFocus() {
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(window.decorView.windowToken, 0)
    }

    // ---- jump to letter ----

    /** The "Ab" button or *: pick a letter, the list jumps to the first note whose title starts with it. */
    private fun showLetterDialog() {
        if (isNoteOpen || isListSearchOpen) {
            return
        }

        val firstPositions = LinkedHashMap<String, Int>()
        notesListAdapter.currentList.forEachIndexed { index, row ->
            firstPositions.putIfAbsent(letterOf(row.note.title.normalizeString().take(1).uppercase()), index + listOffset)
        }

        if (firstPositions.isEmpty()) {
            return
        }

        val list = binding.dpadNotesList
        val focusedPosition = list.focusedAdapterPosition()
        val current = firstPositions.entries.lastOrNull { it.value <= focusedPosition }?.key
        DpadLetterDialog(this, firstPositions.keys, current) { letter ->
            firstPositions[letter]?.let { focusRowAt(list, it) }
        }
    }

    /** Anything else than A–Z (titles starting with a digit or a sign) under "#". */
    private fun letterOf(letter: String) = if (letter.length == 1 && letter[0] in 'A'..'Z') letter else DPAD_OTHER_LETTER

    // ---- focus ----

    /** The row the focus is put back on when Commons' hideKeyboard() or a refresh throws it to the top bar. */
    private var lastListPosition = -1
    private var allowLeavingList = false

    private fun keepFocusInList() {
        binding.root.viewTreeObserver.addOnGlobalFocusChangeListener { _, newFocus ->
            val list = binding.dpadNotesList
            val item = newFocus?.let { list.findContainingItemView(it) }
            when {
                item != null -> lastListPosition = list.getChildAdapterPosition(item)
                allowLeavingList || isNoteOpen || newFocus == null || newFocus == binding.dpadSearchInput -> lastListPosition = -1
                lastListPosition >= 0 && newFocus in toolbarButtons -> {
                    val position = lastListPosition
                    val row = list.findViewHolderForAdapterPosition(position)?.itemView
                    if (row != null) {
                        row.requestFocus()
                    } else {
                        list.post { list.focusItem(position) }
                    }
                }
            }
        }
    }

    private fun moveFocusOutOfList(action: () -> Unit) {
        allowLeavingList = true
        try {
            action()
        } finally {
            allowLeavingList = false
        }
    }

    /** Until the first key press the focus waits for the first note, the list loads after the start. */
    private var startFocusPending = true

    /** At start the first note (or "+ New note") gets the focus, not "Ab". */
    private fun focusListAtStart(attemptsLeft: Int = 60) {
        if (!startFocusPending || isNoteOpen || pendingOpenNote != null) {
            return
        }

        val list = binding.dpadNotesList
        val target = firstNotePosition
        val row = list.findViewHolderForAdapterPosition(target)?.itemView
        when {
            row != null && (target == 1 || attemptsLeft < 40) -> {
                toolbarButtons.forEach { it.isFocusable = true }
                row.requestFocus()
            }

            attemptsLeft > 0 -> {
                // meanwhile the top bar can't take the focus, else it blinks on "Ab"
                toolbarButtons.forEach { it.isFocusable = false }
                list.postDelayed({ focusListAtStart(attemptsLeft - 1) }, 30)
            }

            else -> {
                toolbarButtons.forEach { it.isFocusable = true }
                list.focusItem(0)
            }
        }
    }

    /** Focuses the row at [position], scrolled to the top of the list unless it's fully on screen already. */
    private fun focusRowAt(list: RecyclerView, position: Int) {
        val holder = list.findViewHolderForAdapterPosition(position)?.itemView
        val fullyShown = holder != null && holder.top >= 0 && holder.bottom <= list.height
        if (holder != null && (fullyShown || position <= 1)) {
            holder.requestFocus()
            if (position <= 1) {
                list.scrollToPosition(0)
            }
            return
        }

        // a jump recycles the focused row, the list itself holds the focus meanwhile
        val wasFocusable = list.isFocusable
        list.isFocusable = true
        list.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        list.requestFocus()
        list.doOnNextLayout {
            list.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
            list.findViewHolderForAdapterPosition(position)?.itemView?.requestFocus()
            list.isFocusable = wasFocusable
        }
        (list.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(position, 0) ?: list.scrollToPosition(position)
    }

    /**
     * ↑ / ↓ in the list: the list scrolls right away and only then the row gets the focus. Android's own way scrolls with
     * an animation once the focus is on a half visible row, and a held arrow made the focus jump around.
     */
    private fun stepInList(list: RecyclerView, direction: Int): Boolean {
        val adapter = list.adapter ?: return false
        val target = list.focusedAdapterPosition() + direction
        if (target < 0) {
            list.scrollToPosition(0)
            focusTopBar()
            return true
        }

        if (target >= adapter.itemCount) {
            return true
        }

        var row = list.findViewHolderForAdapterPosition(target)?.itemView
        if (row == null) {
            // not laid out yet: one row further, the layout happens right in scrollBy
            val focusedRow = currentFocus?.let { list.findContainingItemView(it) }
            list.scrollBy(0, direction * (focusedRow?.height ?: (list.height / 4)))
            row = list.findViewHolderForAdapterPosition(target)?.itemView
        }

        if (row == null) {
            (list.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(target, 0)
            list.post { list.findViewHolderForAdapterPosition(target)?.itemView?.requestFocus() }
            return true
        }

        // fully into view before the focus moves, so nothing animates afterwards
        val top = list.paddingTop
        val bottom = list.height - list.paddingBottom
        when {
            row.bottom > bottom -> list.scrollBy(0, row.bottom - bottom)
            row.top < top -> list.scrollBy(0, row.top - top)
        }
        row.requestFocus()
        return true
    }

    private fun focusTopBar() = moveFocusOutOfList {
        if (isListSearchOpen) {
            binding.dpadSearchInput.requestFocus()
        } else {
            binding.dpadLetters.requestFocus()
        }
    }

    // ---- keys ----

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val focused = currentFocus
        val inEditText = focused is EditText
        val isOk = event.keyCode == KeyEvent.KEYCODE_ENTER || event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER
        if (event.action == KeyEvent.ACTION_DOWN) {
            startFocusPending = false
            toolbarButtons.forEach { it.isFocusable = true }
        }

        // open the popups and the letter grid on key up, otherwise the new window receives the key up and stops
        // reacting to keys
        if (event.keyCode == KeyEvent.KEYCODE_MENU) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                if (isNoteOpen) showOpenNoteMenu() else showListMenu()
            }
            return true
        }

        // held OK on a note: its actions once OK is released (the row gets the key up first, it stops looking pressed)
        val releaseAction = onOkReleaseAction
        if (isOk && event.action == KeyEvent.ACTION_UP && releaseAction != null) {
            super.dispatchKeyEvent(event)
            onOkReleaseAction = null
            releaseAction()
            return true
        }

        if (isNoteOpen) {
            val textFragment = currentTextFragment
            // OK in the note's search field: the next match
            if (isOk && isSearchActive && focused == searchQueryET) {
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    goToNextSearchResult()
                }
                return true
            }

            // OK while reading starts typing at the end of the text
            if (isOk && textFragment != null && focused?.id == R.id.notes_scrollview) {
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    textFragment.startTyping()
                }
                return true
            }

            // ↑/↓ in a checklist, without Android's scroll animation; ↑ on the first task stays there
            val checklist = (getCurrentFragment() as? TasksFragment)?.dpadList
            if (checklist != null && focused != null && checklist.findContainingItemView(focused) != null &&
                event.action == KeyEvent.ACTION_DOWN &&
                (event.keyCode == KeyEvent.KEYCODE_DPAD_UP || event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN)
            ) {
                val direction = if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) -1 else 1
                if (direction == -1 && checklist.focusedAdapterPosition() == 0) {
                    return true
                }
                return stepInList(checklist, direction)
            }

            // ↓ on the last line of the text goes to the bottom bar (save, lists, the note's actions)
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && event.action == KeyEvent.ACTION_DOWN &&
                textFragment?.isTyping == true && focused == currentNotesView() && textFragment.isCursorOnLastLine()
            ) {
                binding.dpadTypingSave.requestFocus()
                return true
            }

            // in the bottom bar: ↑ back to the text, ↓ stays
            if (focused != null && focused.parent == binding.dpadTypingButtons &&
                (event.keyCode == KeyEvent.KEYCODE_DPAD_UP || event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN)
            ) {
                if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    textFragment?.focusTyping()
                }
                return true
            }

            // Back that reaches the app while typing (the keyboard had nothing to delete) only stops typing
            if (event.keyCode == KeyEvent.KEYCODE_BACK && textFragment?.isTyping == true) {
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                    textFragment.stopTyping()
                }
                return true
            }

            return super.dispatchKeyEvent(event)
        }

        if (event.keyCode == KeyEvent.KEYCODE_STAR && !inEditText) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                showLetterDialog()
            }
            return true
        }

        if (event.action == KeyEvent.ACTION_DOWN && handleListKeyDown(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleListKeyDown(event: KeyEvent): Boolean {
        val focused = currentFocus
        val list = binding.dpadNotesList
        val inList = focused != null && list.findContainingItemView(focused) != null
        val inTopBar = focused != null && (focused in toolbarButtons || focused == binding.dpadSearchClose || focused == binding.dpadSearchInput)

        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (inTopBar) {
                    return true
                }
                if (inList) {
                    return stepInList(list, -1)
                }
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (inTopBar) {
                    list.focusItem(0)
                    return true
                }
                if (inList) {
                    return stepInList(list, 1)
                }
            }

            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER -> {
                if (focused == binding.dpadSearchInput) {
                    hideKeyboardKeepingFocus()
                    list.focusItem(0)
                    return true
                }
            }

            KeyEvent.KEYCODE_SEARCH -> {
                openListSearch()
                return true
            }
        }

        return false
    }
}
