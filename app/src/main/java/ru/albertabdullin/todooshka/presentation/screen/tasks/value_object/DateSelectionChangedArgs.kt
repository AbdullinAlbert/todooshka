package ru.albertabdullin.todooshka.presentation.screen.tasks.value_object

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.time.LocalDate

@Parcelize
class DateSelectionChangedArgs(
    val previousSelectedDate: LocalDate = LocalDate.MIN,
    val currentSelectedDate: LocalDate = LocalDate.now(),
) : Parcelable {
    fun copy(newSelectedDate: LocalDate): DateSelectionChangedArgs {
        return DateSelectionChangedArgs(
            previousSelectedDate = this.currentSelectedDate,
            currentSelectedDate = newSelectedDate
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DateSelectionChangedArgs) return false
        return (this.previousSelectedDate == other.previousSelectedDate).and(this.currentSelectedDate == other.currentSelectedDate)
    }

    override fun hashCode(): Int {
        var result = previousSelectedDate.hashCode()
        result = 31 * result + currentSelectedDate.hashCode()
        return result
    }
}