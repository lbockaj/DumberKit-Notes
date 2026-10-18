package org.fossify.notes.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.SORT_BY_CUSTOM
import org.fossify.commons.helpers.ensureBackgroundThread
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import org.fossify.notes.R
import org.fossify.notes.activities.MainActivity
import org.fossify.notes.activities.SimpleActivity
import org.fossify.notes.adapters.DpadAddRowAdapter
import org.fossify.notes.dialogs.DpadAddTasksDialog
import org.fossify.notes.helpers.dpadPopupMenu
import org.fossify.notes.helpers.focusItem
import org.fossify.notes.helpers.focusedAdapterPosition
import org.fossify.notes.adapters.TasksAdapter
import org.fossify.notes.databinding.FragmentChecklistBinding
import org.fossify.notes.dialogs.EditTaskDialog
import org.fossify.notes.dialogs.NewChecklistItemDialog
import org.fossify.notes.extensions.config
import org.fossify.notes.extensions.updateWidgets
import org.fossify.notes.helpers.NOTE_ID
import org.fossify.notes.helpers.NotesHelper
import org.fossify.notes.interfaces.TasksActionListener
import org.fossify.notes.models.CompletedTasks
import org.fossify.notes.models.Note
import org.fossify.notes.models.NoteItem
import org.fossify.notes.models.Task
import java.io.File

class TasksFragment : NoteFragment(), TasksActionListener {

    private var noteId = 0L
    private var expanded = false

    private lateinit var binding: FragmentChecklistBinding

    var tasks = mutableListOf<Task>()

    // inside a ConcatAdapter with the "+ Add items" row, so not the list's own adapter
    private var tasksAdapter: TasksAdapter? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentChecklistBinding.inflate(inflater, container, false)
        noteId = requireArguments().getLong(NOTE_ID, 0L)
        setupFragmentColors()
        return binding.root
    }

    override fun onResume() {
        super.onResume()
        loadNoteById(noteId)
    }

    override fun setMenuVisibility(menuVisible: Boolean) {
        super.setMenuVisibility(menuVisible)

        if (menuVisible) {
            activity?.hideKeyboard()
        } else if (::binding.isInitialized) {
            tasksAdapter?.finishActMode()
        }
    }

    private fun loadNoteById(noteId: Long) {
        NotesHelper(requireActivity()).getNoteWithId(noteId) { storedNote ->
            if (storedNote != null && activity?.isDestroyed == false) {
                note = storedNote

                try {
                    val taskType = object : TypeToken<List<Task>>() {}.type
                    tasks = Gson().fromJson<ArrayList<Task>>(storedNote.getNoteStoredValue(requireActivity()), taskType) ?: ArrayList(1)
                    tasks = tasks.toMutableList() as ArrayList<Task>
                    setupFragment()
                } catch (e: Exception) {
                    migrateCheckListOnFailure(storedNote)
                }
            }
        }
    }

    private fun migrateCheckListOnFailure(note: Note) {
        tasks.clear()

        note.getNoteStoredValue(requireActivity())?.split("\n")?.map { it.trim() }?.filter { it.isNotBlank() }?.forEachIndexed { index, value ->
            tasks.add(
                Task(
                    id = index,
                    title = value,
                    isDone = false
                )
            )
        }

        saveAndReload()
    }

    private fun setupFragment() {
        if (activity == null || requireActivity().isFinishing) {
            return
        }

        setupFragmentColors()
        checkLockState()
        setupAdapter()
        if (startAddingWhenLoaded) {
            startAddingWhenLoaded = false
            addTasks()
        }
    }

    private fun setupFragmentColors() {
        val adjustedPrimaryColor = requireActivity().getProperPrimaryColor()
        binding.checklistFab.apply {
            setColors(
                requireActivity().getProperTextColor(),
                adjustedPrimaryColor,
                adjustedPrimaryColor.getContrastColor()
            )

            setOnClickListener {
                showNewItemDialog()
                tasksAdapter?.finishActMode()
            }
        }

        binding.fragmentPlaceholder.setTextColor(requireActivity().getProperTextColor())
        binding.fragmentPlaceholder2.apply {
            setTextColor(adjustedPrimaryColor)
            underlineText()
            setOnClickListener {
                showNewItemDialog()
            }
        }
    }

    override fun checkLockState() {
        if (note == null) {
            return
        }

        binding.apply {
            checklistContentHolder.beVisibleIf(!note!!.isLocked() || shouldShowLockedContent)
            // the "+ Add items" row instead
            checklistFab.beGone()
            setupLockedViews(this.toCommonBinding(), note!!)
        }
        if (isMenuVisible) {
            focusNote()
        }
    }

    private fun showNewItemDialog() {
        NewChecklistItemDialog(activity as SimpleActivity, noteId) { titles ->
            var currentMaxId = tasks.maxByOrNull { item -> item.id }?.id ?: 0
            val newItems = ArrayList<Task>()

            titles.forEach { title ->
                title.split("\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { row ->
                    newItems.add(Task(currentMaxId + 1, System.currentTimeMillis(), row, false))
                    currentMaxId++
                }
            }

            if (config?.addNewChecklistItemsTop == true) {
                tasks.addAll(0, newItems)
            } else {
                tasks.addAll(newItems)
            }

            saveNote()
            setupAdapter()
        }
    }

    private fun prepareTaskItems(): List<NoteItem> {
        return if (config?.moveDoneChecklistItems == true) {
            mutableListOf<NoteItem>().apply {
                val (checked, unchecked) = tasks.partition { it.isDone }
                this += unchecked
                if (checked.isNotEmpty()) {
                    if (unchecked.isEmpty()) {
                        expanded = true
                    }

                    this += CompletedTasks(tasks = checked, expanded = expanded)
                    if (expanded) {
                        this += checked
                    }
                } else {
                    expanded = false
                }
            }
        } else {
            tasks.toList()
        }
    }

    private fun getTasksAdapter(): TasksAdapter {
        var adapter = tasksAdapter
        if (adapter == null) {
            adapter = TasksAdapter(
                activity = activity as SimpleActivity,
                listener = this,
                recyclerView = binding.checklistList,
                itemClick = ::itemClicked
            )
            tasksAdapter = adapter
            binding.checklistList.adapter = ConcatAdapter(adapter, addRowAdapter)
        }

        return adapter
    }

    private fun setupAdapter() {
        updateUIVisibility()
        Task.sorting = requireContext().config.getSorting(noteId)
        if (Task.sorting and SORT_BY_CUSTOM == 0) {
            tasks.sort()
        }

        getTasksAdapter().submitList(prepareTaskItems()) {
            focusPendingTask()
        }
    }

    // ---- DumberKit: keys ----

    private val addRowAdapter by lazy { DpadAddRowAdapter(getString(R.string.dpad_add_items)) { addTasks() } }

    /** The list of the tasks and the "+ Add items" row, ↑/↓ move in it (see MainActivity). */
    val dpadList: RecyclerView? get() = if (::binding.isInitialized) binding.checklistList else null

    /** The task to focus once the list shows it (after a change), -1: the "+" row. */
    private var pendingFocusTaskId: Int? = null

    private var pendingFocusPosition = -1

    private var startAddingWhenLoaded = false

    override fun focusNote() {
        if (!::binding.isInitialized || !binding.root.isShown) {
            return
        }

        if (binding.noteLockedLayout.visibility == View.VISIBLE) {
            binding.noteLockedShow.requestFocus()
            return
        }

        val list = binding.checklistList
        if (list.focusedChild == null) {
            // first task, or "+ Add items" in an empty checklist
            list.focusItem(0)
        }
    }

    /** A new checklist starts with adding items. */
    fun startAdding() {
        if (note == null) {
            startAddingWhenLoaded = true
        } else {
            addTasks()
        }
    }

    private fun addTasks() {
        DpadAddTasksDialog(requireActivity()) { title ->
            val id = (tasks.maxOfOrNull { it.id } ?: 0) + 1
            val task = Task(id, System.currentTimeMillis(), title, false)
            if (config?.addNewChecklistItemsTop == true) {
                tasks.add(0, task)
            } else {
                tasks.add(task)
            }
            // the focus stays on "+ Add items", the next OK adds more
            pendingFocusTaskId = -1
            saveNote()
            setupAdapter()
        }
    }

    override fun dpadTaskLongPressed(task: Task) {
        (activity as? MainActivity)?.onOkReleased { showTaskActions(task) }
    }

    private fun showTaskActions(task: Task) {
        val list = binding.checklistList
        val anchor = list.focusedChild ?: list
        val canMove = !task.isDone || config?.moveDoneChecklistItems == false
        requireContext().dpadPopupMenu(anchor).apply {
            menu.add(0, R.id.cab_rename, 0, org.fossify.commons.R.string.rename)
            if (canMove) {
                menu.add(0, R.id.cab_move_to_top, 1, org.fossify.commons.R.string.move_to_top)
                menu.add(0, R.id.cab_move_to_bottom, 2, org.fossify.commons.R.string.move_to_bottom)
            }
            menu.add(0, R.id.cab_delete, 3, org.fossify.commons.R.string.delete)
            setOnMenuItemClickListener {
                when (it.itemId) {
                    R.id.cab_rename -> {
                        pendingFocusTaskId = task.id
                        editTask(task) {}
                    }
                    R.id.cab_move_to_top -> {
                        pendingFocusTaskId = task.id
                        moveTasksToTop(listOf(task.id))
                    }
                    R.id.cab_move_to_bottom -> {
                        pendingFocusTaskId = task.id
                        moveTasksToBottom(listOf(task.id))
                    }
                    R.id.cab_delete -> {
                        // the next task (or the one before the last) takes the focus
                        val items = getTasksAdapter().currentList
                        val index = items.indexOf(task)
                        val next = (items.getOrNull(index + 1) ?: items.getOrNull(index - 1)) as? Task
                        pendingFocusTaskId = next?.id ?: -1
                        deleteTasks(listOf(task))
                    }
                }
                true
            }
            show()
        }
    }

    private fun focusPendingTask() {
        if (pendingFocusPosition >= 0) {
            val position = pendingFocusPosition.coerceAtMost(getTasksAdapter().currentList.size)
            pendingFocusPosition = -1
            binding.checklistList.post { binding.checklistList.focusItem(position) }
            return
        }

        val id = pendingFocusTaskId ?: return
        pendingFocusTaskId = null
        val list = binding.checklistList
        val items = getTasksAdapter().currentList
        val position = if (id == -1) items.size else items.indexOfFirst { it is Task && it.id == id }.takeIf { it >= 0 } ?: items.size
        list.post { list.focusItem(position) }
    }

    private fun itemClicked(item: Any) {
        // a checked task can move down (or into the collapsed "checked" part): the focus stays at its place
        pendingFocusPosition = binding.checklistList.focusedAdapterPosition()
        when (item) {
            is Task -> {
                val index = tasks.indexOf(item)
                if (index != -1) {
                    tasks[index] = item.copy(isDone = !item.isDone)
                    saveAndReload()
                }
            }

            is CompletedTasks -> {
                expanded = !expanded
                setupAdapter()
            }
        }
    }

    private fun saveNote(callback: () -> Unit = {}) {
        if (note == null) {
            return
        }

        if (note!!.path.isNotEmpty() && !note!!.path.startsWith("content://") && !File(note!!.path).exists()) {
            return
        }

        if (context == null || activity == null) {
            return
        }

        if (note != null) {
            note!!.value = getTasks()

            ensureBackgroundThread {
                saveNoteValue(note!!, note!!.value)
                context?.updateWidgets()
                activity?.runOnUiThread(callback)
            }
        }
    }

    fun removeCheckedItems() {
        tasks = tasks.filter { !it.isDone }.toMutableList()
        saveNote()
        setupAdapter()
    }

    fun uncheckAllItems() {
        tasks = tasks.map { it.copy(isDone = false) }.toMutableList()
        saveAndReload()
    }

    private fun updateUIVisibility() {
        binding.apply {
            // an empty checklist still has its "+ Add items" row
            fragmentPlaceholder.beGone()
            fragmentPlaceholder2.beGone()
            checklistList.beVisible()
        }
    }

    fun getTasks() = Gson().toJson(tasks)

    override fun editTask(task: Task, callback: () -> Unit) {
        EditTaskDialog(activity as SimpleActivity, task.title) { title ->
            val editedTask = task.copy(title = title)
            val index = tasks.indexOf(task)
            tasks[index] = editedTask
            saveAndReload()
            callback()
        }
    }

    override fun deleteTasks(tasksToDelete: List<Task>) {
        tasks.removeAll(tasksToDelete)
        saveAndReload()
    }

    override fun moveTask(fromPosition: Int, toPosition: Int) {
        switchToCustomSorting()

        val sortableIndices = mutableListOf<Int>()
        val checkedCanBeMoved = config?.moveDoneChecklistItems == false
        for (i in 0 until tasks.size) {
            if (checkedCanBeMoved || !tasks[i].isDone) {
                sortableIndices.add(i)
            }
        }

        if (fromPosition < toPosition) {
            for (i in fromPosition until toPosition) {
                val toMoveIndex = sortableIndices[i]
                if (i + 1 < sortableIndices.size) {
                    val headingIndex = sortableIndices[i + 1]
                    tasks.swap(toMoveIndex, headingIndex)
                }
            }
        } else {
            for (i in fromPosition downTo toPosition + 1) {
                val toMoveIndex = sortableIndices[i]
                val headingIndex = sortableIndices[i - 1]
                tasks.swap(toMoveIndex, headingIndex)
            }
        }

        saveNote()
        setupAdapter()
    }

    override fun moveTasksToTop(taskIds: List<Int>) {
        moveTasks(taskIds.reversed(), targetPosition = 0)
    }

    override fun moveTasksToBottom(taskIds: List<Int>) {
        moveTasks(taskIds, targetPosition = tasks.lastIndex)
    }

    private fun moveTasks(taskIds: List<Int>, targetPosition: Int) {
        switchToCustomSorting()
        taskIds.forEach { id ->
            val position = tasks.indexOfFirst { it.id == id }
            if (position != -1) {
                tasks.move(position, targetPosition)
            }
        }

        saveAndReload()
    }

    override fun saveAndReload() {
        saveNote {
            loadNoteById(noteId)
        }
    }

    private fun switchToCustomSorting() {
        val config = activity?.config ?: return
        if (config.hasOwnSorting(noteId) == true) {
            config.saveOwnSorting(noteId, SORT_BY_CUSTOM)
        } else {
            config.sorting = SORT_BY_CUSTOM
        }
    }

    private fun FragmentChecklistBinding.toCommonBinding(): CommonNoteBinding = this.let {
        object : CommonNoteBinding {
            override val root: View = it.root
            override val noteLockedLayout: View = it.noteLockedLayout
            override val noteLockedImage: ImageView = it.noteLockedImage
            override val noteLockedLabel: TextView = it.noteLockedLabel
            override val noteLockedShow: TextView = it.noteLockedShow
        }
    }
}
