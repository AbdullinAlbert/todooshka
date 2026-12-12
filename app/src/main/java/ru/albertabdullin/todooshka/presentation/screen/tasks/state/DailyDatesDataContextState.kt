package ru.albertabdullin.todooshka.presentation.screen.tasks.state

import ru.albertabdullin.todooshka.domain.date_operations.DailyDateRange
import ru.albertabdullin.todooshka.presentation.screen.tasks.value_object.DateSelectionChangedArgs
import java.time.LocalDate

data class DailyDatesDataContextState(
    val dateSelectionChangedArgs: DateSelectionChangedArgs = DateSelectionChangedArgs(),
    val dateRange: DailyDateRange = DailyDateRange()
) {

    val currentSelectedPosition: Int
        get() = dateRange.positionOf(dateSelectionChangedArgs.currentSelectedDate)

    val previousSelectedPosition: Int
        get() = dateRange.positionOf(dateSelectionChangedArgs.previousSelectedDate)

    val isCurrentSelectedPositionAtRange: Boolean
        get() = dateSelectionChangedArgs.currentSelectedDate >= dateRange.currentFirstDate

    val isNeedReceived: Boolean
        get() {
            val r = !dateRange.isDefault && (dateSelectionChangedArgs.previousSelectedDate >= dateRange.currentFirstDate || dateSelectionChangedArgs.previousSelectedDate == LocalDate.MIN)
            return r
        }
}