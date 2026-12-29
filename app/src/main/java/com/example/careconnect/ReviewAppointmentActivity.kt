package com.example.careconnect

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale
import java.util.UUID

class ReviewAppointmentActivity : AppCompatActivity() {

    private lateinit var btnConfirmAppointment: MaterialButton
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private var isSaving = false
    private var appointmentDateMillis = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_review_appointment)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
        btnConfirmAppointment = findViewById(R.id.btnConfirmAppointment)

        val doctorName = intent.getStringExtra("doctorName")?.takeIf { it.isNotBlank() } ?: getString(R.string.doctor)
        val speciality = intent.getStringExtra("speciality")?.takeIf { it.isNotBlank() } ?: getString(R.string.speciality_not_provided)
        val appointmentDate = intent.getStringExtra("appointmentDate")?.takeIf { it.isNotBlank() } ?: getString(R.string.date_not_provided)
        val appointmentDateStorage = intent.getStringExtra("appointmentDateStorage")?.takeIf { it.isNotBlank() } ?: appointmentDate
        val appointmentTime = intent.getStringExtra("appointmentTime")?.takeIf { it.isNotBlank() } ?: getString(R.string.time_not_provided)
        val appointmentTimeStorage = intent.getStringExtra("appointmentTimeStorage")?.takeIf { it.isNotBlank() } ?: appointmentTime
        val consultationKey = intent.getStringExtra("consultationType")
        val consultationType = when (consultationKey) {
            "In-Person Visit" -> getString(R.string.in_person_visit)
            "Online Consultation" -> getString(R.string.online_consultation)
            else -> consultationKey?.takeIf { it.isNotBlank() } ?: getString(R.string.consultation_type_unavailable)
        }
        val feeValue = intent.getIntExtra("consultationFee", BookAppointmentActivity.UNKNOWN_FEE)
        val consultationFee = feeValue.takeIf { it >= 0 }
        appointmentDateMillis = intent.getLongExtra("appointmentDateMillis", 0L)

        findViewById<TextView>(R.id.tvDoctorName).text = doctorName
        findViewById<TextView>(R.id.tvDoctorSpeciality).text = speciality
        findViewById<TextView>(R.id.tvAppointmentDate).text = appointmentDate
        findViewById<TextView>(R.id.tvAppointmentTime).text = appointmentTime
        findViewById<TextView>(R.id.tvConsultationType).text = consultationType
        findViewById<TextView>(R.id.tvConsultationFee).text = AppointmentSupport.formatFee(this, consultationFee)
        findViewById<TextView>(R.id.tvTotalAmount).text = AppointmentSupport.formatFee(this, consultationFee)

        val feeNotice = findViewById<TextView>(R.id.tvFeeNotice)
        if (consultationFee == null) {
            feeNotice.visibility = View.VISIBLE
            feeNotice.text = getString(R.string.fee_not_configured_notice)
            btnConfirmAppointment.isEnabled = false
            btnConfirmAppointment.text = getString(R.string.fee_to_be_confirmed)
        } else {
            feeNotice.visibility = View.GONE
            btnConfirmAppointment.isEnabled = true
            btnConfirmAppointment.text = getString(R.string.confirm_appointment)
        }

        btnConfirmAppointment.setOnClickListener {
            if (consultationFee == null || isSaving) return@setOnClickListener
            saveAppointment(
                doctorName = doctorName,
                speciality = speciality,
                appointmentDate = appointmentDateStorage,
                appointmentTime = appointmentTimeStorage,
                consultationType = consultationKey ?: consultationType,
                consultationFee = consultationFee
            )
        }
    }

    private fun saveAppointment(
        doctorName: String,
        speciality: String,
        appointmentDate: String,
        appointmentTime: String,
        consultationType: String,
        consultationFee: Int
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, R.string.please_sign_in_to_book, Toast.LENGTH_LONG).show()
            return
        }

        isSaving = true
        btnConfirmAppointment.isEnabled = false
        btnConfirmAppointment.text = getString(R.string.saving_appointment)

        val bookingReference = "CC-${UUID.randomUUID().toString().uppercase(Locale.US)}"
        val appointmentData = hashMapOf<String, Any>(
            "bookingReference" to bookingReference,
            "userId" to currentUser.uid,
            "doctorName" to doctorName,
            "speciality" to speciality,
            "appointmentDate" to appointmentDate,
            "appointmentDateMillis" to appointmentDateMillis,
            "appointmentTime" to appointmentTime,
            "consultationType" to consultationType,
            "consultationFee" to consultationFee,
            "totalAmount" to consultationFee,
            "status" to "Confirmed",
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("appointments")
            .document(bookingReference)
            .set(appointmentData)
            .addOnSuccessListener {
                startActivity(Intent(this, AppointmentSuccessActivity::class.java).apply {
                    putExtra("bookingReference", bookingReference)
                })
                finish()
            }
            .addOnFailureListener { exception ->
                isSaving = false
                btnConfirmAppointment.isEnabled = true
                btnConfirmAppointment.text = getString(R.string.confirm_appointment)
                Toast.makeText(
                    this,
                    getString(R.string.booking_failed, exception.localizedMessage ?: getString(R.string.retry)),
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
