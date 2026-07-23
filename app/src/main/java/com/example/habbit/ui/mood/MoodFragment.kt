package com.example.habbit.ui.mood

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.habbit.R
import com.example.habbit.data.DataManager
import com.example.habbit.data.MoodEntry
import com.example.habbit.databinding.FragmentMoodBinding
import com.example.habbit.ui.mood.adapter.MoodEmojiAdapter
import com.example.habbit.ui.mood.adapter.MoodHistoryAdapter
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MoodFragment : Fragment() {

    private var _binding: FragmentMoodBinding? = null
    private val binding get() = _binding!!

    private lateinit var dataManager: DataManager
    private lateinit var moodHistoryAdapter: MoodHistoryAdapter
    private var editingEntry: MoodEntry? = null

    private val moodEmojis = listOf(
        "😄", "😊", "🙂", "😌", "🥰",
        "🤩", "🤔", "😐", "😕", "🙁",
        "😔", "😢", "😭", "😤", "😠",
        "😰", "😴", "🥱", "🤒", "🤯"
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMoodBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dataManager = DataManager(requireContext())
        setupRecyclerView()
        setupEmojiGrid()
        binding.btnSaveMood.setOnClickListener { saveMood() }
        loadMoodData(resetEditor = true)
    }

    override fun onResume() {
        super.onResume()
        if (::dataManager.isInitialized && editingEntry == null) {
            loadMoodData(resetEditor = true)
        }
    }

    private fun setupRecyclerView() {
        moodHistoryAdapter = MoodHistoryAdapter(
            onEdit = { entry ->
                editingEntry = entry
                binding.selectedEmoji.text = entry.emoji
                binding.etMoodNote.setText(entry.notes)
                binding.btnSaveMood.text = getString(R.string.mood_update)
            },
            onDelete = { entry ->
                dataManager.deleteMoodEntry(entry.id)
                if (editingEntry?.id == entry.id) resetEditor()
                loadMoodData(resetEditor = false)
            }
        )

        binding.moodHistoryRecyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = moodHistoryAdapter
        }
    }

    private fun setupEmojiGrid() {
        binding.emojiGrid.adapter = MoodEmojiAdapter(moodEmojis) { emoji ->
            binding.selectedEmoji.text = emoji
        }
    }

    private fun loadMoodData(resetEditor: Boolean) {
        val entries = dataManager.getMoodEntries()
            .sortedWith(compareByDescending<MoodEntry> { it.date }.thenByDescending { it.time })
        moodHistoryAdapter.submitList(entries)

        val isEmpty = entries.isEmpty()
        binding.emptyStateLayout.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.moodHistoryRecyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
        if (resetEditor) resetEditor()
    }

    private fun saveMood() {
        val emoji = binding.selectedEmoji.text.toString()
        val notes = binding.etMoodNote.text?.toString()?.trim().orEmpty()
        val original = editingEntry

        if (original != null) {
            dataManager.updateMoodEntry(original.copy(emoji = emoji, notes = notes))
        } else {
            val now = Date()
            dataManager.addMoodEntry(
                MoodEntry(
                    id = UUID.randomUUID().toString(),
                    emoji = emoji,
                    date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now),
                    time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now),
                    notes = notes
                )
            )
        }

        Snackbar.make(
            binding.root,
            if (original == null) R.string.mood_saved else R.string.mood_updated,
            Snackbar.LENGTH_SHORT
        ).show()
        resetEditor()
        loadMoodData(resetEditor = false)
    }

    private fun resetEditor() {
        editingEntry = null
        binding.selectedEmoji.text = "😊"
        binding.etMoodNote.setText("")
        binding.btnSaveMood.text = getString(R.string.mood_save)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
