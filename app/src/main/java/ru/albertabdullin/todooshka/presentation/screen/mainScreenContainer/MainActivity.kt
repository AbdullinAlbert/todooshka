package ru.albertabdullin.todooshka.presentation.screen.mainScreenContainer

import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import ru.albertabdullin.todooshka.R
import ru.albertabdullin.todooshka.databinding.ActivityMainBinding
import ru.albertabdullin.todooshka.presentation.value_object.Message

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val mainActivityViewModel: MainActivityViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.WHITE,
                Color.WHITE
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.WHITE,
                Color.WHITE
            )
        )
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            val ime = insets.getInsets(
                WindowInsetsCompat.Type.ime()
            )

            val isLandscape =
                resources.configuration.orientation == ORIENTATION_LANDSCAPE

            val right = if (isLandscape) {
                systemBars.right
            } else {
                0
            }

            val bottom = if (
                insets.isVisible(WindowInsetsCompat.Type.ime())
            ) {
                val navigationBars = insets.getInsets(
                    WindowInsetsCompat.Type.navigationBars()
                )
                (ime.bottom - navigationBars.bottom).coerceAtLeast(0)
            } else if (isLandscape) {
                systemBars.bottom
            } else {
                0
            }
            v.setPadding(systemBars.left, systemBars.top, right, bottom)
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainBottomNavigation) { _, insets ->
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(binding.navigationBarCard) { v, insets ->
            val lp = v.layoutParams as ViewGroup.MarginLayoutParams
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val bottom =
                resources.getDimension(R.dimen.bottom_navigation_bar_margin_bottom) + systemBars.bottom
            lp.setMargins(lp.leftMargin, lp.topMargin, lp.rightMargin, bottom.toInt())
            v.layoutParams = lp
            insets
        }

        binding.navigationBarCard.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            val location = IntArray(2)
            v.getLocationInWindow(location)
            mainActivityViewModel.bottomNavigationCardTopCoordinateIsChange(location[1])
        }
        setupView()
        subscribeToSaveTasksResultMessage()
    }

    private fun subscribeToSaveTasksResultMessage() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                mainActivityViewModel.message.collect {
                    when (it) {
                        Message.SAVE_TASKS_RESULT_INVALID_DATA -> showSnackBar(
                            R.string.save_tasks_result_invalid_data,
                            Snackbar.LENGTH_LONG
                        )

                        Message.SAVE_TASKS_RESULT_ERROR -> showSnackBar(
                            R.string.save_tasks_result_error,
                            Snackbar.LENGTH_INDEFINITE
                        )
                    }
                }
            }
        }
    }

    private fun showSnackBar(textResource: Int, duration: Int) {
        val snackBar = Snackbar.make(
            binding.root,
            textResource,
            duration
        )
        snackBar.isAnchorViewLayoutListenerEnabled = true
        snackBar.anchorView = binding.navigationBarCard
        snackBar.show()
    }


    private fun setupView() {
        binding.mainViewPager.apply {
            adapter = MainViewPagerAdapter(this@MainActivity)
            isUserInputEnabled = false
        }
        binding.mainBottomNavigation.setOnItemSelectedListener { item ->
            val position = when (item.itemId) {
                R.id.tasks -> 0
//                R.id.assistant -> 1
//                R.id.notes -> 2
                R.id.settings -> 1
                else -> return@setOnItemSelectedListener false
            }
            binding.mainViewPager.currentItem = position
            return@setOnItemSelectedListener true
        }
    }
}