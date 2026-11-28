package ru.albertabdullin.todooshka.presentation.screen.tasks.state

import ru.albertabdullin.todooshka.domain.date_operations.DailyDateRange
import ru.albertabdullin.todooshka.presentation.screen.tasks.value_object.DateSelectionChangedArgs

data class DailyDatesDataContextState(
    val dateSelectionChangedArgs: DateSelectionChangedArgs = DateSelectionChangedArgs(),
    val dateRange: DailyDateRange = DailyDateRange()
) {
    val isDefault: Boolean
        get() = dateSelectionChangedArgs.isDefault || dateRange.isDefault
}