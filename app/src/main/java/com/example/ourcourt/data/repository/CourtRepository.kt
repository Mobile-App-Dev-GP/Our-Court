package com.example.ourcourt.data.repository

import android.content.Context
import com.example.ourcourt.R
import com.example.ourcourt.data.model.LatLng
import com.example.ourcourt.data.model.TennisCourtPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

interface CourtRepository {
    suspend fun getNearbyTennisCourts(
        userLocation: LatLng,
        radiusMeters: Double = 50000.0
    ): Result<List<TennisCourtPlace>>

    suspend fun getCourtById(courtId: String): TennisCourtPlace?
}

class LocalCourtRepositoryImpl(
    private val context: Context
) : CourtRepository {

    private var cachedCourts: List<TennisCourtPlace>? = null

    override suspend fun getNearbyTennisCourts(
        userLocation: LatLng,
        radiusMeters: Double
    ): Result<List<TennisCourtPlace>> = withContext(Dispatchers.IO) {
        try {
            val allCourts = loadCourtsFromAssets()
            val courtsWithDistance = allCourts.map { court ->
                val dist = if (court.location != null) {
                    TennisCourtPlace.computeDistanceMiles(userLocation, court.location)
                } else null
                court.copy(distanceMiles = dist)
            }.sortedBy { it.distanceMiles ?: Double.MAX_VALUE }

            Result.success(courtsWithDistance)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCourtById(courtId: String): TennisCourtPlace? = withContext(Dispatchers.IO) {
        loadCourtsFromAssets().find { it.courtId == courtId || it.placeId == courtId }
    }

    private fun loadCourtsFromAssets(): List<TennisCourtPlace> {
        cachedCourts?.let { return it }

        val list = mutableListOf<TennisCourtPlace>()
        try {
            val jsonString = context.assets.open("dc_tennis_courts.json").bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(jsonString)

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)

                val cId = obj.getString("courtId")
                val name = obj.getString("name")
                val address = obj.optString("formattedAddress", "Washington, DC")
                val lat = obj.getDouble("latitude")
                val lon = obj.getDouble("longitude")
                val courtCount = obj.optInt("courtCount", 1)
                val surfaceRaw = if (obj.isNull("surface")) null else obj.optString("surface")
                val hasLightingRaw = if (obj.isNull("hasLighting")) null else obj.optBoolean("hasLighting")
                val accessFeeRaw = if (obj.isNull("accessFee")) null else obj.optString("accessFee")
                val openHoursRaw = if (obj.isNull("openingHours")) null else obj.optString("openingHours")

                val osmIdsList = mutableListOf<String>()
                if (obj.has("osmIds")) {
                    val arr = obj.getJSONArray("osmIds")
                    for (j in 0 until arr.length()) {
                        osmIdsList.add(arr.getString(j))
                    }
                }

                val surfaceFormatted = surfaceRaw?.replace("_", " ")?.replaceFirstChar { it.uppercase() } ?: "Tennis court"

                val court = TennisCourtPlace(
                    courtId = cId,
                    osmIds = osmIdsList,
                    name = name,
                    formattedAddress = address,
                    shortFormattedAddress = address,
                    location = LatLng(lat, lon),
                    rating = null,
                    userRatingCount = null,
                    isOpen = null,
                    businessStatus = "OPERATIONAL",
                    primaryType = surfaceFormatted,
                    surface = surfaceFormatted,
                    hasLighting = hasLightingRaw,
                    courtCount = courtCount,
                    accessFee = accessFeeRaw,
                    openHours = openHoursRaw,
                    fallbackDrawableRes = R.drawable.ic_launcher_background
                )
                list.add(court)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        cachedCourts = list
        return list
    }
}
