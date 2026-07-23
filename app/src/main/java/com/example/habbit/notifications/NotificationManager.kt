package com.example.habbit.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager as AndroidNotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.habbit.MainActivity
import com.example.habbit.R
import com.example.habbit.data.DataManager
import com.example.habbit.data.Habit
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Coordinates notification channels, hydration work, and daily habit alarms.
 *
 * Hydration reminders are interval-based and therefore use WorkManager.
 * Habit reminders are user-selected clock times and therefore use AlarmManager.
 */
class NotificationManager(context: Context) {

    enum class HabitScheduleResult {
        EXACT,
        INEXACT_FALLBACK,
        DISABLED
    }

    companion object {
        private const val CHANNEL_ID_VIBRATION = "habbit_reminders_v2"
        private const val CHANNEL_ID_SILENT = "habbit_reminders_silent_v2"
        private const val CHANNEL_NAME = "Wellness reminders"
        private const val CHANNEL_DESCRIPTION = "Daily habit and hydration reminders"

        private const val HYDRATION_NOTIFICATION_ID = 1001
        private const val HYDRATION_WORK_NAME = "hydration_reminder_work"
        private const val LEGACY_HABIT_WORK_PREFIX = "habit_reminder_"
        private const val MIN_PERIODIC_INTERVAL_MINUTES = 15L

        internal const val ACTION_HABIT_REMINDER =
            "com.example.habbit.action.HABIT_REMINDER"
        internal const val EXTRA_HABIT_ID = "extra_habit_id"
    }

    private val appContext = context.applicationContext
    private val systemNotificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as AndroidNotificationManager
    private val alarmManager =
        appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val dataManager = DataManager(appContext)
    private val workManager = WorkManager.getInstance(appContext)

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val vibrationChannel = NotificationChannel(
            CHANNEL_ID_VIBRATION,
            CHANNEL_NAME,
            AndroidNotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESCRIPTION
            enableVibration(true)
            enableLights(true)
        }

        val silentChannel = NotificationChannel(
            CHANNEL_ID_SILENT,
            "$CHANNEL_NAME (Silent)",
            AndroidNotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "$CHANNEL_DESCRIPTION without vibration"
            enableVibration(false)
            setSound(null, null)
            enableLights(true)
        }

        systemNotificationManager.createNotificationChannels(
            listOf(vibrationChannel, silentChannel)
        )
    }

    fun scheduleHydrationReminders() {
        val settings = dataManager.getSettings()
        if (!settings.notificationsEnabled || !settings.hydrationReminderEnabled) {
            cancelHydrationReminders()
            return
        }

        val intervalMinutes = settings.hydrationInterval
            .toLong()
            .coerceAtLeast(MIN_PERIODIC_INTERVAL_MINUTES)

        val request = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
            intervalMinutes,
            TimeUnit.MINUTES
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                    .build()
            )
            .setInitialDelay(
                calculateHydrationInitialDelayMillis(intervalMinutes),
                TimeUnit.MILLISECONDS
            )
            .build()

        workManager.enqueueUniquePeriodicWork(
            HYDRATION_WORK_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request
        )
    }

    fun cancelHydrationReminders() {
        workManager.cancelUniqueWork(HYDRATION_WORK_NAME)
    }

    /**
     * Schedule the next reminder for this habit.
     *
     * Returns whether Android accepted an exact alarm, an inexact fallback, or no alarm
     * because reminders are disabled.
     */
    fun scheduleHabitReminder(habit: Habit): HabitScheduleResult {
        cancelLegacyHabitWorker(habit.id)

        val settings = dataManager.getSettings()
        if (!settings.notificationsEnabled || !habit.isActive) {
            cancelHabitAlarm(habit.id)
            return HabitScheduleResult.DISABLED
        }

        val triggerAtMillis = calculateNextTriggerMillis(habit.reminderTime)
        val pendingIntent = habitAlarmPendingIntent(habit.id)

        // Use an exact alarm when Android grants exact-alarm access. Otherwise fall back
        // to an inexact while-idle alarm so the reminder still works without crashing.
        val canUseExactAlarm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (!canUseExactAlarm) {
            scheduleInexactAlarm(triggerAtMillis, pendingIntent)
            return HabitScheduleResult.INEXACT_FALLBACK
        }

        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
            HabitScheduleResult.EXACT
        } catch (_: SecurityException) {
            // Exact-alarm access can be revoked while the app is running. Keep the
            // reminder functional by falling back instead of crashing.
            scheduleInexactAlarm(triggerAtMillis, pendingIntent)
            HabitScheduleResult.INEXACT_FALLBACK
        }
    }

    fun canScheduleExactHabitAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    fun cancelHabitReminder(habitId: String) {
        cancelHabitAlarm(habitId)
        cancelLegacyHabitWorker(habitId)
    }

    fun scheduleAllHabitReminders() {
        val settings = dataManager.getSettings()
        dataManager.getHabits().forEach { habit ->
            if (settings.notificationsEnabled && habit.isActive) {
                scheduleHabitReminder(habit)
            } else {
                cancelHabitReminder(habit.id)
            }
        }
    }

    fun showHydrationNotification() {
        val settings = dataManager.getSettings()
        if (!settings.notificationsEnabled ||
            !settings.hydrationReminderEnabled ||
            !hasNotificationPermission() ||
            !isWithinReminderWindow(settings.reminderStartTime, settings.reminderEndTime)
        ) {
            return
        }

        val notification = NotificationCompat.Builder(
            appContext,
            channelId(settings.vibrationEnabled)
        )
            .setSmallIcon(R.drawable.ic_notification_water)
            .setContentTitle(appContext.getString(R.string.notification_hydration_title))
            .setContentText(appContext.getString(R.string.notification_hydration_text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(createMainPendingIntent(HYDRATION_NOTIFICATION_ID))
            .setAutoCancel(true)
            .applyVibrationSetting(settings.vibrationEnabled)
            .build()

        systemNotificationManager.notify(HYDRATION_NOTIFICATION_ID, notification)
    }

    fun showHabitReminder(habit: Habit) {
        val settings = dataManager.getSettings()
        if (!settings.notificationsEnabled ||
            !habit.isActive ||
            !hasNotificationPermission() ||
            dataManager.isHabitCompletedToday(habit.id)
        ) {
            return
        }

        val notificationId = stableRequestCode(habit.id)
        val notification = NotificationCompat.Builder(
            appContext,
            channelId(settings.vibrationEnabled)
        )
            .setSmallIcon(R.drawable.ic_notification_habit)
            .setContentTitle(appContext.getString(R.string.notification_habit_title))
            .setContentText(
                appContext.getString(
                    R.string.notification_habit_message,
                    habit.icon,
                    habit.name
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(createMainPendingIntent(notificationId))
            .setAutoCancel(true)
            .applyVibrationSetting(settings.vibrationEnabled)
            .build()

        systemNotificationManager.notify(notificationId, notification)
    }

    private fun NotificationCompat.Builder.applyVibrationSetting(
        vibrationEnabled: Boolean
    ): NotificationCompat.Builder = apply {
        if (vibrationEnabled) {
            setVibrate(longArrayOf(0, 400, 180, 400))
        } else {
            setSilent(true)
        }
    }

    private fun scheduleInexactAlarm(
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    private fun habitAlarmPendingIntent(habitId: String): PendingIntent {
        val intent = Intent(appContext, HabitAlarmReceiver::class.java).apply {
            action = ACTION_HABIT_REMINDER
            putExtra(EXTRA_HABIT_ID, habitId)
        }
        return PendingIntent.getBroadcast(
            appContext,
            stableRequestCode(habitId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cancelHabitAlarm(habitId: String) {
        alarmManager.cancel(habitAlarmPendingIntent(habitId))
    }

    private fun cancelLegacyHabitWorker(habitId: String) {
        workManager.cancelUniqueWork("$LEGACY_HABIT_WORK_PREFIX$habitId")
    }

    private fun createMainPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun channelId(vibrationEnabled: Boolean): String =
        if (vibrationEnabled) CHANNEL_ID_VIBRATION else CHANNEL_ID_SILENT

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    private fun calculateHydrationInitialDelayMillis(intervalMinutes: Long): Long {
        val settings = dataManager.getSettings()
        val now = Calendar.getInstance()
        val start = parseTime(settings.reminderStartTime)
        val end = parseTime(settings.reminderEndTime)
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)

        if (start != null && end != null && !isMinuteWithinWindow(nowMinutes, start, end)) {
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, start / 60)
                set(Calendar.MINUTE, start % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
            }
            return (target.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
        }

        return TimeUnit.MINUTES.toMillis(intervalMinutes)
    }

    private fun calculateNextTriggerMillis(time: String): Long {
        val targetMinutes = parseTime(time) ?: 9 * 60
        val now = Calendar.getInstance()
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetMinutes / 60)
            set(Calendar.MINUTE, targetMinutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
    }

    private fun isWithinReminderWindow(startTime: String, endTime: String): Boolean {
        val start = parseTime(startTime) ?: return true
        val end = parseTime(endTime) ?: return true
        val now = Calendar.getInstance()
        val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        return isMinuteWithinWindow(nowMinutes, start, end)
    }

    private fun isMinuteWithinWindow(now: Int, start: Int, end: Int): Boolean =
        if (start <= end) now in start..end else now >= start || now <= end

    private fun parseTime(value: String): Int? {
        val parts = value.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    private fun stableRequestCode(value: String): Int = value.hashCode() and Int.MAX_VALUE
}

/** Receives a habit alarm, displays its notification, and schedules tomorrow's alarm. */
class HabitAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NotificationManager.ACTION_HABIT_REMINDER) return

        val habitId = intent.getStringExtra(NotificationManager.EXTRA_HABIT_ID) ?: return
        val dataManager = DataManager(context.applicationContext)
        val habit = dataManager.getHabits().firstOrNull { it.id == habitId } ?: return
        val notificationManager = NotificationManager(context.applicationContext)

        notificationManager.showHabitReminder(habit)
        notificationManager.scheduleHabitReminder(habit)
    }
}

/** Restores daily alarms after reboot, time changes, timezone changes, or app updates. */
class ReminderRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val supportedActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (intent?.action !in supportedActions) return

        val notificationManager = NotificationManager(context.applicationContext)
        notificationManager.scheduleHydrationReminders()
        notificationManager.scheduleAllHabitReminders()
    }
}

class HydrationReminderWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {
    override fun doWork(): Result {
        NotificationManager(applicationContext).showHydrationNotification()
        return Result.success()
    }
}
