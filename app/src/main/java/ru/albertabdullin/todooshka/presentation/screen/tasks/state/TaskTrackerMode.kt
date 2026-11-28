package ru.albertabdullin.todooshka.presentation.screen.tasks.state

enum class TaskTrackerWorkMode {
    READ, EDIT, SEARCH,
}

enum class RepresentationTaskTrackerMode {
    DAILY, WEEKLY;

    fun inverse(): RepresentationTaskTrackerMode {
        return when (this) {
            DAILY -> WEEKLY
            WEEKLY -> DAILY
        }
    }
}

data class TaskTrackerMode(
    val representationTaskTrackerMode: RepresentationTaskTrackerMode = RepresentationTaskTrackerMode.DAILY,
    val taskTrackerWorkMode: TaskTrackerWorkMode = TaskTrackerWorkMode.READ
)
