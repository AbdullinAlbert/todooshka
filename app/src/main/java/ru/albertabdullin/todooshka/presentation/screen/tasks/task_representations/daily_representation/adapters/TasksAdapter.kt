package ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters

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

    private data object TextChangedPayload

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
        if (TextChangedPayload in payloads) return
        super.onBindViewHolder(holder, position, payloads)
    }

    inner class SimpleTaskViewHolder(private val binding: SimpleTaskFormItemBinding) :
        TaskViewHolder(binding.root) {
        override fun bind(task: TaskUi) {
            binding.simpleTaskForm.init(task)
            binding.simpleTaskForm.onRequestFocusAtTaskDescription = { hasFocus ->
                taskEventListener.onFocusChangeListener(task.id, hasFocus)
            }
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
            if (isActiveTask(task)) {
                binding.simpleTaskForm.requestFocusOnTask(task.selectionPosition, windowProvider())
            }
        }
    }

    open class TaskViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        open fun bind(task: TaskUi) {}
    }

    private object TaskDiffCallback : DiffUtil.ItemCallback<TaskUi>() {
        override fun areItemsTheSame(
            oldItem: TaskUi, newItem: TaskUi
        ): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: TaskUi, newItem: TaskUi
        ): Boolean {
            return oldItem == newItem
        }

        override fun getChangePayload(oldItem: TaskUi, newItem: TaskUi): Any? {
            return if (
                (oldItem != newItem) &&
                (oldItem.copy(description = newItem.description) == newItem)
            ) TextChangedPayload else null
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

    fun onDeleteTask(taskId: Int, taskDescription: String)
    fun onTaskDescriptionChanged(taskId: Int, taskDescription: String)
    fun onEditTextClickListener(taskId: Int)
    fun onFocusChangeListener(taskId: Int, hasFocus: Boolean)
}
