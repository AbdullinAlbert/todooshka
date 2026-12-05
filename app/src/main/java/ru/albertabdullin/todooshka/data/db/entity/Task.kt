package ru.albertabdullin.todooshka.data.db.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int,
    val description: String,
    val createdAt: Instant,
    val completedAt: OffsetDateTime?,
    val completedOn: LocalDate?,
    val startOn: LocalDate,
    val durationDays: Int,
    val sort: Int
)
