package ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import ru.albertabdullin.todooshka.databinding.SimpleTaskFormItemBinding
import ru.albertabdullin.todooshka.presentation.screen.tasks.model.TaskUi


class TasksAdapter(
    private val taskEventListener: TaskEventListener,
    private val isActiveTask: (TaskUi) -> Boolean,
) : ListAdapter<TaskUi, TasksAdapter.TaskViewHolder>(TaskDiffCallback) {

    private val simpleTaskViewType = 0
    private val groupTaskViewType = 1

    enum class Payload {
        FOCUS_CHANGE,
        DESCRIPTION_CHANGE,
        CHECK_CHANGED,
        SELECTION_POSITION_CHANGED,
        INVALID_FLAG_CHANGED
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
        else {
            val changes = payloads.filterIsInstance<Set<Payload>>().flatten().toSet()
            holder.bind(getItem(position), changes)
        }
    }

    inner class SimpleTaskViewHolder(private val binding: SimpleTaskFormItemBinding) :
        TaskViewHolder(binding.root) {
        override fun bind(task: TaskUi) {
            binding.simpleTaskForm.setTaskDescription(task.description)
            binding.simpleTaskForm.setInvalidFlag(task.isInvalid)
            binding.simpleTaskForm.setCheckTask(task.isCompleted)
            binding.simpleTaskForm.onKeyboardRequestListener = { view ->
                taskEventListener.onTaskRequestKeyboard(view)
            }
            binding.simpleTaskForm.onCheckTaskClick = { isChecked ->
                taskEventListener.onCompleteTask(task.id, isChecked, bindingAdapterPosition)
            }
            binding.simpleTaskForm.onTaskDescriptionFocusChangeListener = { hasFocus ->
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
            binding.simpleTaskForm.setFocusableInTouchModeForEditText(task.focusable)
            focusSettings(task)
        }

        private fun focusSettings(task: TaskUi) {
            if (isActiveTask(task)) {
                binding.simpleTaskForm.setSelectionPosition(task.selectionPosition)
            } else {
                binding.simpleTaskForm.clearFocusOnTask()
            }
        }

        override fun bind(task: TaskUi, payloads: Set<Payload>) {
            if (Payload.CHECK_CHANGED in payloads) {
                binding.simpleTaskForm.setCheckTask(task.isCompleted)
            }
            if (Payload.DESCRIPTION_CHANGE in payloads) {
                binding.simpleTaskForm.setTaskDescription(task.description)
            }
            if (Payload.FOCUS_CHANGE in payloads) {
                binding.simpleTaskForm.setFocusableInTouchModeForEditText(task.focusable)
                focusSettings(task)
            }
            if (Payload.SELECTION_POSITION_CHANGED in payloads) {
                focusSettings(task)
            }
            if (Payload.INVALID_FLAG_CHANGED in payloads) {
                binding.simpleTaskForm.setInvalidFlag(task.isInvalid)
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
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(
            oldItem: TaskUi, newItem: TaskUi
        ): Boolean {
            return oldItem == newItem
        }

        override fun getChangePayload(oldItem: TaskUi, newItem: TaskUi): Any {
            return buildSet {
                if (oldItem.completedOn != newItem.completedOn) {
                    add(Payload.CHECK_CHANGED)
                }
                if (oldItem.descriptionVersion != newItem.descriptionVersion) {
                    add(Payload.DESCRIPTION_CHANGE)
                }
                if (oldItem.focusable != newItem.focusable) {
                    add(Payload.FOCUS_CHANGE)
                }
                if (oldItem.selectionPosition != newItem.selectionPosition) {
                    add(Payload.SELECTION_POSITION_CHANGED)
                }
                if (oldItem.isInvalid != newItem.isInvalid) {
                    add(Payload.INVALID_FLAG_CHANGED)
                }
            }
        }
    }
}

interface TaskEventListener {
    fun onSettingsClick(taskUid: TaskUi)
    fun onSubmitTask(
        taskId: Int, submittedTaskDescriptionPart1: String, submittedTaskDescriptionPart2: String
    )

    fun onTaskRequestKeyboard(view: View)
    fun onCompleteTask(taskId: Int, isChecked: Boolean, position: Int)
    fun onDeleteTask(taskId: Int, taskDescription: String)
    fun onTaskDescriptionChanged(taskId: Int, taskDescription: String)
    fun onEditTextClickListener(taskId: Int)
    fun onFocusChangeListener(taskId: Int, hasFocus: Boolean)
}
