package ru.albertabdullin.todooshka.domain.useCase

import ru.albertabdullin.todooshka.domain.entity.Origin
import ru.albertabdullin.todooshka.domain.entity.Task

class CrudTaskResolver {
    fun resolve(
        currentDbSnapshot: List<Task>,
        tasksFromUser: List<Task>,
    ): CrudTaskResolverResult {

        val helperCurrentDbSnapshotMap = currentDbSnapshot.associateBy { it.id }

        require(currentDbSnapshot.size == helperCurrentDbSnapshotMap.size) {
            "Duplicate task IDs in the database snapshot"
        }

        val tasksFromUserHelperMap = tasksFromUser.associateBy { it.id }

        require(tasksFromUser.size == tasksFromUserHelperMap.size) {
            "Duplicate task IDs in the tasks from user"
        }

        val invalidTasks = tasksFromUser.filter { it.description.isNotEmpty().and(it.description.isBlank()) }.map { it.id }.toSet()
        if (invalidTasks.isNotEmpty()) return InvalidData(invalidTasks)

        val validTasksFromUser =
            tasksFromUser.filter { !(it.description.isEmpty().and(it.origin == Origin.NEW)) }
        val helperValidTasksFromUserMap = validTasksFromUser.associateBy { it.id }

        val (mapToDelete, mapToUpsert) = partitionTaskListToDeleteAndUpsert(
            currentDbSnapshotMap = helperCurrentDbSnapshotMap,
            validTasksFromUser = helperValidTasksFromUserMap
        )

        val tasksToInsert = resolveTasksToInsert(
            currentDbSnapshot = helperCurrentDbSnapshotMap,
            tasksFromUser = mapToUpsert
        )
        val tasksToUpdate = resolveTasksToUpdate(
            currentDbSnapshot = helperCurrentDbSnapshotMap,
            tasksFromUser = mapToUpsert
        )

        return AllowedForDb(
            tasksToAdd = tasksToInsert,
            tasksToUpdate = tasksToUpdate,
            tasksToDelete = mapToDelete.values
        )
    }

    private fun partitionTaskListToDeleteAndUpsert(
        currentDbSnapshotMap: Map<Int, Task>,
        validTasksFromUser: Map<Int, Task>,
    ): Pair<Map<Int, Task>, Map<Int, Task>> {
        val mapToDelete = currentDbSnapshotMap.filter { dbEntry ->
            val isTaskWithEmptyDescription =
                validTasksFromUser.containsKey(dbEntry.key) && validTasksFromUser[dbEntry.key]!!.description.isEmpty()
            val isDeletedTask = !validTasksFromUser.containsKey(dbEntry.key)
            (isTaskWithEmptyDescription).or(isDeletedTask)
        }
        val mapToInsert =
            validTasksFromUser.filter { userEntry -> !mapToDelete.containsKey(userEntry.key) }
        return Pair(mapToDelete, mapToInsert)
    }

    private fun resolveTasksToInsert(
        currentDbSnapshot: Map<Int, Task>,
        tasksFromUser: Map<Int, Task>,
    ): Collection<Task> {
        return tasksFromUser.filter { userTask -> !currentDbSnapshot.containsKey(userTask.key) }.values
    }

    private fun resolveTasksToUpdate(
        currentDbSnapshot: Map<Int, Task>,
        tasksFromUser: Map<Int, Task>,
    ): Collection<Task> {
        return tasksFromUser.filter { entry ->
            val originalTask = currentDbSnapshot[entry.key]
            originalTask != null && originalTask != entry.value
        }.values
    }

}


sealed interface CrudTaskResolverResult

data class InvalidData(
    val invalidTasks: Set<Int>
) : CrudTaskResolverResult

data class AllowedForDb(
    val tasksToAdd: Collection<Task>,
    val tasksToUpdate: Collection<Task>,
    val tasksToDelete: Collection<Task>
) : CrudTaskResolverResult {
    val isNothingToSave: Boolean
        get() = tasksToAdd.isEmpty() && tasksToUpdate.isEmpty() && tasksToDelete.isEmpty()
}