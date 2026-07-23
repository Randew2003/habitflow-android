package com.example.habbit

import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.example.habbit.data.DataManager
import com.example.habbit.databinding.ActivityMainBinding
import com.example.habbit.notifications.NotificationManager
import com.example.habbit.ui.dashboard.DashboardFragment
import com.example.habbit.ui.habits.HabitsFragment
import com.example.habbit.ui.mood.MoodFragment
import com.example.habbit.ui.settings.SettingsFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var dataManager: DataManager
    private lateinit var notificationManager: NotificationManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        dataManager = DataManager(this)
        notificationManager = NotificationManager(this)

        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applySystemBarInsets()
        setupBottomNavigation()
        setupBackNavigation()

        if (savedInstanceState == null) {
            binding.bottomNavigation.menu.findItem(R.id.nav_dashboard).isChecked = true
            replaceFragment(DashboardFragment())
        }

        initializeReminders()
    }

    /**
     * Keeps screen content below the status bar and gives the navigation items enough
     * room above the system navigation area on gesture and three-button devices.
     */
    private fun applySystemBarInsets() {
        val baseNavigationHeight = resources.getDimensionPixelSize(
            R.dimen.bottom_navigation_height
        )

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            binding.fragmentContainer.updatePadding(
                left = systemBars.left,
                top = systemBars.top,
                right = systemBars.right
            )

            binding.bottomNavigation.updatePadding(
                left = systemBars.left,
                right = systemBars.right,
                bottom = systemBars.bottom
            )
            binding.bottomNavigation.updateLayoutParams {
                height = baseNavigationHeight + systemBars.bottom
            }

            insets
        }
        ViewCompat.requestApplyInsets(binding.main)
    }

    private fun initializeReminders() {
        val settings = dataManager.getSettings()

        if (settings.hydrationReminderEnabled && settings.notificationsEnabled) {
            notificationManager.scheduleHydrationReminders()
        } else {
            notificationManager.cancelHydrationReminders()
        }

        notificationManager.scheduleAllHabitReminders()
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val fragment = when (item.itemId) {
                R.id.nav_dashboard -> DashboardFragment()
                R.id.nav_habits -> HabitsFragment()
                R.id.nav_mood -> MoodFragment()
                R.id.nav_settings -> SettingsFragment()
                else -> null
            }

            fragment?.let {
                replaceFragment(it)
                true
            } ?: false
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        val current = supportFragmentManager.findFragmentById(R.id.fragment_container)
        if (current?.javaClass == fragment.javaClass) return

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.bottomNavigation.selectedItemId != R.id.nav_dashboard) {
                    binding.bottomNavigation.selectedItemId = R.id.nav_dashboard
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }
}
