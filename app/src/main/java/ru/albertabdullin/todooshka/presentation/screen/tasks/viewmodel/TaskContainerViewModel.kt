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
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import ru.albertabdullin.todooshka.domain.date_operations.LAST_AVAILABLE_DATE
import ru.albertabdullin.todooshka.domain.useCase.TasksUseCase
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.DailyDatesDataContextState
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.TaskTrackerMode
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.TaskTrackerWorkMode
import ru.albertabdullin.todooshka.presentation.screen.tasks.value_object.DatePickerArgs
import ru.albertabdullin.todooshka.presentation.screen.tasks.value_object.DateSelectionChangedArgs
import java.time.LocalDate


class TaskContainerViewModel(
    private val tasksUseCase: TasksUseCase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _dailyDatesDataContextState = MutableStateFlow(DailyDatesDataContextState())
    val dailyDatesDataContextState: Flow<DailyDatesDataContextState> =
        _dailyDatesDataContextState.filter { !it.isDefault }

    private val _taskTrackerMode = MutableStateFlow(TaskTrackerMode())
    val taskTrackerMode: StateFlow<TaskTrackerMode> = _taskTrackerMode

    private val _openCalendarEvent = MutableSharedFlow<DatePickerArgs>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val openCalendarEvent: SharedFlow<DatePickerArgs> = _openCalendarEvent

    private val _appBarItemMenuEvent = MutableSharedFlow<AppBarItemMenuEvent>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val appBarItemMenuEvent: SharedFlow<AppBarItemMenuEvent> = _appBarItemMenuEvent

    private val _dateTabBottomCoordinate = MutableStateFlow(-1)
    val dateTabBottomCoordinate: StateFlow<Int> = _dateTabBottomCoordinate

    fun dateTabBottomCoordinateIsReceived() {
        viewModelScope.launch {
            _dateTabBottomCoordinate.emit(0)
        }
    }

    private val selectedDateEpochDay
        get(): Long {
            var selectedDate = savedStateHandle[SELECTED_DATE_KEY] as? Long
            if (selectedDate == null) {
                selectedDate = LocalDate.now().toEpochDay()
                savedStateHandle[SELECTED_DATE_KEY] = selectedDate
            }
            return selectedDate
        }


    init {
        viewModelScope.launch {
            tasksUseCase
                .getTasksDateLeftBound()
                .collect { firstDateBound ->
                    val previousFirstDate =
                        _dailyDatesDataContextState.value.dateRange.currentFirstDate
                    val newDateRange = _dailyDatesDataContextState.value.dateRange.copy(
                        previousFirstDate = previousFirstDate,
                        currentFirstDate = firstDateBound
                    )
                    val currentPosition = newDateRange.positionOf(selectedDateEpochDay)
                    val newDateSelectionChangedArgs =
                        _dailyDatesDataContextState.value.dateSelectionChangedArgs.copy(
                            currentSelectedPos = currentPosition
                        )
                    _dailyDatesDataContextState.emit(
                        _dailyDatesDataContextState.value.copy(
                            dateRange = newDateRange,
                            dateSelectionChangedArgs = newDateSelectionChangedArgs
                        )
                    )
                }
        }
    }

    fun updateDateTabBottomCoordinate(dateBottomCoordinate: Int) {
        viewModelScope.launch {
            _dateTabBottomCoordinate.emit(dateBottomCoordinate)
        }
    }

    fun onNewDateIsSelected(selectedDate: LocalDate) {
        val (previousPos, currentPos) = updateSelectedDate(selectedDate) ?: return
        viewModelScope.launch {
            val newValue = _dailyDatesDataContextState.value.copy(
                dateSelectionChangedArgs = DateSelectionChangedArgs(
                    previousPos,
                    currentPos,
                )
            )
            _dailyDatesDataContextState.emit(newValue)
        }
    }

    fun onNewPageIsSelected(newPagePosition: Int) {
        onNewDateIsSelected(_dailyDatesDataContextState.value.dateRange.dateAt(newPagePosition))
    }


    private fun updateSelectedDate(selectedDate: LocalDate): Pair<Int, Int>? {
        if (selectedDate.toEpochDay() == selectedDateEpochDay) return null
        val previousSelectedDayEpoch = selectedDateEpochDay
        val currentSelectedDayEpoch = selectedDate.toEpochDay()
        savedStateHandle[SELECTED_DATE_KEY] = currentSelectedDayEpoch
        return Pair(
            _dailyDatesDataContextState.value.dateRange.positionOf(previousSelectedDayEpoch),
            _dailyDatesDataContextState.value.dateRange.positionOf(currentSelectedDayEpoch)
        )
    }

    fun isSelectedDate(localDate: LocalDate): Boolean {
        val selectedDate = LocalDate.ofEpochDay(selectedDateEpochDay)
        return localDate.isEqual(selectedDate)
    }

    fun openCalendarDialogButtonIsClicked() {
        viewModelScope.launch {
            _openCalendarEvent.emit(
                DatePickerArgs(
                    firstDate = _dailyDatesDataContextState.value.dateRange.currentFirstDate,
                    lastDate = LAST_AVAILABLE_DATE,
                    selectedDate = LocalDate.ofEpochDay(selectedDateEpochDay)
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
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TaskContainerViewModel(
                    tasksUseCase = tasksUseCase,
                    savedStateHandle = createSavedStateHandle()
                )
            }
        }
    }

}

sealed interface AppBarItemMenuEvent

data object BackButtonIsClicked : AppBarItemMenuEvent
data object SaveButtonIsClicked : AppBarItemMenuEvent