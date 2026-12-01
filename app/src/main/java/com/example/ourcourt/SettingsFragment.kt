package com.example.ourcourt

import android.Manifest
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth

class SettingsFragment : Fragment() {

    private lateinit var prefs: android.content.SharedPreferences

    private lateinit var btnMiles: TextView
    private lateinit var btnKm: TextView
    private lateinit var btnPublic: TextView
    private lateinit var btnPrivate: TextView
    private lateinit var switchDailyReminders: SwitchCompat
    private lateinit var switchCommunityReplies: SwitchCompat

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            prefs.edit().putBoolean("daily_reminders", true).apply()
            switchDailyReminders.isChecked = true
            Toast.makeText(requireContext(), "Daily check-in reminders enabled", Toast.LENGTH_SHORT).show()
        } else {
            switchDailyReminders.isChecked = false
            prefs.edit().putBoolean("daily_reminders", false).apply()
            Toast.makeText(requireContext(), "Notification permission denied. Reminders cannot be enabled.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        prefs = requireContext().getSharedPreferences("our_court_prefs", Context.MODE_PRIVATE)

        // Back button
        view.findViewById<ImageButton>(R.id.btn_back).setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        // Initialize views
        btnMiles = view.findViewById(R.id.btn_distance_miles)
        btnKm = view.findViewById(R.id.btn_distance_km)
        btnPublic = view.findViewById(R.id.btn_visibility_public)
        btnPrivate = view.findViewById(R.id.btn_visibility_private)
        switchDailyReminders = view.findViewById(R.id.switch_daily_reminders)
        switchCommunityReplies = view.findViewById(R.id.switch_community_replies)

        // Load saved preferences
        loadPreferences()

        // Distance unit selectors
        btnMiles.setOnClickListener {
            saveDistanceUnit("miles")
        }
        btnKm.setOnClickListener {
            saveDistanceUnit("kilometers")
        }

        // Visibility selectors
        btnPublic.setOnClickListener {
            saveVisibility("public")
        }
        btnPrivate.setOnClickListener {
            saveVisibility("private")
        }

        // Switches
        switchDailyReminders.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (requireContext().checkSelfPermission(
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        switchDailyReminders.isChecked = false
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        return@setOnCheckedChangeListener
                    }
                }
            }
            prefs.edit().putBoolean("daily_reminders", isChecked).apply()
        }

        switchCommunityReplies.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("community_replies", isChecked).apply()
        }

        // Account actions
        view.findViewById<LinearLayout>(R.id.row_edit_credential).setOnClickListener {
            val intent = android.content.Intent(requireContext(), EditEmailPasswordActivity::class.java)
            startActivity(intent)
        }

        view.findViewById<LinearLayout>(R.id.row_logout).setOnClickListener {
            showLogoutConfirmationDialog()
        }

        view.findViewById<LinearLayout>(R.id.row_delete_account).setOnClickListener {
            showDeleteAccountConfirmationDialog()
        }
    }

    private fun loadPreferences() {
        val distance = prefs.getString("distance_unit", "miles")
        updateDistanceUI(distance)

        val visibility = prefs.getString("hit_list_visibility", "public")
        updateVisibilityUI(visibility)

        val dailyReminders = prefs.getBoolean("daily_reminders", true)
        switchDailyReminders.isChecked = dailyReminders

        val communityReplies = prefs.getBoolean("community_replies", true)
        switchCommunityReplies.isChecked = communityReplies
    }

    private fun saveDistanceUnit(unit: String) {
        prefs.edit().putString("distance_unit", unit).apply()
        updateDistanceUI(unit)
    }

    private fun updateDistanceUI(unit: String?) {
        if (unit == "kilometers") {
            btnKm.setBackgroundResource(R.drawable.bg_segment_selected)
            btnKm.setTextColor(Color.parseColor("#272727"))
            btnKm.setTypeface(null, android.graphics.Typeface.BOLD)

            btnMiles.setBackgroundResource(android.R.color.transparent)
            btnMiles.setTextColor(Color.parseColor("#686868"))
            btnMiles.setTypeface(null, android.graphics.Typeface.NORMAL)
        } else {
            btnMiles.setBackgroundResource(R.drawable.bg_segment_selected)
            btnMiles.setTextColor(Color.parseColor("#272727"))
            btnMiles.setTypeface(null, android.graphics.Typeface.BOLD)

            btnKm.setBackgroundResource(android.R.color.transparent)
            btnKm.setTextColor(Color.parseColor("#686868"))
            btnKm.setTypeface(null, android.graphics.Typeface.NORMAL)
        }
    }

    private fun saveVisibility(vis: String) {
        prefs.edit().putString("hit_list_visibility", vis).apply()
        updateVisibilityUI(vis)
    }

    private fun updateVisibilityUI(vis: String?) {
        if (vis == "private") {
            btnPrivate.setBackgroundResource(R.drawable.bg_segment_selected)
            btnPrivate.setTextColor(Color.parseColor("#272727"))
            btnPrivate.setTypeface(null, android.graphics.Typeface.BOLD)

            btnPublic.setBackgroundResource(android.R.color.transparent)
            btnPublic.setTextColor(Color.parseColor("#686868"))
            btnPublic.setTypeface(null, android.graphics.Typeface.NORMAL)
        } else {
            btnPublic.setBackgroundResource(R.drawable.bg_segment_selected)
            btnPublic.setTextColor(Color.parseColor("#272727"))
            btnPublic.setTypeface(null, android.graphics.Typeface.BOLD)

            btnPrivate.setBackgroundResource(android.R.color.transparent)
            btnPrivate.setTextColor(Color.parseColor("#686868"))
            btnPrivate.setTypeface(null, android.graphics.Typeface.NORMAL)
        }
    }

    private fun showLogoutConfirmationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Log Out")
            .setMessage("Are you sure you want to log out?")
            .setPositiveButton("Log Out") { _, _ ->
                AuthSessionManager.signOut(requireContext())
                Toast.makeText(requireContext(), "Logged out successfully", Toast.LENGTH_SHORT).show()
                requireActivity().supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, DiscoverFragment())
                    .commit()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteAccountConfirmationDialog() {
        val context = requireContext()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (20 * context.resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, 0)
        }

        val tvInfo = TextView(context).apply {
            text = "This action is PERMANENT. It will delete your profile, saved courts, hit list, court history, community posts, check-ins, and reviews.\n\nPlease enter your password to confirm:"
            textSize = 13f
            setTextColor(Color.parseColor("#272727"))
        }

        val etPassword = android.widget.EditText(context).apply {
            hint = "Enter password"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        layout.addView(tvInfo)
        layout.addView(etPassword)

        val dialog = AlertDialog.Builder(context)
            .setTitle("Delete Account")
            .setView(layout)
            .setPositiveButton("Delete My Account", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            val btnDelete = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btnDelete.setOnClickListener {
                val password = etPassword.text.toString().trim()
                if (password.isEmpty()) {
                    Toast.makeText(context, "Password is required to delete account.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                btnDelete.isEnabled = false
                val currentUser = FirebaseAuth.getInstance().currentUser
                val uid = currentUser?.uid ?: AuthSessionManager.getCurrentUserId(context)

                if (currentUser != null && currentUser.email != null) {
                    val credential = com.google.firebase.auth.EmailAuthProvider.getCredential(currentUser.email!!, password)
                    currentUser.reauthenticate(credential).addOnCompleteListener { reauthTask ->
                        if (!reauthTask.isSuccessful) {
                            btnDelete.isEnabled = true
                            val msg = reauthTask.exception?.localizedMessage ?: "Incorrect password"
                            Toast.makeText(context, "Authentication failed: $msg", Toast.LENGTH_LONG).show()
                            return@addOnCompleteListener
                        }

                        deleteFirestoreUserData(uid) {
                            currentUser.delete().addOnCompleteListener { deleteTask ->
                                if (deleteTask.isSuccessful) {
                                    AuthSessionManager.signOut(context)
                                    Toast.makeText(context, "Your account has been deleted", Toast.LENGTH_LONG).show()
                                    dialog.dismiss()
                                    requireActivity().supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
                                    requireActivity().supportFragmentManager.beginTransaction()
                                        .replace(R.id.fragment_container, DiscoverFragment())
                                        .commit()
                                } else {
                                    btnDelete.isEnabled = true
                                    val err = deleteTask.exception?.localizedMessage ?: "Account deletion failed"
                                    Toast.makeText(context, "Error: $err", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                } else {
                    AuthSessionManager.signOut(context)
                    Toast.makeText(context, "Your account has been deleted", Toast.LENGTH_LONG).show()
                    dialog.dismiss()
                    requireActivity().supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, DiscoverFragment())
                        .commit()
                }
            }
        }

        dialog.show()
    }

    private fun deleteFirestoreUserData(uid: String, onComplete: () -> Unit) {
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()

        // 1. Delete user subcollections
        db.collection("users").document(uid).collection("savedCourts").get().addOnSuccessListener { snap ->
            for (doc in snap.documents) { doc.reference.delete() }
        }
        db.collection("users").document(uid).collection("hitList").get().addOnSuccessListener { snap ->
            for (doc in snap.documents) { doc.reference.delete() }
        }
        db.collection("users").document(uid).collection("courtHistory").get().addOnSuccessListener { snap ->
            for (doc in snap.documents) { doc.reference.delete() }
        }

        // 2. Delete user profile document
        db.collection("users").document(uid).delete()

        // 3. Delete community posts authored by user
        db.collection("community_posts").whereEqualTo("authorUid", uid).get().addOnSuccessListener { snapshot ->
            for (doc in snapshot.documents) { doc.reference.delete() }
        }

        // 4. Delete court check-ins created by user
        db.collection("court_check_ins").whereEqualTo("userUid", uid).get().addOnSuccessListener { snapshot ->
            for (doc in snapshot.documents) { doc.reference.delete() }
        }

        // 5. Delete court reviews created by user
        db.collection("court_reviews").whereEqualTo("userUid", uid).get().addOnSuccessListener { snapshot ->
            for (doc in snapshot.documents) { doc.reference.delete() }
        }

        // 6. Delete matches where user is a participant
        db.collection("matches").whereArrayContains("participantUids", uid).get().addOnSuccessListener { snapshot ->
            for (doc in snapshot.documents) { doc.reference.delete() }
        }

        onComplete()
    }
}
