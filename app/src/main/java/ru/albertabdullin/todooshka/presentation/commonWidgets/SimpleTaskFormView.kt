package ru.albertabdullin.todooshka.presentation.commonWidgets

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.animation.doOnEnd
import androidx.core.content.ContextCompat
import com.google.android.material.checkbox.MaterialCheckBox
import ru.albertabdullin.todooshka.R

class SimpleTaskFormView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    var onSubmitTask: ((String, String) -> Unit)? = null

    var onDeleteTaskClick: ((String) -> Unit)? = null

    var onTextChanged: ((String) -> Unit)? = null

    var onCheckTaskClick: ((Boolean) -> Unit)? = null

    var onTaskDescriptionFocusChangeListener: ((Boolean) -> Unit)? = null

    var onEditTextClickListener: (() -> Unit)? = null

    var onKeyboardRequestListener: ((View) -> Unit)? = null

    private var _taskDescriptionEditText: TaskEditText? = null
    private val taskDescriptionEditText: TaskEditText
        get() = _taskDescriptionEditText!!

    private var _settingsButton: AppCompatImageView? = null
    private val settingsButton: AppCompatImageView
        get() = _settingsButton!!

    private var _checkbox: MaterialCheckBox? = null

    private val checkbox: MaterialCheckBox
        get() = _checkbox!!

    private var isProgrammaticTextChange = true

    private var defaultTaskDescriptionBackground: Drawable?

    private val textWatcher = object : TextWatcher {
        override fun afterTextChanged(s: Editable?) {
            updateTaskFormState()
            if (!isProgrammaticTextChange) {
                if (s != null) onTextChanged?.invoke(s.toString())
            }
        }

        override fun beforeTextChanged(
            s: CharSequence?, start: Int, count: Int, after: Int
        ) {
        }

        override fun onTextChanged(
            s: CharSequence?, start: Int, before: Int, count: Int
        ) {
        }

    }

    init {
        LayoutInflater.from(context).inflate(R.layout.simple_task_form, this, true)

        _taskDescriptionEditText = findViewById(R.id.simple_task_description_form)
        _settingsButton = findViewById(R.id.simple_task_settings)
        _checkbox = findViewById(R.id.simple_task_checkBox)

        defaultTaskDescriptionBackground = taskDescriptionEditText.background

        settingsButton.isEnabled = false
        checkbox.isEnabled = false

        taskDescriptionEditText.onSubmitTask = { part1, part2 ->
            onSubmitTask?.invoke(part1, part2)
        }

        taskDescriptionEditText.onFocusChangeListener =
            OnFocusChangeListener { _, hasFocus ->
                onTaskDescriptionFocusChangeListener?.invoke(
                    hasFocus
                )
            }

        taskDescriptionEditText.setOnClickListener {
            onEditTextClickListener?.invoke()
        }

        taskDescriptionEditText.onDeleteTask = { deletedTaskDescription ->
            onDeleteTaskClick?.invoke(deletedTaskDescription)
        }

        taskDescriptionEditText.addTextChangedListener(textWatcher)

        checkbox.setOnClickListener {
            onCheckTaskClick?.invoke(checkbox.isChecked)
        }
    }

    private fun updateTaskFormState() {
        val taskDescription = taskDescriptionEditText.text?.toString() ?: ""
        val taskDescriptionIsNotBlank = taskDescription.isNotBlank()

        if (taskDescriptionEditText.background != defaultTaskDescriptionBackground) {
            setInvalidFlag(taskDescription.isEmpty().or(taskDescription.isBlank()))
        }

        val taskIsChecked = checkbox.isChecked

        settingsButton.isEnabled = !taskIsChecked && taskDescriptionIsNotBlank
        if (taskDescriptionEditText.text?.isEmpty() ?: true || taskIsChecked) {
            settingsButton.visibility = INVISIBLE
        } else {
            settingsButton.visibility = VISIBLE
        }

        taskDescriptionEditText.isEnabled = !taskIsChecked
        checkbox.isEnabled = taskDescriptionIsNotBlank

        if (taskIsChecked) {
            taskDescriptionEditText.paintFlags =
                taskDescriptionEditText.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            taskDescriptionEditText.paintFlags =
                taskDescriptionEditText.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }
    }

    fun setTaskDescription(description: String) {
        try {
            isProgrammaticTextChange = true
            taskDescriptionEditText.setText(description)
        } finally {
            isProgrammaticTextChange = false
        }
    }

    fun setCheckTask(isChecked: Boolean) {
        checkbox.isChecked = isChecked
        updateTaskFormState()
    }

    fun setFocusableInTouchModeForEditText(isFocusable: Boolean) {
        taskDescriptionEditText.isFocusableInTouchMode = isFocusable
    }

    fun setInvalidFlag(isInvalid: Boolean) {
        if (isInvalid) {
            taskDescriptionEditText.setBackgroundResource(R.drawable.bg_task_description_error)
        } else taskDescriptionEditText.background = defaultTaskDescriptionBackground
    }

    fun setSelectionPosition(selectionPosition: Int) {
        val selection = if (selectionPosition < 0) taskDescriptionEditText.text?.length ?: 0
        else selectionPosition
        taskDescriptionEditText.setSelection(selection)
        onKeyboardRequestListener?.invoke(taskDescriptionEditText)
    }

    fun clearFocusOnTask() {
        taskDescriptionEditText.clearFocus()
    }

    fun setOnSettingsButtonClickListener(clickListener: () -> Unit) {
        val defaultIconColor = ContextCompat.getColor(context, R.color.black)
        val clickedIconColor =
            ContextCompat.getColor(context, R.color.task_settings_icon_button_clicked)

        val defaultButtonBackground = ContextCompat.getColor(context, R.color.white)
        val clickedButtonBackground =
            ContextCompat.getColor(context, R.color.task_settings_background_button_pressed)

        val iconColorAnimator = ValueAnimator.ofArgb(defaultIconColor, clickedIconColor).apply {
            duration = 400
            repeatMode = ValueAnimator.REVERSE
            repeatCount = 1
            addUpdateListener { animator ->
                settingsButton.imageTintList = ColorStateList.valueOf(animator.animatedValue as Int)
            }
        }
        iconColorAnimator.doOnEnd {
            settingsButton.imageTintList = ContextCompat.getColorStateList(
                context, R.color.task_settings_icon_states
            )
        }

        val backgroundButtonAnimator = ValueAnimator.ofArgb(
            defaultButtonBackground, clickedButtonBackground
        ).apply {
            duration = 400
            repeatMode = ValueAnimator.REVERSE
            repeatCount = 1
            addUpdateListener { animator ->
                settingsButton.backgroundTintList =
                    ColorStateList.valueOf(animator.animatedValue as Int)
            }
        }

        settingsButton.setOnClickListener { view ->
            backgroundButtonAnimator.cancel()
            iconColorAnimator.cancel()
            view.animate().cancel()

            backgroundButtonAnimator.start()
            iconColorAnimator.start()

            view.animate().scaleX(0.7f).scaleY(0.7f).setDuration(200).withEndAction {
                view.animate().scaleY(1f).scaleX(1f).setDuration(200).start()
            }.start()

            clickListener()
        }

    }

}