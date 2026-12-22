package ru.albertabdullin.todooshka.domain.repository

import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

interface CurrentDateProvider {
    val currentDate: StateFlow<LocalDate>
}