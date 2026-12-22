package ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation

import android.os.Bundle
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.doOnPreDraw
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.albertabdullin.todooshka.databinding.DailyRepresentationPageFragmentBinding
import ru.albertabdullin.todooshka.presentation.extensions.diContainer
import ru.albertabdullin.todooshka.presentation.screen.mainScreenContainer.MainActivityViewModel
import ru.albertabdullin.todooshka.presentation.screen.tasks.model.TaskUi
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.TaskTrackerWorkMode
import ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters.TaskEventListener
import ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters.TasksAdapter
import ru.albertabdullin.todooshka.presentation.screen.tasks.viewmodel.BackButtonIsClicked
import ru.albertabdullin.todooshka.presentation.screen.tasks.viewmodel.DailyTasksPageViewModel
import ru.albertabdullin.todooshka.presentation.screen.tasks.viewmodel.SaveButtonIsClicked
import ru.albertabdullin.todooshka.presentation.screen.tasks.viewmodel.TaskContainerViewModel
import java.time.LocalDate

class DailyTasksPageFragment : Fragment() {

    private var _binding: DailyRepresentationPageFragmentBinding? = null

    private val binding get() = _binding!!

    private var tasksAdapter: TasksAdapter? = null

    private var shouldRestoreTopPosition = false

    private var hasUserClosedKeyboard = false

    private val gestureDetector: GestureDetector by lazy {
        GestureDetector(
            requireContext(), object : GestureDetector.SimpleOnGestureListener() {

                override fun onDown(e: MotionEvent): Boolean {
                    return true
                }

                override fun onSingleTapUp(e: MotionEvent): Boolean {
                    val child = binding.tasksList.findChildViewUnder(e.x, e.y)

                    val lm = binding.tasksList.layoutManager ?: return false
                    val layoutManager = lm as LinearLayoutManager

                    if (child == null) {
                        val position =
                            dailyTasksPageViewModel.taskList.value.indexOfLast { !it.isCompleted }

                        if (position == -1) return false

                        val firstVisiblePosition = layoutManager.findFirstVisibleItemPosition()

                        val lastVisiblePosition = layoutManager.findLastVisibleItemPosition()

                        if (position in firstVisiblePosition..lastVisiblePosition) {
                            layoutManager.scrollToPositionWithOffset(position, 0)
                            onEditTextClickListener(dailyTasksPageViewModel.taskList.value[position].id)
                        }
                        return true
                    }

                    return false
                }
            })
    }

    private val dailyTasksPageViewModel: DailyTasksPageViewModel by viewModels {
        DailyTasksPageViewModel.factory(
            tasksUseCase = diContainer().getTasksUseCaseInstance(),
            taskSorter = diContainer().getTaskSorterInstance(),
            emptyTaskEnsurer = diContainer().getEmptyTaskEnsurerInstance(),
            currentDateProvider = diContainer().currentDateProvider,
            dateForPage = LocalDate.ofEpochDay(requireArguments().getLong(DATE_KEY))
        )
    }

    private val taskContainerViewModel: TaskContainerViewModel by viewModels(
        ownerProducer = { requireParentFragment().requireParentFragment() })

    private val mainActivityViewModel: MainActivityViewModel by viewModels(
        ownerProducer = { requireActivity() })

    companion object {

        fun getInstance(date: LocalDate): DailyTasksPageFragment {
            val args = Bundle().apply {
                putLong(DATE_KEY, date.toEpochDay())
            }
            return DailyTasksPageFragment().apply {
                arguments = args
            }
        }

        private const val DATE_KEY: String = "DATE_KEY"
        private const val HAS_USER_CLOSED_KEYBOARD_KEY = "HAS_USER_CLOSED_KEYBOARD_KEY"
        private const val SHOULD_RESTORE_TOP_POSITION_KEY = "SHOULD_RESTORE_TOP_POSITION_KEY"
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = DailyRepresentationPageFragmentBinding.inflate(inflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hasUserClosedKeyboard = savedInstanceState?.run {
            getBoolean(HAS_USER_CLOSED_KEYBOARD_KEY)
        } ?: false
        shouldRestoreTopPosition = savedInstanceState?.run {
            getBoolean(SHOULD_RESTORE_TOP_POSITION_KEY)
        } ?: false
        subscribeToDateTabBottomCoordinate()
        subscribeToTasksListTopPadding()
        setupTasksList()
        subscribeToTaskList()
        subscribeToSaveTasksResult()
        subscribeToBottomNavigationTopCoordinate()
        subscribeToAppBarItemMenuClicks()
        subscribeOnTaskTrackerWorkMode()
        subscribeToSaveTasksResultMessage()
    }

    private fun subscribeOnTaskTrackerWorkMode() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                taskContainerViewModel.taskTrackerMode.map { it.taskTrackerWorkMode }.collect {
                    when (it) {
                        TaskTrackerWorkMode.READ -> {
                            if (isKeyboardVisible()) hideKeyboard()
                            hasUserClosedKeyboard = false
                        }

                        TaskTrackerWorkMode.EDIT -> dailyTasksPageViewModel.onTaskWorkEditMode()
                        TaskTrackerWorkMode.SEARCH -> Unit
                    }
                }
            }
        }
    }

    private fun isKeyboardVisible(): Boolean {
        return ViewCompat.getRootWindowInsets(binding.root)
            ?.isVisible(WindowInsetsCompat.Type.ime()) ?: false
    }

    private fun hideKeyboard() {
        WindowCompat.getInsetsController(
            requireActivity().window, binding.root
        ).hide(WindowInsetsCompat.Type.ime())
    }

    private fun setupTasksList() {
        tasksAdapter = TasksAdapter(
            taskEventListener = object : TaskEventListener {
                override fun onSettingsClick(taskUid: TaskUi) {}

                override fun onSubmitTask(
                    taskId: Int,
                    submittedTaskDescriptionPart1: String,
                    submittedTaskDescriptionPart2: String
                ) {
                    dailyTasksPageViewModel.onTaskSubmitted(
                        taskId, submittedTaskDescriptionPart1, submittedTaskDescriptionPart2
                    )
                }

                override fun onTaskRequestKeyboard(view: View) {
                    view.doOnPreDraw {
                        if (view.requestFocus() && !hasUserClosedKeyboard) {
                            WindowCompat.getInsetsController(
                                requireActivity().window, view
                            ).show(WindowInsetsCompat.Type.ime())
                        }
                    }
                }

                override fun onCompleteTask(taskId: Int, isChecked: Boolean, position: Int) {
                    shouldRestoreTopPosition = (position == 0 && isChecked)
                    dailyTasksPageViewModel.onTaskCompleted(
                        taskId,
                        isChecked = isChecked,
                        taskContainerViewModel.taskTrackerMode.value.taskTrackerWorkMode
                    )
                }

                override fun onDeleteTask(taskId: Int, taskDescription: String) {
                    dailyTasksPageViewModel.onTaskDeleted(taskId, taskDescription)
                }

                override fun onTaskDescriptionChanged(taskId: Int, taskDescription: String) {
                    dailyTasksPageViewModel.onTaskDescriptionChanged(taskId, taskDescription)
                }

                override fun onEditTextClickListener(taskId: Int) {
                    this@DailyTasksPageFragment.onEditTextClickListener(taskId)
                }

                override fun onFocusChangeListener(taskId: Int, hasFocus: Boolean) {
                    dailyTasksPageViewModel.onFocusChangeListener(
                        taskId,
                        hasFocus,
                        taskContainerViewModel.taskTrackerMode.value.taskTrackerWorkMode
                    )
                }
            },
            isActiveTask = dailyTasksPageViewModel::isActiveTask,
        )
        binding.tasksList.adapter = tasksAdapter
        binding.tasksList.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.VERTICAL, false)
        binding.tasksList.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {

            override fun onInterceptTouchEvent(
                rv: RecyclerView, e: MotionEvent
            ): Boolean {
                gestureDetector.onTouchEvent(e)
                return false
            }
        })
    }

    private fun onEditTextClickListener(taskId: Int) {
        dailyTasksPageViewModel.onClickAtTask(taskId)
        taskContainerViewModel.onClickAtTask()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        hasUserClosedKeyboard =
            taskContainerViewModel.taskTrackerMode.value.taskTrackerWorkMode == TaskTrackerWorkMode.EDIT && !isKeyboardVisible()
        outState.putBoolean(HAS_USER_CLOSED_KEYBOARD_KEY, hasUserClosedKeyboard)
        outState.putBoolean(SHOULD_RESTORE_TOP_POSITION_KEY, shouldRestoreTopPosition)
    }

    private fun subscribeToTaskList() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dailyTasksPageViewModel.taskList.collect {
                    val adapter = tasksAdapter ?: return@collect
                    adapter.submitList(it) {
                        val binding = _binding ?: return@submitList
                        val layoutManager = binding.tasksList.layoutManager as? LinearLayoutManager
                            ?: return@submitList
                        if (shouldRestoreTopPosition) {
                            shouldRestoreTopPosition = false
                            layoutManager.scrollToPositionWithOffset(0, 0)
                        } else {
                            val pos = dailyTasksPageViewModel.getActiveTaskPosition()
                            if (pos < 0) return@submitList
                            val view = layoutManager.findViewByPosition(pos)
                            if (view == null) {
                                layoutManager.scrollToPositionWithOffset(pos, 0)
                            }
                        }
                    }
                }
            }
        }
    }

    fun subscribeToDateTabBottomCoordinate() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskContainerViewModel.dateTabBottomCoordinate
                    .filter { it > 0 }
                    .collect { dateTabBottomCoordinate ->
                        binding.tasksList.doOnLayout {
                            val location = IntArray(2)
                            binding.tasksList.getLocationInWindow(location)
                            if (location[1] == 0) return@doOnLayout
                            val topPadding = dateTabBottomCoordinate - location[1]
                            mainActivityViewModel.tasksListPaddingTopIsUpdated(topPadding)
                        }
                    }
            }
        }
    }

    fun subscribeToTasksListTopPadding() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainActivityViewModel.tasksListTopPadding
                    .filter { it > 0 }
                    .collect {
                        val tasksList = binding.tasksList
                        tasksList.postOnAnimation {
                            if (_binding?.tasksList !== tasksList) return@postOnAnimation
                            val layoutManager =
                                tasksList.layoutManager as? LinearLayoutManager
                                    ?: return@postOnAnimation

                            val firstItemVisible =
                                layoutManager.findFirstVisibleItemPosition() == 0

                            tasksList.updatePadding(top = it)

                            if (firstItemVisible) {
                                layoutManager.scrollToPositionWithOffset(0, 0)
                            }

                            tasksList.visibility = View.VISIBLE
                        }
                    }
            }
        }
    }

    private fun subscribeToSaveTasksResultMessage() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                dailyTasksPageViewModel.message.collect {
                    mainActivityViewModel.sendMessage(it)
                }
            }
        }
    }

    private fun subscribeToBottomNavigationTopCoordinate() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainActivityViewModel.bottomNavigationCardTopCoordinate.filter { it > 0 }
                    .collect { bottomNavigationCardTopCoordinate ->
                        binding.tasksList.doOnLayout {
                            val location = IntArray(2)
                            binding.tasksList.getLocationInWindow(location)
                            val taskListBottomCoordinate = location[1] + binding.tasksList.height
                            val paddingBottom =
                                (taskListBottomCoordinate - bottomNavigationCardTopCoordinate).coerceAtLeast(
                                    0
                                )
                            if (binding.tasksList.paddingBottom != paddingBottom) {
                                binding.tasksList.updatePadding(bottom = paddingBottom)
                                mainActivityViewModel.bottomNavigationCardTopCoordinateIsHandled()
                            }
                        }
                    }
            }
        }
    }

    private fun subscribeToAppBarItemMenuClicks() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                taskContainerViewModel.appBarItemMenuEvent.collect {
                    when (it) {
                        BackButtonIsClicked -> dailyTasksPageViewModel.onBackButtonIsClicked()
                        SaveButtonIsClicked -> dailyTasksPageViewModel.onSaveTasksButtonIsClicked()
                    }
                }
            }
        }
    }

    private fun subscribeToSaveTasksResult() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                dailyTasksPageViewModel.saveTasksResultEvents.collect {
                    if (it is DailyTasksPageViewModel.SaveTasksResultStub) return@collect
                    taskContainerViewModel.onTasksSaved()
                    dailyTasksPageViewModel.saveTaskResultEventIsHandled()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        tasksAdapter = null
        _binding = null
    }
}