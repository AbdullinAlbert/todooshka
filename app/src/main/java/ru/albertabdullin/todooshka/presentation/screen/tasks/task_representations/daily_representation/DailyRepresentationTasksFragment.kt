package ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation

import android.os.Bundle
import android.util.Log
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
import ru.albertabdullin.todooshka.presentation.screen.tasks.value_object.TabPropertyValues
import ru.albertabdullin.todooshka.presentation.screen.tasks.date_tab_scroll.CenteredDateTabSmoothScroller
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.DailyDatesDataContextState
import ru.albertabdullin.todooshka.presentation.screen.tasks.state.TaskTrackerWorkMode
import ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters.DailyTasksPageViewPagerAdapter
import ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters.RecyclerViewDailyAdapter
import ru.albertabdullin.todooshka.presentation.screen.tasks.task_representations.daily_representation.adapters.extensions.updateListRange
import ru.albertabdullin.todooshka.presentation.screen.tasks.viewmodel.TaskContainerViewModel
import java.time.LocalDate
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
                taskContainerViewModel.dailyDatesDataContextState.collect { dailyDatesDataContext ->
                    Log.d(DailyRepresentationTasksFragment::class.simpleName, "setupViewPager")

                    val viewPagerAdapter = binding.dailyTaskRepresentationViewPager.adapter
                    if (viewPagerAdapter == null) {
                        binding.dailyTaskRepresentationViewPager.adapter =
                            DailyTasksPageViewPagerAdapter(
                                this@DailyRepresentationTasksFragment,
                                dailyDatesDataContext.dateRange
                            )
                        val currentPos =
                            dailyDatesDataContext.dateSelectionChangedArgs.currentSelectedPos
                        binding.dailyTaskRepresentationViewPager.setCurrentItem(
                            currentPos, false
                        )
                        binding.dailyTaskRepresentationViewPager.registerOnPageChangeCallback(
                            onPageChangeListener
                        )

                    } else {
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
                    Log.d(DailyRepresentationTasksFragment::class.simpleName, "setupTabAdapter")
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

                                    date.isEqual(LocalDate.now()) -> {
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
                        adapter.updateListRange(dailyDatesDataContext.dateRange.getDateRangeChange())
                    }
                }
            }
        }
    }

    private fun subscribeToSelectedDate() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                taskContainerViewModel.dailyDatesDataContextState
                    .filter { !it.dateSelectionChangedArgs.isDefault }
                    .collect { dailyDatesDataContext ->
                        val currentSelectedPos =
                            dailyDatesDataContext.dateSelectionChangedArgs.currentSelectedPos

                        if (currentSelectedPos == currentSelectedDateTabPosition) return@collect

                        val previousSelectedPos =
                            dailyDatesDataContext.dateSelectionChangedArgs.previousSelectedPos

                        binding.dailyTaskRepresentationViewPager.currentItem = currentSelectedPos

                        if (previousSelectedPos < 0) {
                            instantScroll(previousSelectedPos, currentSelectedPos)
                        } else {
                            selectNewDateTab(dailyDatesDataContext)
                        }
                        currentSelectedDateTabPosition = currentSelectedPos
                    }
            }
        }
    }

    private fun selectNewDateTab(dailyDatesDataContextState: DailyDatesDataContextState) {
        if (tabAdapter == null) return
        val layoutManager = binding.dailyDateTabList.layoutManager as? LinearLayoutManager ?: return
        val previousSelectedPos = dailyDatesDataContextState.dateSelectionChangedArgs.previousSelectedPos
        val currentSelectedPos = dailyDatesDataContextState.dateSelectionChangedArgs.currentSelectedPos
        val previousSelectedTab = layoutManager.findViewByPosition(previousSelectedPos)
        val currentSelectedTab = layoutManager.findViewByPosition(currentSelectedPos)
        //если предыдущий выбранный таб виден и новый выбранный таб рядом
        val res = isNewSelectedTabNear(dailyDatesDataContextState)
        if ((previousSelectedTab != null && res) || currentSelectedTab != null) {
            smoothScroll(previousSelectedPos, currentSelectedPos)
        } else {
            instantScroll(previousSelectedPos, currentSelectedPos)
        }

    }

    private fun isNewSelectedTabNear(dailyDatesDataContextState: DailyDatesDataContextState): Boolean {
        val previousSelectedPos = dailyDatesDataContextState.dateSelectionChangedArgs.previousSelectedPos
        val currentSelectedPos = dailyDatesDataContextState.dateSelectionChangedArgs.currentSelectedPos
        val dailyDateRange = dailyDatesDataContextState.dateRange
        var calculatedWidth = 0
        val helperView = LayoutInflater.from(requireContext())
            .inflate(R.layout.task_tracker_daily_date_tab, binding.dailyDateTabList, false)

        fun helperCalculation(i: Int): Boolean {
            val currentDateText = dailyDateRange.dateAt(i).format(dateTimeFormatter)
            calculatedWidth += getTabWidth(helperView, currentDateText)
            return calculatedWidth <= binding.dailyDateTabList.width
        }

        if (previousSelectedPos < currentSelectedPos) {
            for (i in (previousSelectedPos + 1)..currentSelectedPos) {
                val calculationResult = helperCalculation(i)
                if (!calculationResult) return false
            }
            return true
        } else {
            for (i in (previousSelectedPos - 1) downTo currentSelectedPos) {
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