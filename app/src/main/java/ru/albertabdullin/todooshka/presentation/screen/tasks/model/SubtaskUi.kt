package ru.albertabdullin.todooshka.presentation.screen.tasks.model

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime

data class SubtaskUi(
    val id: Int,
    val origin: Origin,
    val taskId: Int,
    val description: String,
    val descriptionVersion: Int = 0,
    val completedOn: LocalDate?,
    val sort: Int,
    val selectionPosition: Int,
    val createdAt: Instant,
    val completedAt: OffsetDateTime?,
) {
    val isCompleted: Boolean
        get() = completedOn != null
}
