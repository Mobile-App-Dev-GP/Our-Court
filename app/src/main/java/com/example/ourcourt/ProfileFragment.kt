package com.example.ourcourt

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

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
            showAccountSelectorDialog()
        }

        updateAuthUi()

        return view
    }

    override fun onResume() {
        super.onResume()
        updateAuthUi()
    }

    private fun showAccountSelectorDialog() {
        val accounts = arrayOf(
            "Alex Rivera (alex.rivera@example.com)",
            "Jordan Smith (jordan.smith@example.com)",
            "Custom / New Account..."
        )
        AlertDialog.Builder(requireContext())
            .setTitle("Sign In (Firebase Auth Not Configured)")
            .setMessage("Select an account to sign in with (Demo Multi-Account Mode):")
            .setItems(accounts) { _, which ->
                when (which) {
                    0 -> {
                        AuthSessionManager.setCurrentUserId(requireContext(), "alex_rivera")
                        AuthSessionManager.setLoggedIn(requireContext(), true)
                        updateAuthUi()
                    }
                    1 -> {
                        AuthSessionManager.setCurrentUserId(requireContext(), "jordan_smith")
                        AuthSessionManager.setLoggedIn(requireContext(), true)
                        updateAuthUi()
                    }
                    2 -> {
                        val customId = "user_" + System.currentTimeMillis()
                        AuthSessionManager.setCurrentUserId(requireContext(), customId)
                        AuthSessionManager.setLoggedIn(requireContext(), true)
                        updateAuthUi()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateAuthUi() {
        val isLoggedIn = AuthSessionManager.isLoggedIn(requireContext())
        if (isLoggedIn) {
            layoutSignedOut.visibility = View.GONE
            viewAvatarBg.visibility = View.VISIBLE
            tvAvatarInitials.visibility = View.VISIBLE
            layoutIdentityInfo.visibility = View.VISIBLE
            btnEditProfile.visibility = View.VISIBLE
            cardHitList.visibility = View.VISIBLE
            cardSavedCourts.visibility = View.VISIBLE
            cardCourtHistory.visibility = View.VISIBLE

            updateHitListCount()
            updateSavedCourtsCount()
            updateAcceptedMatchesCount()
            loadProfileData()
        } else {
            layoutSignedOut.visibility = View.VISIBLE
            viewAvatarBg.visibility = View.GONE
            tvAvatarInitials.visibility = View.GONE
            layoutIdentityInfo.visibility = View.GONE
            btnEditProfile.visibility = View.GONE
            cardHitList.visibility = View.GONE
            cardSavedCourts.visibility = View.GONE
            cardCourtHistory.visibility = View.GONE
        }
    }

    private fun loadProfileData() {
        val prefs = requireContext().getSharedPreferences(getPrefsName(), Context.MODE_PRIVATE)
        val defaultName = if (AuthSessionManager.getCurrentUserId(requireContext()) == "jordan_smith") "Jordan Smith" else "Alex Rivera"
        val name = prefs.getString("profile_display_name", defaultName) ?: defaultName
        val skill = prefs.getString("profile_skill", "NTRP 3.5 / UTR 5.2") ?: "NTRP 3.5 / UTR 5.2"
        val court = prefs.getString("profile_court", "Dolores Park Courts") ?: "Dolores Park Courts"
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
