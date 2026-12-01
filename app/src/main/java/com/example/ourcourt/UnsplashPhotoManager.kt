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
            val endpoints = listOf(
                "http://localhost:3001/api/courts/photos",
                "http://10.0.2.2:3001/api/courts/photos"
            )
            for (endpoint in endpoints) {
                try {
                    val url = URL(endpoint)
                    val connection = url.openConnection() as HttpURLConnection
                    connection.connectTimeout = 3000
                    connection.readTimeout = 3000
                    connection.requestMethod = "GET"

                    val responseCode = connection.responseCode
                    Log.d(TAG, "Unsplash API HTTP Status ($endpoint): $responseCode")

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
                        if (list.isNotEmpty()) {
                            cachedPhotos = list
                            isFetched = true
                            Log.d(TAG, "Parsed ${list.size} Unsplash photos successfully from $endpoint.")
                            break
                        }
                    }
                } catch (e: Exception) {
                    Log.d(TAG, "Attempt $endpoint failed: ${e.message}")
                }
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
