package com.example.ourcourt

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

object UserProfileDataStore {
    private const val TAG = "UserProfileDataStore"
    private const val COLLECTION_USERS = "users"

    fun saveProfileToFirestore(
        uid: String,
        email: String,
        displayName: String,
        skill: String,
        court: String,
        bio: String,
        onComplete: ((Boolean, String?) -> Unit)? = null
    ) {
        if (uid.isBlank()) {
            onComplete?.invoke(false, "Invalid UID")
            return
        }

        val profileData = hashMapOf(
            "uid" to uid,
            "email" to email,
            "displayName" to displayName,
            "skill" to skill,
            "court" to court,
            "bio" to bio,
            "updatedAt" to System.currentTimeMillis()
        )

        FirebaseFirestore.getInstance()
            .collection(COLLECTION_USERS)
            .document(uid)
            .set(profileData, SetOptions.merge())
            .addOnSuccessListener {
                Log.d(TAG, "Profile saved to Firestore for $uid")
                onComplete?.invoke(true, null)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to save profile for $uid: ${e.message}", e)
                onComplete?.invoke(false, e.localizedMessage)
            }
    }

    fun fetchOrSyncProfile(
        context: Context,
        uid: String,
        email: String,
        onComplete: (Boolean, Map<String, Any>?) -> Unit
    ) {
        if (uid.isBlank()) {
            onComplete(false, null)
            return
        }

        FirebaseFirestore.getInstance()
            .collection(COLLECTION_USERS)
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists() && doc.data != null) {
                    val data = doc.data!!
                    val name = data["displayName"] as? String ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
                    val skill = data["skill"] as? String ?: "NTRP 3.5 / UTR 5.2"
                    val court = data["court"] as? String ?: "Banneker Recreation Center Courts"
                    val bio = data["bio"] as? String ?: ""

                    val prefs = context.getSharedPreferences("our_court_prefs_$uid", Context.MODE_PRIVATE)
                    prefs.edit()
                        .putString("profile_display_name", name)
                        .putString("profile_skill", skill)
                        .putString("profile_court", court)
                        .putString("profile_bio", bio)
                        .apply()

                    syncLocalDataToFirestore(context, uid)
                    onComplete(true, data)
                } else {
                    val defaultName = email.substringBefore("@").replaceFirstChar { it.uppercase() }
                    val defaultSkill = "NTRP 3.5 / UTR 5.2"
                    val defaultCourt = "Banneker Recreation Center Courts"
                    val defaultBio = ""

                    val prefs = context.getSharedPreferences("our_court_prefs_$uid", Context.MODE_PRIVATE)
                    val name = prefs.getString("profile_display_name", defaultName) ?: defaultName
                    val skill = prefs.getString("profile_skill", defaultSkill) ?: defaultSkill
                    val court = prefs.getString("profile_court", defaultCourt) ?: defaultCourt
                    val bio = prefs.getString("profile_bio", defaultBio) ?: defaultBio

                    saveProfileToFirestore(uid, email, name, skill, court, bio) { success, _ ->
                        if (success) {
                            val map = mapOf<String, Any>(
                                "uid" to uid,
                                "email" to email,
                                "displayName" to name,
                                "skill" to skill,
                                "court" to court,
                                "bio" to bio
                            )
                            syncLocalDataToFirestore(context, uid)
                            onComplete(true, map)
                        } else {
                            onComplete(false, null)
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to fetch profile for $uid: ${e.message}", e)
                onComplete(false, null)
            }
    }

    fun syncLocalDataToFirestore(context: Context, uid: String) {
        if (uid.isBlank()) return
        val db = FirebaseFirestore.getInstance()

        // 1. Sync Saved Courts
        val savedCourts = SavedCourtsManager.getSavedCourts(context)
        for (court in savedCourts) {
            val docData = hashMapOf(
                "courtId" to court.courtId,
                "courtName" to court.courtName,
                "formattedAddress" to court.formattedAddress,
                "rating" to court.rating,
                "distance" to court.distance,
                "isOpen" to court.isOpen,
                "websiteUri" to (court.websiteUri ?: ""),
                "surface" to (court.surface ?: ""),
                "timestamp" to System.currentTimeMillis()
            )
            try {
                db.collection("users").document(uid)
                    .collection("savedCourts").document(court.courtId)
                    .set(docData, SetOptions.merge())
            } catch (_: Throwable) {}
        }

        // 2. Sync Hit List
        val visitedCourts = HitListDataStore.getVisitedCourts(context)
        for (item in visitedCourts) {
            val docData = hashMapOf(
                "courtId" to item.courtId,
                "courtName" to item.courtName,
                "location" to item.location,
                "lastVisitedDate" to item.lastVisitedDate,
                "timestamp" to item.timestamp,
                "isPublic" to item.isPublic
            )
            try {
                db.collection("users").document(uid)
                    .collection("hitList").document(item.courtId)
                    .set(docData, SetOptions.merge())
            } catch (_: Throwable) {}
        }

        // 3. Sync Court History
        val historyItems = CourtHistoryManager.getHistory(context)
        for (item in historyItems) {
            val docData = hashMapOf(
                "visitId" to item.visitId,
                "courtId" to item.courtId,
                "courtName" to item.courtName,
                "lastViewedTimestamp" to item.lastViewedTimestamp,
                "dateString" to item.dateString,
                "year" to item.year,
                "month" to item.month,
                "day" to item.day
            )
            try {
                db.collection("users").document(uid)
                    .collection("courtHistory").document(item.visitId)
                    .set(docData, SetOptions.merge())
            } catch (_: Throwable) {}
        }

        // 4. Clear unscoped global accepted_matches_prefs
        AcceptedMatchesManager.clearAll(context)
    }
}
