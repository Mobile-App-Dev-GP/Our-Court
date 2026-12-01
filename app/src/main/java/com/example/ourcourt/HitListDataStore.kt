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
    private const val KEY_VISITS = "key_visits_json"

    var isPublicDefault: Boolean = true

    private var cachedContext: Context? = null
    private var currentUid: String = ""
    private val visitedMap = LinkedHashMap<String, VisitedCourt>()

    private fun getPrefsName(context: Context): String {
        val uid = AuthSessionManager.getCurrentUserId(context)
        return "hit_list_prefs_$uid"
    }

    fun init(context: Context) {
        cachedContext = context.applicationContext
        val activeUid = AuthSessionManager.getCurrentUserId(context)
        if (currentUid != activeUid) {
            currentUid = activeUid
            loadFromPrefs(context)
        }
    }

    fun resetForUser(context: Context) {
        cachedContext = context.applicationContext
        currentUid = AuthSessionManager.getCurrentUserId(context)
        loadFromPrefs(context)
    }

    private fun loadFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(getPrefsName(context), Context.MODE_PRIVATE)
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
        val prefs = ctx.getSharedPreferences(getPrefsName(ctx), Context.MODE_PRIVATE)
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

    fun getVisitedCourts(context: Context? = null): List<VisitedCourt> {
        context?.let { init(it) }
        return visitedMap.values.sortedByDescending { it.timestamp }
    }

    fun getUniqueCount(context: Context? = null): Int {
        context?.let { init(it) }
        return visitedMap.size
    }

    fun recordVisit(
        courtId: String,
        courtName: String,
        location: String,
        dateStr: String,
        timestamp: Long,
        isPublic: Boolean = isPublicDefault,
        context: Context? = null
    ) {
        context?.let { init(it) }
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

    fun clearAll(context: Context? = null) {
        visitedMap.clear()
        val ctx = context ?: cachedContext
        ctx?.let {
            val prefs = it.getSharedPreferences(getPrefsName(it), Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
        }
    }
}
