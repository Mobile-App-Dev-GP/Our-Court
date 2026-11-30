package com.example.ourcourt

import android.content.Context
import android.content.SharedPreferences
import com.example.ourcourt.data.model.TennisCourtPlace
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
    // Backwards compatibility property
    val placeId: String get() = courtId
}

object SavedCourtsManager {
    private const val PREF_NAME = "saved_courts_prefs"
    private const val KEY_SAVED_LIST = "key_saved_courts_list"

    fun cleanResetStaleData(context: Context) {
        val prefs = context.getSharedPreferences("app_migration_prefs", Context.MODE_PRIVATE)
        val resetDone = prefs.getBoolean("key_reset_osm_migration_v1", false)
        if (!resetDone) {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().clear().apply()
            context.getSharedPreferences("check_ins_prefs", Context.MODE_PRIVATE).edit().clear().apply()
            context.getSharedPreferences("court_history_prefs", Context.MODE_PRIVATE).edit().clear().apply()
            context.getSharedPreferences("search_prefs", Context.MODE_PRIVATE).edit().clear().apply()
            HitListDataStore.clearAll()
            ReviewDataStore.clearAll()
            prefs.edit().putBoolean("key_reset_osm_migration_v1", true).apply()
        }
    }

    fun saveCourt(context: Context, court: TennisCourtPlace) {
        cleanResetStaleData(context)
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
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
    }

    fun removeCourt(context: Context, courtId: String) {
        cleanResetStaleData(context)
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("saved_$courtId", false).apply()

        val currentList = getSavedCourts(context).toMutableList()
        currentList.removeAll { it.courtId == courtId }
        saveListToPrefs(prefs, currentList)
    }

    fun isSaved(context: Context, courtId: String): Boolean {
        cleanResetStaleData(context)
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean("saved_$courtId", false)
    }

    fun getSavedCourts(context: Context): List<SavedCourtItem> {
        cleanResetStaleData(context)
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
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
}
