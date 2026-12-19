package ru.albertabdullin.todooshka.presentation.value_object

import java.time.LocalDate

data class DatePickerArgs(
    val firstDate: LocalDate,
    val lastDate: LocalDate,
    val selectedDate: LocalDate,
)
