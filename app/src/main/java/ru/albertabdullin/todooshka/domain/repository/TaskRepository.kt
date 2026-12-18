package ru.albertabdullin.todooshka.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.albertabdullin.todooshka.domain.entity.Task
import java.time.LocalDate

interface TaskRepository {
    fun getTasksDateLeftBound(): Flow<LocalDate>

    fun getTasks(selectedDate: LocalDate): Flow<List<Task>>

    suspend fun saveTasks(
        simpleTasksToAdd: Collection<Task>,
        simpleTasksToUpdate: Collection<Task>,
        simpleTasksToDelete: Collection<Task>,
    )
}