package com.example.ourcourt

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ourcourt.data.model.LatLng
import com.example.ourcourt.data.model.TennisCourtPlace
import com.example.ourcourt.data.repository.CourtRepository
import com.example.ourcourt.data.repository.LocalCourtRepositoryImpl
import kotlinx.coroutines.launch

class EditProfileActivity : AppCompatActivity() {

    private lateinit var etDisplayName: EditText
    private lateinit var etEmail: EditText
    private lateinit var tvSelectedSkill: TextView
    private lateinit var tvSelectedCourt: TextView
    private lateinit var etBio: EditText
    private lateinit var tvAvatarInitials: TextView

    private lateinit var courtRepository: CourtRepository
    private var allCourtsList = mutableListOf<TennisCourtPlace>()

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            Toast.makeText(this, "Photo selected successfully", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getPrefsName(): String {
        val userId = AuthSessionManager.getCurrentUserId(this)
        return "our_court_prefs_$userId"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        courtRepository = LocalCourtRepositoryImpl(this)

        // Back button
        findViewById<ImageButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        // Initialize views
        etDisplayName = findViewById(R.id.et_display_name)
        etEmail = findViewById(R.id.et_email)
        tvSelectedSkill = findViewById(R.id.tv_selected_skill)
        tvSelectedCourt = findViewById(R.id.tv_selected_court)
        etBio = findViewById(R.id.et_bio)
        tvAvatarInitials = findViewById(R.id.tv_avatar_initials)

        // Load saved profile data
        loadProfileData()

        // Pre-load available courts asynchronously
        loadAvailableCourts()

        // Change Photo action
        findViewById<TextView>(R.id.tv_change_photo).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Email read-only click
        etEmail.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Email Management")
                .setMessage("Email and password changes are handled in Settings. Would you like to go to Settings now?")
                .setPositiveButton("Go to Settings") { _, _ ->
                    val intent = Intent(this, EditEmailPasswordActivity::class.java)
                    startActivity(intent)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Skill level selector
        findViewById<FrameLayout>(R.id.layout_skill_selector).setOnClickListener {
            val skills = arrayOf("NTRP 3.5 / UTR 5.2", "NTRP 4.0 / UTR 6.0", "NTRP 4.5 / UTR 7.0", "NTRP 5.0 / UTR 8.0")
            AlertDialog.Builder(this)
                .setTitle("Select Skill Level")
                .setItems(skills) { _, which ->
                    tvSelectedSkill.text = skills[which]
                }
                .show()
        }

        // Dynamic Home court selector
        val courtClickListener = View.OnClickListener {
            showCourtPickerBottomSheet()
        }
        findViewById<FrameLayout>(R.id.layout_court_selector).setOnClickListener(courtClickListener)
        tvSelectedCourt.setOnClickListener(courtClickListener)

        // Save Changes
        findViewById<Button>(R.id.btn_save_changes).setOnClickListener {
            saveProfileChanges()
        }
    }

    private fun loadAvailableCourts() {
        lifecycleScope.launch {
            val dcCenter = LatLng(38.9072, -77.0369)
            val result = courtRepository.getNearbyTennisCourts(dcCenter)
            result.onSuccess { courts ->
                val sorted = courts.sortedBy { it.name }
                allCourtsList.clear()
                allCourtsList.addAll(sorted)
            }
        }
    }

    private fun showCourtPickerBottomSheet() {
        lifecycleScope.launch {
            if (allCourtsList.isEmpty()) {
                val dcCenter = LatLng(38.9072, -77.0369)
                val result = courtRepository.getNearbyTennisCourts(dcCenter)
                result.onSuccess { courts ->
                    val sorted = courts.sortedBy { it.name }
                    allCourtsList.clear()
                    allCourtsList.addAll(sorted)
                }
            }

            val dialogView = LayoutInflater.from(this@EditProfileActivity).inflate(R.layout.dialog_court_picker, null)
            val dialog = AlertDialog.Builder(this@EditProfileActivity)
                .setView(dialogView)
                .create()

            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

            val etSearch = dialogView.findViewById<EditText>(R.id.et_search_court)
            val recyclerView = dialogView.findViewById<RecyclerView>(R.id.recycler_court_picker)
            val tvEmpty = dialogView.findViewById<TextView>(R.id.tv_no_courts_found)

            val displayList = mutableListOf<TennisCourtPlace>()
            displayList.addAll(allCourtsList)

            val pickerAdapter = CourtPickerAdapter(displayList) { selectedCourt ->
                tvSelectedCourt.text = selectedCourt.name
                dialog.dismiss()
            }

            recyclerView.layoutManager = LinearLayoutManager(this@EditProfileActivity)
            recyclerView.adapter = pickerAdapter

            etSearch.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    val query = s?.toString()?.trim() ?: ""
                    val filtered = if (query.isBlank()) {
                        allCourtsList
                    } else {
                        allCourtsList.filter {
                            it.name.contains(query, ignoreCase = true) || (it.formattedAddress?.contains(query, ignoreCase = true) == true)
                        }
                    }

                    displayList.clear()
                    displayList.addAll(filtered)
                    pickerAdapter.notifyDataSetChanged()

                    if (filtered.isEmpty()) {
                        recyclerView.visibility = View.GONE
                        tvEmpty.visibility = View.VISIBLE
                    } else {
                        recyclerView.visibility = View.VISIBLE
                        tvEmpty.visibility = View.GONE
                    }
                }

                override fun afterTextChanged(s: Editable?) {}
            })

            dialog.show()
        }
    }

    private fun loadProfileData() {
        val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        if (firebaseUser != null) {
            UserProfileDataStore.fetchOrSyncProfile(this, firebaseUser.uid, firebaseUser.email ?: "") { success, _ ->
                if (success) {
                    runOnUiThread {
                        renderProfileFromPrefs()
                    }
                }
            }
        }
        renderProfileFromPrefs()
    }

    private fun renderProfileFromPrefs() {
        val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        val prefs = getSharedPreferences(getPrefsName(), Context.MODE_PRIVATE)
        val defaultName = if (firebaseUser != null) {
            firebaseUser.displayName?.ifBlank { null }
                ?: firebaseUser.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
                ?: "Tennis Player"
        } else if (AuthSessionManager.getCurrentUserId(this) == "jordan_smith") "Jordan Smith" else "Alex Rivera"

        val defaultEmail = firebaseUser?.email ?: if (AuthSessionManager.getCurrentUserId(this) == "jordan_smith") "jordan.smith@example.com" else "alex.rivera@example.com"
        val name = prefs.getString("profile_display_name", defaultName) ?: defaultName
        val email = prefs.getString("account_email", defaultEmail) ?: defaultEmail
        val skill = prefs.getString("profile_skill", "NTRP 3.5 / UTR 5.2") ?: "NTRP 3.5 / UTR 5.2"
        val defaultCourt = "Banneker Recreation Center Courts"
        val court = prefs.getString("profile_court", defaultCourt) ?: defaultCourt
        val bio = prefs.getString("profile_bio", "") ?: ""

        etDisplayName.setText(name)
        etEmail.setText(email)
        tvSelectedSkill.text = skill
        tvSelectedCourt.text = court
        etBio.setText(bio)

        if (name.isNotEmpty()) {
            val parts = name.trim().split(" ")
            val initials = if (parts.size >= 2) {
                "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
            } else {
                name.take(2).uppercase()
            }
            tvAvatarInitials.text = initials
        }
    }

    private fun saveProfileChanges() {
        val name = etDisplayName.text.toString().trim()
        if (name.isEmpty()) {
            etDisplayName.error = "Display name cannot be empty"
            etDisplayName.requestFocus()
            return
        }

        val skill = tvSelectedSkill.text.toString()
        val court = tvSelectedCourt.text.toString()
        val bio = etBio.text.toString()

        val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
        val userId = AuthSessionManager.getCurrentUserId(this)
        val prefs = getSharedPreferences("our_court_prefs_$userId", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("profile_display_name", name)
            .putString("profile_skill", skill)
            .putString("profile_court", court)
            .putString("profile_bio", bio)
            .apply()

        if (firebaseUser != null) {
            UserProfileDataStore.saveProfileToFirestore(
                uid = firebaseUser.uid,
                email = firebaseUser.email ?: "",
                displayName = name,
                skill = skill,
                court = court,
                bio = bio
            ) { success, err ->
                if (!success && err != null) {
                    Toast.makeText(this, "Profile saved locally ($err)", Toast.LENGTH_SHORT).show()
                }
            }
        }

        Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show()
        finish()
    }
}

class CourtPickerAdapter(
    private val courts: List<TennisCourtPlace>,
    private val onCourtSelected: (TennisCourtPlace) -> Unit
) : RecyclerView.Adapter<CourtPickerAdapter.CourtViewHolder>() {

    class CourtViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tv_court_picker_name)
        val tvAddress: TextView = itemView.findViewById(R.id.tv_court_picker_address)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CourtViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_court_picker_row, parent, false)
        return CourtViewHolder(view)
    }

    override fun onBindViewHolder(holder: CourtViewHolder, position: Int) {
        val court = courts[position]
        holder.tvName.text = court.name
        holder.tvAddress.text = court.formattedAddress ?: "Washington, DC"

        holder.itemView.setOnClickListener {
            onCourtSelected(court)
        }
    }

    override fun getItemCount(): Int = courts.size
}
