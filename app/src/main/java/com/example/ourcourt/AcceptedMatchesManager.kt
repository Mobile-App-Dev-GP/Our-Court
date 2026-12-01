package com.example.ourcourt

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONArray
import org.json.JSONObject

object AcceptedMatchesManager {
    private const val PREF_NAME = "accepted_matches_prefs"
    private const val KEY_MATCHES = "key_matches_json"

    private var cachedContext: Context? = null
    private val acceptedList = mutableListOf<PartnerRequestItem>()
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
        val jsonStr = prefs.getString(KEY_MATCHES, null)
        acceptedList.clear()
        if (jsonStr != null) {
            try {
                val jsonArray = JSONArray(jsonStr)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    acceptedList.add(
                        PartnerRequestItem(
                            id = obj.optString("id", ""),
                            authorUid = obj.optString("authorUid", ""),
                            initials = obj.optString("initials", "PR"),
                            authorName = obj.optString("authorName", "Player"),
                            timestamp = obj.optString("timestamp", "Just now"),
                            skillBadge = obj.optString("skillBadge", "NTRP 3.5"),
                            content = obj.optString("content", ""),
                            court = obj.optString("court", "Tennis Court"),
                            time = obj.optString("time", "Today"),
                            playType = obj.optString("playType", "Match")
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveToPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonArray = JSONArray()
        for (item in acceptedList) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("authorUid", item.authorUid)
                put("initials", item.initials)
                put("authorName", item.authorName)
                put("timestamp", item.timestamp)
                put("skillBadge", item.skillBadge)
                put("content", item.content)
                put("court", item.court)
                put("time", item.time)
                put("playType", item.playType)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_MATCHES, jsonArray.toString()).apply()
    }

    fun getAcceptedMatches(context: Context): List<PartnerRequestItem> {
        if (!AuthSessionManager.isLoggedIn(context)) return emptyList()
        init(context)
        return acceptedList.toList()
    }

    fun isMatchAccepted(context: Context, request: PartnerRequestItem): Boolean {
        if (!AuthSessionManager.isLoggedIn(context)) return false
        init(context)
        return acceptedList.any { it.authorName == request.authorName && it.content == request.content && it.court == request.court }
    }

    fun toggleAcceptMatch(context: Context, request: PartnerRequestItem): Boolean {
        if (!AuthSessionManager.isLoggedIn(context)) return false
        init(context)

        val acceptingUid = AuthSessionManager.getCurrentUserId(context)
        val authorUid = if (request.authorUid.isNotBlank()) request.authorUid else "author_user"
        val participantUids = listOf(authorUid, acceptingUid).distinct()

        val existingIndex = acceptedList.indexOfFirst { it.authorName == request.authorName && it.content == request.content && it.court == request.court }
        val isNowAccepted: Boolean

        val matchDocId = "match_${authorUid}_${acceptingUid}_${request.id.ifEmpty { System.currentTimeMillis().toString() }}"
        val firebaseUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Throwable) { null }

        if (existingIndex >= 0) {
            acceptedList.removeAt(existingIndex)
            isNowAccepted = false

            if (firebaseUser != null) {
                try {
                    FirebaseFirestore.getInstance().collection("matches").document(matchDocId).delete()
                } catch (_: Throwable) {}
            }
        } else {
            acceptedList.add(0, request)
            isNowAccepted = true

            if (firebaseUser != null) {
                val matchData = hashMapOf(
                    "matchId" to matchDocId,
                    "participantUids" to participantUids,
                    "authorUid" to authorUid,
                    "accepterUid" to acceptingUid,
                    "authorName" to request.authorName,
                    "court" to request.court,
                    "time" to request.time,
                    "playType" to request.playType,
                    "createdAt" to System.currentTimeMillis()
                )
                try {
                    FirebaseFirestore.getInstance().collection("matches").document(matchDocId).set(matchData)
                } catch (_: Throwable) {}
            }
        }
        saveToPrefs(context)
        return isNowAccepted
    }

    fun removeMatch(context: Context, request: PartnerRequestItem) {
        if (!AuthSessionManager.isLoggedIn(context)) return
        init(context)
        acceptedList.removeAll { it.authorName == request.authorName && it.content == request.content && it.court == request.court }
        saveToPrefs(context)
    }

    fun getCount(context: Context): Int {
        return getAcceptedMatches(context).size
    }

    fun clearAll(context: Context) {
        acceptedList.clear()
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
}
