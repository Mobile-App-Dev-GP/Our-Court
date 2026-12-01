package com.example.ourcourt

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth

class ProfileFragment : Fragment() {

    private lateinit var tvHitCount: TextView
    private lateinit var cardHitList: MaterialCardView
    private lateinit var tvProfileName: TextView
    private lateinit var tvAvatarInitials: TextView
    private lateinit var tvUtrBadge: TextView
    private lateinit var tvNtrpBadge: TextView
    private lateinit var tvLocationJoin: TextView
    private lateinit var tvProfileBio: TextView
    private lateinit var layoutSignedOut: View
    private lateinit var btnSignIn: MaterialButton

    private lateinit var viewAvatarBg: View
    private lateinit var layoutIdentityInfo: View
    private lateinit var btnEditProfile: MaterialButton
    private lateinit var cardSavedCourts: View
    private lateinit var cardCourtHistory: View

    private fun getPrefsName(): String {
        val userId = AuthSessionManager.getCurrentUserId(requireContext())
        return "our_court_prefs_$userId"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)
        tvHitCount = view.findViewById(R.id.tv_hit_count)
        cardHitList = view.findViewById(R.id.card_hit_list)

        tvProfileName = view.findViewById(R.id.tv_profile_name)
        tvAvatarInitials = view.findViewById(R.id.tv_avatar_initials)
        tvUtrBadge = view.findViewById(R.id.tv_utr_badge)
        tvNtrpBadge = view.findViewById(R.id.tv_ntrp_badge)
        tvLocationJoin = view.findViewById(R.id.tv_location_join)
        tvProfileBio = view.findViewById(R.id.tv_profile_bio)
        layoutSignedOut = view.findViewById(R.id.layout_signed_out)
        btnSignIn = view.findViewById(R.id.btn_sign_in)

        viewAvatarBg = view.findViewById(R.id.view_avatar_bg)
        layoutIdentityInfo = view.findViewById(R.id.layout_identity_info)
        btnEditProfile = view.findViewById(R.id.btn_edit_profile)
        cardSavedCourts = view.findViewById(R.id.card_saved_courts)
        cardCourtHistory = view.findViewById(R.id.card_court_history)

        cardHitList.setOnClickListener {
            (activity as? MainActivity)?.openHitList()
        }

        cardSavedCourts?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, SavedCourtsFragment())
                .addToBackStack("SavedCourts")
                .commit()
        }

        btnSignIn.setOnClickListener {
            val intent = Intent(requireContext(), SignInActivity::class.java)
            startActivity(intent)
        }

        updateAuthUi()

        return view
    }

    override fun onResume() {
        super.onResume()
        updateAuthUi()
    }

    private fun showAccountSelectorDialog() {
        val context = requireContext()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val density = context.resources.displayMetrics.density
            val pad = (20 * density).toInt()
            setPadding(pad, pad, pad, 0)
        }

        val etEmail = EditText(context).apply {
            hint = "Email Address"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }

        val etPassword = EditText(context).apply {
            hint = "Password"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        val tvForgotPassword = TextView(context).apply {
            text = "Forgot Password?"
            setTextColor(Color.parseColor("#1A73E8"))
            textSize = 13f
            setPadding(0, (12 * context.resources.displayMetrics.density).toInt(), 0, (8 * context.resources.displayMetrics.density).toInt())
            setOnClickListener {
                val currentEmail = etEmail.text.toString().trim()
                showForgotPasswordDialog(currentEmail)
            }
        }

        layout.addView(etEmail)
        layout.addView(etPassword)
        layout.addView(tvForgotPassword)

        val dialog = AlertDialog.Builder(context)
            .setTitle("Sign In or Register")
            .setMessage("Enter your credentials to sign in or register with Firebase Auth:")
            .setView(layout)
            .setPositiveButton("Sign In", null)
            .setNeutralButton("Register", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            val btnPositive = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            val btnNeutral = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)

            btnPositive.setOnClickListener {
                val email = etEmail.text.toString().trim()
                val password = etPassword.text.toString().trim()

                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(context, "Please enter email and password", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                btnPositive.isEnabled = false
                btnNeutral.isEnabled = false

                FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val user = task.result?.user
                            if (user != null) {
                                AuthSessionManager.setCurrentUserId(context, user.uid)
                                AuthSessionManager.setLoggedIn(context, true)
                                Toast.makeText(context, "Signed in as ${user.email}", Toast.LENGTH_SHORT).show()
                                updateAuthUi()
                                dialog.dismiss()
                            }
                        } else {
                            btnPositive.isEnabled = true
                            btnNeutral.isEnabled = true
                            val errorMsg = task.exception?.localizedMessage ?: "Sign in failed"
                            Toast.makeText(context, "Error: $errorMsg", Toast.LENGTH_LONG).show()
                        }
                    }
            }

            btnNeutral.setOnClickListener {
                val email = etEmail.text.toString().trim()
                val password = etPassword.text.toString().trim()

                if (email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(context, "Please enter email and password", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (password.length < 6) {
                    Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                btnPositive.isEnabled = false
                btnNeutral.isEnabled = false

                FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val user = task.result?.user
                            if (user != null) {
                                AuthSessionManager.setCurrentUserId(context, user.uid)
                                AuthSessionManager.setLoggedIn(context, true)

                                val defaultDisplayName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                                val prefs = context.getSharedPreferences("our_court_prefs_${user.uid}", Context.MODE_PRIVATE)
                                if (!prefs.contains("profile_display_name")) {
                                    prefs.edit().putString("profile_display_name", defaultDisplayName).apply()
                                }

                                UserProfileDataStore.saveProfileToFirestore(
                                    uid = user.uid,
                                    email = user.email ?: email,
                                    displayName = defaultDisplayName,
                                    skill = "NTRP 3.5 / UTR 5.2",
                                    court = "Banneker Recreation Center Courts",
                                    bio = ""
                                )

                                Toast.makeText(context, "Account created for ${user.email}", Toast.LENGTH_SHORT).show()
                                updateAuthUi()
                                dialog.dismiss()
                            }
                        } else {
                            btnPositive.isEnabled = true
                            btnNeutral.isEnabled = true
                            val errorMsg = task.exception?.localizedMessage ?: "Registration failed"
                            Toast.makeText(context, "Error: $errorMsg", Toast.LENGTH_LONG).show()
                        }
                    }
            }
        }

        dialog.show()
    }

    private fun showForgotPasswordDialog(prefilledEmail: String = "") {
        val context = requireContext()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val density = context.resources.displayMetrics.density
            val pad = (20 * density).toInt()
            setPadding(pad, pad, pad, 0)
        }

        val etResetEmail = EditText(context).apply {
            hint = "Enter your account email"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            if (prefilledEmail.isNotBlank()) {
                setText(prefilledEmail)
            }
        }

        layout.addView(etResetEmail)

        val dialog = AlertDialog.Builder(context)
            .setTitle("Reset Password")
            .setMessage("Enter your email address to receive a password reset link:")
            .setView(layout)
            .setPositiveButton("Send Link", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            val btnSend = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            btnSend.setOnClickListener {
                val email = etResetEmail.text.toString().trim()

                if (email.isEmpty()) {
                    Toast.makeText(context, "Please enter your email address.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    Toast.makeText(context, "Please enter a valid email address.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                btnSend.isEnabled = false

                FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Toast.makeText(
                                context,
                                "Password reset email sent to $email. Please check your inbox.",
                                Toast.LENGTH_LONG
                            ).show()
                            dialog.dismiss()
                        } else {
                            btnSend.isEnabled = true
                            val errorMsg = task.exception?.localizedMessage ?: "Failed to send password reset email."
                            Toast.makeText(context, "Error: $errorMsg", Toast.LENGTH_LONG).show()
                        }
                    }
            }
        }

        dialog.show()
    }

    private fun updateAuthUi() {
        val isLoggedIn = AuthSessionManager.isLoggedIn(requireContext())
        val btnSettings = view?.findViewById<View>(R.id.btn_settings)
        val cardAccepted = view?.findViewById<View>(R.id.card_accepted_matches)

        if (isLoggedIn) {
            btnSettings?.visibility = View.VISIBLE
            layoutSignedOut.visibility = View.GONE
            viewAvatarBg.visibility = View.VISIBLE
            tvAvatarInitials.visibility = View.VISIBLE
            layoutIdentityInfo.visibility = View.VISIBLE
            btnEditProfile.visibility = View.VISIBLE
            cardHitList.visibility = View.VISIBLE
            cardSavedCourts.visibility = View.VISIBLE
            cardCourtHistory.visibility = View.VISIBLE
            cardAccepted?.visibility = View.VISIBLE

            updateHitListCount()
            updateSavedCourtsCount()
            updateAcceptedMatchesCount()
            loadProfileData()
        } else {
            btnSettings?.visibility = View.GONE
            layoutSignedOut.visibility = View.VISIBLE
            viewAvatarBg.visibility = View.GONE
            tvAvatarInitials.visibility = View.GONE
            layoutIdentityInfo.visibility = View.GONE
            btnEditProfile.visibility = View.GONE
            cardHitList.visibility = View.GONE
            cardSavedCourts.visibility = View.GONE
            cardCourtHistory.visibility = View.GONE
            cardAccepted?.visibility = View.GONE
        }
    }

    private fun loadProfileData() {
        val firebaseUser = FirebaseAuth.getInstance().currentUser
        val ctx = context ?: return

        if (firebaseUser != null) {
            UserProfileDataStore.fetchOrSyncProfile(ctx, firebaseUser.uid, firebaseUser.email ?: "") { success, _ ->
                if (success && isAdded) {
                    activity?.runOnUiThread {
                        renderProfileFromPrefs()
                    }
                }
            }
        }
        renderProfileFromPrefs()
    }

    private fun renderProfileFromPrefs() {
        val ctx = context ?: return
        val prefs = ctx.getSharedPreferences(getPrefsName(), Context.MODE_PRIVATE)
        val firebaseUser = FirebaseAuth.getInstance().currentUser
        val defaultName = if (firebaseUser != null) {
            firebaseUser.displayName?.ifBlank { null }
                ?: firebaseUser.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
                ?: "Tennis Player"
        } else if (AuthSessionManager.getCurrentUserId(ctx) == "jordan_smith") "Jordan Smith" else "Alex Rivera"

        val name = prefs.getString("profile_display_name", defaultName) ?: defaultName
        val skill = prefs.getString("profile_skill", "NTRP 3.5 / UTR 5.2") ?: "NTRP 3.5 / UTR 5.2"
        val court = prefs.getString("profile_court", "Banneker Recreation Center Courts") ?: "Banneker Recreation Center Courts"
        val bio = prefs.getString("profile_bio", "") ?: ""

        tvProfileName.text = name
        tvLocationJoin.text = "$court · Joined May 2026"

        if (bio.isNotBlank()) {
            tvProfileBio.visibility = View.VISIBLE
            tvProfileBio.text = bio
        } else {
            tvProfileBio.visibility = View.GONE
        }

        if (skill.contains("UTR") || skill.contains("NTRP")) {
            val parts = skill.split("/")
            for (p in parts) {
                val trimmed = p.trim()
                if (trimmed.startsWith("UTR")) tvUtrBadge.text = trimmed
                if (trimmed.startsWith("NTRP")) tvNtrpBadge.text = trimmed
            }
        } else {
            tvUtrBadge.text = skill
            tvNtrpBadge.text = court
        }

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

    private fun updateHitListCount() {
        val count = HitListDataStore.getUniqueCount()
        tvHitCount.text = if (count == 1) "1 court" else "$count courts"
    }

    private fun updateSavedCourtsCount() {
        val context = context ?: return
        val savedCourts = SavedCourtsManager.getSavedCourts(context)
        val count = savedCourts.size

        val tvSavedCount = view?.findViewById<TextView>(R.id.tv_saved_count)
        val tvSavedEmpty = view?.findViewById<TextView>(R.id.tv_saved_empty)

        tvSavedCount?.text = if (count == 1) "1 court" else "$count courts"
        if (count > 0) {
            tvSavedEmpty?.text = "$count ${if (count == 1) "bookmarked court" else "bookmarked courts"} saved"
        } else {
            tvSavedEmpty?.text = "No saved courts yet."
        }
    }

    private fun updateAcceptedMatchesCount() {
        val context = context ?: return
        val count = AcceptedMatchesManager.getCount(context)

        val cardAccepted = view?.findViewById<View>(R.id.card_accepted_matches)
        val tvAcceptedCount = view?.findViewById<TextView>(R.id.tv_accepted_count)
        val tvAcceptedEmpty = view?.findViewById<TextView>(R.id.tv_accepted_empty)

        cardAccepted?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, AcceptedMatchesFragment())
                .addToBackStack("AcceptedMatches")
                .commit()
        }

        tvAcceptedCount?.text = if (count == 1) "1 match" else "$count matches"
        if (count > 0) {
            tvAcceptedEmpty?.text = "$count ${if (count == 1) "accepted match" else "accepted matches"}"
        } else {
            tvAcceptedEmpty?.text = "No accepted matches yet."
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.btn_settings)?.setOnClickListener {
            if (parentFragmentManager.findFragmentByTag("SettingsFragment") == null) {
                parentFragmentManager.beginTransaction()
                    .replace(
                        R.id.fragment_container,
                        SettingsFragment(),
                        "SettingsFragment"
                    )
                    .addToBackStack("settings")
                    .commit()
            }
        }

        val cardHistory = view.findViewById<View>(R.id.card_court_history)
        val tvHistoryCount = view.findViewById<TextView>(R.id.tv_history_count)

        val cardAccepted = view.findViewById<View>(R.id.card_accepted_matches)
        cardAccepted?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, AcceptedMatchesFragment())
                .addToBackStack("AcceptedMatches")
                .commit()
        }

        if (cardHistory != null && tvHistoryCount != null) {
            val totalCount = CourtHistoryManager.getHistory(requireContext()).size
            val countWord = if (totalCount == 1) "court" else "courts"
            tvHistoryCount.text = "$totalCount $countWord"

            cardHistory.setOnClickListener {
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, CourtHistoryFragment())
                    .addToBackStack(null)
                    .commit()
            }
        }

        view.findViewById<View>(R.id.btn_edit_profile)?.setOnClickListener {
            val intent = Intent(requireContext(), EditProfileActivity::class.java)
            startActivity(intent)
        }
    }
}
