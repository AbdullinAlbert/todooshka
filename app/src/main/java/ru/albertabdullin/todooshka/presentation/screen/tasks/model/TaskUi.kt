package ru.albertabdullin.todooshka.presentation.screen.tasks.model

import android.hardware.lights.LightState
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
        fun empty(id: Int = 0, focusable: Boolean = false, startOn: LocalDate): TaskUi {
            return TaskUi(
                id = id,
                origin = Origin.NEW,
                startOn = startOn,
                durationDays = 1,
                completedOn = null,
                description = "",
                sort = 0,
                focusable = focusable,
                subtasks = emptyList()
            )
        }
    }
}