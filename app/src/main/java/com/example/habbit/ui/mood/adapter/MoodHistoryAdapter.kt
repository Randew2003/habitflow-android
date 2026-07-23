package com.example.habbit.ui.mood.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.habbit.data.MoodEntry
import com.example.habbit.databinding.ItemMoodHistoryBinding
import java.text.SimpleDateFormat
import java.util.*

class MoodHistoryAdapter(
    private val onEdit: (MoodEntry) -> Unit,
    private val onDelete: (MoodEntry) -> Unit
) : ListAdapter<MoodEntry, MoodHistoryAdapter.MoodHistoryViewHolder>(MoodHistoryDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoodHistoryViewHolder {
        val binding = ItemMoodHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MoodHistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MoodHistoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MoodHistoryViewHolder(
        private val binding: ItemMoodHistoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(moodEntry: MoodEntry) {
            binding.apply {
                moodEmoji.text = moodEntry.emoji
                moodDate.text = formatDate(moodEntry.date)
                moodTime.text = moodEntry.time
                
                if (moodEntry.notes.isNotEmpty()) {
                    moodNotes.text = moodEntry.notes
                    moodNotes.visibility = android.view.View.VISIBLE
                } else {
                    moodNotes.visibility = android.view.View.GONE
                }

                btnEdit.setOnClickListener { onEdit(moodEntry) }
                btnDelete.setOnClickListener { onDelete(moodEntry) }
            }
        }

        private fun formatDate(dateString: String): String {
            return try {
                val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val outputFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                val date = inputFormat.parse(dateString)
                outputFormat.format(date ?: Date())
            } catch (e: Exception) {
                dateString
            }
        }
    }

    class MoodHistoryDiffCallback : DiffUtil.ItemCallback<MoodEntry>() {
        override fun areItemsTheSame(oldItem: MoodEntry, newItem: MoodEntry): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: MoodEntry, newItem: MoodEntry): Boolean {
            return oldItem == newItem
        }
    }
}



