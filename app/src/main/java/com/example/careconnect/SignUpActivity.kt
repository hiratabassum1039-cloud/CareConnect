package com.example.careconnect

import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class SignUpActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private var isPasswordVisible = false
    private var isConfirmPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        auth = FirebaseAuth.getInstance()

        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)

        val btnCreateAccount = findViewById<Button>(R.id.btnCreateAccount)
        val btnTogglePassword = findViewById<ImageButton>(R.id.btnTogglePassword)
        val btnToggleConfirmPassword =
            findViewById<ImageButton>(R.id.btnToggleConfirmPassword)

        val tvSignIn = findViewById<TextView>(R.id.tvSignIn)

        // Password visibility
        btnTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible

            togglePassword(
                etPassword,
                btnTogglePassword,
                isPasswordVisible
            )
        }

        // Confirm password visibility
        btnToggleConfirmPassword.setOnClickListener {
            isConfirmPasswordVisible = !isConfirmPasswordVisible

            togglePassword(
                etConfirmPassword,
                btnToggleConfirmPassword,
                isConfirmPasswordVisible
            )
        }

        // Create account
        btnCreateAccount.setOnClickListener {

            val fullName = etFullName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

            when {
                fullName.isEmpty() -> {
                    etFullName.error = getString(R.string.please_enter_full_name)
                    etFullName.requestFocus()
                }

                email.isEmpty() -> {
                    etEmail.error = getString(R.string.please_enter_email)
                    etEmail.requestFocus()
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = getString(R.string.valid_email)
                    etEmail.requestFocus()
                }

                password.isEmpty() -> {
                    etPassword.error = getString(R.string.please_create_password)
                    etPassword.requestFocus()
                }

                password.length < 6 -> {
                    etPassword.error = getString(R.string.password_min_length)
                    etPassword.requestFocus()
                }

                confirmPassword.isEmpty() -> {
                    etConfirmPassword.error = getString(R.string.please_confirm_password)
                    etConfirmPassword.requestFocus()
                }

                password != confirmPassword -> {
                    etConfirmPassword.error = getString(R.string.passwords_do_not_match)
                    etConfirmPassword.requestFocus()
                }

                else -> {
                    btnCreateAccount.isEnabled = false
                    btnCreateAccount.text = getString(R.string.creating_account)

                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->

                            if (task.isSuccessful) {

                                val profileUpdates =
                                    UserProfileChangeRequest.Builder()
                                        .setDisplayName(fullName)
                                        .build()

                                auth.currentUser?.updateProfile(profileUpdates)
                                    ?.addOnCompleteListener {

                                        Toast.makeText(
                                            this,
                                            getString(R.string.account_created),
                                            Toast.LENGTH_LONG
                                        ).show()

                                        finish()
                                    } ?: run {
                                    Toast.makeText(
                                        this,
                                        getString(R.string.account_created),
                                        Toast.LENGTH_LONG
                                    ).show()
                                    finish()
                                }

                            } else {
                                btnCreateAccount.isEnabled = true
                                btnCreateAccount.text = getString(R.string.create_account)

                                Toast.makeText(
                                    this,
                                    task.exception?.localizedMessage
                                        ?: getString(R.string.account_creation_failed),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                }
            }
        }

        // Return to Sign In
        tvSignIn.setOnClickListener {
            finish()
        }
    }

    private fun togglePassword(
        editText: EditText,
        eyeButton: ImageButton,
        isVisible: Boolean
    ) {
        val cursorPosition = editText.selectionStart

        if (isVisible) {
            editText.transformationMethod =
                HideReturnsTransformationMethod.getInstance()

            eyeButton.setImageResource(R.drawable.ic_visibility)
            eyeButton.contentDescription = getString(R.string.hide_password)

        } else {
            editText.transformationMethod =
                PasswordTransformationMethod.getInstance()

            eyeButton.setImageResource(R.drawable.ic_visibility_off)
            eyeButton.contentDescription = getString(R.string.show_password)
        }

        editText.setSelection(
            cursorPosition.coerceIn(0, editText.text.length)
        )
    }
}
