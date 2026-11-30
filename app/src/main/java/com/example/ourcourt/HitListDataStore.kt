package com.example.ourcourt

import android.annotation.SuppressLint
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class VisitedCourt(
    val courtId: String,
    val courtName: String,
    val location: String,
    val lastVisitedDate: String,
    val timestamp: Long,
    var isPublic: Boolean = true
)

@SuppressLint("StaticFieldLeak")
object HitListDataStore {
    private const val PREF_NAME = "hit_list_prefs"
    private const val KEY_VISITS = "key_visits_json"

    var isPublicDefault: Boolean = true

    private var cachedContext: Context? = null
    private val visitedMap = LinkedHashMap<String, VisitedCourt>()
    private var isLoaded = false

    fun init(context: Context) {
        cachedContext = context.applicationContext
        if (!isLoaded) {
            loadFromPrefs(context)
            isLoaded = true
        }
    }

    private fun loadFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(KEY_VISITS, null)
        visitedMap.clear()
        if (jsonStr != null) {
            try {
                val jsonArray = JSONArray(jsonStr)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val courtId = obj.getString("courtId")
                    visitedMap[courtId] = VisitedCourt(
                        courtId = courtId,
                        courtName = obj.getString("courtName"),
                        location = obj.getString("location"),
                        lastVisitedDate = obj.getString("lastVisitedDate"),
                        timestamp = obj.getLong("timestamp"),
                        isPublic = obj.optBoolean("isPublic", true)
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveToPrefs() {
        val ctx = cachedContext ?: return
        val prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonArray = JSONArray()
        for (item in visitedMap.values) {
            val obj = JSONObject().apply {
                put("courtId", item.courtId)
                put("courtName", item.courtName)
                put("location", item.location)
                put("lastVisitedDate", item.lastVisitedDate)
                put("timestamp", item.timestamp)
                put("isPublic", item.isPublic)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_VISITS, jsonArray.toString()).apply()
    }

    fun getVisitedCourts(): List<VisitedCourt> {
        cachedContext?.let { if (!isLoaded) { loadFromPrefs(it); isLoaded = true } }
        return visitedMap.values.sortedByDescending { it.timestamp }
    }

    fun getUniqueCount(): Int {
        cachedContext?.let { if (!isLoaded) { loadFromPrefs(it); isLoaded = true } }
        return visitedMap.size
    }

    fun recordVisit(
        courtId: String,
        courtName: String,
        location: String,
        dateStr: String,
        timestamp: Long,
        isPublic: Boolean = isPublicDefault
    ) {
        visitedMap[courtId] = VisitedCourt(
            courtId = courtId,
            courtName = courtName,
            location = location,
            lastVisitedDate = dateStr,
            timestamp = timestamp,
            isPublic = isPublic
        )
        saveToPrefs()
    }

    fun updateDefaultVisibility(isPublic: Boolean) {
        isPublicDefault = isPublic
        visitedMap.values.forEach { it.isPublic = isPublic }
        saveToPrefs()
    }

    fun clearAll() {
        visitedMap.clear()
        cachedContext?.let { ctx ->
            val prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
        }
    }
}
