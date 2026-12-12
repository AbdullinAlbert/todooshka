package ru.albertabdullin.todooshka.domain.date_operations

import java.time.LocalDate
import java.time.temporal.ChronoUnit

class DailyDateRange(
    val previousFirstDate: LocalDate = LocalDate.MIN,
    val currentFirstDate: LocalDate = LocalDate.MIN,
) {
    private val lastDate: LocalDate = LAST_AVAILABLE_DATE

    val isDefault: Boolean
        get() = currentFirstDate == LocalDate.MIN

    val size: Int = ChronoUnit.DAYS.between(currentFirstDate, lastDate).toInt() + 1

    fun dateAt(position: Int): LocalDate {
        return currentFirstDate.plusDays(position.toLong())
    }

    fun positionOf(date: LocalDate): Int {
        return ChronoUnit.DAYS.between(currentFirstDate, date).toInt()
    }

    fun isDateAtRange(date: LocalDate): Boolean {
        return date in currentFirstDate..lastDate
    }

    fun positionOf(dateEpoch: Long): Int {
        val date = LocalDate.ofEpochDay(dateEpoch)
        return ChronoUnit.DAYS.between(currentFirstDate, date).toInt()
    }


    fun getDateRangeChange(): DateRangeChange {
        require(currentFirstDate.isBefore(lastDate))

        if (previousFirstDate == currentFirstDate || previousFirstDate == LocalDate.MIN) {
            return DateRangeChange.None
        }

        return if (currentFirstDate.isBefore(previousFirstDate)) {
            DateRangeChange.InsertedAtStart(
                count = ChronoUnit.DAYS.between(currentFirstDate, previousFirstDate).toInt()
            )
        } else {
            DateRangeChange.RemovedFromStart(
                count = ChronoUnit.DAYS.between(previousFirstDate, currentFirstDate).toInt()
            )
        }
    }

    fun copy(newLeftBoundDate: LocalDate): DailyDateRange {
        return DailyDateRange(
            previousFirstDate = currentFirstDate,
            currentFirstDate = newLeftBoundDate
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DailyDateRange) return false
        return (this.currentFirstDate == other.currentFirstDate).and(this.previousFirstDate == other.previousFirstDate)
    }

    override fun hashCode(): Int {
        var result = previousFirstDate.hashCode()
        result = 31 * result + currentFirstDate.hashCode()
        return result
    }
}