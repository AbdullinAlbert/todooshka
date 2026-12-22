package ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.doOnNextLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.albertabdullin.todooshka.R
import ru.albertabdullin.todooshka.databinding.DailyRepresentationTaskFragmentBinding
import ru.albertabdullin.todooshka.presentation.screen.tasks.date_tab_scroll.CenteredDateTabSmoothScroller
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.DailyDatesDataContextState
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.TaskTrackerWorkMode
import ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters.DailyTasksPageViewPagerAdapter
import ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters.RecyclerViewDailyAdapter
import ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters.extensions.updateListRange
import ru.albertabdullin.todooshka.presentation.screen.tasks.viewmodel.TaskContainerViewModel
import ru.albertabdullin.todooshka.presentation.value_object.TabPropertyValues
import java.time.format.DateTimeFormatter
import java.util.Locale

class DailyRepresentationTasksFragment : Fragment() {
    private var _binding: DailyRepresentationTaskFragmentBinding? = null
    private val binding get() = _binding!!
    private var tabAdapter: RecyclerViewDailyAdapter? = null
    private val taskContainerViewModel: TaskContainerViewModel by viewModels(
        ownerProducer = { requireParentFragment() })

    private val datesTabsLayoutChangeListener = object : View.OnLayoutChangeListener {
        override fun onLayoutChange(
            v: View?,
            left: Int,
            top: Int,
            right: Int,
            bottom: Int,
            oldLeft: Int,
            oldTop: Int,
            oldRight: Int,
            oldBottom: Int
        ) {
            if (v == null) return
            val location = IntArray(2)

            v.getLocationInWindow(location)
            taskContainerViewModel.updateDateTabBottomCoordinate(
                location[1] + v.height
            )
        }

    }

    private var currentSelectedDateTabPosition = Int.MIN_VALUE
    private val currentSelectedDateTabPositionKey = "currentSelectedDateTabPositionKey"

    private val onPageChangeListener = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            super.onPageSelected(position)
            taskContainerViewModel.onNewPageIsSelected(position)
        }
    }

    private val dateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMMM, EEEE", Locale.forLanguageTag("ru-RU"))

    private val rvLockableTouchListener = object : RecyclerView.OnItemTouchListener {
        override fun onInterceptTouchEvent(
            rv: RecyclerView, e: MotionEvent
        ): Boolean {
            return true
        }

        override fun onTouchEvent(rv: RecyclerView, e: MotionEvent) {}

        override fun onRequestDisallowInterceptTouchEvent(
            disallowIntercept: Boolean
        ) {
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = DailyRepresentationTaskFragmentBinding.inflate(inflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        currentSelectedDateTabPosition =
            savedInstanceState?.getInt(currentSelectedDateTabPositionKey) ?: Int.MIN_VALUE
        setupTabAdapter()
        subscribeToWorkMode()
        subscribeToCurrentDate()
        subscribeToSelectedDate()
        setupViewPager()
        binding.dailyDateTabList.addOnLayoutChangeListener(datesTabsLayoutChangeListener)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(currentSelectedDateTabPositionKey, currentSelectedDateTabPosition)
    }

    private fun subscribeToWorkMode() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                taskContainerViewModel.taskTrackerMode.map { it.taskTrackerWorkMode }.collect {
                    when (it) {
                        TaskTrackerWorkMode.READ -> {
                            binding.dailyTaskRepresentationViewPager.isUserInputEnabled = true
                            binding.dailyDateTabList.removeOnItemTouchListener(
                                rvLockableTouchListener
                            )
                        }

                        else -> {
                            binding.dailyTaskRepresentationViewPager.isUserInputEnabled = false
                            binding.dailyDateTabList.addOnItemTouchListener(
                                rvLockableTouchListener
                            )
                        }
                    }
                }
            }
        }
    }

    private fun setupViewPager() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskContainerViewModel.dailyDatesDataContextState
                    .collect { dailyDatesDataContext ->
                        val viewPagerAdapter =
                            binding.dailyTaskRepresentationViewPager.adapter as DailyTasksPageViewPagerAdapter?
                        if (viewPagerAdapter == null) {
                            binding.dailyTaskRepresentationViewPager.adapter =
                                DailyTasksPageViewPagerAdapter(
                                    dailyDatesDataContext.dateRange,
                                    this@DailyRepresentationTasksFragment
                                )
                            binding.dailyTaskRepresentationViewPager.setCurrentItem(
                                dailyDatesDataContext.currentSelectedPosition,
                                false
                            )
                            binding.dailyTaskRepresentationViewPager.registerOnPageChangeCallback(
                                onPageChangeListener
                            )

                        } else {
                            if (viewPagerAdapter.dailyDateRange == dailyDatesDataContext.dateRange) return@collect
                            viewPagerAdapter.dailyDateRange = dailyDatesDataContext.dateRange
                            viewPagerAdapter.updateListRange(dailyDatesDataContext.dateRange.getDateRangeChange())
                        }
                    }
            }
        }

    }

    private fun setupTabAdapter() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                taskContainerViewModel.dailyDatesDataContextState.collect { dailyDatesDataContext ->
                    val adapter = tabAdapter
                    if (adapter == null) {
                        tabAdapter = RecyclerViewDailyAdapter(
                            dailyDateRange = dailyDatesDataContext.dateRange,
                            tabPropertyValuesProvider = { date ->
                                var background: Int
                                var textColor: Int
                                when {
                                    taskContainerViewModel.isSelectedDate(date) -> {
                                        background =
                                            R.drawable.selected_task_tracker_date_tab_background
                                        textColor =
                                            R.color.task_tracker_selected_date_tab_text_color
                                    }

                                    taskContainerViewModel.isCurrentDate(date) -> {
                                        background =
                                            R.drawable.task_tracker_today_date_tab_background
                                        textColor =
                                            R.color.task_tracker_today_date_tab_text_color
                                    }

                                    else -> {
                                        background = R.drawable.task_tracker_date_tab_background
                                        textColor = R.color.black
                                    }
                                }
                                TabPropertyValues(
                                    formattedText = date.format(dateTimeFormatter),
                                    background = ResourcesCompat.getDrawable(
                                        resources, background, null
                                    )!!,
                                    textColor = textColor
                                )
                            },
                            onDateClick = (taskContainerViewModel::onNewDateIsSelected)
                        )
                        binding.dailyDateTabList.adapter = tabAdapter
                    } else {
                        if (adapter.dailyDateRange == dailyDatesDataContext.dateRange) return@collect
                        adapter.dailyDateRange = dailyDatesDataContext.dateRange
                        adapter.updateListRange(dailyDatesDataContext.dateRange.getDateRangeChange())
                    }
                }
            }
        }
    }

    private fun subscribeToCurrentDate() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                taskContainerViewModel.currentDatePosition
                    .filter { !it.isDefault }
                    .collect { currentDataState ->
                        val adapter = binding.dailyDateTabList.adapter as? RecyclerViewDailyAdapter
                            ?: return@collect
                        adapter.updateSelected(
                            if (currentDataState.isOldPosDefault) currentDataState.newCurrentDatePosition else currentDataState.oldCurrentDatePosition,
                            currentDataState.newCurrentDatePosition
                        )
                    }
            }
        }
    }


    private fun subscribeToSelectedDate() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                taskContainerViewModel.dailyDatesDataContextState
                    .filter { it.isNeedReceived }
                    .collect { dailyDatesDataContext ->
                        if (dailyDatesDataContext.currentSelectedPosition == currentSelectedDateTabPosition) return@collect

                        binding.dailyTaskRepresentationViewPager.currentItem =
                            dailyDatesDataContext.currentSelectedPosition

                        if (dailyDatesDataContext.previousSelectedPosition < 0) {
                            instantScroll(
                                dailyDatesDataContext.previousSelectedPosition,
                                dailyDatesDataContext.currentSelectedPosition
                            )
                        } else {
                            selectNewDateTab(dailyDatesDataContext)
                        }
                        currentSelectedDateTabPosition =
                            dailyDatesDataContext.currentSelectedPosition
                    }
            }
        }
    }

    private fun selectNewDateTab(dailyDatesDataContextState: DailyDatesDataContextState) {
        if (tabAdapter == null) return
        val layoutManager = binding.dailyDateTabList.layoutManager as? LinearLayoutManager ?: return
        val previousSelectedTab =
            layoutManager.findViewByPosition(dailyDatesDataContextState.previousSelectedPosition)
        val currentSelectedTab =
            layoutManager.findViewByPosition(dailyDatesDataContextState.currentSelectedPosition)
        //если предыдущий выбранный таб виден и новый выбранный таб рядом
        val res = isNewSelectedTabNear(dailyDatesDataContextState)
        if ((previousSelectedTab != null && res) || currentSelectedTab != null) {
            smoothScroll(
                dailyDatesDataContextState.previousSelectedPosition,
                dailyDatesDataContextState.currentSelectedPosition
            )
        } else {
            instantScroll(
                dailyDatesDataContextState.previousSelectedPosition,
                dailyDatesDataContextState.currentSelectedPosition
            )
        }

    }

    private fun isNewSelectedTabNear(dailyDatesDataContextState: DailyDatesDataContextState): Boolean {
        val dailyDateRange = dailyDatesDataContextState.dateRange
        var calculatedWidth = 0
        val helperView = LayoutInflater.from(requireContext())
            .inflate(R.layout.task_tracker_daily_date_tab, binding.dailyDateTabList, false)

        fun helperCalculation(i: Int): Boolean {
            val currentDateText = dailyDateRange.dateAt(i).format(dateTimeFormatter)
            calculatedWidth += getTabWidth(helperView, currentDateText)
            return calculatedWidth <= binding.dailyDateTabList.width
        }

        val p = dailyDatesDataContextState.previousSelectedPosition
        val c = dailyDatesDataContextState.currentSelectedPosition

        if (p < c) {
            for (i in (p + 1)..c) {
                val calculationResult = helperCalculation(i)
                if (!calculationResult) return false
            }
            return true
        } else {
            for (i in (p - 1) downTo c) {
                val calculationResult = helperCalculation(i)
                if (!calculationResult) return false
            }
            return true
        }

    }

    private fun getTabWidth(view: View, text: String): Int {
        view.findViewById<TextView>(R.id.date_tab).text = text
        val widthMeasureSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        val heightMeasureSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        view.measure(
            widthMeasureSpec,
            heightMeasureSpec,
        )
        val marginLayoutParams = view.layoutParams as ViewGroup.MarginLayoutParams
        return view.measuredWidth + marginLayoutParams.leftMargin + marginLayoutParams.rightMargin
    }

    private fun smoothScroll(
        previousPos: Int, currentPos: Int
    ) {
        tabAdapter!!.updateSelected(previousPos, currentPos)
        smoothScrollToDateTab(currentPos)
    }

    private fun smoothScrollToDateTab(currentPos: Int) {
        if (tabAdapter == null) return
        val layoutManager = binding.dailyDateTabList.layoutManager as? LinearLayoutManager ?: return
        layoutManager.startSmoothScroll(CenteredDateTabSmoothScroller(requireContext()).apply {
            targetPosition = currentPos
        })
    }


    private fun instantScroll(previousPos: Int, currentPos: Int) {
        val rv = binding.dailyDateTabList
        val layoutManager = rv.layoutManager as? LinearLayoutManager ?: return
        rv.visibility = View.INVISIBLE
        rv.postOnAnimation {
            rv.doOnNextLayout {
                rv.visibility = View.VISIBLE
                smoothScrollToDateTab(currentPos)
            }
            val aroundPos = if (previousPos < currentPos) currentPos - 1 else currentPos + 1
            layoutManager.scrollToPosition(aroundPos)
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        binding.dailyDateTabList.removeOnLayoutChangeListener(datesTabsLayoutChangeListener)
        binding.dailyTaskRepresentationViewPager.unregisterOnPageChangeCallback(onPageChangeListener)
        _binding = null
        tabAdapter = null
    }

}