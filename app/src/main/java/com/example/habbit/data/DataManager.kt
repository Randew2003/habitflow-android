package com.example.habbit.data

import android.content.Context
import android.content.SharedPreferences
import com.example.habbit.widget.HabbitWidgetProvider
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** SharedPreferences-backed repository for the app's small local data sets. */
class DataManager(context: Context) {

    private val appContext = context.applicationContext
    private val preferences: SharedPreferences =
        appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getHabits(): List<Habit> = readList(KEY_HABITS)

    fun saveHabits(habits: List<Habit>) {
        writeList(KEY_HABITS, habits)
    }

    fun addHabit(habit: Habit) {
        saveHabits(getHabits() + habit)
        refreshWidget()
    }

    fun updateHabit(habit: Habit) {
        val habits = getHabits().toMutableList()
        val index = habits.indexOfFirst { it.id == habit.id }
        if (index == -1) return
        habits[index] = habit
        saveHabits(habits)
        refreshWidget()
    }

    fun deleteHabit(habitId: String) {
        saveHabits(getHabits().filterNot { it.id == habitId })
        saveHabitCompletions(getHabitCompletions().filterNot { it.habitId == habitId })
        refreshWidget()
    }

    fun getHabitCompletions(): List<HabitCompletion> = readList(KEY_HABIT_COMPLETIONS)

    fun saveHabitCompletions(completions: List<HabitCompletion>) {
        writeList(KEY_HABIT_COMPLETIONS, completions)
    }

    fun addHabitCompletion(completion: HabitCompletion) {
        if (isHabitCompletedToday(completion.habitId)) return
        val completions = getHabitCompletions() + completion
        saveHabitCompletions(completions)
        updateHabitStatistics(completion.habitId, completions)
        refreshWidget()
    }

    fun isHabitCompletedToday(habitId: String): Boolean {
        val (start, end) = todayRange()
        return getHabitCompletions().any {
            it.habitId == habitId && it.completedAt in start..end
        }
    }

    fun getMoodEntries(): List<MoodEntry> = readList(KEY_MOOD_ENTRIES)

    fun saveMoodEntries(entries: List<MoodEntry>) {
        writeList(KEY_MOOD_ENTRIES, entries)
    }

    fun addMoodEntry(entry: MoodEntry) {
        saveMoodEntries(getMoodEntries() + entry)
    }

    fun updateMoodEntry(updated: MoodEntry) {
        val entries = getMoodEntries().toMutableList()
        val index = entries.indexOfFirst { it.id == updated.id }
        if (index == -1) return
        entries[index] = updated
        saveMoodEntries(entries)
    }

    fun deleteMoodEntry(entryId: String) {
        saveMoodEntries(getMoodEntries().filterNot { it.id == entryId })
    }

    fun getMoodEntryForToday(): MoodEntry? {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return getMoodEntries()
            .filter { it.date == today }
            .maxByOrNull { it.time }
    }

    fun saveSettings(settings: AppSettings) {
        preferences.edit().putString(KEY_SETTINGS, gson.toJson(settings)).apply()
    }

    fun getSettings(): AppSettings {
        val json = preferences.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching { gson.fromJson(json, AppSettings::class.java) }
            .getOrNull() ?: AppSettings()
    }

    fun getTodayHabitsCompletionRate(): Float {
        val activeHabits = getHabits().filter(Habit::isActive)
        if (activeHabits.isEmpty()) return 0f

        val (start, end) = todayRange()
        val completedIds = getHabitCompletions()
            .asSequence()
            .filter { it.completedAt in start..end }
            .map(HabitCompletion::habitId)
            .toSet()
        return activeHabits.count { it.id in completedIds }.toFloat() / activeHabits.size
    }

    fun clearAllData() {
        preferences.edit().clear().apply()
        refreshWidget()
    }

    private fun updateHabitStatistics(
        habitId: String,
        allCompletions: List<HabitCompletion>
    ) {
        val habits = getHabits().toMutableList()
        val index = habits.indexOfFirst { it.id == habitId }
        if (index == -1) return

        val habitCompletions = allCompletions.filter { it.habitId == habitId }
        val completionDays = habitCompletions
            .map { startOfDay(it.completedAt).time }
            .toSet()

        val today = startOfDay(Date())
        var expectedDay = Calendar.getInstance().apply {
            time = today
            if (today.time !in completionDays) add(Calendar.DAY_OF_YEAR, -1)
        }
        var streak = 0
        while (expectedDay.timeInMillis in completionDays) {
            streak++
            expectedDay.add(Calendar.DAY_OF_YEAR, -1)
        }

        habits[index] = habits[index].copy(
            streak = streak,
            totalCompletions = habitCompletions.size
        )
        saveHabits(habits)
    }

    private fun todayRange(): Pair<Date, Date> {
        val startCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCalendar = (startCalendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            add(Calendar.MILLISECOND, -1)
        }
        return startCalendar.time to endCalendar.time
    }

    private fun startOfDay(date: Date): Date = Calendar.getInstance().apply {
        time = date
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.time

    private inline fun <reified T> readList(key: String): List<T> {
        val json = preferences.getString(key, null) ?: return emptyList()
        val type = object : TypeToken<List<T>>() {}.type
        return runCatching { gson.fromJson<List<T>>(json, type) }
            .getOrNull() ?: emptyList()
    }

    private fun <T> writeList(key: String, values: List<T>) {
        preferences.edit().putString(key, gson.toJson(values)).apply()
    }

    private fun refreshWidget() {
        runCatching { HabbitWidgetProvider.refreshAll(appContext) }
    }

    companion object {
        private const val PREFERENCES_NAME = "habbit_prefs"
        private const val KEY_HABITS = "habits"
        private const val KEY_MOOD_ENTRIES = "mood_entries"
        private const val KEY_HABIT_COMPLETIONS = "habit_completions"
        private const val KEY_SETTINGS = "app_settings"
    }
}
