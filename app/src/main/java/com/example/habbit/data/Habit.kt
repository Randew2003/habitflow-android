package com.example.habbit.data

import java.util.Date

/**
 * Data class representing a habit in the habit tracking app
 * @param id Unique identifier for the habit
 * @param name Display name of the habit
 * @param description Optional description of the habit
 * @param icon Emoji or icon representing the habit
 * @param color Color code for the habit (hex format)
 * @param reminderTime Time when reminder should be sent (24-hour format)
 * @param isActive Whether the habit is currently active
 * @param createdAt Date when the habit was created
 * @param streak Current streak count
 * @param totalCompletions Total number of times completed
 */
data class Habit(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val icon: String = "📝",
    val color: String = "#2196F3",
    val reminderTime: String = "09:00",
    val isActive: Boolean = true,
    val createdAt: Date = Date(),
    val streak: Int = 0,
    val totalCompletions: Int = 0
)

/**
 * Data class representing a habit completion entry
 * @param id Unique identifier for the completion entry
 * @param habitId ID of the habit that was completed
 * @param completedAt Date and time when the habit was completed
 * @param notes Optional notes about the completion
 */
data class HabitCompletion(
    val id: String = "",
    val habitId: String = "",
    val completedAt: Date = Date(),
    val notes: String = ""
)

/**
 * Data class representing a mood entry
 * @param id Unique identifier for the mood entry
 * @param emoji Emoji representing the mood
 * @param date Date of the mood entry
 * @param time Time of the mood entry
 * @param notes Optional notes about the mood
 */
data class MoodEntry(
    val id: String = "",
    val emoji: String = "😊",
    val date: String = "",
    val time: String = "",
    val notes: String = ""
)

/**
 * Data class representing app settings
 * @param hydrationReminderEnabled Whether hydration reminders are enabled
 * @param hydrationInterval Interval between hydration reminders in minutes
 * @param reminderStartTime Start time for daily reminders
 * @param reminderEndTime End time for daily reminders
 * @param theme Theme preference (light/dark/system)
 * @param notificationsEnabled Whether notifications are enabled
 * @param vibrationEnabled Whether vibration is enabled for notifications
 */
data class AppSettings(
    val hydrationReminderEnabled: Boolean = false,
    val hydrationInterval: Int = 60, // minutes
    val reminderStartTime: String = "08:00",
    val reminderEndTime: String = "22:00",
    val theme: String = "light", // light, dark, system; light is the first-install default
    val notificationsEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true
)


