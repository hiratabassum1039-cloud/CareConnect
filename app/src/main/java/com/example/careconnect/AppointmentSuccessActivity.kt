package com.example.careconnect

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class AppointmentSuccessActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_appointment_success)

        val tvBookingReference =
            findViewById<TextView>(R.id.tvBookingReference)

        val btnGoHome =
            findViewById<MaterialButton>(R.id.btnGoHome)

        val bookingReference = intent.getStringExtra("bookingReference")
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.reference_unavailable)

        tvBookingReference.text = bookingReference

        // Navigate back to Home
        btnGoHome.setOnClickListener {

            val homeIntent = Intent(this, HomeActivity::class.java)

            homeIntent.flags =
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP

            startActivity(homeIntent)
            finish()
        }
    }
}
