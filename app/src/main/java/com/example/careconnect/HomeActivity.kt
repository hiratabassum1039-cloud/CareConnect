package com.example.careconnect

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

class HomeActivity : AppCompatActivity() {

    private lateinit var etSearchDoctor: EditText
    private lateinit var recentVisitsGrid: GridLayout
    private lateinit var recentVisitsEmpty: TextView
    private lateinit var upcomingContent: View
    private lateinit var upcomingEmpty: TextView
    private var recentVisitCards: List<Pair<View, String>> = emptyList()

    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        setupUserProfile()
        initializeViews()
        setupSearch()
        setupClickListeners()
        CareNavigation.setup(this, CareDestination.HOME)
    }

    override fun onResume() {
        super.onResume()
        loadAppointments()
    }

    private fun setupUserProfile() {
        val user = auth.currentUser
        val userName = user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")
            ?: getString(R.string.user_fallback)
        findViewById<TextView>(R.id.tvUserName).text = getString(R.string.welcome_user, userName)
    }

    private fun initializeViews() {
        etSearchDoctor = findViewById(R.id.etSearchDoctor)
        recentVisitsGrid = findViewById(R.id.recentVisitsGrid)
        recentVisitsEmpty = findViewById(R.id.tvRecentVisitsEmpty)
        upcomingContent = findViewById(R.id.upcomingAppointmentContent)
        upcomingEmpty = findViewById(R.id.tvUpcomingEmpty)
        upcomingContent.visibility = View.GONE
        upcomingEmpty.visibility = View.VISIBLE
    }

    private fun setupSearch() {
        etSearchDoctor.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim()?.lowercase().orEmpty()
                recentVisitCards.forEach { (view, searchableText) ->
                    view.visibility = if (query.isEmpty() || searchableText.contains(query)) View.VISIBLE else View.GONE
                }
                if (recentVisitCards.isNotEmpty()) {
                    val hasMatch = recentVisitCards.any { (view, searchableText) ->
                        query.isEmpty() || searchableText.contains(query)
                    }
                    recentVisitsEmpty.visibility = if (hasMatch) View.GONE else View.VISIBLE
                    if (!hasMatch) recentVisitsEmpty.setText(R.string.no_matching_recent_visits)
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        etSearchDoctor.setOnEditorActionListener { _, _, _ ->
            CareNavigation.open(this, CareDestination.DOCTORS, etSearchDoctor.text.toString().trim())
            true
        }
    }

    private fun setupClickListeners() {
        findViewById<View>(R.id.actionBookAppointment).setOnClickListener {
            startActivity(Intent(this, BookAppointmentActivity::class.java))
        }
        findViewById<View>(R.id.actionFindDoctor).setOnClickListener {
            CareNavigation.open(this, CareDestination.DOCTORS)
        }
        findViewById<View>(R.id.actionHealthRecords).setOnClickListener {
            startActivity(Intent(this, HealthToolsActivity::class.java).putExtra(HealthToolsActivity.EXTRA_TOOL, HealthToolsActivity.RECORDS))
        }
        findViewById<View>(R.id.actionReminders).setOnClickListener {
            startActivity(Intent(this, HealthToolsActivity::class.java).putExtra(HealthToolsActivity.EXTRA_TOOL, HealthToolsActivity.REMINDERS))
        }
        findViewById<View>(R.id.btnNotifications).setOnClickListener {
            CareNavigation.open(this, CareDestination.MESSAGES)
        }
        findViewById<View>(R.id.tvProfile).setOnClickListener {
            CareNavigation.open(this, CareDestination.PROFILE)
        }
        listOf(R.id.cardNeurology, R.id.cardCardiology, R.id.cardOrthopedic, R.id.cardPediatrics)
            .forEach { cardId ->
                findViewById<View>(cardId).setOnClickListener {
                    val speciality = when (cardId) {
                        R.id.cardNeurology -> getString(R.string.neurology)
                        R.id.cardCardiology -> getString(R.string.cardiology)
                        R.id.cardOrthopedic -> getString(R.string.orthopedics)
                        else -> getString(R.string.pediatrics)
                    }
                    CareNavigation.open(this, CareDestination.DOCTORS, speciality)
                }
            }
        findViewById<View>(R.id.cardUpcomingAppointment).setOnClickListener {
            CareNavigation.open(this, CareDestination.APPOINTMENTS)
        }
        findViewById<View>(R.id.tvAllAppointments).setOnClickListener {
            CareNavigation.open(this, CareDestination.APPOINTMENTS)
        }
        findViewById<View>(R.id.tvSeeAllDoctors).setOnClickListener {
            CareNavigation.open(this, CareDestination.DOCTORS)
        }
    }

    private fun loadAppointments() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            showNoUpcoming()
            showRecentVisits(emptyList())
            return
        }

        db.collection("appointments")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                val rows = snapshot.documents.map { document ->
                    val dateMillis = AppointmentSupport.appointmentDateMillis(document)
                    AppointmentRow(
                        dateMillis = dateMillis,
                        doctorName = document.getString("doctorName").orEmpty().ifBlank { getString(R.string.doctor) },
                        speciality = document.getString("speciality").orEmpty().ifBlank { getString(R.string.speciality_not_provided) },
                        appointmentDate = dateMillis?.let { AppointmentSupport.formatDate(java.util.Date(it)) }
                            ?: document.getString("appointmentDate").orEmpty(),
                        appointmentTime = AppointmentSupport.formatTime(this, document.getString("appointmentTime").orEmpty()),
                        status = document.getString("status").orEmpty().ifBlank { getString(R.string.appointment_status_confirmed) }
                    )
                }
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val upcoming = rows.filter { it.dateMillis != null && it.dateMillis >= today }
                    .minByOrNull { it.dateMillis ?: Long.MAX_VALUE }
                if (upcoming == null) showNoUpcoming() else showUpcoming(upcoming)
                showRecentVisits(rows.filter { it.dateMillis != null && it.dateMillis < today }
                    .sortedByDescending { it.dateMillis })
            }
            .addOnFailureListener {
                upcomingContent.visibility = View.GONE
                upcomingEmpty.setText(R.string.upcoming_load_error)
                upcomingEmpty.visibility = View.VISIBLE
                showRecentVisits(emptyList())
            }
    }

    private fun showNoUpcoming() {
        upcomingContent.visibility = View.GONE
        upcomingEmpty.setText(R.string.no_upcoming_appointment)
        upcomingEmpty.visibility = View.VISIBLE
    }

    private fun showUpcoming(row: AppointmentRow) {
        upcomingContent.visibility = View.VISIBLE
        upcomingEmpty.visibility = View.GONE
        findViewById<TextView>(R.id.tvAppointmentDoctor).text = row.doctorName
        findViewById<TextView>(R.id.tvAppointmentSpeciality).text = row.speciality
        findViewById<TextView>(R.id.tvAppointmentDateTime).text = listOf(row.appointmentDate, row.appointmentTime)
            .filter { it.isNotBlank() }.joinToString("  •  ")
        findViewById<TextView>(R.id.tvUpcomingStatus).text = row.status
    }

    private fun showRecentVisits(rows: List<AppointmentRow>) {
        recentVisitsGrid.removeAllViews()
        recentVisitCards = emptyList()
        if (rows.isEmpty()) {
            recentVisitsGrid.visibility = View.GONE
            recentVisitsEmpty.visibility = View.VISIBLE
            recentVisitsEmpty.setText(R.string.completed_visits_placeholder)
            return
        }

        recentVisitsEmpty.visibility = View.GONE
        recentVisitsGrid.visibility = View.VISIBLE
        val cards = mutableListOf<Pair<View, String>>()
        rows.take(4).forEachIndexed { index, row ->
            val card = MaterialCardView(this).apply {
                radius = dp(17).toFloat()
                cardElevation = dp(1).toFloat()
                strokeWidth = dp(1)
                strokeColor = getColor(R.color.border_color)
                setCardBackgroundColor(getColor(R.color.card_background))
                isClickable = true
                isFocusable = true
            }
            val content = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), dp(10), dp(10), dp(10))
            }
            val doctorPicture = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(46), dp(66))
                gravity = Gravity.CENTER
                text = if (index % 2 == 0) "👨‍⚕️" else "👨🏻‍⚕️"
                textSize = 29f
                setBackgroundColor(getColor(R.color.light_blush))
            }
            val name = TextView(this).apply {
                text = row.doctorName
                setTextColor(getColor(R.color.deep_plum))
                textSize = 13.5f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            val specialty = TextView(this).apply {
                text = row.speciality
                setTextColor(getColor(R.color.text_secondary))
                textSize = 12f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(3), 0, 0)
            }
            val viewAppointment = TextView(this).apply {
                text = getString(R.string.view_appointment)
                setTextColor(getColor(R.color.dusty_rose))
                textSize = 10.5f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, dp(8), 0, 0)
            }
            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setPadding(dp(10), 0, 0, 0)
            }
            details.addView(name)
            details.addView(specialty)
            details.addView(viewAppointment)
            content.addView(doctorPicture)
            content.addView(details)
            card.addView(content)
            val params = GridLayout.LayoutParams(
                GridLayout.spec(index / 2),
                GridLayout.spec(index % 2, 1f)
            ).apply {
                width = 0
                height = dp(92)
                setMargins(dp(5), dp(5), dp(5), dp(5))
            }
            recentVisitsGrid.addView(card, params)
            card.setOnClickListener { CareNavigation.open(this, CareDestination.APPOINTMENTS) }
            cards.add(card to "${row.doctorName} ${row.speciality}".lowercase())
        }
        recentVisitCards = cards
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private data class AppointmentRow(
        val dateMillis: Long?,
        val doctorName: String,
        val speciality: String,
        val appointmentDate: String,
        val appointmentTime: String,
        val status: String
    )
}

