package com.example.careconnect

import android.os.Bundle
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class MyAppointmentsActivity : AppCompatActivity() {

    private lateinit var loading: View
    private lateinit var errorPanel: View
    private lateinit var content: View
    private lateinit var emptyCard: View
    private lateinit var empty: TextView
    private lateinit var upcomingHeading: TextView
    private lateinit var pastHeading: TextView
    private lateinit var otherHeading: TextView
    private lateinit var upcomingList: LinearLayout
    private lateinit var pastList: LinearLayout
    private lateinit var otherList: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_appointments)
        loading = findViewById(R.id.appointmentsLoading)
        errorPanel = findViewById(R.id.appointmentsError)
        content = findViewById(R.id.appointmentsScroll)
        emptyCard = findViewById(R.id.cardAppointmentsEmpty)
        empty = findViewById(R.id.tvAppointmentsEmpty)
        upcomingHeading = findViewById(R.id.tvUpcomingHeading)
        pastHeading = findViewById(R.id.tvPastHeading)
        otherHeading = findViewById(R.id.tvOtherHeading)
        upcomingList = findViewById(R.id.upcomingAppointmentsList)
        pastList = findViewById(R.id.pastAppointmentsList)
        otherList = findViewById(R.id.otherAppointmentsList)

        findViewById<View>(R.id.btnRefreshAppointments).setOnClickListener { refreshAppointments() }
        findViewById<View>(R.id.btnRetryAppointments).setOnClickListener { refreshAppointments() }
        CareNavigation.setup(this, CareDestination.APPOINTMENTS)
    }

    override fun onResume() {
        super.onResume()
        refreshAppointments()
    }

    fun refreshAppointments() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            showError(getString(R.string.sign_in_to_view_appointments))
            return
        }

        loading.visibility = View.VISIBLE
        errorPanel.visibility = View.GONE
        content.visibility = View.GONE
        FirebaseFirestore.getInstance().collection("appointments")
            .whereEqualTo("userId", user.uid)
            .get()
            .addOnSuccessListener { snapshot ->
                loading.visibility = View.GONE
                content.visibility = View.VISIBLE
                renderAppointments(snapshot.documents)
            }
            .addOnFailureListener { exception ->
                showError(exception.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.appointments_load_error))
            }
    }

    private fun renderAppointments(documents: List<DocumentSnapshot>) {
        upcomingList.removeAllViews()
        pastList.removeAllViews()
        otherList.removeAllViews()
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dated = documents.map { it to AppointmentSupport.appointmentDateMillis(it) }
        val upcoming = dated.filter { it.second != null && it.second!! >= today }
            .sortedBy { it.second }
        val past = dated.filter { it.second != null && it.second!! < today }
            .sortedByDescending { it.second }
        val undated = dated.filter { it.second == null }

        empty.visibility = if (documents.isEmpty()) View.VISIBLE else View.GONE
        emptyCard.visibility = if (documents.isEmpty()) View.VISIBLE else View.GONE
        upcomingHeading.visibility = if (upcoming.isEmpty()) View.GONE else View.VISIBLE
        pastHeading.visibility = if (past.isEmpty()) View.GONE else View.VISIBLE
        otherHeading.visibility = if (undated.isEmpty()) View.GONE else View.VISIBLE
        upcoming.forEach { (document, _) -> upcomingList.addView(createAppointmentCard(document)) }
        past.forEach { (document, _) -> pastList.addView(createAppointmentCard(document)) }
        undated.forEach { (document, _) -> otherList.addView(createAppointmentCard(document)) }
    }

    private fun createAppointmentCard(document: DocumentSnapshot): MaterialCardView {
        fun text(key: String, fallback: String): String = document.getString(key)?.takeIf { it.isNotBlank() } ?: fallback
        val fee = document.getLong("consultationFee")?.toInt()
            ?: document.getDouble("consultationFee")?.toInt()
        val reference = text("bookingReference", document.id)
        val date = AppointmentSupport.appointmentDateMillis(document)
            ?.let { AppointmentSupport.formatDate(java.util.Date(it)) }
            ?: text("appointmentDate", getString(R.string.date_not_provided))
        val time = AppointmentSupport.formatTime(this, text("appointmentTime", getString(R.string.time_not_provided)))
        val rawStatus = text("status", "").lowercase()
        val (statusLabel, statusInk, statusFill) = when (rawStatus) {
            "confirmed", "scheduled" -> Triple(getString(R.string.appointment_status_confirmed), R.color.dusty_rose, R.color.light_blush)
            "completed" -> Triple(getString(R.string.appointment_status_completed), R.color.deep_plum, R.color.light_blush)
            "cancelled", "canceled" -> Triple(getString(R.string.appointment_status_cancelled), R.color.text_secondary, R.color.input_background)
            "pending" -> Triple(getString(R.string.appointment_status_pending), R.color.deep_plum, R.color.light_blush)
            else -> Triple(text("status", getString(R.string.appointment_status_unavailable)), R.color.text_secondary, R.color.input_background)
        }
        val consultationType = when (text("consultationType", "")) {
            "In-Person Visit", "In Person" -> getString(R.string.in_person_visit)
            "Online Consultation", "Video Call" -> getString(R.string.online_consultation)
            else -> text("consultationType", getString(R.string.consultation_type_unavailable))
        }
        val card = MaterialCardView(this).apply {
            radius = dp(16).toFloat()
            cardElevation = dp(1).toFloat()
            strokeWidth = dp(1)
            strokeColor = getColor(R.color.border_color)
            setCardBackgroundColor(getColor(R.color.card_background))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(11), dp(10), dp(11), dp(10))
            background = GradientDrawable().apply {
                setColor(getColor(R.color.light_blush))
                cornerRadius = dp(12).toFloat()
            }
        }
        val doctorIcon = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = getDrawable(R.drawable.bg_home_circle)
            setImageResource(R.drawable.ic_doctor)
            imageTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.dusty_rose))
            contentDescription = getString(R.string.doctor)
        }
        val doctorDetails = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(dp(10), 0, dp(6), 0)
        }
        doctorDetails.addView(TextView(this).apply {
            text = text("doctorName", getString(R.string.doctor))
            textSize = 14f
            setTextColor(getColor(R.color.deep_plum))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        doctorDetails.addView(TextView(this).apply {
            text = text("speciality", getString(R.string.speciality_not_provided))
            textSize = 12f
            setTextColor(getColor(R.color.text_secondary))
            setPadding(0, dp(2), 0, 0)
        })
        val statusChip = TextView(this).apply {
            text = statusLabel
            textSize = 10.5f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(getColor(statusInk))
            setPadding(dp(9), dp(6), dp(9), dp(6))
            background = GradientDrawable().apply {
                setColor(getColor(statusFill))
                cornerRadius = dp(18).toFloat()
            }
        }
        heading.addView(doctorIcon)
        heading.addView(doctorDetails)
        heading.addView(statusChip)
        column.addView(heading)

        val dateTimeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12)
            }
        }
        fun addDateTimeBlock(iconResource: Int, label: String, value: String, endMargin: Int): View {
            val block = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginEnd = dp(endMargin)
                }
                setPadding(dp(11), dp(10), dp(11), dp(10))
                background = GradientDrawable().apply {
                    setColor(getColor(R.color.input_background))
                    cornerRadius = dp(11).toFloat()
                }
            }
            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
            }
            top.addView(ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(16), dp(16))
                setImageResource(iconResource)
                imageTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.dusty_rose))
                contentDescription = label
            })
            top.addView(TextView(this).apply {
                text = label
                textSize = 10.5f
                setTextColor(getColor(R.color.text_secondary))
                setPadding(dp(5), 0, 0, 0)
            })
            block.addView(top)
            block.addView(TextView(this).apply {
                text = value
                textSize = 12f
                setTextColor(getColor(R.color.deep_plum))
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                maxLines = 2
                setPadding(0, dp(5), 0, 0)
            })
            return block
        }
        dateTimeRow.addView(addDateTimeBlock(R.drawable.ic_calendar_check, getString(R.string.appointment_date_label), date, 5))
        dateTimeRow.addView(addDateTimeBlock(R.drawable.ic_clock, getString(R.string.appointment_time_label), time, 0))
        column.addView(dateTimeRow)

        val consultationRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
            setPadding(dp(4), dp(2), dp(4), dp(2))
        }
        consultationRow.addView(ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
            setImageResource(R.drawable.ic_video)
            imageTintList = android.content.res.ColorStateList.valueOf(getColor(R.color.dusty_rose))
            contentDescription = getString(R.string.consultation_type_label)
        })
        val consultationText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(dp(8), 0, dp(8), 0)
        }
        consultationText.addView(TextView(this).apply {
            text = getString(R.string.consultation_type_label)
            textSize = 10.5f
            setTextColor(getColor(R.color.text_secondary))
        })
        consultationText.addView(TextView(this).apply {
            text = consultationType
            textSize = 12f
            setTextColor(getColor(R.color.deep_plum))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(3), 0, 0)
        })
        consultationRow.addView(consultationText)
        val feeText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.END
        }
        feeText.addView(TextView(this).apply {
            text = getString(R.string.consultation_fee)
            textSize = 10.5f
            setTextColor(getColor(R.color.text_secondary))
        })
        feeText.addView(TextView(this).apply {
            text = AppointmentSupport.formatFee(this@MyAppointmentsActivity, fee)
            textSize = 14f
            setTextColor(getColor(R.color.dusty_rose))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(2), 0, 0)
        })
        consultationRow.addView(feeText)
        column.addView(consultationRow)

        val separator = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)).apply { topMargin = dp(11); bottomMargin = dp(8) }
            setBackgroundColor(getColor(R.color.border_color))
        }
        column.addView(separator)
        column.addView(TextView(this).apply {
            text = getString(R.string.booking_reference_format, reference)
            textSize = 11f
            setTextColor(getColor(R.color.text_secondary))
        })
        card.addView(column)
        return card
    }

    private fun showError(message: String) {
        loading.visibility = View.GONE
        content.visibility = View.GONE
        errorPanel.visibility = View.VISIBLE
        findViewById<TextView>(R.id.tvAppointmentsError).text = message
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
