package com.example.ourcourt

import android.content.Context
import android.content.SharedPreferences
import com.example.ourcourt.data.model.TennisCourtPlace
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONArray
import org.json.JSONObject

data class SavedCourtItem(
    val courtId: String,
    val courtName: String,
    val formattedAddress: String,
    val rating: String,
    val distance: String,
    val isOpen: Boolean?,
    val websiteUri: String?,
    val surface: String?
) {
    val placeId: String get() = courtId
}

object SavedCourtsManager {
    private const val KEY_SAVED_LIST = "key_saved_courts_list"

    private fun getPrefsName(context: Context): String {
        val uid = AuthSessionManager.getCurrentUserId(context)
        return "saved_courts_prefs_$uid"
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(getPrefsName(context), Context.MODE_PRIVATE)
    }

    fun saveCourt(context: Context, court: TennisCourtPlace) {
        if (!AuthSessionManager.isLoggedIn(context)) return
        val uid = AuthSessionManager.getCurrentUserId(context)
        val prefs = getPrefs(context)
        prefs.edit().putBoolean("saved_${court.courtId}", true).apply()

        val currentList = getSavedCourts(context).toMutableList()
        currentList.removeAll { it.courtId == court.courtId }

        val newItem = SavedCourtItem(
            courtId = court.courtId,
            courtName = court.name,
            formattedAddress = court.formattedAddress ?: court.shortFormattedAddress ?: "",
            rating = court.formattedRating,
            distance = court.formattedDistance,
            isOpen = court.isOpen,
            websiteUri = court.websiteUri,
            surface = court.primaryType
        )
        currentList.add(0, newItem)
        saveListToPrefs(prefs, currentList)

        val firebaseUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Throwable) { null }
        if (firebaseUser != null && uid.isNotBlank()) {
            val docData = hashMapOf(
                "courtId" to court.courtId,
                "courtName" to court.name,
                "formattedAddress" to (court.formattedAddress ?: court.shortFormattedAddress ?: ""),
                "rating" to court.formattedRating,
                "distance" to court.formattedDistance,
                "isOpen" to court.isOpen,
                "websiteUri" to (court.websiteUri ?: ""),
                "surface" to (court.primaryType ?: ""),
                "timestamp" to System.currentTimeMillis()
            )
            try {
                FirebaseFirestore.getInstance()
                    .collection("users").document(uid)
                    .collection("savedCourts").document(court.courtId)
                    .set(docData)
            } catch (_: Throwable) {}
        }
    }

    fun removeCourt(context: Context, courtId: String) {
        if (!AuthSessionManager.isLoggedIn(context)) return
        val uid = AuthSessionManager.getCurrentUserId(context)
        val prefs = getPrefs(context)
        prefs.edit().putBoolean("saved_$courtId", false).apply()

        val currentList = getSavedCourts(context).toMutableList()
        currentList.removeAll { it.courtId == courtId }
        saveListToPrefs(prefs, currentList)

        val firebaseUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Throwable) { null }
        if (firebaseUser != null && uid.isNotBlank()) {
            try {
                FirebaseFirestore.getInstance()
                    .collection("users").document(uid)
                    .collection("savedCourts").document(courtId)
                    .delete()
            } catch (_: Throwable) {}
        }
    }

    fun isSaved(context: Context, courtId: String): Boolean {
        if (!AuthSessionManager.isLoggedIn(context)) return false
        val prefs = getPrefs(context)
        return prefs.getBoolean("saved_$courtId", false)
    }

    fun getSavedCourts(context: Context): List<SavedCourtItem> {
        if (!AuthSessionManager.isLoggedIn(context)) return emptyList()
        val prefs = getPrefs(context)
        val jsonStr = prefs.getString(KEY_SAVED_LIST, null) ?: return emptyList()
        val list = mutableListOf<SavedCourtItem>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val cId = obj.optString("courtId", obj.optString("placeId", ""))
                if (cId.isNotBlank() && prefs.getBoolean("saved_$cId", true)) {
                    list.add(
                        SavedCourtItem(
                            courtId = cId,
                            courtName = obj.optString("courtName", "Tennis Court"),
                            formattedAddress = obj.optString("formattedAddress", ""),
                            rating = obj.optString("rating", "Unrated"),
                            distance = obj.optString("distance", "N/A"),
                            isOpen = if (obj.has("isOpen")) obj.getBoolean("isOpen") else null,
                            websiteUri = obj.optString("websiteUri", ""),
                            surface = obj.optString("surface", "Tennis court")
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    private fun saveListToPrefs(prefs: SharedPreferences, list: List<SavedCourtItem>) {
        val jsonArray = JSONArray()
        for (item in list) {
            val obj = JSONObject().apply {
                put("courtId", item.courtId)
                put("courtName", item.courtName)
                put("formattedAddress", item.formattedAddress)
                put("rating", item.rating)
                put("distance", item.distance)
                if (item.isOpen != null) put("isOpen", item.isOpen)
                put("websiteUri", item.websiteUri ?: "")
                put("surface", item.surface ?: "")
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_SAVED_LIST, jsonArray.toString()).apply()
    }

    fun clearAll(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().clear().apply()
    }
}
