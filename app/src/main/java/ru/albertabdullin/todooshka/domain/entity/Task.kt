package ru.albertabdullin.todooshka.domain.entity

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime

data class Task(
    val id: Int,
    val origin: Origin,
    val description: String,
    val createdAt: Instant,
    val startOn: LocalDate,
    val completedOn: LocalDate?,
    val completedAt: OffsetDateTime?,
    val durationDays: Int,
    val sort: Int,
    val subtasks: List<Subtask>
) {
    companion object {
        fun newTask(
            id: Int,
            startOn: LocalDate,
            description: String = "",
            sort: Int
        ): Task {
            return Task(
                id = id,
                origin = Origin.NEW,
                description = description,
                createdAt = Instant.now(),
                startOn = startOn,
                completedOn = null,
                completedAt = null,
                durationDays = 1,
                sort = sort,
                subtasks = emptyList()
            )
        }
    }
}