package ru.albertabdullin.todooshka.presentation.screen.tasks.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted.Companion.Eagerly
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.albertabdullin.todooshka.domain.date_operations.DailyDateRange
import ru.albertabdullin.todooshka.domain.date_operations.LAST_AVAILABLE_DATE
import ru.albertabdullin.todooshka.domain.repository.CurrentDateProvider
import ru.albertabdullin.todooshka.domain.useCase.TasksUseCase
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.CurrentDataState
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.DailyDatesDataContextState
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.TaskTrackerMode
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.TaskTrackerWorkMode
import ru.albertabdullin.todooshka.presentation.value_object.DatePickerArgs
import ru.albertabdullin.todooshka.presentation.value_object.DateSelectionChangedArgs
import java.time.LocalDate


class TaskContainerViewModel(
    private val tasksUseCase: TasksUseCase,
    private val currentDateProvider: CurrentDateProvider,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _taskTrackerMode = MutableStateFlow(TaskTrackerMode())
    val taskTrackerMode: StateFlow<TaskTrackerMode> = _taskTrackerMode

    private val _openCalendarEvent = MutableSharedFlow<DatePickerArgs>(
        replay = 0, extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val openCalendarEvent: SharedFlow<DatePickerArgs> = _openCalendarEvent

    private val _appBarItemMenuEvent = MutableSharedFlow<AppBarItemMenuEvent>(
        replay = 0, extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val appBarItemMenuEvent: SharedFlow<AppBarItemMenuEvent> = _appBarItemMenuEvent

    private val _dateTabBottomCoordinate = MutableStateFlow(-1)
    val dateTabBottomCoordinate: StateFlow<Int> = _dateTabBottomCoordinate

    private var _dateSelectionChangedArgs: MutableStateFlow<DateSelectionChangedArgs> =
        savedStateHandle.getMutableStateFlow(SELECTED_DATE_KEY, DateSelectionChangedArgs())

    private var _dailyDateRange = MutableStateFlow(DailyDateRange())

    val dailyDatesDataContextState: Flow<DailyDatesDataContextState> =
        _dailyDateRange.combine(_dateSelectionChangedArgs) { dailyDateRange, args ->
            DailyDatesDataContextState(args, dailyDateRange)
        }.filter {
            it.isCurrentSelectedPositionAtRange
        }.stateIn(
            scope = viewModelScope, started = Eagerly, initialValue = DailyDatesDataContextState()
        ).filter { !it.dateRange.isDefault }

    private val _currentDatePosition = MutableStateFlow(CurrentDataState())
    val currentDatePosition: StateFlow<CurrentDataState> = _currentDatePosition

    init {
        viewModelScope.launch {
            tasksUseCase.getTasksDateLeftBound().collect { leftDateBound ->
                _dailyDateRange.emit(_dailyDateRange.value.next(leftDateBound))

                var newSelectedDate = _dateSelectionChangedArgs.value.currentSelectedDate
                if (newSelectedDate.isBefore(leftDateBound)) {
                    newSelectedDate = leftDateBound
                }

                var correctArgs = _dateSelectionChangedArgs.value
                if (newSelectedDate != _dateSelectionChangedArgs.value.currentSelectedDate) {
                    correctArgs = _dateSelectionChangedArgs.value.next(newSelectedDate)
                    _dateSelectionChangedArgs.emit(correctArgs)
                }
            }
        }
        viewModelScope.launch {
            currentDateProvider.currentDate.combine(_dailyDateRange) { currentDate, dailyDateRange ->
                if (dailyDateRange.isDefault) null
                else dailyDateRange.positionOf(currentDate)
            }
                .filterNotNull()
                .distinctUntilChanged()
                .collect { currentDatePosition ->
                    val newState = _currentDatePosition.value.next(currentDatePosition)
                    _currentDatePosition.emit(newState)
                }
        }
    }

    fun updateDateTabBottomCoordinate(dateBottomCoordinate: Int) {
        viewModelScope.launch {
            _dateTabBottomCoordinate.emit(dateBottomCoordinate)
        }
    }

    fun onNewDateIsSelected(newSelectedDate: LocalDate) {
        if (_dateSelectionChangedArgs.value.currentSelectedDate == newSelectedDate) return
        val newState = _dateSelectionChangedArgs.value.next(newSelectedDate)
        viewModelScope.launch {
            _dateSelectionChangedArgs.emit(newState)
        }
    }

    fun onNewPageIsSelected(newPagePosition: Int) {
        onNewDateIsSelected(_dailyDateRange.value.dateAt(newPagePosition))
    }

    fun isSelectedDate(localDate: LocalDate): Boolean {
        return localDate.isEqual(_dateSelectionChangedArgs.value.currentSelectedDate)
    }

    fun isCurrentDate(localDate: LocalDate): Boolean {
        return currentDateProvider.currentDate.value.isEqual(localDate)
    }

    fun openCalendarDialogButtonIsClicked() {
        viewModelScope.launch {
            _openCalendarEvent.emit(
                DatePickerArgs(
                    firstDate = _dailyDateRange.value.currentFirstDate,
                    lastDate = LAST_AVAILABLE_DATE,
                    selectedDate = _dateSelectionChangedArgs.value.currentSelectedDate
                )
            )
        }
    }

    fun onTaskTrackerRepresentationChanged() {
        val newRepresentation = _taskTrackerMode.value.representationTaskTrackerMode.inverse()
        viewModelScope.launch {
            _taskTrackerMode.emit(
                _taskTrackerMode.value.copy(representationTaskTrackerMode = newRepresentation)
            )
        }
    }

    fun onBackToReadModeButtonWasClicked() {
        viewModelScope.launch {
            _appBarItemMenuEvent.emit(BackButtonIsClicked)
        }
    }

    fun onSaveButtonWasClicked() {
        viewModelScope.launch {
            _appBarItemMenuEvent.emit(SaveButtonIsClicked)
        }
    }

    fun onTasksSaved() {
        viewModelScope.launch {
            _taskTrackerMode.emit(
                _taskTrackerMode.value.copy(taskTrackerWorkMode = TaskTrackerWorkMode.READ)
            )
        }
    }

    fun onClickAtTask() {
        viewModelScope.launch {
            _taskTrackerMode.emit(
                _taskTrackerMode.value.copy(taskTrackerWorkMode = TaskTrackerWorkMode.EDIT)
            )
        }
    }

    companion object {
        private const val SELECTED_DATE_KEY = "SELECTED_DATE_KEY"

        fun factory(
            tasksUseCase: TasksUseCase,
            currentDateProvider: CurrentDateProvider,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TaskContainerViewModel(
                    tasksUseCase = tasksUseCase,
                    currentDateProvider = currentDateProvider,
                    savedStateHandle = createSavedStateHandle()
                )
            }
        }
    }

}

sealed interface AppBarItemMenuEvent

data object BackButtonIsClicked : AppBarItemMenuEvent
data object SaveButtonIsClicked : AppBarItemMenuEvent