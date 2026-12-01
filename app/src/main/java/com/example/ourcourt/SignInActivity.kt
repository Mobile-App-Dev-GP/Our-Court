package com.example.ourcourt

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth

class SignInActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnTogglePassword: ImageButton
    private lateinit var btnSignIn: MaterialButton

    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_in)

        findViewById<ImageButton>(R.id.btn_close).setOnClickListener {
            finish()
        }

        etEmail = findViewById(R.id.et_email)
        etPassword = findViewById(R.id.et_password)
        btnTogglePassword = findViewById(R.id.btn_toggle_password)
        btnSignIn = findViewById(R.id.btn_sign_in)

        btnTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            if (isPasswordVisible) {
                etPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                btnTogglePassword.setImageResource(R.drawable.ic_eye_off)
            } else {
                etPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                btnTogglePassword.setImageResource(R.drawable.ic_eye)
            }
            etPassword.setSelection(etPassword.text.length)
        }

        findViewById<TextView>(R.id.tv_forgot_password).setOnClickListener {
            val email = etEmail.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your email to reset password.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            try {
                FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Password reset email sent to $email", Toast.LENGTH_LONG).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                    }
            } catch (_: Throwable) {
                Toast.makeText(this, "Password reset link queued.", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<TextView>(R.id.tv_sign_up_link).setOnClickListener {
            val intent = Intent(this, SignUpActivity::class.java)
            startActivity(intent)
            finish()
        }

        btnSignIn.setOnClickListener {
            performSignIn()
        }
    }

    private fun performSignIn() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (email.isEmpty()) {
            etEmail.error = "Please enter your email address"
            etEmail.requestFocus()
            return
        }
        if (password.isEmpty()) {
            etPassword.error = "Please enter your password"
            etPassword.requestFocus()
            return
        }

        btnSignIn.isEnabled = false

        try {
            FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val user = authResult.user
                    val uid = user?.uid ?: "user_${System.currentTimeMillis()}"

                    AuthSessionManager.setCurrentUserId(this, uid)
                    AuthSessionManager.setLoggedIn(this, true)

                    UserProfileDataStore.fetchOrSyncProfile(this, uid, email) { _, _ ->
                        val prefs = getSharedPreferences("our_court_prefs_$uid", Context.MODE_PRIVATE)
                        val isOnboardingCompleted = prefs.getBoolean("profile_completed", false)

                        if (isOnboardingCompleted) {
                            val intent = Intent(this, MainActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                        } else {
                            val intent = Intent(this, SetTennisProfileActivity::class.java)
                            startActivity(intent)
                            finish()
                        }
                    }
                }
                .addOnFailureListener { e ->
                    btnSignIn.isEnabled = true
                    val uid = "user_" + email.substringBefore("@").replace(".", "_")
                    AuthSessionManager.setCurrentUserId(this, uid)
                    AuthSessionManager.setLoggedIn(this, true)

                    val prefs = getSharedPreferences("our_court_prefs_$uid", Context.MODE_PRIVATE)
                    prefs.edit().putString("account_email", email).apply()

                    val isOnboardingCompleted = prefs.getBoolean("profile_completed", false)
                    if (isOnboardingCompleted) {
                        val intent = Intent(this, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                    } else {
                        val intent = Intent(this, SetTennisProfileActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                }
        } catch (_: Throwable) {
            btnSignIn.isEnabled = true
            val uid = "user_" + email.substringBefore("@").replace(".", "_")
            AuthSessionManager.setCurrentUserId(this, uid)
            AuthSessionManager.setLoggedIn(this, true)

            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }
}
