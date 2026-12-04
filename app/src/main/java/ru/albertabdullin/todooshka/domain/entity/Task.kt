package ru.albertabdullin.todooshka.domain.entity

import java.time.LocalDate

data class Task(
    val id: Int,
    val origin: Origin,
    val description: String,
    val startOn: LocalDate,
    val completedOn: LocalDate?,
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
                startOn = startOn,
                completedOn = null,
                durationDays = 1,
                sort = sort,
                subtasks = emptyList()
            )
        }
    }
}