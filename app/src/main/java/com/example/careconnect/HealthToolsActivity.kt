package com.example.careconnect

import android.Manifest
import android.app.AlarmManager
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import java.util.Calendar

class HealthToolsActivity : AppCompatActivity() {

    private lateinit var reminderPanel: View
    private lateinit var recordsPanel: View
    private lateinit var reminderTime: TextView
    private lateinit var reminderStatus: TextView
    private lateinit var reminderDescription: TextView
    private lateinit var reminderAction: MaterialButton
    private lateinit var permissionNote: TextView
    private lateinit var notificationSettings: MaterialButton
    private var selectedHour = 8
    private var selectedMinute = 0
    private var enableAfterPermission = false
    private var tool = RECORDS

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_health_tools)
        tool = intent.getStringExtra(EXTRA_TOOL) ?: RECORDS
        reminderPanel = findViewById(R.id.cardReminderSettings)
        recordsPanel = findViewById(R.id.cardHealthRecordsEmpty)
        reminderTime = findViewById(R.id.tvReminderTime)
        reminderStatus = findViewById(R.id.tvReminderStatus)
        reminderDescription = findViewById(R.id.tvReminderDescription)
        reminderAction = findViewById(R.id.btnReminderAction)
        permissionNote = findViewById(R.id.tvReminderPermissionNote)
        notificationSettings = findViewById(R.id.btnOpenNotificationSettings)

        findViewById<View>(R.id.btnHealthToolsBack).setOnClickListener { finish() }
        if (tool == REMINDERS) setupReminders() else showRecordsEmptyState()
    }

    private fun showRecordsEmptyState() {
        findViewById<TextView>(R.id.tvHealthToolsTitle).text = getString(R.string.health_records_title)
        findViewById<TextView>(R.id.tvHealthRecordsEmptyTitle).text = getString(R.string.health_records_empty_title)
        findViewById<TextView>(R.id.tvHealthRecordsEmptyDescription).text = getString(R.string.health_records_empty_description)
        recordsPanel.visibility = View.VISIBLE
        reminderPanel.visibility = View.GONE
    }

    private fun setupReminders() {
        findViewById<TextView>(R.id.tvHealthToolsTitle).text = getString(R.string.health_reminders_title)
        recordsPanel.visibility = View.GONE
        reminderPanel.visibility = View.VISIBLE
        val preferences = getSharedPreferences(REMINDER_PREFS, MODE_PRIVATE)
        selectedHour = preferences.getInt(KEY_HOUR, 8)
        selectedMinute = preferences.getInt(KEY_MINUTE, 0)
        updateReminderState()

        findViewById<View>(R.id.btnChooseReminderTime).setOnClickListener {
            TimePickerDialog(this, { _, hour, minute ->
                selectedHour = hour
                selectedMinute = minute
                preferences.edit().putInt(KEY_HOUR, hour).putInt(KEY_MINUTE, minute).apply()
                if (preferences.getBoolean(KEY_ENABLED, false)) {
                    ReminderScheduler.schedule(this, hour, minute)
                }
                updateReminderState()
            }, selectedHour, selectedMinute, android.text.format.DateFormat.is24HourFormat(this)).show()
        }
        reminderAction.setOnClickListener {
            val enabled = preferences.getBoolean(KEY_ENABLED, false)
            if (enabled) {
                preferences.edit().putBoolean(KEY_ENABLED, false).apply()
                ReminderScheduler.cancel(this)
                updateReminderState()
            } else {
                requestPermissionAndEnable()
            }
        }
        notificationSettings.setOnClickListener {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        }
    }

    private fun requestPermissionAndEnable() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            enableAfterPermission = true
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
            return
        }
        enableReminder()
    }

    @Deprecated("Uses the platform permission result for API 33 notification access.")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_NOTIFICATIONS || !enableAfterPermission) return
        enableAfterPermission = false
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) enableReminder()
        else {
            permissionNote.visibility = View.VISIBLE
            permissionNote.text = getString(R.string.reminder_permission_denied)
            notificationSettings.visibility = View.VISIBLE
        }
    }

    private fun enableReminder() {
        getSharedPreferences(REMINDER_PREFS, MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, true).apply()
        ReminderScheduler.schedule(this, selectedHour, selectedMinute)
        permissionNote.visibility = View.GONE
        notificationSettings.visibility = View.GONE
        updateReminderState()
    }

    private fun updateReminderState() {
        val preferences = getSharedPreferences(REMINDER_PREFS, MODE_PRIVATE)
        val enabled = preferences.getBoolean(KEY_ENABLED, false)
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, selectedHour)
            set(Calendar.MINUTE, selectedMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        reminderTime.text = android.text.format.DateFormat.getTimeFormat(this).format(calendar.time)
        reminderStatus.text = getString(if (enabled) R.string.reminder_status_enabled else R.string.reminder_status_disabled)
        reminderDescription.text = getString(if (enabled) R.string.reminder_description_enabled else R.string.reminder_description_disabled)
        reminderAction.text = getString(if (enabled) R.string.disable_daily_reminder else R.string.enable_daily_reminder)
    }

    companion object {
        const val EXTRA_TOOL = "healthTool"
        const val RECORDS = "records"
        const val REMINDERS = "reminders"
        private const val REMINDER_PREFS = "health_reminders"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_HOUR = "hour"
        private const val KEY_MINUTE = "minute"
        private const val REQUEST_NOTIFICATIONS = 54
    }
}
