package com.example.ourcourt

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.firebase.auth.FirebaseAuth

class SetTennisProfileActivity : AppCompatActivity() {

    private lateinit var tvSelectedSkill: TextView
    private lateinit var btnUseGps: MaterialButton
    private lateinit var etZipCode: EditText
    private lateinit var chipGroupSurface: ChipGroup
    private lateinit var btnComplete: MaterialButton
    private lateinit var tvSkipLink: TextView

    private var selectedSkillOption = "NTRP 3.5 / UTR 5.2"
    private val LOCATION_PERMISSION_REQ_CODE = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_set_tennis_profile)

        findViewById<ImageButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        tvSelectedSkill = findViewById(R.id.tv_selected_skill)
        btnUseGps = findViewById(R.id.btn_use_gps)
        etZipCode = findViewById(R.id.et_zip_code)
        chipGroupSurface = findViewById(R.id.chip_group_surface)
        btnComplete = findViewById(R.id.btn_complete_registration)
        tvSkipLink = findViewById(R.id.tv_skip_link)

        tvSelectedSkill.text = selectedSkillOption

        findViewById<View>(R.id.layout_skill_selector).setOnClickListener {
            showSkillOptionsDialog()
        }

        btnUseGps.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQ_CODE)
            } else {
                Toast.makeText(this, "Location acquired: Washington, DC", Toast.LENGTH_SHORT).show()
                etZipCode.setText("20001")
            }
        }

        btnComplete.setOnClickListener {
            completeOnboarding(skip = false)
        }

        tvSkipLink.setOnClickListener {
            completeOnboarding(skip = true)
        }
    }

    private fun showSkillOptionsDialog() {
        val skillLevels = arrayOf(
            "NTRP 2.5 / UTR 3.0",
            "NTRP 3.0 / UTR 4.2",
            "NTRP 3.5 / UTR 5.2",
            "NTRP 4.0 / UTR 6.5",
            "NTRP 4.5 / UTR 7.8",
            "NTRP 5.0 / UTR 9.0"
        )
        android.app.AlertDialog.Builder(this)
            .setTitle("Select Skill Level")
            .setItems(skillLevels) { _, which ->
                selectedSkillOption = skillLevels[which]
                tvSelectedSkill.text = selectedSkillOption
            }
            .show()
    }

    private fun completeOnboarding(skip: Boolean) {
        val firebaseUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Throwable) { null }
        val uid = firebaseUser?.uid ?: AuthSessionManager.getCurrentUserId(this)

        AuthSessionManager.setCurrentUserId(this, uid)
        AuthSessionManager.setLoggedIn(this, true)

        val prefs = getSharedPreferences("our_court_prefs_$uid", Context.MODE_PRIVATE)

        if (!skip) {
            val zip = etZipCode.text.toString().trim()
            if (zip.isNotEmpty() && (zip.length != 5 || !zip.all { it.isDigit() })) {
                etZipCode.error = "Please enter a valid 5-digit ZIP code"
                etZipCode.requestFocus()
                return
            }

            val selectedSurfaces = mutableListOf<String>()
            for (i in 0 until chipGroupSurface.childCount) {
                val chip = chipGroupSurface.getChildAt(i) as? Chip
                if (chip?.isChecked == true) {
                    selectedSurfaces.add(chip.text.toString())
                }
            }

            val surfaceStr = if (selectedSurfaces.isNotEmpty()) selectedSurfaces.joinToString(", ") else "Hard"

            prefs.edit()
                .putString("profile_skill", selectedSkillOption)
                .putString("profile_surface", surfaceStr)
                .putString("profile_zip", zip.ifEmpty { "20001" })
                .putBoolean("profile_completed", true)
                .apply()

            val name = prefs.getString("profile_display_name", "Alex Rivera") ?: "Alex Rivera"
            val email = prefs.getString("account_email", "") ?: ""

            UserProfileDataStore.saveProfileToFirestore(
                uid = uid,
                email = email,
                displayName = name,
                skill = selectedSkillOption,
                court = "Banneker Recreation Center Courts",
                bio = ""
            ) { _, _ -> }
        } else {
            prefs.edit()
                .putBoolean("profile_completed", true)
                .apply()
        }

        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQ_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Location acquired: Washington, DC", Toast.LENGTH_SHORT).show()
                etZipCode.setText("20001")
            } else {
                Toast.makeText(this, "Location permission denied. Enter ZIP manually.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
