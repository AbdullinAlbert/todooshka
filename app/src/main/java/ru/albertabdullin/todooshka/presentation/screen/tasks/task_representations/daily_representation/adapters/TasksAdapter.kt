package ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import ru.albertabdullin.todooshka.databinding.SimpleTaskFormItemBinding
import ru.albertabdullin.todooshka.presentation.screen.tasks.model.TaskUi


class TasksAdapter(
    private val taskEventListener: TaskEventListener,
    private val isActiveTask: (TaskUi) -> Boolean,
    private val windowProvider: () -> Window
) : ListAdapter<TaskUi, TasksAdapter.TaskViewHolder>(TaskDiffCallback) {

    private val simpleTaskViewType = 0
    private val groupTaskViewType = 1

    enum class Payload {
        FOCUS_CHANGE, DESCRIPTION_CHANGE
    }

    override fun getItemViewType(position: Int): Int {
        val task = getItem(position)
        return if (task.isGroupTask) groupTaskViewType else simpleTaskViewType
    }

    init {
        setHasStableIds(true)
    }

    override fun getItemId(position: Int): Long {
        return getItem(position).id.toLong()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup, viewType: Int
    ): TaskViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            simpleTaskViewType -> {
                val binding = SimpleTaskFormItemBinding.inflate(inflater, parent, false)
                SimpleTaskViewHolder(binding)
            }

            else -> error("Неизвестный viewType: $viewType")

        }

    }

    override fun onBindViewHolder(
        holder: TaskViewHolder, position: Int
    ) {
        holder.bind(getItem(position))
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int, payloads: List<Any?>) {
        if (payloads.isEmpty()) holder.bind(getItem(position))
        val changes = payloads.filterIsInstance<Set<Payload>>().flatten().toSet()
        holder.bind(getItem(position), changes)
    }

    inner class SimpleTaskViewHolder(private val binding: SimpleTaskFormItemBinding) :
        TaskViewHolder(binding.root) {
        override fun bind(task: TaskUi) {
            binding.simpleTaskForm.init(task)
            binding.simpleTaskForm.onCompleteTask = {
                taskEventListener.onCompleteTask(task.id)
            }
            binding.simpleTaskForm.onRequestFocusAtTaskDescription = { hasFocus ->
                taskEventListener.onFocusChangeListener(task.id, hasFocus)
            }
            binding
            binding.simpleTaskForm.onEditTextClickListener = {
                taskEventListener.onEditTextClickListener(task.id)
            }
            binding.simpleTaskForm.setOnSettingsButtonClickListener {
                taskEventListener.onSettingsClick(task)
            }
            binding.simpleTaskForm.onSubmitTask =
                { submittedTaskDescriptionPart1, submittedTaskDescriptionPart2 ->
                    taskEventListener.onSubmitTask(
                        task.id, submittedTaskDescriptionPart1, submittedTaskDescriptionPart2
                    )
                }
            binding.simpleTaskForm.onDeleteTaskClick =
                { taskEventListener.onDeleteTask(task.id, it) }
            binding.simpleTaskForm.onTextChanged =
                { text -> taskEventListener.onTaskDescriptionChanged(task.id, text) }
            focusSettings(task)
        }

        private fun focusSettings(task: TaskUi) {
            binding.simpleTaskForm.setFocusableInTouchModeForEditText(task.focusable)
            if (isActiveTask(task)) {
                binding.simpleTaskForm.requestFocusOnTask(task.selectionPosition, windowProvider())
            } else {
                binding.simpleTaskForm.clearFocusOnTask()
            }
        }

        override fun bind(task: TaskUi, payloads: Set<Payload>) {
            if (Payload.DESCRIPTION_CHANGE in payloads) {
                binding.simpleTaskForm.init(task)
            }
            if (Payload.FOCUS_CHANGE in payloads) {
                focusSettings(task)
            }
        }

    }

    open class TaskViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        open fun bind(task: TaskUi) {}

        open fun bind(task: TaskUi, payloads: Set<Payload>) {}
    }

    private object TaskDiffCallback : DiffUtil.ItemCallback<TaskUi>() {
        override fun areItemsTheSame(
            oldItem: TaskUi, newItem: TaskUi
        ): Boolean {
            Log.d(
                TasksAdapter::class.simpleName,
                "areItemsTheSame: oldItem = $oldItem, newItem = $newItem"
            )
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: TaskUi, newItem: TaskUi
        ): Boolean {
            Log.d(
                TasksAdapter::class.simpleName,
                "areContentsTheSame: oldItem = $oldItem, newItem = $newItem"
            )
            return oldItem == newItem
        }

        override fun getChangePayload(oldItem: TaskUi, newItem: TaskUi): Any? {
            if (oldItem == newItem) return null
            Log.d(
                TasksAdapter::class.simpleName,
                "getChangePayload: oldItem = $oldItem, newItem = $newItem"
            )
            return buildSet {
                if (oldItem.description != newItem.description && oldItem.descriptionVersion != newItem.descriptionVersion) {
                    add(Payload.DESCRIPTION_CHANGE)
                }
                if (oldItem.focusable != newItem.focusable) add(Payload.FOCUS_CHANGE)
            }
        }
    }
}

interface TaskEventListener {
    fun onSettingsClick(taskUid: TaskUi)
    fun onSubmitTask(
        taskId: Int,
        submittedTaskDescriptionPart1: String,
        submittedTaskDescriptionPart2: String
    )

    fun onCompleteTask(taskId: Int)
    fun onDeleteTask(taskId: Int, taskDescription: String)
    fun onTaskDescriptionChanged(taskId: Int, taskDescription: String)
    fun onEditTextClickListener(taskId: Int)
    fun onFocusChangeListener(taskId: Int, hasFocus: Boolean)
}
