package com.example.ourcourt

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CourtHistoryItem(
    val visitId: String = System.currentTimeMillis().toString(),
    val courtId: String,
    val courtName: String,
    val lastViewedTimestamp: Long,
    val dateString: String,
    val year: Int,
    val month: Int,
    val day: Int
)

object CourtHistoryManager {
    private fun getPrefsName(context: Context): String {
        val uid = AuthSessionManager.getCurrentUserId(context)
        return "court_history_prefs_$uid"
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(getPrefsName(context), Context.MODE_PRIVATE)
    }

    fun recordCourtView(context: Context, courtId: String, courtName: String) {
        val prefs = getPrefs(context)
        val currentList = getHistory(context).toMutableList()

        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance().apply { timeInMillis = now }
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val dateFormat = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
        val dateString = dateFormat.format(Date(now))

        val newItem = CourtHistoryItem(
            visitId = "${courtId}_$now",
            courtId = courtId,
            courtName = courtName,
            lastViewedTimestamp = now,
            dateString = dateString,
            year = year,
            month = month,
            day = day
        )
        currentList.add(0, newItem)

        saveHistory(prefs, currentList)
    }

    fun getHistory(context: Context): List<CourtHistoryItem> {
        val prefs = getPrefs(context)
        val jsonStr = prefs.getString("key_history_json", null) ?: return emptyList()
        val list = mutableListOf<CourtHistoryItem>()
        try {
            val jsonArray = JSONArray(jsonStr)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    CourtHistoryItem(
                        visitId = obj.optString("visitId", System.currentTimeMillis().toString()),
                        courtId = obj.getString("courtId"),
                        courtName = obj.getString("courtName"),
                        lastViewedTimestamp = obj.getLong("lastViewedTimestamp"),
                        dateString = obj.getString("dateString"),
                        year = obj.getInt("year"),
                        month = obj.getInt("month"),
                        day = obj.getInt("day")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list.sortedByDescending { it.lastViewedTimestamp }
    }

    private fun saveHistory(prefs: SharedPreferences, list: List<CourtHistoryItem>) {
        val jsonArray = JSONArray()
        for (item in list) {
            val obj = JSONObject().apply {
                put("visitId", item.visitId)
                put("courtId", item.courtId)
                put("courtName", item.courtName)
                put("lastViewedTimestamp", item.lastViewedTimestamp)
                put("dateString", item.dateString)
                put("year", item.year)
                put("month", item.month)
                put("day", item.day)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString("key_history_json", jsonArray.toString()).apply()
    }

    fun clearAll(context: Context) {
        val prefs = getPrefs(context)
        prefs.edit().clear().apply()
    }
}
