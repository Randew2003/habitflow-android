package com.example.habbit.ui.habits.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.habbit.R
import com.example.habbit.data.Habit
import com.example.habbit.databinding.ItemHabitBinding

class HabitsAdapter(
    private val onHabitClick: (Habit) -> Unit,
    private val onHabitComplete: (Habit) -> Unit,
    private val onHabitEdit: (Habit) -> Unit,
    private val onHabitDelete: (Habit) -> Unit,
    private val isHabitCompletedToday: (String) -> Boolean
) : ListAdapter<Habit, HabitsAdapter.HabitViewHolder>(HabitDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        return HabitViewHolder(
            ItemHabitBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class HabitViewHolder(
        private val binding: ItemHabitBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(habit: Habit) = with(binding) {
            val context = root.context
            habitIcon.text = habit.icon
            habitName.text = habit.name
            habitDescription.text = habit.description
            habitDescription.visibility = if (habit.description.isBlank()) View.GONE else View.VISIBLE
            habitStreak.text = "🔥 ${context.getString(R.string.habits_streak, habit.streak)}"
            habitReminder.text = "⏰ ${habit.reminderTime}"

            val habitColor = runCatching { Color.parseColor(habit.color) }
                .getOrDefault(ContextCompat.getColor(context, R.color.primary_blue))
            habitIcon.background = createIconBackground(habitColor)

            val completed = isHabitCompletedToday(habit.id)
            btnComplete.isEnabled = !completed
            btnComplete.text = context.getString(
                if (completed) R.string.habits_completed else R.string.habits_complete
            )
            btnComplete.icon = if (completed) ContextCompat.getDrawable(context, R.drawable.ic_check) else null
            btnComplete.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(
                    context,
                    if (completed) R.color.success_container else R.color.primary_container
                )
            )
            btnComplete.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (completed) R.color.success_green else R.color.primary_blue
                )
            )

            root.setOnClickListener { onHabitClick(habit) }
            btnComplete.setOnClickListener { if (!completed) onHabitComplete(habit) }
            btnMore.setOnClickListener { showMoreOptions(habit) }
        }

        private fun createIconBackground(color: Int): GradientDrawable {
            return GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(35, Color.red(color), Color.green(color), Color.blue(color)))
                setStroke(2, color)
            }
        }

        private fun showMoreOptions(habit: Habit) {
            PopupMenu(binding.root.context, binding.btnMore).apply {
                menuInflater.inflate(R.menu.habit_options_menu, menu)
                setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        R.id.action_edit -> onHabitEdit(habit)
                        R.id.action_delete -> onHabitDelete(habit)
                        else -> return@setOnMenuItemClickListener false
                    }
                    true
                }
            }.show()
        }
    }

    class HabitDiffCallback : DiffUtil.ItemCallback<Habit>() {
        override fun areItemsTheSame(oldItem: Habit, newItem: Habit) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Habit, newItem: Habit) = oldItem == newItem
    }
}
