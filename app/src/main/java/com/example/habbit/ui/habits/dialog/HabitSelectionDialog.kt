package com.example.habbit.ui.habits.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.habbit.data.DataManager
import com.example.habbit.data.DefaultHabits
import com.example.habbit.data.Habit
import com.example.habbit.databinding.DialogHabitSelectionBinding
import com.example.habbit.ui.habits.adapter.DefaultHabitsAdapter
import java.util.UUID

class HabitSelectionDialog(
    private val onHabitSelected: (Habit) -> Unit
) : DialogFragment() {

    private var _binding: DialogHabitSelectionBinding? = null
    private val binding get() = _binding!!

    private lateinit var dataManager: DataManager
    private lateinit var defaultHabitsAdapter: DefaultHabitsAdapter

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return super.onCreateDialog(savedInstanceState).apply {
            setCancelable(true)
            setCanceledOnTouchOutside(true)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogHabitSelectionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dataManager = DataManager(requireContext())
        setupSuggestions()
        setupActions()
    }

    private fun setupSuggestions() {
        defaultHabitsAdapter = DefaultHabitsAdapter { template ->
            val habit = template.copy(id = UUID.randomUUID().toString(), isActive = true)
            dataManager.addHabit(habit)
            onHabitSelected(habit)
            dismiss()
        }

        binding.defaultHabitsRecyclerView.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = defaultHabitsAdapter
        }
        defaultHabitsAdapter.submitList(DefaultHabits.defaultHabits)
    }

    private fun setupActions() {
        binding.btnCreateCustom.setOnClickListener {
            AddEditHabitDialog { habit ->
                dataManager.addHabit(habit)
                onHabitSelected(habit)
                dismiss()
            }.show(parentFragmentManager, "CustomHabitDialog")
        }
        binding.btnCancel.setOnClickListener { dismiss() }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                (resources.displayMetrics.widthPixels * 0.92f).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
