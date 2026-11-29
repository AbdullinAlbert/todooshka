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

    companion object {
        fun empty(): TaskUi {
            return TaskUi(
                id = 0,
                origin = Origin.NEW_TASK,
                startOn = LocalDate.now(),
                durationDays = 1,
                completedOn = null,
                description = "",
                sort = 0,
                focusable = false,
                subtasks = emptyList()
            )
        }
    }
}

enum class Origin {
    NEW_TASK, PERSISTED, VIRTUAL
}