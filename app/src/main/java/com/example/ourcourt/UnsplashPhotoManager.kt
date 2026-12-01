package com.example.ourcourt

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

data class UnsplashPhoto(
    val id: String,
    val url: String,
    val photographerName: String,
    val photographerUrl: String,
    val unsplashUrl: String
)

object UnsplashPhotoManager {
    private const val TAG = "UnsplashPhotos"
    private var cachedPhotos: List<UnsplashPhoto> = emptyList()
    private var isFetched = false
    private val bitmapCache = ConcurrentHashMap<String, Bitmap>()

    suspend fun fetchPhotosIfNeeded() {
        if (isFetched && cachedPhotos.isNotEmpty()) return
        withContext(Dispatchers.IO) {
            try {
                val url = URL("http://localhost:3001/api/courts/photos")
                val connection = url.openConnection() as HttpURLConnection
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.requestMethod = "GET"

                val responseCode = connection.responseCode
                Log.d(TAG, "Unsplash API HTTP Status: $responseCode")

                if (responseCode == 200) {
                    val responseStr = connection.inputStream.bufferedReader().use { it.readText() }
                    val jsonObj = JSONObject(responseStr)
                    val jsonArray = jsonObj.optJSONArray("photos")
                    val list = mutableListOf<UnsplashPhoto>()
                    if (jsonArray != null) {
                        for (i in 0 until jsonArray.length()) {
                            val item = jsonArray.getJSONObject(i)
                            list.add(
                                UnsplashPhoto(
                                    id = item.getString("id"),
                                    url = item.getString("url"),
                                    photographerName = item.optString("photographerName", "Unsplash Photographer"),
                                    photographerUrl = item.optString("photographerUrl", "https://unsplash.com"),
                                    unsplashUrl = item.optString("unsplashUrl", "https://unsplash.com")
                                )
                            )
                        }
                    }
                    cachedPhotos = list
                    isFetched = true
                    Log.d(TAG, "Parsed ${list.size} Unsplash photos successfully.")
                } else {
                    Log.e(TAG, "Unsplash API request failed with HTTP status code: $responseCode")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching Unsplash photos: ${e.message}", e)
            }
        }
    }

    fun getPhotoForCourt(courtId: String): UnsplashPhoto? {
        if (cachedPhotos.isEmpty()) return null
        val index = Math.abs(courtId.hashCode()) % cachedPhotos.size
        return cachedPhotos[index]
    }

    suspend fun loadBitmap(urlString: String): Bitmap? {
        bitmapCache[urlString]?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                val url = URL(urlString)
                val connection = url.openConnection() as HttpURLConnection
                connection.doInput = true
                connection.connect()
                val inputStream = connection.inputStream
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    bitmapCache[urlString] = bitmap
                }
                bitmap
            } catch (e: Exception) {
                Log.e(TAG, "Image-loading failed for url: $urlString - ${e.message}", e)
                null
            }
        }
    }
}
