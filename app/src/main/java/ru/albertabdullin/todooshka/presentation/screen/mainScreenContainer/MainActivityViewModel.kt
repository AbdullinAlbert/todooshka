package ru.albertabdullin.todooshka.presentation.screen.mainScreenContainer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import ru.albertabdullin.todooshka.presentation.value_object.Message

class MainActivityViewModel : ViewModel() {

    private val _message = MutableSharedFlow<Message>()
    val message: SharedFlow<Message> = _message
    private val _bottomNavigationCardTopCoordinate = MutableStateFlow(0)
    val bottomNavigationCardTopCoordinate: StateFlow<Int> = _bottomNavigationCardTopCoordinate

    private val _tasksListTopPadding = MutableStateFlow(0)
    val tasksListTopPadding: StateFlow<Int> = _tasksListTopPadding

    fun bottomNavigationCardTopCoordinateIsChange(topCoordinate: Int) {
        viewModelScope.launch {
            _bottomNavigationCardTopCoordinate.emit(topCoordinate)
        }
    }

    fun tasksListPaddingTopIsUpdated(padding: Int) {
        viewModelScope.launch {
            _tasksListTopPadding.emit(padding)
        }
    }

    fun bottomNavigationCardTopCoordinateIsHandled() {
        viewModelScope.launch {
            _bottomNavigationCardTopCoordinate.emit(0)
        }
    }

    fun sendMessage(message: Message) {
        viewModelScope.launch {
            _message.emit(message)
        }
    }
}