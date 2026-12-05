package ru.albertabdullin.todooshka.data.db

import androidx.room3.ColumnTypeConverter
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime

object TypeConverters {
    @ColumnTypeConverter
    fun fromStringToLocalDate(value: String?): LocalDate? {
        return value?.let { LocalDate.parse(it) }
    }

    @ColumnTypeConverter
    fun fromLocalDateToString(value: LocalDate?): String? {
        return value?.toString()
    }

    @ColumnTypeConverter
    fun fromInstantToString(value: Instant): String {
        return value.toString()
    }

    @ColumnTypeConverter
    fun fromStringToInstant(value: String): Instant {
        return Instant.parse(value)
    }

    @ColumnTypeConverter
    fun fromOffsetDateTimeToString(value: OffsetDateTime?): String? {
        return value?.toString()
    }

    @ColumnTypeConverter
    fun fromStringToOffsetDateTime(value: String?): OffsetDateTime? {
        return value?.let { OffsetDateTime.parse(it) }
    }
}