package com.example.habbit.ui.habits.dialog

import android.app.Dialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.format.DateFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.DialogFragment
import com.example.habbit.R
import com.example.habbit.data.Habit
import com.example.habbit.databinding.DialogAddEditHabitBinding
import com.google.android.material.snackbar.Snackbar
import java.util.Date
import java.util.UUID
import kotlin.math.min

class AddEditHabitDialog(
    private val habit: Habit? = null,
    private val onHabitSaved: (Habit) -> Unit
) : DialogFragment() {

    private var _binding: DialogAddEditHabitBinding? = null
    private val binding get() = _binding!!

    private val availableIcons = listOf(
        "💧", "📖", "🏃", "🧘", "🍎", "💤", "🏋️", "🚶",
        "☕", "🎵", "🎨", "📝", "🧹", "🌱", "💪", "🧠"
    )

    private val availableColors = listOf(
        "#3B82F6", "#22C55E", "#F59E0B", "#EF4444",
        "#8B5CF6", "#14B8A6", "#EC4899", "#6366F1",
        "#06B6D4", "#84CC16", "#F97316", "#64748B"
    )

    private var selectedIcon = habit?.icon ?: "📝"
    private var selectedColor = habit?.color ?: "#3B82F6"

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
        _binding = DialogAddEditHabitBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupSelectors()
        setupTimePicker()
        setupActions()
        populateForm()
    }

    /** Builds horizontally scrollable selectors with a clear selected state. */
    private fun setupSelectors() {
        renderIconOptions()
        renderColorOptions()
    }

    private fun renderIconOptions() {
        binding.iconOptions.removeAllViews()

        availableIcons.forEach { icon ->
            val isSelected = icon == selectedIcon
            val option = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(52), dp(52)).apply {
                    marginEnd = dp(9)
                }
                gravity = Gravity.CENTER
                text = icon
                textSize = 24f
                contentDescription = getString(R.string.habit_icon_option, icon)
                isClickable = true
                isFocusable = true
                background = createRoundedSelectorBackground(isSelected)
                setOnClickListener {
                    selectedIcon = icon
                    binding.selectedIcon.text = icon
                    renderIconOptions()
                }
            }
            binding.iconOptions.addView(option)
        }
    }

    private fun renderColorOptions() {
        binding.colorOptions.removeAllViews()

        availableColors.forEach { colorHex ->
            val isSelected = colorHex == selectedColor
            val parsedColor = parseColorOrDefault(colorHex)
            val option = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply {
                    marginEnd = dp(10)
                }
                gravity = Gravity.CENTER
                text = if (isSelected) "✓" else ""
                textSize = 17f
                setTextColor(contrastingTextColor(parsedColor))
                contentDescription = getString(R.string.habit_color_option, colorHex)
                isClickable = true
                isFocusable = true
                background = createColorBackground(parsedColor, isSelected)
                setOnClickListener {
                    selectedColor = colorHex
                    updateColorPreview()
                    renderColorOptions()
                }
            }
            binding.colorOptions.addView(option)
        }
    }

    private fun createRoundedSelectorBackground(selected: Boolean): GradientDrawable {
        val fill = ContextCompat.getColor(
            requireContext(),
            if (selected) R.color.primary_container else R.color.surface_variant
        )
        val stroke = ContextCompat.getColor(
            requireContext(),
            if (selected) R.color.primary_blue else R.color.outline_color
        )

        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16).toFloat()
            setColor(fill)
            setStroke(dp(if (selected) 3 else 1), stroke)
        }
    }

    private fun createColorBackground(color: Int, selected: Boolean): GradientDrawable {
        val strokeColor = ContextCompat.getColor(
            requireContext(),
            if (selected) R.color.primary_text else R.color.surface_light
        )

        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke(dp(if (selected) 4 else 2), strokeColor)
        }
    }

    private fun setupTimePicker() {
        binding.etReminderTime.setOnClickListener {
            val parts = binding.etReminderTime.text?.toString()?.split(":").orEmpty()
            val initialHour = parts.getOrNull(0)?.toIntOrNull() ?: 9
            val initialMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0

            TimePickerDialog(
                requireContext(),
                { _, hour, minute ->
                    binding.etReminderTime.setText(String.format("%02d:%02d", hour, minute))
                },
                initialHour,
                initialMinute,
                DateFormat.is24HourFormat(requireContext())
            ).show()
        }
    }

    private fun setupActions() {
        binding.btnSave.setOnClickListener { saveHabit() }
        binding.btnCancel.setOnClickListener { dismiss() }
    }

    private fun populateForm() = with(binding) {
        dialogTitle.text = getString(
            if (habit == null) R.string.habit_create else R.string.habits_edit
        )
        btnSave.text = getString(if (habit == null) R.string.habit_create else R.string.habit_update)
        selectedIcon.text = this@AddEditHabitDialog.selectedIcon
        updateColorPreview()

        habit?.let {
            etHabitName.setText(it.name)
            etDescription.setText(it.description)
            etReminderTime.setText(it.reminderTime)
        }
    }

    private fun updateColorPreview() {
        val color = parseColorOrDefault(selectedColor)
        binding.selectedColor.apply {
            background = createColorBackground(color, selected = true)
            setTextColor(contrastingTextColor(color))
        }
    }

    private fun saveHabit() {
        val name = binding.etHabitName.text?.toString()?.trim().orEmpty()
        val description = binding.etDescription.text?.toString()?.trim().orEmpty()
        val reminderTime = binding.etReminderTime.text?.toString()?.trim().orEmpty()

        if (name.isBlank()) {
            binding.etHabitName.error = getString(R.string.habit_name_required)
            binding.etHabitName.requestFocus()
            return
        }

        if (!TIME_PATTERN.matches(reminderTime)) {
            Snackbar.make(
                binding.root,
                if (reminderTime.isBlank()) R.string.habit_time_required else R.string.habit_time_invalid,
                Snackbar.LENGTH_SHORT
            ).show()
            return
        }

        val savedHabit = habit?.copy(
            name = name,
            description = description,
            icon = selectedIcon,
            color = selectedColor,
            reminderTime = reminderTime
        ) ?: Habit(
            id = UUID.randomUUID().toString(),
            name = name,
            description = description,
            icon = selectedIcon,
            color = selectedColor,
            reminderTime = reminderTime,
            isActive = true,
            createdAt = Date()
        )

        onHabitSaved(savedHabit)
        dismiss()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setGravity(Gravity.CENTER)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

            val metrics = resources.displayMetrics
            val width = min(
                (metrics.widthPixels * 0.94f).toInt(),
                resources.getDimensionPixelSize(R.dimen.dialog_max_width)
            )
            val height = min(
                (metrics.heightPixels * 0.90f).toInt(),
                resources.getDimensionPixelSize(R.dimen.dialog_max_height)
            )
            setLayout(width, height)
        }
    }

    private fun parseColorOrDefault(value: String): Int =
        runCatching { Color.parseColor(value) }.getOrDefault(Color.BLUE)

    private fun contrastingTextColor(background: Int): Int =
        if (ColorUtils.calculateLuminance(background) > 0.55) Color.BLACK else Color.WHITE

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private val TIME_PATTERN = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
    }
}
