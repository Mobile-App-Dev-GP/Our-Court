package com.example.ourcourt

import android.annotation.SuppressLint
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class CourtReview(
    val reviewId: String,
    val courtId: String,
    val rating: Int,
    val reviewText: String,
    val timestamp: Long,
    val authorName: String = "Alex Rivera"
)

@SuppressLint("StaticFieldLeak")
object ReviewDataStore {
    private const val PREF_NAME = "court_reviews_prefs"
    private const val KEY_REVIEWS = "key_reviews_json"

    private var cachedContext: Context? = null
    private val reviewsMap = mutableMapOf<String, MutableList<CourtReview>>()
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
                                rating = obj.getInt("rating"),
                                reviewText = obj.getString("reviewText"),
                                timestamp = obj.getLong("timestamp"),
                                authorName = obj.optString("authorName", "Alex Rivera")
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

    fun addReview(courtId: String, rating: Int, reviewText: String, authorName: String = "Alex Rivera"): CourtReview {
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
