package com.example.habbit.ui.dashboard.adapter

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.habbit.R
import com.example.habbit.data.Habit
import com.example.habbit.databinding.ItemDashboardHabitBinding

class DashboardHabitsAdapter(
    private val isHabitCompletedToday: (String) -> Boolean
) : ListAdapter<Habit, DashboardHabitsAdapter.DashboardHabitViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DashboardHabitViewHolder {
        return DashboardHabitViewHolder(
            ItemDashboardHabitBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: DashboardHabitViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class DashboardHabitViewHolder(
        private val binding: ItemDashboardHabitBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(habit: Habit) = with(binding) {
            val context = root.context
            habitIcon.text = habit.icon
            habitName.text = habit.name
            habitStreak.text = "🔥 ${context.getString(R.string.habits_streak, habit.streak)}"

            val color = runCatching { Color.parseColor(habit.color) }
                .getOrDefault(ContextCompat.getColor(context, R.color.primary_blue))
            habitIcon.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(35, Color.red(color), Color.green(color), Color.blue(color)))
                setStroke(2, color)
            }

            completionStatus.visibility = if (isHabitCompletedToday(habit.id)) {
                android.view.View.VISIBLE
            } else {
                android.view.View.GONE
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Habit>() {
        override fun areItemsTheSame(oldItem: Habit, newItem: Habit) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Habit, newItem: Habit) = oldItem == newItem
    }
}
