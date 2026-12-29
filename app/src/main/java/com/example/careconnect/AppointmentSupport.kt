package com.example.careconnect

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.DocumentSnapshot
import java.text.SimpleDateFormat
import java.text.ParsePosition
import java.util.Date
import java.util.Locale

object AppointmentSupport {
    const val IN_PERSON_CONSULTATION_FEE = 2500
    const val ONLINE_CONSULTATION_FEE = 3000

    private fun appointmentDateFormat(locale: Locale) = SimpleDateFormat("EEEE, dd MMMM yyyy", locale).apply {
        isLenient = false
    }

    fun formatDate(date: Date, locale: Locale = Locale.getDefault()): String = appointmentDateFormat(locale).format(date)
    fun formatStoredDate(date: Date): String = appointmentDateFormat(Locale.ENGLISH).format(date)

    fun formatTime(context: android.content.Context, storedTime: String): String {
        val parsed = listOf("HH:mm", "h:mm a", "hh:mm a").firstNotNullOfOrNull { pattern ->
            val locale = if (pattern == "HH:mm") Locale.US else Locale.ENGLISH
            val parser = SimpleDateFormat(pattern, locale).apply { isLenient = false }
            val position = ParsePosition(0)
            parser.parse(storedTime, position)?.takeIf { position.index == storedTime.length }
        } ?: return storedTime
        return android.text.format.DateFormat.getTimeFormat(context).format(parsed)
    }

    fun appointmentDateMillis(document: DocumentSnapshot): Long? {
        document.getLong("appointmentDateMillis")?.let { return it }
        val value = document.getString("appointmentDate") ?: return null
        return listOf(
            "EEEE, dd MMMM yyyy",
            "EEEE, d MMMM yyyy",
            "EEEE, dd MMMM yyyy"
        ).firstNotNullOfOrNull { pattern ->
            runCatching {
                SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }
                    .parse(value)?.time
            }.getOrNull()
        }
    }

    fun formatFee(activity: Activity, fee: Int?): String = fee?.let {
        activity.getString(R.string.fee_format, String.format(Locale.US, "%,d", it))
    } ?: activity.getString(R.string.fee_to_be_confirmed)
}

enum class CareDestination(val value: String) {
    HOME("home"), APPOINTMENTS("appointments"), DOCTORS("doctors"), MESSAGES("messages"), PROFILE("profile");

    companion object {
        fun from(value: String?): CareDestination = entries.firstOrNull { it.value == value } ?: HOME
    }
}

object CareNavigation {
    fun setup(activity: Activity, selected: CareDestination) {
        val ids = mapOf(
            CareDestination.HOME to Triple(R.id.navHome, R.id.navIconHome, R.id.navLabelHome),
            CareDestination.APPOINTMENTS to Triple(R.id.navAppointments, R.id.navIconAppointments, R.id.navLabelAppointments),
            CareDestination.DOCTORS to Triple(R.id.navDoctors, R.id.navIconDoctors, R.id.navLabelDoctors),
            CareDestination.MESSAGES to Triple(R.id.navMessages, R.id.navIconMessages, R.id.navLabelMessages),
            CareDestination.PROFILE to Triple(R.id.navProfile, R.id.navIconProfile, R.id.navLabelProfile)
        )
        ids.forEach { (destination, views) ->
            val active = destination == selected
            val tint = ContextCompat.getColor(activity, if (active) R.color.dusty_rose else R.color.text_secondary)
            activity.findViewById<ImageView>(views.second).imageTintList = ColorStateList.valueOf(tint)
            activity.findViewById<TextView>(views.third).apply {
                setTextColor(tint)
                if (active) setTypeface(typeface, android.graphics.Typeface.BOLD)
                else setTypeface(typeface, android.graphics.Typeface.NORMAL)
            }
            activity.findViewById<View>(views.first).setOnClickListener { open(activity, destination) }
        }
    }

    fun open(activity: Activity, destination: CareDestination, searchQuery: String? = null) {
        if (destination == CareDestination.HOME && activity is HomeActivity) return
        if (destination == CareDestination.APPOINTMENTS && activity is MyAppointmentsActivity) {
            activity.refreshAppointments()
            return
        }
        if (destination == CareDestination.DOCTORS && activity is CareSectionActivity && activity.currentDestination == destination) return
        if (destination == CareDestination.MESSAGES && activity is CareSectionActivity && activity.currentDestination == destination) return
        if (destination == CareDestination.PROFILE && activity is CareSectionActivity && activity.currentDestination == destination) return

        val target = when (destination) {
            CareDestination.HOME -> HomeActivity::class.java
            CareDestination.APPOINTMENTS -> MyAppointmentsActivity::class.java
            else -> CareSectionActivity::class.java
        }
        val intent = Intent(activity, target).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(CareSectionActivity.EXTRA_DESTINATION, destination.value)
            searchQuery?.let { putExtra(CareSectionActivity.EXTRA_SEARCH_QUERY, it) }
        }
        activity.startActivity(intent)
        if (destination == CareDestination.HOME) activity.finish()
    }
}
