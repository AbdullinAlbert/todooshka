package ru.albertabdullin.todooshka.presentation.screen.mainScreenContainer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainActivityViewModel : ViewModel() {
    private val _bottomNavigationCardTopCoordinate = MutableStateFlow(0)
    val bottomNavigationCardTopCoordinate: StateFlow<Int> = _bottomNavigationCardTopCoordinate

    fun bottomNavigationCardTopCoordinateIsChange(topCoordinate: Int) {
        viewModelScope.launch {
            _bottomNavigationCardTopCoordinate.emit(topCoordinate)
        }
    }

    fun bottomNavigationCardTopCoordinateIsHandled() {
        viewModelScope.launch {
            _bottomNavigationCardTopCoordinate.emit(0)
        }
    }
}