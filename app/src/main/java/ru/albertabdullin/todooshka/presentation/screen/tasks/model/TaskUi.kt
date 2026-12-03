package ru.albertabdullin.todooshka.presentation.screen.tasks.model

import java.time.LocalDate

data class TaskUi(
    val id: Int,
    val origin: Origin,
    val startOn: LocalDate,
    val durationDays: Int,
    val completedOn: LocalDate?,
    val description: String,
    val descriptionVersion: Int = 0,
    val sort: Int,
    val selectionPosition: Int = -1,
    val subtasks: List<SubtaskUi>,
    val focusable: Boolean,
) {
    val isGroupTask: Boolean
        get() = subtasks.isNotEmpty()

    val isCompleted: Boolean
        get() = completedOn != null
}