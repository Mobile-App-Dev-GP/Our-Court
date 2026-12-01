package com.example.ourcourt

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import org.json.JSONArray
import org.json.JSONObject

object CheckInDataStore {
    private const val TAG = "CheckInDataStore"
    private const val PREF_NAME = "check_ins_prefs"
    private const val KEY_CHECK_INS = "key_check_ins_json"
    private const val COLLECTION_NAME = "court_check_ins"

    private var cachedContext: Context? = null
    private var isLoaded = false
    private val cachedCheckIns = mutableListOf<CheckInItem>()
    private var firestoreListener: ListenerRegistration? = null

    fun init(context: Context) {
        cachedContext = context.applicationContext
        if (!isLoaded) {
            cachedCheckIns.clear()
            cachedCheckIns.addAll(getAllCheckIns(context))
            isLoaded = true
        }
    }

    fun observeCheckIns(
        context: Context,
        courtId: String,
        courtName: String = "",
        onUpdated: (List<CheckInItem>) -> Unit
    ) {
        init(context)
        firestoreListener?.remove()

        try {
            firestoreListener = FirebaseFirestore.getInstance()
                .collection(COLLECTION_NAME)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        Log.e(TAG, "Snapshot listener error: ${e.message}", e)
                        onUpdated(getCheckInsLocally(courtId, courtName))
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        val list = mutableListOf<CheckInItem>()
                        for (doc in snapshot.documents) {
                            val cId = doc.getString("courtId") ?: ""
                            val cName = doc.getString("courtName") ?: ""
                            if (cId == courtId || cName.equals(courtId, ignoreCase = true) || (courtName.isNotBlank() && (cId == courtName || cName.equals(courtName, ignoreCase = true)))) {
                                list.add(
                                    CheckInItem(
                                        checkInId = doc.id,
                                        userUid = doc.getString("userUid") ?: "",
                                        courtId = cId,
                                        courtName = cName,
                                        userName = doc.getString("userName") ?: "Player",
                                        userSkill = doc.getString("userSkill") ?: "UTR 5.0",
                                        avatarInitials = doc.getString("avatarInitials") ?: "TP",
                                        dateSelection = doc.getString("dateSelection") ?: "Today",
                                        timeOfDay = doc.getString("timeOfDay") ?: "05:00 PM",
                                        playReason = doc.getString("playReason") ?: "Casual Play",
                                        matchSimilar = doc.getBoolean("matchSimilar") ?: true,
                                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                                    )
                                )
                            }
                        }

                        // Update local cache for matching court
                        cachedCheckIns.removeAll { it.courtId == courtId || it.courtName.equals(courtId, ignoreCase = true) }
                        cachedCheckIns.addAll(list)
                        saveAllCheckIns(context, cachedCheckIns)

                        onUpdated(list.sortedByDescending { it.timestamp })
                    }
                }
        } catch (ex: Exception) {
            Log.e(TAG, "Observe error: ${ex.message}", ex)
            onUpdated(getCheckInsLocally(courtId, courtName))
        }
    }

    fun addOrUpdateCheckInInFirestore(
        context: Context,
        userUid: String,
        courtId: String,
        courtName: String,
        userName: String,
        userSkill: String,
        avatarInitials: String,
        dateSelection: String,
        timeOfDay: String,
        playReason: String,
        matchSimilar: Boolean,
        onComplete: (Boolean, String?) -> Unit
    ) {
        init(context)
        val sanitizedDate = dateSelection.replace("[^a-zA-Z0-9]".toRegex(), "_")
        val docId = "${userUid}_${courtId}_$sanitizedDate"

        val data = hashMapOf(
            "checkInId" to docId,
            "userUid" to userUid,
            "courtId" to courtId,
            "courtName" to courtName,
            "userName" to userName,
            "userSkill" to userSkill,
            "avatarInitials" to avatarInitials,
            "dateSelection" to dateSelection,
            "timeOfDay" to timeOfDay,
            "playReason" to playReason,
            "matchSimilar" to matchSimilar,
            "timestamp" to System.currentTimeMillis()
        )

        FirebaseFirestore.getInstance().collection(COLLECTION_NAME)
            .document(docId)
            .set(data)
            .addOnSuccessListener {
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to save check-in to Firestore: ${e.message}", e)
                onComplete(false, e.localizedMessage)
            }
    }

    fun cancelCheckInInFirestore(
        context: Context,
        checkInId: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        init(context)
        if (checkInId.isBlank()) {
            onComplete(false, "Invalid check-in ID")
            return
        }

        FirebaseFirestore.getInstance().collection(COLLECTION_NAME)
            .document(checkInId)
            .delete()
            .addOnSuccessListener {
                cachedCheckIns.removeAll { it.checkInId == checkInId }
                saveAllCheckIns(context, cachedCheckIns)
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to cancel check-in: ${e.message}", e)
                onComplete(false, e.localizedMessage)
            }
    }

    private fun getCheckInsLocally(courtId: String, courtName: String = ""): List<CheckInItem> {
        val ctx = cachedContext ?: return emptyList()
        val all = getAllCheckIns(ctx)
        return all.filter {
            it.courtId == courtId || it.courtName.equals(courtId, ignoreCase = true) ||
                    (courtName.isNotBlank() && (it.courtId == courtName || it.courtName.equals(courtName, ignoreCase = true)))
        }.sortedByDescending { it.timestamp }
    }

    fun getAllCheckIns(context: Context): MutableList<CheckInItem> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(KEY_CHECK_INS, null)
        val list = mutableListOf<CheckInItem>()
        if (jsonStr != null) {
            try {
                val jsonArray = JSONArray(jsonStr)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    list.add(
                        CheckInItem(
                            checkInId = obj.optString("checkInId", System.currentTimeMillis().toString()),
                            userUid = obj.optString("userUid", ""),
                            courtId = obj.getString("courtId"),
                            courtName = obj.getString("courtName"),
                            userName = obj.getString("userName"),
                            userSkill = obj.getString("userSkill"),
                            avatarInitials = obj.getString("avatarInitials"),
                            dateSelection = obj.getString("dateSelection"),
                            timeOfDay = obj.getString("timeOfDay"),
                            playReason = obj.getString("playReason"),
                            matchSimilar = obj.optBoolean("matchSimilar", true),
                            timestamp = obj.getLong("timestamp")
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return list
    }

    private fun saveAllCheckIns(context: Context, list: List<CheckInItem>) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonArray = JSONArray()
        for (item in list) {
            val obj = JSONObject().apply {
                put("checkInId", item.checkInId)
                put("userUid", item.userUid)
                put("courtId", item.courtId)
                put("courtName", item.courtName)
                put("userName", item.userName)
                put("userSkill", item.userSkill)
                put("avatarInitials", item.avatarInitials)
                put("dateSelection", item.dateSelection)
                put("timeOfDay", item.timeOfDay)
                put("playReason", item.playReason)
                put("matchSimilar", item.matchSimilar)
                put("timestamp", item.timestamp)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_CHECK_INS, jsonArray.toString()).apply()
    }

    fun clearAll(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    fun addOrUpdateCheckIn(
        context: Context,
        courtId: String,
        courtName: String,
        userName: String,
        userSkill: String,
        avatarInitials: String,
        dateSelection: String,
        timeOfDay: String,
        playReason: String,
        matchSimilar: Boolean
    ): CheckInItem {
        init(context)
        val list = getAllCheckIns(context).toMutableList()
        val existingIndex = list.indexOfFirst { (it.courtId == courtId || it.courtName.equals(courtName, ignoreCase = true)) && it.userName.equals(userName, ignoreCase = true) && it.dateSelection.equals(dateSelection, ignoreCase = true) }
        val checkIn = CheckInItem(
            checkInId = if (existingIndex >= 0) list[existingIndex].checkInId else System.currentTimeMillis().toString(),
            courtId = courtId,
            courtName = courtName,
            userName = userName,
            userSkill = userSkill,
            avatarInitials = avatarInitials,
            dateSelection = dateSelection,
            timeOfDay = timeOfDay,
            playReason = playReason,
            matchSimilar = matchSimilar,
            timestamp = System.currentTimeMillis()
        )
        if (existingIndex >= 0) {
            list[existingIndex] = checkIn
        } else {
            list.add(0, checkIn)
        }
        saveAllCheckIns(context, list)
        return checkIn
    }
}
