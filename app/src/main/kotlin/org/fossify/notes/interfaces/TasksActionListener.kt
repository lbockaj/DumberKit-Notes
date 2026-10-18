package org.fossify.notes.interfaces

import org.fossify.notes.models.Task

interface TasksActionListener {
    fun editTask(task: Task, callback: () -> Unit)

    fun deleteTasks(tasksToDelete: List<Task>)

    fun moveTask(fromPosition: Int, toPosition: Int)

    fun moveTasksToTop(taskIds: List<Int>)

    fun moveTasksToBottom(taskIds: List<Int>)

    fun saveAndReload()

    /** DumberKit: OK held on a task, its actions are shown when OK is released. */
    fun dpadTaskLongPressed(task: Task) {}
}
