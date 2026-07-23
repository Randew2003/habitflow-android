package com.example.habbit.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.habbit.R
import com.example.habbit.ThemeManager
import com.example.habbit.data.AppSettings
import com.example.habbit.data.DataManager
import com.example.habbit.databinding.FragmentSettingsBinding
import com.example.habbit.notifications.NotificationManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var dataManager: DataManager
    private lateinit var notificationManager: NotificationManager
    private var isUpdatingUi = false
    private var permissionRequestSource = PermissionRequestSource.NOTIFICATIONS

    private enum class PermissionRequestSource { NOTIFICATIONS, HYDRATION }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            updateSettings { settings ->
                settings.copy(
                    notificationsEnabled = true,
                    hydrationReminderEnabled = settings.hydrationReminderEnabled ||
                        permissionRequestSource == PermissionRequestSource.HYDRATION
                )
            }
            applyReminderSchedules()
            showSnackbar(R.string.settings_notifications_enabled)
        } else {
            updateSettings { it.copy(notificationsEnabled = false) }
            applyReminderSchedules()
            showPermissionDeniedDialog()
        }
        loadSettings()
    }

    private val exactAlarmSettingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (!::notificationManager.isInitialized) return@registerForActivityResult
        notificationManager.scheduleAllHabitReminders()
        loadSettings()
        showSnackbar(
            if (notificationManager.canScheduleExactHabitAlarms()) {
                R.string.habit_exact_enabled
            } else {
                R.string.habit_exact_not_enabled
            }
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        dataManager = DataManager(requireContext())
        notificationManager = NotificationManager(requireContext())
        setupListeners()
        loadSettings()
    }

    override fun onResume() {
        super.onResume()
        if (::dataManager.isInitialized) loadSettings()
    }

    private fun setupListeners() = with(binding) {
        notificationsSwitch.setOnCheckedChangeListener { _, enabled ->
            if (isUpdatingUi) return@setOnCheckedChangeListener

            if (enabled && !hasNotificationPermission()) {
                permissionRequestSource = PermissionRequestSource.NOTIFICATIONS
                setSwitchesSilently(notifications = false)
                requestNotificationPermission()
                return@setOnCheckedChangeListener
            }

            updateSettings { it.copy(notificationsEnabled = enabled) }
            applyReminderSchedules()
            loadSettings()
            showSnackbar(
                if (enabled) R.string.settings_notifications_enabled
                else R.string.settings_notifications_disabled
            )
        }

        exactReminderLayout.setOnClickListener { openExactAlarmSettings() }

        hydrationReminderSwitch.setOnCheckedChangeListener { _, enabled ->
            if (isUpdatingUi) return@setOnCheckedChangeListener

            if (enabled && !hasNotificationPermission()) {
                permissionRequestSource = PermissionRequestSource.HYDRATION
                setSwitchesSilently(hydration = false)
                requestNotificationPermission()
                return@setOnCheckedChangeListener
            }

            updateSettings {
                it.copy(
                    hydrationReminderEnabled = enabled,
                    notificationsEnabled = if (enabled) true else it.notificationsEnabled
                )
            }
            applyReminderSchedules()
            loadSettings()
            showSnackbar(
                if (enabled) R.string.settings_hydration_enabled
                else R.string.settings_hydration_disabled
            )
        }

        vibrationSwitch.setOnCheckedChangeListener { _, enabled ->
            if (isUpdatingUi) return@setOnCheckedChangeListener
            updateSettings { it.copy(vibrationEnabled = enabled) }
        }

        reminderIntervalLayout.setOnClickListener {
            if (hydrationReminderSwitch.isChecked) showReminderIntervalDialog()
        }
        themeLayout.setOnClickListener { showThemeDialog() }
        aboutLayout.setOnClickListener { showAboutDialog() }
        shareLayout.setOnClickListener { shareApp() }
        rateLayout.setOnClickListener { rateApp() }
    }

    private fun loadSettings() {
        val saved = dataManager.getSettings()
        val permissionGranted = hasNotificationPermission()

        if (!permissionGranted && saved.notificationsEnabled) {
            dataManager.saveSettings(saved.copy(notificationsEnabled = false))
            applyReminderSchedules()
        }

        val current = dataManager.getSettings()
        val notificationsActive = current.notificationsEnabled && permissionGranted

        isUpdatingUi = true
        with(binding) {
            notificationsSwitch.isChecked = notificationsActive
            hydrationReminderSwitch.isChecked = current.hydrationReminderEnabled
            hydrationReminderSwitch.isEnabled = notificationsActive
            vibrationSwitch.isChecked = current.vibrationEnabled
            vibrationSwitch.isEnabled = notificationsActive
            reminderIntervalText.text = formatInterval(current.hydrationInterval)
            themeText.text = formatThemeName(current.theme)
            exactReminderText.text = getString(
                if (notificationManager.canScheduleExactHabitAlarms()) {
                    R.string.settings_exact_enabled
                } else {
                    R.string.settings_exact_flexible
                }
            )
            updateIntervalRow(notificationsActive && current.hydrationReminderEnabled)
        }
        isUpdatingUi = false
    }

    private fun updateIntervalRow(enabled: Boolean) {
        binding.reminderIntervalLayout.isEnabled = enabled
        binding.reminderIntervalLayout.alpha = if (enabled) 1f else 0.45f
    }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        dataManager.saveSettings(transform(dataManager.getSettings()))
    }

    private fun applyReminderSchedules() {
        val settings = dataManager.getSettings()
        if (settings.notificationsEnabled && settings.hydrationReminderEnabled) {
            notificationManager.scheduleHydrationReminders()
        } else {
            notificationManager.cancelHydrationReminders()
        }
        notificationManager.scheduleAllHabitReminders()
    }

    private fun showReminderIntervalDialog() {
        val labels = arrayOf(
            getString(R.string.interval_15_minutes),
            getString(R.string.interval_30_minutes),
            getString(R.string.interval_1_hour),
            getString(R.string.interval_2_hours),
            getString(R.string.interval_3_hours),
            getString(R.string.interval_4_hours)
        )
        val values = intArrayOf(15, 30, 60, 120, 180, 240)
        val current = dataManager.getSettings().hydrationInterval.coerceAtLeast(15)
        val selectedIndex = values.indexOf(current).takeIf { it >= 0 } ?: 2

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_interval_dialog_title)
            .setSingleChoiceItems(labels, selectedIndex) { dialog, index ->
                updateSettings { it.copy(hydrationInterval = values[index]) }
                binding.reminderIntervalText.text = labels[index]
                notificationManager.scheduleHydrationReminders()
                showSnackbar(R.string.settings_interval_updated)
                dialog.dismiss()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showThemeDialog() {
        val labels = arrayOf(
            getString(R.string.theme_light),
            getString(R.string.theme_dark),
            getString(R.string.theme_system)
        )
        val values = arrayOf(
            ThemeManager.THEME_LIGHT,
            ThemeManager.THEME_DARK,
            ThemeManager.THEME_SYSTEM
        )
        val selected = values.indexOf(
            ThemeManager.normalize(dataManager.getSettings().theme)
        ).takeIf { it >= 0 } ?: 0

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_theme_dialog_title)
            .setSingleChoiceItems(labels, selected) { dialog, index ->
                val theme = values[index]
                updateSettings { it.copy(theme = theme) }
                dialog.dismiss()
                requireActivity().window.decorView.post { ThemeManager.applyTheme(theme) }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setSwitchesSilently(
        notifications: Boolean? = null,
        hydration: Boolean? = null
    ) {
        isUpdatingUi = true
        notifications?.let { binding.notificationsSwitch.isChecked = it }
        hydration?.let { binding.hydrationReminderSwitch.isChecked = it }
        isUpdatingUi = false
    }

    private fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_allow_reminders_title)
                .setMessage(R.string.settings_allow_reminders_message)
                .setPositiveButton(R.string.continue_label) { _, _ ->
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        } else {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun showPermissionDeniedDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_permission_required_title)
            .setMessage(R.string.settings_permission_required_message)
            .setPositiveButton(R.string.settings_open_android_settings) { _, _ -> openAppSettings() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun openExactAlarmSettings() {
        if (notificationManager.canScheduleExactHabitAlarms()) {
            showSnackbar(R.string.habit_exact_enabled)
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${requireContext().packageName}")
        }
        runCatching { exactAlarmSettingsLauncher.launch(intent) }
            .onFailure { showSnackbar(R.string.habit_exact_settings_unavailable) }
    }

    private fun openAppSettings() {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", requireContext().packageName, null)
        })
    }

    private fun showAboutDialog() {
        val version = runCatching {
            requireContext().packageManager
                .getPackageInfo(requireContext().packageName, 0)
                .versionName.orEmpty()
        }.getOrDefault("1.0").ifBlank { "1.0" }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.settings_about)
            .setMessage(getString(R.string.settings_about_message, version))
            .setPositiveButton(R.string.ok, null)
            .show()
    }

    private fun shareApp() {
        startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, getString(R.string.settings_share_subject))
                    putExtra(Intent.EXTRA_TEXT, getString(R.string.settings_share_message))
                },
                getString(R.string.settings_share_chooser)
            )
        )
    }

    private fun rateApp() {
        val packageName = requireContext().packageName
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName")
        ).apply { setPackage("com.android.vending") }
        val browserIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
        )

        runCatching { startActivity(marketIntent) }
            .recoverCatching { startActivity(browserIntent) }
            .onFailure { showSnackbar(R.string.settings_rating_unavailable) }
    }

    private fun showSnackbar(messageRes: Int) {
        _binding?.root?.let {
            Snackbar.make(it, getString(messageRes), Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun formatInterval(minutes: Int): String = when (minutes.coerceAtLeast(15)) {
        60 -> getString(R.string.interval_1_hour)
        120 -> getString(R.string.interval_2_hours)
        180 -> getString(R.string.interval_3_hours)
        240 -> getString(R.string.interval_4_hours)
        else -> getString(R.string.interval_minutes, minutes.coerceAtLeast(15))
    }

    private fun formatThemeName(theme: String): String = when (ThemeManager.normalize(theme)) {
        ThemeManager.THEME_DARK -> getString(R.string.theme_dark)
        ThemeManager.THEME_SYSTEM -> getString(R.string.theme_system)
        else -> getString(R.string.theme_light)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
