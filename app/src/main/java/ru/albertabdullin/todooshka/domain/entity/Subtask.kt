package ru.albertabdullin.todooshka.domain.entity

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime

data class Subtask(
    val id: Int,
    val origin: Origin,
    val taskId: Int,
    val description: String,
    val completedOn: LocalDate?,
    val createdAt: Instant,
    val completedAt: OffsetDateTime?,
    val sort: Int
)
