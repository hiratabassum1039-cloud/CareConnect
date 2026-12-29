package com.example.careconnect

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.util.Calendar
import java.util.Date

class BookAppointmentActivity : AppCompatActivity() {

    private lateinit var dateCards: List<MaterialCardView>
    private lateinit var timeCards: List<MaterialCardView>
    private lateinit var consultationCards: List<MaterialCardView>
    private lateinit var tvConsultationFee: TextView

    private var selectedDate = ""
    private var selectedDateStorage = ""
    private var selectedDateMillis = 0L
    private var selectedTime = ""
    private var selectedTimeStorage = ""
    private var selectedConsultation = IN_PERSON
    private var selectedFee: Int? = AppointmentSupport.IN_PERSON_CONSULTATION_FEE
    private var selectedDateCard: MaterialCardView? = null
    private var selectedTimeCard: MaterialCardView? = null
    private var selectedConsultationCard: MaterialCardView? = null
    private var doctorName = "Dr. William Anderson"
    private var speciality = "Neurologist"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_book_appointment)

        doctorName = intent.getStringExtra(EXTRA_DOCTOR_NAME)?.takeIf { it.isNotBlank() } ?: doctorName
        speciality = intent.getStringExtra(EXTRA_SPECIALITY)?.takeIf { it.isNotBlank() } ?: speciality
        findViewById<TextView>(R.id.tvSelectedDoctorName).text = doctorName
        findViewById<TextView>(R.id.tvSelectedDoctorSpeciality).text = speciality
        tvConsultationFee = findViewById(R.id.tvConsultationFee)

        initializeCards()
        setAvailableDates()
        setAvailableTimes()
        setupDefaultSelections()
        setupSelectionListeners()
        setupButtons()
    }

    private fun initializeCards() {
        dateCards = listOf(findViewById(R.id.dateOne), findViewById(R.id.dateTwo), findViewById(R.id.dateThree), findViewById(R.id.dateFour))
        timeCards = listOf(findViewById(R.id.timeOne), findViewById(R.id.timeTwo), findViewById(R.id.timeThree), findViewById(R.id.timeFour), findViewById(R.id.timeFive), findViewById(R.id.timeSix))
        consultationCards = listOf(findViewById(R.id.cardInPerson), findViewById(R.id.cardOnline))
    }

    private fun setAvailableDates() {
        dateCards.forEachIndexed { index, card ->
            val date = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, index + 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val labels = card.textViews()
            if (labels.size >= 3) {
                val locale = java.util.Locale.getDefault()
                labels[0].text = java.text.SimpleDateFormat("EEE", locale).format(date.time).uppercase(locale)
                labels[1].text = java.text.SimpleDateFormat("dd", locale).format(date.time)
                labels[2].text = java.text.SimpleDateFormat("MMM", locale).format(date.time)
            }
            card.tag = date.timeInMillis
        }
    }

    private fun setAvailableTimes() {
        val times = listOf(9 to 0, 10 to 30, 11 to 30, 14 to 0, 15 to 30, 16 to 30)
        val formatter = android.text.format.DateFormat.getTimeFormat(this)
        timeCards.forEachIndexed { index, card ->
            val (hour, minute) = times[index]
            val calendar = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            card.textViews().firstOrNull()?.text = formatter.format(calendar.time)
            card.tag = String.format(java.util.Locale.US, "%02d:%02d", hour, minute)
        }
    }

    private fun setupDefaultSelections() {
        selectCard(dateCards.first(), DATE)
        selectCard(timeCards.first(), TIME)
        selectCard(consultationCards.first(), CONSULTATION)
    }

    private fun setupSelectionListeners() {
        dateCards.forEach { card -> card.setOnClickListener { selectCard(card, DATE) } }
        timeCards.forEach { card -> card.setOnClickListener { selectCard(card, TIME) } }
        consultationCards.forEach { card -> card.setOnClickListener { selectCard(card, CONSULTATION) } }
    }

    private fun selectCard(card: MaterialCardView, type: String) {
        val cards = when (type) {
            DATE -> dateCards
            TIME -> timeCards
            else -> consultationCards
        }
        val selectedColor = ContextCompat.getColor(this, R.color.dusty_rose)
        val normalColor = ContextCompat.getColor(this, R.color.border_color)
        val selectedBackground = ContextCompat.getColor(this, R.color.light_blush)
        val normalBackground = ContextCompat.getColor(this, R.color.card_background)

        cards.forEach { item ->
            val isSelected = item == card
            item.strokeColor = if (isSelected) selectedColor else normalColor
            item.strokeWidth = dpToPx(if (isSelected) 2 else 1)
            item.setCardBackgroundColor(if (isSelected) selectedBackground else normalBackground)
            item.textViews().forEach { label ->
                label.setTextColor(ContextCompat.getColor(this, R.color.deep_plum))
            }
        }

        when (type) {
            DATE -> {
                selectedDateCard = card
                selectedDateMillis = card.tag as? Long ?: 0L
                selectedDate = AppointmentSupport.formatDate(Date(selectedDateMillis))
                selectedDateStorage = AppointmentSupport.formatStoredDate(Date(selectedDateMillis))
            }
            TIME -> {
                selectedTimeCard = card
                selectedTime = card.textViews().firstOrNull()?.text?.toString().orEmpty()
                selectedTimeStorage = card.tag as? String ?: selectedTime
            }
            CONSULTATION -> {
                selectedConsultationCard = card
                if (card.id == R.id.cardInPerson) {
                    selectedConsultation = IN_PERSON
                    selectedFee = AppointmentSupport.IN_PERSON_CONSULTATION_FEE
                } else {
                    selectedConsultation = ONLINE
                    selectedFee = AppointmentSupport.ONLINE_CONSULTATION_FEE
                }
                tvConsultationFee.text = AppointmentSupport.formatFee(this, selectedFee)
            }
        }
    }

    private fun setupButtons() {
        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<MaterialButton>(R.id.btnContinueBooking).setOnClickListener {
            if (selectedDateCard == null || selectedTimeCard == null || selectedConsultationCard == null) return@setOnClickListener
            val intent = Intent(this, ReviewAppointmentActivity::class.java).apply {
                putExtra("doctorName", doctorName)
                putExtra("speciality", speciality)
                putExtra("appointmentDate", selectedDate)
                putExtra("appointmentDateStorage", selectedDateStorage)
                putExtra("appointmentDateMillis", selectedDateMillis)
                putExtra("appointmentTime", selectedTime)
                putExtra("appointmentTimeStorage", selectedTimeStorage)
                putExtra("consultationType", selectedConsultation)
                putExtra("consultationFee", selectedFee ?: UNKNOWN_FEE)
            }
            startActivity(intent)
        }
    }

    private fun MaterialCardView.textViews(): List<TextView> {
        val result = mutableListOf<TextView>()
        fun collect(view: View) {
            if (view is TextView) result.add(view)
            else if (view is ViewGroup) for (i in 0 until view.childCount) collect(view.getChildAt(i))
        }
        collect(this)
        return result
    }

    private fun dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_DOCTOR_NAME = "doctorName"
        const val EXTRA_SPECIALITY = "speciality"
        const val UNKNOWN_FEE = -1
        private const val DATE = "date"
        private const val TIME = "time"
        private const val CONSULTATION = "consultation"
        private const val IN_PERSON = "In-Person Visit"
        private const val ONLINE = "Online Consultation"
    }
}
