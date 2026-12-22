package ru.albertabdullin.todooshka.presentation.screen.tasks.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import ru.albertabdullin.todooshka.domain.entity.Subtask
import ru.albertabdullin.todooshka.domain.entity.Task
import ru.albertabdullin.todooshka.domain.repository.CurrentDateProvider
import ru.albertabdullin.todooshka.domain.useCase.EmptyTaskEnsurer
import ru.albertabdullin.todooshka.domain.useCase.NoTaskDeleted
import ru.albertabdullin.todooshka.domain.useCase.NothingToSave
import ru.albertabdullin.todooshka.domain.useCase.SaveTaskResultError
import ru.albertabdullin.todooshka.domain.useCase.SaveTaskResultInvalidData
import ru.albertabdullin.todooshka.domain.useCase.SaveTaskResultSaved
import ru.albertabdullin.todooshka.domain.useCase.TaskAdded
import ru.albertabdullin.todooshka.domain.useCase.TaskDeleted
import ru.albertabdullin.todooshka.domain.useCase.TaskSorter
import ru.albertabdullin.todooshka.domain.useCase.TasksUseCase
import ru.albertabdullin.todooshka.presentation.screen.tasks.model.Origin
import ru.albertabdullin.todooshka.presentation.screen.tasks.model.SubtaskUi
import ru.albertabdullin.todooshka.presentation.screen.tasks.model.TaskUi
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.TaskTrackerWorkMode
import ru.albertabdullin.todooshka.presentation.value_object.Message
import java.time.LocalDate
import ru.albertabdullin.todooshka.domain.entity.Origin as DomainOrigin

@OptIn(ExperimentalCoroutinesApi::class)
class DailyTasksPageViewModel(
    private val tasksUseCase: TasksUseCase,
    private val taskSorter: TaskSorter,
    private val emptyTaskEnsurer: EmptyTaskEnsurer,
    private val dateForPage: LocalDate,
    private val currentDateProvider: CurrentDateProvider,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _tasksList = MutableStateFlow<List<TaskUi>>(emptyList())
    val taskList: StateFlow<List<TaskUi>> = _tasksList

    private val _message = MutableSharedFlow<Message>()
    val message: SharedFlow<Message> = _message

    private val defaultActiveTaskId = -1
    private var activeTaskId: Int
        get() = savedStateHandle.get<Int>(ACTIVE_TASK_ID_KEY) ?: defaultActiveTaskId
        set(value) {
            savedStateHandle[ACTIVE_TASK_ID_KEY] = value
        }
    private var dbSnapshotTasks: List<Task> = emptyList()

    private val _saveTasksResultEvents = MutableStateFlow<SaveTasksResultEvent>(SaveTasksResultStub)
    val saveTasksResultEvents: StateFlow<SaveTasksResultEvent> = _saveTasksResultEvents

    init {
        viewModelScope.launch {
            currentDateProvider.currentDate
                .flatMapLatest {
                    tasksUseCase.getTasks(dateForPage)
                }
                .collect { domainTasks ->
                    dbSnapshotTasks = domainTasks
                    _tasksList.emit(
                        createNewTaskUiList(
                            newDomainTaskList = domainTasks,
                            hasFocus = false
                        )
                    )
                }
        }
    }


    fun onClickAtTask(taskId: Int) {
        activeTaskId = taskId
    }

    fun onTaskWorkEditMode() {
        val isFocusableList = _tasksList.value.any { it.focusable }
        if (isFocusableList) return
        val focusableTaskList = _tasksList.value.map { it.copy(focusable = true) }
        viewModelScope.launch {
            _tasksList.emit(focusableTaskList)
        }
    }

    fun getActiveTaskPosition(): Int {
        return _tasksList.value.indexOfFirst { task -> task.id == activeTaskId }
    }

    fun isActiveTask(task: TaskUi): Boolean {
        return task.id == activeTaskId
    }

    fun onTaskDescriptionChanged(taskId: Int, taskDescription: String) {
        val tempList = _tasksList.value.toMutableList()
        val taskIndex = tempList.indexOfFirst { task -> task.id == taskId }
        if (taskIndex == -1) return
        val updatedTask = tempList[taskIndex].copy(description = taskDescription)
        tempList[taskIndex] = updatedTask
        viewModelScope.launch {
            _tasksList.emit(tempList)
        }
    }

    fun onTaskSubmitted(
        taskId: Int, taskDescriptionPart1: String, taskDescriptionPart2: String
    ) {
        val result = tasksUseCase.submitTaskAndCreateNewOneAtEditMode(
            _tasksList.value.map { it.toDomain() },
            taskId,
            taskDescriptionPart1,
            taskDescriptionPart2,
            dateForPage
        )
        when (result) {
            is TaskAdded -> {
                activeTaskId = result.newTaskId
                val hasFocus = _tasksList.value.any { it.focusable }
                val newTaskUiList = createNewTaskUiList(
                    newDomainTaskList = result.newTasksList, hasFocus = hasFocus
                )
                viewModelScope.launch {
                    _tasksList.emit(newTaskUiList)
                }
            }

            else -> Unit
        }
    }

    fun onFocusChangeListener(taskId: Int, hasFocus: Boolean, workMode: TaskTrackerWorkMode) {
        if (workMode == TaskTrackerWorkMode.READ) return
        if (hasFocus) activeTaskId = taskId
    }

    fun onTaskCompleted(taskId: Int, isChecked: Boolean, workMode: TaskTrackerWorkMode) {
        val updatedTaskList = _tasksList.value.map {
            val completedOn = if (isChecked) LocalDate.now() else null
            if (it.id == taskId) it.copy(completedOn = completedOn) else it
        }
        when (workMode) {
            TaskTrackerWorkMode.READ -> {
                viewModelScope.launch {
                    saveTasks(updatedTaskList)
                }
            }

            TaskTrackerWorkMode.EDIT -> {
                viewModelScope.launch {
                    _tasksList.emit(
                        createNewTaskUiList(
                            newDomainTaskList = updatedTaskList.map { it.toDomain() },
                            hasFocus = true
                        )
                    )
                }
            }

            TaskTrackerWorkMode.SEARCH -> TODO()
        }
    }

    fun onTaskDeleted(taskId: Int, taskDescription: String) {
        val result = tasksUseCase.deleteTaskAtEditMode(
            currentTasksList = _tasksList.value.map { it.toDomain() },
            deletedTaskId = taskId,
            deletedTaskDescription = taskDescription
        )
        when (result) {
            is TaskDeleted -> {
                activeTaskId = result.activeTaskId
                val hasFocus = _tasksList.value.any { it.focusable }
                val newTaskUiList = createNewTaskUiList(
                    selectionPos = result.selectionPos,
                    newDomainTaskList = result.newTasksList,
                    hasFocus = hasFocus
                )
                viewModelScope.launch {
                    _tasksList.emit(newTaskUiList)
                }
            }

            is NoTaskDeleted -> Unit
        }
    }

    fun onBackButtonIsClicked() {
        activeTaskId = defaultActiveTaskId
        viewModelScope.launch {
            _tasksList.emit(
                createNewTaskUiList(
                    newDomainTaskList = dbSnapshotTasks,
                    hasFocus = false
                )
            )
            _saveTasksResultEvents.emit(TasksSavingSuccess)
        }
    }

    fun onSaveTasksButtonIsClicked() {
        viewModelScope.launch {
            saveTasks(tasksFromUser = _tasksList.value)
        }
    }

    private suspend fun saveTasks(tasksFromUser: List<TaskUi>) {
        activeTaskId = defaultActiveTaskId
        val domainTasksFromUser = tasksFromUser.map { it.toDomain() }
        val result = tasksUseCase.saveTasks(
            currentDbSnapshot = dbSnapshotTasks,
            tasksFromUser = domainTasksFromUser
        )
        when (result) {
            is SaveTaskResultError -> _message.emit(Message.SAVE_TASKS_RESULT_ERROR)
            is NothingToSave -> {
                _tasksList.emit(
                    createNewTaskUiList(
                        newDomainTaskList = dbSnapshotTasks,
                        hasFocus = false
                    )
                )
                _saveTasksResultEvents.emit(TasksSavingSuccess)
            }

            is SaveTaskResultSaved -> _saveTasksResultEvents.emit(TasksSavingSuccess)
            is SaveTaskResultInvalidData -> {
                val updatedList = _tasksList.value.map {
                    if (result.invalidTasks.contains(it.id)) {
                        it.copy(isInvalid = true)
                    } else it
                }
                _tasksList.emit(updatedList)
                _message.emit(Message.SAVE_TASKS_RESULT_INVALID_DATA)
            }
        }
    }


    fun saveTaskResultEventIsHandled() {
        viewModelScope.launch {
            _saveTasksResultEvents.emit(SaveTasksResultStub)
        }
    }

    private fun createNewTaskUiList(
        selectionPos: Int = -1,
        newDomainTaskList: List<Task>,
        hasFocus: Boolean
    ): List<TaskUi> {
        val helperMapForDescriptionVersion =
            _tasksList.value.associate { it.id to it.descriptionVersion }
        return newDomainTaskList
            .sortTasks()
            .ensureEmptyTask(dateForPage)
            .map { domainTask ->
                val previousUiTask =
                    _tasksList.value.firstOrNull { uiTask -> uiTask.id == domainTask.id }
                val isDescriptionChanged =
                    previousUiTask != null && previousUiTask.description != domainTask.description
                val updateDescriptionVersion = if (isDescriptionChanged) {
                    helperMapForDescriptionVersion.getOrDefault(domainTask.id, 0) + 1
                } else {
                    previousUiTask?.descriptionVersion ?: 0
                }
                val selectionPos = if (selectionPos < 0) selectionPos
                else if (domainTask.id == activeTaskId) selectionPos else 0
                domainTask.toUi(
                    selectionPos = selectionPos,
                    updateDescriptionVersion = updateDescriptionVersion,
                    isFocusable = hasFocus
                )
            }
    }

    private fun Task.toUi(
        selectionPos: Int = 0,
        updateDescriptionVersion: Int = 0,
        isFocusable: Boolean,
    ): TaskUi {
        return TaskUi(
            id = id,
            origin = origin.toUi(),
            description = description,
            startOn = startOn,
            durationDays = durationDays,
            completedOn = completedOn,
            sort = sort,
            descriptionVersion = updateDescriptionVersion,
            selectionPosition = selectionPos,
            subtasks = subtasks.map { it.toUi(updateDescriptionVersion = updateDescriptionVersion) },
            focusable = isFocusable,
            createdAt = createdAt,
            completedAt = completedAt
        )
    }

    private fun DomainOrigin.toUi(): Origin {
        return when (this) {
            DomainOrigin.NEW -> Origin.NEW
            DomainOrigin.PERSISTED -> Origin.PERSISTED
            DomainOrigin.VIRTUAL -> Origin.VIRTUAL
        }
    }

    private fun Origin.toDomain(): DomainOrigin {
        return when (this) {
            Origin.NEW -> DomainOrigin.NEW
            Origin.PERSISTED -> DomainOrigin.PERSISTED
            Origin.VIRTUAL -> DomainOrigin.VIRTUAL
        }
    }

    private fun Subtask.toUi(
        selectionPos: Int = 0, updateDescriptionVersion: Int = 0
    ): SubtaskUi {
        return SubtaskUi(
            id = id,
            origin = origin.toUi(),
            taskId = taskId,
            description = description,
            descriptionVersion = updateDescriptionVersion,
            completedOn = completedOn,
            sort = sort,
            selectionPosition = selectionPos,
            createdAt = createdAt,
            completedAt = completedAt,
        )
    }

    private fun TaskUi.toDomain(): Task {
        return Task(
            id = id,
            origin = origin.toDomain(),
            description = description,
            startOn = startOn,
            completedOn = completedOn,
            durationDays = durationDays,
            sort = sort,
            subtasks = subtasks.map { it.toDomain() },
            createdAt = createdAt,
            completedAt = completedAt
        )
    }

    private fun SubtaskUi.toDomain(): Subtask {
        return Subtask(
            id = id,
            origin = origin.toDomain(),
            taskId = taskId,
            description = description,
            completedOn = completedOn,
            sort = sort,
            createdAt = createdAt,
            completedAt = completedAt,
        )
    }

    private fun List<Task>.sortTasks(): List<Task> {
        return taskSorter.sort(this)
    }

    private fun List<Task>.ensureEmptyTask(dateForPage: LocalDate): List<Task> {
        return emptyTaskEnsurer.ensure(this, dateForPage)
    }

    companion object {
        fun factory(
            tasksUseCase: TasksUseCase,
            taskSorter: TaskSorter,
            emptyTaskEnsurer: EmptyTaskEnsurer,
            dateForPage: LocalDate,
            currentDateProvider: CurrentDateProvider
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                DailyTasksPageViewModel(
                    tasksUseCase = tasksUseCase,
                    taskSorter = taskSorter,
                    emptyTaskEnsurer = emptyTaskEnsurer,
                    dateForPage = dateForPage,
                    currentDateProvider = currentDateProvider,
                    savedStateHandle = createSavedStateHandle()
                )
            }
        }

        private const val ACTIVE_TASK_ID_KEY = "ACTIVE_TASK_ID_KEY"
    }

    sealed interface SaveTasksResultEvent
    data object TasksSavingSuccess : SaveTasksResultEvent
    data object SaveTasksResultStub : SaveTasksResultEvent
}