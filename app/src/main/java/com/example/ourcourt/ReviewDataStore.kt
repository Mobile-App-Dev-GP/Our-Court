package com.example.ourcourt

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import org.json.JSONArray
import org.json.JSONObject

data class CourtReview(
    val reviewId: String = "",
    val courtId: String,
    val userUid: String = "",
    val rating: Int,
    val reviewText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val authorName: String = "Tennis Player"
)

@SuppressLint("StaticFieldLeak")
object ReviewDataStore {
    private const val TAG = "ReviewDataStore"
    private const val PREF_NAME = "court_reviews_prefs"
    private const val KEY_REVIEWS = "key_reviews_json"
    private const val COLLECTION_NAME = "court_reviews"

    private var cachedContext: Context? = null
    private val reviewsMap = mutableMapOf<String, MutableList<CourtReview>>()
    private var isLoaded = false
    private var firestoreListener: ListenerRegistration? = null

    fun init(context: Context) {
        cachedContext = context.applicationContext
        if (!isLoaded) {
            loadFromPrefs(context)
            isLoaded = true
        }
    }

    fun observeReviews(
        context: Context,
        courtId: String,
        onUpdated: (List<CourtReview>) -> Unit
    ) {
        init(context)
        firestoreListener?.remove()

        try {
            firestoreListener = FirebaseFirestore.getInstance()
                .collection(COLLECTION_NAME)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        Log.e(TAG, "Snapshot listener error: ${e.message}", e)
                        onUpdated(getReviews(courtId))
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        val list = mutableListOf<CourtReview>()
                        for (doc in snapshot.documents) {
                            val cId = doc.getString("courtId") ?: ""
                            if (cId == courtId || cId.isBlank()) {
                                list.add(
                                    CourtReview(
                                        reviewId = doc.id,
                                        courtId = if (cId.isBlank()) courtId else cId,
                                        userUid = doc.getString("userUid") ?: "",
                                        rating = (doc.getLong("rating") ?: 5L).toInt(),
                                        reviewText = doc.getString("reviewText") ?: "",
                                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                                        authorName = doc.getString("authorName") ?: "Tennis Player"
                                    )
                                )
                            }
                        }

                        reviewsMap[courtId] = list
                        saveToPrefs()
                        onUpdated(list.sortedByDescending { it.timestamp })
                    }
                }
        } catch (ex: Exception) {
            Log.e(TAG, "Observe error: ${ex.message}", ex)
            onUpdated(getReviews(courtId))
        }
    }

    fun addReviewToFirestore(
        context: Context,
        courtId: String,
        userUid: String,
        rating: Int,
        reviewText: String,
        authorName: String = "Tennis Player",
        onComplete: (Boolean, String?) -> Unit
    ) {
        init(context)
        val data = hashMapOf(
            "courtId" to courtId,
            "userUid" to userUid,
            "rating" to rating,
            "reviewText" to reviewText,
            "authorName" to authorName,
            "timestamp" to System.currentTimeMillis()
        )

        FirebaseFirestore.getInstance().collection(COLLECTION_NAME)
            .add(data)
            .addOnSuccessListener { docRef ->
                val review = CourtReview(
                    reviewId = docRef.id,
                    courtId = courtId,
                    userUid = userUid,
                    rating = rating,
                    reviewText = reviewText,
                    timestamp = System.currentTimeMillis(),
                    authorName = authorName
                )
                val list = reviewsMap.getOrPut(courtId) { mutableListOf() }
                list.add(0, review)
                saveToPrefs()
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to save review to Firestore: ${e.message}", e)
                onComplete(false, e.localizedMessage)
            }
    }

    private fun loadFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(KEY_REVIEWS, null)
        reviewsMap.clear()
        if (jsonStr != null) {
            try {
                val jsonObject = JSONObject(jsonStr)
                val keys = jsonObject.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val jsonArray = jsonObject.getJSONArray(key)
                    val list = mutableListOf<CourtReview>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        list.add(
                            CourtReview(
                                reviewId = obj.optString("reviewId", System.currentTimeMillis().toString()),
                                courtId = obj.getString("courtId"),
                                userUid = obj.optString("userUid", ""),
                                rating = obj.getInt("rating"),
                                reviewText = obj.getString("reviewText"),
                                timestamp = obj.getLong("timestamp"),
                                authorName = obj.optString("authorName", "Tennis Player")
                            )
                        )
                    }
                    reviewsMap[key] = list
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveToPrefs() {
        val ctx = cachedContext ?: return
        val prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonObject = JSONObject()
        for ((courtId, list) in reviewsMap) {
            val jsonArray = JSONArray()
            for (item in list) {
                val obj = JSONObject().apply {
                    put("reviewId", item.reviewId)
                    put("courtId", item.courtId)
                    put("userUid", item.userUid)
                    put("rating", item.rating)
                    put("reviewText", item.reviewText)
                    put("timestamp", item.timestamp)
                    put("authorName", item.authorName)
                }
                jsonArray.put(obj)
            }
            jsonObject.put(courtId, jsonArray)
        }
        prefs.edit().putString(KEY_REVIEWS, jsonObject.toString()).apply()
    }

    fun getReviews(courtId: String): List<CourtReview> {
        cachedContext?.let { if (!isLoaded) { loadFromPrefs(it); isLoaded = true } }
        return reviewsMap[courtId] ?: emptyList()
    }

    fun addReview(courtId: String, rating: Int, reviewText: String, authorName: String = "Tennis Player"): CourtReview {
        cachedContext?.let { init(it) }
        val review = CourtReview(
            reviewId = System.currentTimeMillis().toString(),
            courtId = courtId,
            rating = rating,
            reviewText = reviewText,
            timestamp = System.currentTimeMillis(),
            authorName = authorName
        )
        val list = reviewsMap.getOrPut(courtId) { mutableListOf() }
        list.add(0, review)
        saveToPrefs()
        return review
    }
    fun getAverageRating(courtId: String): Double? {
        val list = getReviews(courtId)
        if (list.isEmpty()) return null
        return list.sumOf { it.rating.toDouble() } / list.size
    }

    fun getReviewCount(courtId: String): Int {
        return getReviews(courtId).size
    }

    fun clearAll() {
        reviewsMap.clear()
        cachedContext?.let { ctx ->
            val prefs = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
        }
    }
}
