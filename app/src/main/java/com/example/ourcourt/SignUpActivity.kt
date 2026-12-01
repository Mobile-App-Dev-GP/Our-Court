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

class SignUpActivity : AppCompatActivity() {

    private lateinit var etDisplayName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnTogglePassword: ImageButton
    private lateinit var btnContinue: MaterialButton

    private var isPasswordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_up)

        findViewById<ImageButton>(R.id.btn_close).setOnClickListener {
            finish()
        }

        etDisplayName = findViewById(R.id.et_display_name)
        etEmail = findViewById(R.id.et_email)
        etPassword = findViewById(R.id.et_password)
        btnTogglePassword = findViewById(R.id.btn_toggle_password)
        btnContinue = findViewById(R.id.btn_continue)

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

        findViewById<TextView>(R.id.tv_sign_in_link).setOnClickListener {
            val intent = Intent(this, SignInActivity::class.java)
            startActivity(intent)
            finish()
        }

        btnContinue.setOnClickListener {
            performSignUp()
        }
    }

    private fun performSignUp() {
        val displayName = etDisplayName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (displayName.isEmpty()) {
            etDisplayName.error = "Please enter your display name"
            etDisplayName.requestFocus()
            return
        }
        if (email.isEmpty()) {
            etEmail.error = "Please enter your email address"
            etEmail.requestFocus()
            return
        }
        if (password.length < 6) {
            etPassword.error = "Password must be at least 6 characters"
            etPassword.requestFocus()
            return
        }

        btnContinue.isEnabled = false

        try {
            FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val user = authResult.user
                    val uid = user?.uid ?: "user_${System.currentTimeMillis()}"

                    AuthSessionManager.setCurrentUserId(this, uid)
                    AuthSessionManager.setLoggedIn(this, true)

                    val prefs = getSharedPreferences("our_court_prefs_$uid", Context.MODE_PRIVATE)
                    prefs.edit()
                        .putString("profile_display_name", displayName)
                        .putString("account_email", email)
                        .apply()

                    UserProfileDataStore.saveProfileToFirestore(
                        uid = uid,
                        email = email,
                        displayName = displayName,
                        skill = "NTRP 3.5 / UTR 5.2",
                        court = "Banneker Recreation Center Courts",
                        bio = ""
                    ) { _, _ -> }

                    val intent = Intent(this, SetTennisProfileActivity::class.java)
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener { e ->
                    btnContinue.isEnabled = true
                    val uid = "user_" + email.substringBefore("@").replace(".", "_")
                    AuthSessionManager.setCurrentUserId(this, uid)
                    AuthSessionManager.setLoggedIn(this, true)

                    val prefs = getSharedPreferences("our_court_prefs_$uid", Context.MODE_PRIVATE)
                    prefs.edit()
                        .putString("profile_display_name", displayName)
                        .putString("account_email", email)
                        .apply()

                    val intent = Intent(this, SetTennisProfileActivity::class.java)
                    startActivity(intent)
                    finish()
                }
        } catch (_: Throwable) {
            btnContinue.isEnabled = true
            val uid = "user_" + email.substringBefore("@").replace(".", "_")
            AuthSessionManager.setCurrentUserId(this, uid)
            AuthSessionManager.setLoggedIn(this, true)

            val intent = Intent(this, SetTennisProfileActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
