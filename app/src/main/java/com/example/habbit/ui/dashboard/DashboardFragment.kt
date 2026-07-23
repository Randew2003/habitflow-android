package com.example.habbit.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.habbit.R
import com.example.habbit.data.DataManager
import com.example.habbit.data.Habit
import com.example.habbit.data.MoodEntry
import com.example.habbit.databinding.FragmentDashboardBinding
import com.example.habbit.ui.dashboard.adapter.DashboardHabitsAdapter
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private lateinit var dataManager: DataManager
    private lateinit var dashboardHabitsAdapter: DashboardHabitsAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dataManager = DataManager(requireContext())
        setupHeader()
        setupChart()
        setupHabitsRecyclerView()
        setupActions()
        loadDashboardData()
    }

    override fun onResume() {
        super.onResume()
        if (::dataManager.isInitialized) loadDashboardData()
    }

    private fun setupHeader() {
        val now = Calendar.getInstance()
        binding.greetingText.text = getString(
            when (now.get(Calendar.HOUR_OF_DAY)) {
                in 5..11 -> R.string.dashboard_greeting_morning
                in 12..16 -> R.string.dashboard_greeting_afternoon
                else -> R.string.dashboard_greeting_evening
            }
        )
        binding.dateText.text = SimpleDateFormat(
            "EEEE, d MMMM",
            Locale.getDefault()
        ).format(now.time)
    }

    private fun setupChart() = with(binding.pieChart) {
        setUsePercentValues(false)
        description.isEnabled = false
        legend.isEnabled = false
        setDrawEntryLabels(false)
        isDrawHoleEnabled = true
        setHoleColor(android.graphics.Color.TRANSPARENT)
        holeRadius = 67f
        transparentCircleRadius = 0f
        setDrawCenterText(true)
        isRotationEnabled = false
        isHighlightPerTapEnabled = false
        setTouchEnabled(false)
        setExtraOffsets(2f, 2f, 2f, 2f)
    }

    private fun setupHabitsRecyclerView() {
        dashboardHabitsAdapter = DashboardHabitsAdapter { habitId ->
            dataManager.isHabitCompletedToday(habitId)
        }
        binding.todayHabitsRecyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = dashboardHabitsAdapter
            setHasFixedSize(false)
        }
    }

    private fun setupActions() {
        binding.addHabitCta.setOnClickListener {
            requireActivity()
                .findViewById<BottomNavigationView>(R.id.bottom_navigation)
                ?.selectedItemId = R.id.nav_habits
        }
    }

    private fun loadDashboardData() {
        val activeHabits = dataManager.getHabits().filter(Habit::isActive)
        val completedHabits = activeHabits.filter { dataManager.isHabitCompletedToday(it.id) }
        val completionRate = dataManager.getTodayHabitsCompletionRate()
        val latestMood = dataManager.getMoodEntries()
            .maxWithOrNull(compareBy<MoodEntry> { it.date }.thenBy { it.time })

        updateDashboard(
            habits = activeHabits,
            completedHabits = completedHabits,
            completionRate = completionRate,
            latestMood = latestMood
        )
    }

    private fun updateDashboard(
        habits: List<Habit>,
        completedHabits: List<Habit>,
        completionRate: Float,
        latestMood: MoodEntry?
    ) = with(binding) {
        val hasHabits = habits.isNotEmpty()
        progressCard.visibility = if (hasHabits) View.VISIBLE else View.GONE
        completedSectionHeader.visibility = if (hasHabits) View.VISIBLE else View.GONE
        completedEmptyText.visibility = View.GONE
        todayHabitsRecyclerView.visibility = View.GONE
        emptyStateLayout.visibility = if (hasHabits) View.GONE else View.VISIBLE

        if (!hasHabits) {
            moodSummary.visibility = View.GONE
            dashboardHabitsAdapter.submitList(emptyList())
            return
        }

        val percentage = (completionRate * 100).toInt().coerceIn(0, 100)
        val completedCount = completedHabits.size
        completionRateText.text = "$percentage%"
        habitsCompletedText.text = getString(
            R.string.dashboard_habits_count,
            completedCount,
            habits.size
        )
        completionProgress.setProgressCompat(percentage, true)
        completedCountText.text = getString(R.string.dashboard_done_count, completedCount)

        updateMood(latestMood)
        updateChart(habits.size, completedCount, percentage)

        dashboardHabitsAdapter.submitList(completedHabits)
        val hasCompletedHabits = completedHabits.isNotEmpty()
        todayHabitsRecyclerView.visibility = if (hasCompletedHabits) View.VISIBLE else View.GONE
        completedEmptyText.visibility = if (hasCompletedHabits) View.GONE else View.VISIBLE
    }

    private fun updateMood(mood: MoodEntry?) = with(binding) {
        if (mood == null) {
            moodSummary.visibility = View.GONE
            return
        }

        moodSummary.visibility = View.VISIBLE
        moodEmoji.text = mood.emoji
        moodNote.text = mood.notes.ifBlank {
            getString(R.string.dashboard_mood_recorded_at, mood.time)
        }
        moodNote.visibility = View.VISIBLE
    }

    private fun updateChart(total: Int, completed: Int, percentage: Int) {
        val remaining = (total - completed).coerceAtLeast(0)
        val entries = listOf(
            PieEntry(completed.toFloat()),
            PieEntry(remaining.toFloat())
        )
        val dataSet = PieDataSet(entries, "").apply {
            colors = listOf(
                ContextCompat.getColor(requireContext(), R.color.success_green),
                0x55FFFFFF
            )
            setDrawValues(false)
            sliceSpace = 3f
            selectionShift = 0f
        }

        binding.pieChart.apply {
            data = PieData(dataSet)
            centerText = "$percentage%"
            setCenterTextSize(21f)
            setCenterTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            setCenterTextTypeface(android.graphics.Typeface.DEFAULT_BOLD)
            animateY(650, Easing.EaseOutCubic)
            invalidate()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
