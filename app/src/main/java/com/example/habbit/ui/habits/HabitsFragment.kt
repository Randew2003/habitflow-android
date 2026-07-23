package com.example.habbit.ui.habits

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.habbit.R
import com.example.habbit.data.DataManager
import com.example.habbit.data.Habit
import com.example.habbit.data.HabitCompletion
import com.example.habbit.databinding.FragmentHabitsBinding
import com.example.habbit.notifications.NotificationManager
import com.example.habbit.ui.habits.adapter.HabitsAdapter
import com.example.habbit.ui.habits.dialog.AddEditHabitDialog
import com.example.habbit.ui.habits.dialog.HabitSelectionDialog
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.util.Date
import java.util.UUID

class HabitsFragment : Fragment() {

    private var _binding: FragmentHabitsBinding? = null
    private val binding get() = _binding!!

    private lateinit var dataManager: DataManager
    private lateinit var habitsAdapter: HabitsAdapter
    private lateinit var notificationManager: NotificationManager

    private val exactAlarmSettingsLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) {
        if (!::notificationManager.isInitialized) return@registerForActivityResult

        notificationManager.scheduleAllHabitReminders()
        val message = if (notificationManager.canScheduleExactHabitAlarms()) {
            getString(R.string.habit_exact_enabled)
        } else {
            getString(R.string.habit_exact_not_enabled)
        }
        _binding?.root?.let { Snackbar.make(it, message, Snackbar.LENGTH_LONG).show() }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHabitsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dataManager = DataManager(requireContext())
        notificationManager = NotificationManager(requireContext())
        setupRecyclerView()
        setupClickListeners()
        loadHabits()
    }

    override fun onResume() {
        super.onResume()
        if (::dataManager.isInitialized) loadHabits()
    }

    private fun setupRecyclerView() {
        habitsAdapter = HabitsAdapter(
            onHabitClick = ::showHabitDetails,
            onHabitComplete = ::completeHabit,
            onHabitEdit = ::showEditHabitDialog,
            onHabitDelete = ::showDeleteConfirmation,
            isHabitCompletedToday = dataManager::isHabitCompletedToday
        )
        binding.habitsRecyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = habitsAdapter
        }
    }

    private fun setupClickListeners() {
        binding.fabAddHabit.setOnClickListener { showAddHabitDialog() }
        binding.btnEmptyAddHabit.setOnClickListener { showAddHabitDialog() }
    }

    private fun loadHabits() {
        val habits = dataManager.getHabits().filter(Habit::isActive)
        habitsAdapter.submitList(habits)
        binding.habitCountText.text = getString(R.string.habits_count, habits.size)

        val isEmpty = habits.isEmpty()
        binding.emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.habitsRecyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
        binding.fabAddHabit.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private fun showAddHabitDialog() {
        HabitSelectionDialog { habit ->
            val result = notificationManager.scheduleHabitReminder(habit)
            loadHabits()
            showReminderStatus(habit, getString(R.string.habit_created), result)
        }.show(parentFragmentManager, "HabitSelectionDialog")
    }

    private fun showEditHabitDialog(habit: Habit) {
        AddEditHabitDialog(habit) { updatedHabit ->
            dataManager.updateHabit(updatedHabit)
            val result = notificationManager.scheduleHabitReminder(updatedHabit)
            loadHabits()
            showReminderStatus(updatedHabit, getString(R.string.habit_updated), result)
        }.show(parentFragmentManager, "EditHabitDialog")
    }

    private fun showReminderStatus(
        habit: Habit,
        successMessage: String,
        result: NotificationManager.HabitScheduleResult
    ) {
        val message = when (result) {
            NotificationManager.HabitScheduleResult.EXACT -> getString(
                R.string.habit_reminder_scheduled_exact,
                successMessage,
                habit.reminderTime
            )

            NotificationManager.HabitScheduleResult.INEXACT_FALLBACK -> getString(
                R.string.habit_reminder_scheduled_fallback,
                successMessage,
                habit.reminderTime
            )

            NotificationManager.HabitScheduleResult.DISABLED ->
                "$successMessage. ${getString(R.string.habit_notifications_off)}"
        }

        val snackbar = Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG)
        when {
            result == NotificationManager.HabitScheduleResult.INEXACT_FALLBACK &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                snackbar.setAction(R.string.habit_allow_exact) { openExactAlarmSettings() }
            }

            result == NotificationManager.HabitScheduleResult.DISABLED -> {
                snackbar.setAction(R.string.enable) { openReminderSettings() }
            }
        }
        snackbar.show()
    }

    private fun openReminderSettings() {
        requireActivity()
            .findViewById<BottomNavigationView>(R.id.bottom_navigation)
            ?.selectedItemId = R.id.nav_settings
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${requireContext().packageName}")
        }
        runCatching { exactAlarmSettingsLauncher.launch(intent) }
            .onFailure {
                Snackbar.make(
                    binding.root,
                    R.string.habit_exact_settings_unavailable,
                    Snackbar.LENGTH_SHORT
                ).show()
            }
    }

    private fun showHabitDetails(habit: Habit) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("${habit.icon} ${habit.name}")
            .setMessage(
                getString(
                    R.string.habit_details_message,
                    habit.description.ifBlank { getString(R.string.no_description) },
                    habit.streak,
                    habit.totalCompletions,
                    habit.reminderTime
                )
            )
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    private fun completeHabit(habit: Habit) {
        if (dataManager.isHabitCompletedToday(habit.id)) return

        dataManager.addHabitCompletion(
            HabitCompletion(
                id = UUID.randomUUID().toString(),
                habitId = habit.id,
                completedAt = Date()
            )
        )
        loadHabits()
        Snackbar.make(
            binding.root,
            getString(R.string.habit_completed_message, habit.name),
            Snackbar.LENGTH_SHORT
        ).show()
    }

    private fun showDeleteConfirmation(habit: Habit) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.habit_delete_title)
            .setMessage(getString(R.string.habit_delete_message, habit.name))
            .setPositiveButton(R.string.delete) { _, _ ->
                notificationManager.cancelHabitReminder(habit.id)
                dataManager.deleteHabit(habit.id)
                loadHabits()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
