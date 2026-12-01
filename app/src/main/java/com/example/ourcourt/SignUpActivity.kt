package com.example.ourcourt

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Log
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

    private lateinit var tvReqLength: TextView
    private lateinit var tvReqUppercase: TextView
    private lateinit var tvReqLowercase: TextView
    private lateinit var tvReqNumber: TextView
    private lateinit var tvReqSpecial: TextView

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

        tvReqLength = findViewById(R.id.tv_req_length)
        tvReqUppercase = findViewById(R.id.tv_req_uppercase)
        tvReqLowercase = findViewById(R.id.tv_req_lowercase)
        tvReqNumber = findViewById(R.id.tv_req_number)
        tvReqSpecial = findViewById(R.id.tv_req_special)

        btnContinue.isEnabled = false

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

        etPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updatePasswordChecklist(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        findViewById<TextView>(R.id.tv_sign_in_link).setOnClickListener {
            val intent = Intent(this, SignInActivity::class.java)
            startActivity(intent)
            finish()
        }

        btnContinue.setOnClickListener {
            performSignUp()
        }
    }

    private fun updatePasswordChecklist(password: String) {
        val hasMinLength = password.length >= 8
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecial = password.any { !it.isLetterOrDigit() }

        fun updateText(tv: TextView, met: Boolean, text: String) {
            if (met) {
                tv.text = "✓ $text"
                tv.setTextColor(Color.parseColor("#2E7D32"))
                tv.setTypeface(null, android.graphics.Typeface.BOLD)
            } else {
                tv.text = "○ $text"
                tv.setTextColor(Color.parseColor("#686868"))
                tv.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
        }

        updateText(tvReqLength, hasMinLength, "At least 8 characters")
        updateText(tvReqUppercase, hasUpper, "At least one uppercase letter (A-Z)")
        updateText(tvReqLowercase, hasLower, "At least one lowercase letter (a-z)")
        updateText(tvReqNumber, hasDigit, "At least one number (0-9)")
        updateText(tvReqSpecial, hasSpecial, "At least one special character (!, @, #, $, etc.)")

        val isAllMet = hasMinLength && hasUpper && hasLower && hasDigit && hasSpecial
        btnContinue.isEnabled = isAllMet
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
        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Please enter a valid email address"
            etEmail.requestFocus()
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
                    Log.e("SignUpActivity", "Firebase Auth error: ${e.message}")
                    val uid = "user_" + email.substringBefore("@").replace(".", "_")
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
