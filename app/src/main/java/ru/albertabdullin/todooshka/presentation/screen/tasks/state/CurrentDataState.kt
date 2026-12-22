package ru.albertabdullin.todooshka.presentation.screen.tasks.state

class CurrentDataState(
    val oldCurrentDatePosition: Int = Int.MIN_VALUE,
    val newCurrentDatePosition: Int = Int.MIN_VALUE
) {
    val isDefault: Boolean
        get() = oldCurrentDatePosition == Int.MIN_VALUE && newCurrentDatePosition == Int.MIN_VALUE

    val isOldPosDefault: Boolean
        get() = oldCurrentDatePosition == Int.MIN_VALUE

    fun next(newCurrentDatePosition: Int): CurrentDataState {
        return CurrentDataState(
            oldCurrentDatePosition = this.newCurrentDatePosition,
            newCurrentDatePosition = newCurrentDatePosition
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CurrentDataState) return false
        return this.oldCurrentDatePosition == other.oldCurrentDatePosition && this.newCurrentDatePosition == other.newCurrentDatePosition
    }

    override fun hashCode(): Int {
        val result = oldCurrentDatePosition.hashCode()
        return 31 * result + newCurrentDatePosition.hashCode()
    }
}