package com.example.habbit.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.habbit.MainActivity
import com.example.habbit.R
import com.example.habbit.data.DataManager

class HabbitWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        /** Refresh every active widget immediately after habit data changes. */
        fun refreshAll(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, HabbitWidgetProvider::class.java)
            val widgetIds = appWidgetManager.getAppWidgetIds(component)
            widgetIds.forEach { widgetId ->
                updateAppWidget(context, appWidgetManager, widgetId)
            }
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val dataManager = DataManager(context)
            val habits = dataManager.getHabits().filter { it.isActive }
            val completionRate = dataManager.getTodayHabitsCompletionRate()
            val completedCount = habits.count { dataManager.isHabitCompletedToday(it.id) }

            val views = RemoteViews(context.packageName, R.layout.widget_habbit).apply {
                setTextViewText(R.id.widget_progress_text, "${(completionRate * 100).toInt()}%")
                setTextViewText(R.id.widget_habits_text, "$completedCount/${habits.size}")

                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                setOnClickPendingIntent(R.id.widget_container, pendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
