package ru.albertabdullin.todooshka.domain.useCase

import ru.albertabdullin.todooshka.domain.entity.Task

class TaskSorter {
    fun sort(tasks: List<Task>): List<Task> {
        return tasks.sortedWith { task1, task2 ->
            if (
                (task1.completedOn == null && task2.completedOn == null) ||
                (task1.completedOn != null && task2.completedOn != null)
            ) task1.sort - task2.sort
            else if (task1.completedOn == null) -1
            else 1
        }
    }
}