package ru.albertabdullin.todooshka.domain.useCase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.albertabdullin.todooshka.domain.entity.Origin
import ru.albertabdullin.todooshka.domain.entity.Task
import ru.albertabdullin.todooshka.domain.repository.TaskRepository
import java.time.LocalDate

class TasksUseCase(
    private val taskRepository: TaskRepository,
    private val crudTaskResolver: CrudTaskResolver
) {

    fun getTasksDateLeftBound(): Flow<LocalDate> {
        return taskRepository.getTasksDateLeftBound().map { minOf(LocalDate.now(), it) }
    }

    fun getTasks(currentDate: LocalDate): Flow<List<Task>> {
        return taskRepository.getTasks(currentDate).map { tasksList ->
            addEmptyTaskIfNecessary(tasksList, currentDate)
        }
    }

    private fun newTask(
        id: Int,
        startOn: LocalDate,
        description: String = ""
    ): Task {
        return Task(
            id = id,
            origin = Origin.NEW,
            description = description,
            startOn = startOn,
            completedOn = null,
            durationDays = 1,
            sort = 0,
            subtasks = emptyList()
        )
    }

    fun completeTaskAtEditMode(
        currentTasksList: List<Task>,
        taskId: Int,
        isChecked: Boolean,
        startOn: LocalDate
    ): List<Task> {
        val updatedTaskList = currentTasksList.map {
            val completedOn = if (isChecked) LocalDate.now() else null
            if (it.id == taskId) it.copy(completedOn = completedOn) else it
        }
        return addEmptyTaskIfNecessary(updatedTaskList, startOn)
    }

    fun deleteTaskAtEditMode(
        currentTasksList: List<Task>,
        deletedTaskId: Int,
        deletedTaskDescription: String
    ): DeleteTaskResult {
        //попытка удалить первую строку
        if (currentTasksList.size == 1) {
            if (currentTasksList.first().origin == Origin.NEW) return NoTaskDeleted
            val newTask = currentTasksList.first().copy(origin = Origin.NEW)
            return TaskDeleted(
                activeTaskId = newTask.id,
                newTasksList = listOf(newTask),
                selectionPos = -1
            )
        }
        val deletedTaskIndex = currentTasksList.indexOfFirst { task -> task.id == deletedTaskId }
        if (deletedTaskIndex == -1) return NoTaskDeleted
        if (deletedTaskIndex == 0 && deletedTaskDescription.isNotBlank()) return NoTaskDeleted

        //попытка удалить последнюю строку
        //мы не можем удалить последнюю строку, если предпоследняя задача выполнена
        if (deletedTaskIndex == currentTasksList.lastIndex &&
            currentTasksList[deletedTaskIndex - 1].completedOn != null
        ) {
            return NoTaskDeleted
        }

        val activeTaskIndex = if (deletedTaskIndex == 0) 1 else deletedTaskIndex - 1
        val tempList = currentTasksList.toMutableList()
        val newActiveTask = tempList[activeTaskIndex]
        tempList[activeTaskIndex] =
            newActiveTask.copy(description = newActiveTask.description + deletedTaskDescription)
        val selectionPos = if (deletedTaskIndex == 0) 0 else newActiveTask.description.length
        val newTaskList = tempList.filter { task -> task.id != deletedTaskId }
        return TaskDeleted(
            activeTaskId = newActiveTask.id, newTasksList = newTaskList, selectionPos = selectionPos
        )
    }

    fun submitTaskAndCreateNewOneAtEditMode(
        currentTasksList: List<Task>,
        submittedTaskId: Int,
        submittedTaskDescriptionPart1: String,
        submittedTaskDescriptionPart2: String,
        currentDate: LocalDate
    ): SubmitTaskResult {
        //если текущая строка пустая, то ничего не добавляем
        if (submittedTaskDescriptionPart1.isBlank() && submittedTaskDescriptionPart2.isBlank()) return NoTaskAdded

        val newTaskId = currentTasksList.maxOf { task -> task.id } + 1
        val submittedTaskPosition =
            currentTasksList.indexOfFirst { task -> task.id == submittedTaskId }

        if (submittedTaskDescriptionPart1.isBlank()) {
            //если курсор стоит перед первым символом
            return if (submittedTaskPosition == 0 || (currentTasksList[submittedTaskPosition - 1].description.isNotBlank())) {
                addTask(
                    currentTasksList = currentTasksList,
                    submittedTaskPosition = submittedTaskPosition,
                    currentTaskDescription = submittedTaskDescriptionPart2,
                    newTaskPosition = submittedTaskPosition,
                    newTaskId = newTaskId,
                    newTaskDescription = submittedTaskDescriptionPart1,
                    currentDate = currentDate
                )
            } else NoTaskAdded
        } else { //если курсор стоит в середине текста или в конце
            val canAddTask =
                submittedTaskPosition == currentTasksList.lastIndex || submittedTaskDescriptionPart2.isNotBlank() || (currentTasksList[submittedTaskPosition + 1].description.isNotBlank())
            return if (canAddTask) {
                addTask(
                    currentTasksList = currentTasksList,
                    submittedTaskPosition = submittedTaskPosition,
                    currentTaskDescription = submittedTaskDescriptionPart1,
                    newTaskPosition = submittedTaskPosition + 1,
                    newTaskId = newTaskId,
                    newTaskDescription = submittedTaskDescriptionPart2,
                    currentDate = currentDate
                )
            } else NoTaskAdded
        }
    }

    private fun addEmptyTaskIfNecessary(tasksList: List<Task>, startOn: LocalDate): List<Task> {
        val lastItem = tasksList.lastOrNull()
        return if (lastItem == null || lastItem.completedOn != null) {
            val newTaskId = if (lastItem == null) {
                0
            } else {
                tasksList.maxBy { it.id }.id + 1
            }
            tasksList.toMutableList().also { it.add(newTask(newTaskId, startOn)) }
        } else tasksList
    }

    private fun addTask(
        currentTasksList: List<Task>,
        submittedTaskPosition: Int,
        currentTaskDescription: String,
        newTaskPosition: Int,
        newTaskId: Int,
        newTaskDescription: String,
        currentDate: LocalDate
    ): TaskAdded {
        val newTask =
            newTask(id = newTaskId, description = newTaskDescription, startOn = currentDate)
        val tempTasksList = currentTasksList.toMutableList()
        val currentSubmittedTask = tempTasksList[submittedTaskPosition]
        val updatedSubmittedTask = currentSubmittedTask.copy(description = currentTaskDescription)
        tempTasksList[submittedTaskPosition] = updatedSubmittedTask
        tempTasksList.add(newTaskPosition, newTask)
        return TaskAdded(newTasksList = tempTasksList, newTaskId)
    }

    suspend fun saveTasks(
        currentDbSnapshot: List<Task>,
        tasksFromUser: List<Task>,
    ): SaveTaskResult {
        try {
            val result = crudTaskResolver.resolve(
                currentDbSnapshot = currentDbSnapshot,
                tasksFromUser = tasksFromUser
            )
            when (result) {
                is NothingToSave -> return SaveTaskResultNoChanged
                is InvalidData -> return SaveTaskResultInvalidData(result.index)
                is AllowedForDb -> {
                    taskRepository.saveTasks(
                        simpleTasksToAdd = result.tasksToAdd,
                        simpleTasksToUpdate = result.tasksToUpdate,
                        simpleTasksToDelete = result.tasksToDelete
                    )
                    return SaveTaskResultSaved
                }
            }

        } catch (e: Exception) {
            return SaveTaskResultError(errorMessage = e.message ?: "")
        }
    }
}

sealed interface SaveTaskResult

data object SaveTaskResultSaved : SaveTaskResult

data object SaveTaskResultNoChanged : SaveTaskResult

data class SaveTaskResultError(val errorMessage: String) : SaveTaskResult

data class SaveTaskResultInvalidData(val pos: Int) : SaveTaskResult

sealed interface SubmitTaskResult

data class TaskAdded(
    val newTasksList: List<Task>, val newTaskId: Int
) : SubmitTaskResult

data object NoTaskAdded : SubmitTaskResult

sealed interface DeleteTaskResult

data class TaskDeleted(
    val newTasksList: List<Task>, val activeTaskId: Int, val selectionPos: Int
) : DeleteTaskResult

data object NoTaskDeleted : DeleteTaskResult