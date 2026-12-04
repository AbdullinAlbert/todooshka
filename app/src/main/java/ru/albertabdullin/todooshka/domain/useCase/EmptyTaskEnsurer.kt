package ru.albertabdullin.todooshka.domain.useCase

import ru.albertabdullin.todooshka.domain.entity.Task
import java.time.LocalDate

class EmptyTaskEnsurer {
    fun ensure(tasks: List<Task>, dateForPage: LocalDate): List<Task> {
        val firstCompletedTaskIndex = tasks.indexOfFirst { it.completedOn != null }
        //если выполненных задач нет либо все задачи выполнены
        return if (
            (firstCompletedTaskIndex == -1 && tasks.isEmpty()) ||
            firstCompletedTaskIndex == 0 ||
            (firstCompletedTaskIndex > 0 && tasks[firstCompletedTaskIndex - 1].description.isNotEmpty())
        ) {
            val insertIndex = if (firstCompletedTaskIndex == -1) 0 else firstCompletedTaskIndex
            val newTaskId =
                if (firstCompletedTaskIndex == -1) 0 else tasks.maxBy { it.id }.id + 1

            val maxSortNo = tasks.maxOfOrNull { it.sort }

            tasks.toMutableList().also {
                it.add(
                    insertIndex,
                    Task.newTask(
                        id = newTaskId,
                        startOn = dateForPage,
                        sort = if (maxSortNo == null) 0 else maxSortNo + 1
                    )
                )
            }
        } else tasks
    }
}