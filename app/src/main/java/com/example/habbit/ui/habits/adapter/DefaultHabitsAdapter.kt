package com.example.habbit.ui.habits.adapter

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
import com.example.habbit.databinding.ItemDefaultHabitBinding

class DefaultHabitsAdapter(
    private val onHabitSelected: (Habit) -> Unit
) : ListAdapter<Habit, DefaultHabitsAdapter.DefaultHabitViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DefaultHabitViewHolder {
        return DefaultHabitViewHolder(
            ItemDefaultHabitBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: DefaultHabitViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class DefaultHabitViewHolder(
        private val binding: ItemDefaultHabitBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(habit: Habit) = with(binding) {
            val context = root.context
            habitIcon.text = habit.icon
            habitName.text = habit.name
            habitReminder.text = "⏰ ${habit.reminderTime}"

            val color = runCatching { Color.parseColor(habit.color) }
                .getOrDefault(ContextCompat.getColor(context, R.color.primary_blue))
            habitIcon.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(35, Color.red(color), Color.green(color), Color.blue(color)))
                setStroke(2, color)
            }

            root.setOnClickListener { onHabitSelected(habit) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Habit>() {
        override fun areItemsTheSame(oldItem: Habit, newItem: Habit) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Habit, newItem: Habit) = oldItem == newItem
    }
}
