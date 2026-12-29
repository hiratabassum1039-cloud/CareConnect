package com.example.careconnect

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class OnboardingActivity : AppCompatActivity() {

    private lateinit var txtIllustration: TextView
    private lateinit var txtTitle: TextView
    private lateinit var txtDescription: TextView
    private lateinit var txtPageIndicator: TextView
    private lateinit var btnSkip: TextView
    private lateinit var btnNext: Button

    private var currentPage = 0

    private val titleResources = intArrayOf(
        R.string.onboarding_title_one,
        R.string.onboarding_title_two,
        R.string.onboarding_title_three
    )

    private val descriptionResources = intArrayOf(
        R.string.onboarding_description_one,
        R.string.onboarding_description_two,
        R.string.onboarding_description_three
    )

    private val illustrations = arrayOf("👩‍⚕️", "🩺", "🔬")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        txtIllustration = findViewById(R.id.txtIllustration)
        txtTitle = findViewById(R.id.txtTitle)
        txtDescription = findViewById(R.id.txtDescription)
        txtPageIndicator = findViewById(R.id.txtPageIndicator)
        btnSkip = findViewById(R.id.btnSkip)
        btnNext = findViewById(R.id.btnNext)

        updateScreen()

        btnNext.setOnClickListener {
            if (currentPage < 2) {
                currentPage++
                updateScreen()
            } else {
                openLoginScreen()
            }
        }

        btnSkip.setOnClickListener {
            openLoginScreen()
        }
    }

    private fun updateScreen() {
        txtIllustration.text = illustrations[currentPage]
        txtTitle.setText(titleResources[currentPage])
        txtDescription.setText(descriptionResources[currentPage])

        txtPageIndicator.text = when (currentPage) {
            0 -> "●  ○  ○"
            1 -> "○  ●  ○"
            else -> "○  ○  ●"
        }

        val isLastPage = currentPage == 2

        btnSkip.visibility = if (isLastPage) View.GONE else View.VISIBLE
        btnNext.setText(if (isLastPage) R.string.get_started else R.string.next)

        val params =
            btnNext.layoutParams as android.widget.LinearLayout.LayoutParams

        params.weight = if (isLastPage) 1f else 2f
        params.marginStart = if (isLastPage) 0 else 12

        btnNext.layoutParams = params
    }

    private fun openLoginScreen() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
