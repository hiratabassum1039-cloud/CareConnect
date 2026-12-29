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
import android.content.Intent

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnTogglePassword =
            findViewById<ImageButton>(R.id.btnTogglePassword)
        val tvForgotPassword =
            findViewById<TextView>(R.id.tvForgotPassword)
        val tvSignUp =
            findViewById<TextView>(R.id.tvSignUp)

        // Show / Hide Password
        btnTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible

            val cursorPosition = etPassword.selectionStart

            if (isPasswordVisible) {
                etPassword.transformationMethod =
                    HideReturnsTransformationMethod.getInstance()

                btnTogglePassword.setImageResource(R.drawable.ic_visibility)
                btnTogglePassword.contentDescription = getString(R.string.hide_password)
            } else {
                etPassword.transformationMethod =
                    PasswordTransformationMethod.getInstance()

                btnTogglePassword.setImageResource(R.drawable.ic_visibility_off)
                btnTogglePassword.contentDescription = getString(R.string.show_password)
            }

            etPassword.setSelection(
                cursorPosition.coerceIn(0, etPassword.text.length)
            )
        }

        // Firebase Login
        btnLogin.setOnClickListener {

            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            when {
                email.isEmpty() -> {
                    etEmail.error = getString(R.string.please_enter_email)
                    etEmail.requestFocus()
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = getString(R.string.valid_email)
                    etEmail.requestFocus()
                }

                password.isEmpty() -> {
                    etPassword.error = getString(R.string.enter_password)
                    etPassword.requestFocus()
                }

                else -> {
                    btnLogin.isEnabled = false
                    btnLogin.text = getString(R.string.signing_in)

                    auth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->

                            btnLogin.isEnabled = true
                            btnLogin.text = getString(R.string.sign_in)

                            if (task.isSuccessful) {

                                Toast.makeText(
                                    this,
                                    getString(R.string.login_successful),
                                    Toast.LENGTH_SHORT
                                ).show()

                                val intent = Intent(this, HomeActivity::class.java)
                                startActivity(intent)
                                finish()

                            } else {
                                Toast.makeText(
                                    this,
                                    task.exception?.localizedMessage
                                        ?: getString(R.string.login_failed),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                }
            }
        }

        // Forgot Password
        tvForgotPassword.setOnClickListener {

            val email = etEmail.text.toString().trim()

            if (email.isEmpty()) {
                etEmail.error = getString(R.string.enter_email_first)
                etEmail.requestFocus()
            } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = getString(R.string.valid_email)
                etEmail.requestFocus()
            } else {
                auth.sendPasswordResetEmail(email)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Toast.makeText(
                                this,
                                getString(R.string.password_reset_sent),
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            Toast.makeText(
                                this,
                                task.exception?.localizedMessage
                                    ?: getString(R.string.password_reset_failed),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
            }
        }

        // Sign Up
        tvSignUp.setOnClickListener {
            val intent = Intent(this, SignUpActivity::class.java)
            startActivity(intent)
        }
    }
}
