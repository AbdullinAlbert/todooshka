package ru.albertabdullin.todooshka.data.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.albertabdullin.todooshka.domain.repository.CurrentDateProvider
import java.time.LocalDate

class AndroidCurrentDateProvider(
    context: Context
) : CurrentDateProvider {

    private val _currentDate = MutableStateFlow(LocalDate.now())

    override val currentDate = _currentDate.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            _currentDate.value = LocalDate.now()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED) }

        ContextCompat.registerReceiver(
            context.applicationContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }
}