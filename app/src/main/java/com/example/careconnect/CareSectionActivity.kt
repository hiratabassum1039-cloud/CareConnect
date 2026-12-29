package com.example.careconnect

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth

class CareSectionActivity : AppCompatActivity() {

    var currentDestination: CareDestination = CareDestination.DOCTORS
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_care_section)
        render(intent)
        findViewById<MaterialButton>(R.id.btnSignOut).setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
        findViewById<View>(R.id.cardThemeLight).setOnClickListener { CarePreferences.setTheme(this, CarePreferences.LIGHT) }
        findViewById<View>(R.id.cardThemeDark).setOnClickListener { CarePreferences.setTheme(this, CarePreferences.DARK) }
        findViewById<View>(R.id.cardLanguageEnglish).setOnClickListener { CarePreferences.setLanguage(this, CarePreferences.ENGLISH) }
        findViewById<View>(R.id.cardLanguageUrdu).setOnClickListener { CarePreferences.setLanguage(this, CarePreferences.URDU) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        render(intent)
    }

    private fun render(intent: Intent) {
        currentDestination = CareDestination.from(intent.getStringExtra(EXTRA_DESTINATION))
        val title = findViewById<TextView>(R.id.tvSectionTitle)
        val subtitle = findViewById<TextView>(R.id.tvSectionSubtitle)
        val stateTitle = findViewById<TextView>(R.id.tvSectionStateTitle)
        val stateDescription = findViewById<TextView>(R.id.tvSectionStateDescription)
        val icon = findViewById<ImageView>(R.id.ivSectionIcon)
        val emptyCard = findViewById<View>(R.id.cardSectionEmpty)
        val profileCard = findViewById<View>(R.id.cardProfileDetails)
        val signOut = findViewById<View>(R.id.btnSignOut)

        profileCard.visibility = View.GONE
        signOut.visibility = View.GONE
        emptyCard.visibility = View.VISIBLE

        when (currentDestination) {
            CareDestination.DOCTORS -> {
                title.setText(R.string.nav_doctors)
                subtitle.text = intent.getStringExtra(EXTRA_SEARCH_QUERY)?.takeIf { it.isNotBlank() }
                    ?.let { getString(R.string.doctors_search, it) }
                    ?: getString(R.string.doctors_subtitle)
                icon.setImageResource(R.drawable.ic_doctor)
                stateTitle.setText(R.string.doctors_unavailable_title)
                stateDescription.setText(R.string.doctors_unavailable_description)
            }
            CareDestination.MESSAGES -> {
                title.setText(R.string.nav_messages)
                subtitle.setText(R.string.messages_subtitle)
                icon.setImageResource(R.drawable.ic_message_circle)
                stateTitle.setText(R.string.messages_empty_title)
                stateDescription.setText(R.string.messages_empty_description)
            }
            CareDestination.PROFILE -> {
                title.setText(R.string.nav_profile)
                subtitle.setText(R.string.profile_subtitle)
                emptyCard.visibility = View.GONE
                profileCard.visibility = View.VISIBLE
                signOut.visibility = View.VISIBLE
                val user = FirebaseAuth.getInstance().currentUser
                findViewById<TextView>(R.id.tvProfileName).text = user?.displayName?.takeIf { it.isNotBlank() }
                    ?: user?.email?.substringBefore("@")
                    ?: getString(R.string.profile_name_fallback)
                findViewById<TextView>(R.id.tvProfileEmail).text = user?.email ?: getString(R.string.email_unavailable)
                updateSettingsSelection()
            }
            else -> {
                title.text = getString(R.string.app_name)
                subtitle.setText(R.string.careconnect_subtitle)
                stateTitle.setText(R.string.profile_welcome_title)
                stateDescription.setText(R.string.profile_welcome_description)
            }
        }
        CareNavigation.setup(this, currentDestination)
    }

    private fun updateSettingsSelection() {
        val selectedTheme = CarePreferences.theme(this)
        val selectedLanguage = CarePreferences.language(this)
        setOptionSelected(R.id.cardThemeLight, selectedTheme == CarePreferences.LIGHT)
        setOptionSelected(R.id.cardThemeDark, selectedTheme == CarePreferences.DARK)
        setOptionSelected(R.id.cardLanguageEnglish, selectedLanguage == CarePreferences.ENGLISH)
        setOptionSelected(R.id.cardLanguageUrdu, selectedLanguage == CarePreferences.URDU)
    }

    private fun setOptionSelected(id: Int, selected: Boolean) {
        val card = findViewById<com.google.android.material.card.MaterialCardView>(id)
        card.strokeColor = getColor(if (selected) R.color.dusty_rose else R.color.border_color)
        card.strokeWidth = (resources.displayMetrics.density * if (selected) 2 else 1).toInt()
        card.setCardBackgroundColor(getColor(if (selected) R.color.light_blush else R.color.card_background))
    }

    companion object {
        const val EXTRA_DESTINATION = "careDestination"
        const val EXTRA_SEARCH_QUERY = "careSearchQuery"
    }
}
