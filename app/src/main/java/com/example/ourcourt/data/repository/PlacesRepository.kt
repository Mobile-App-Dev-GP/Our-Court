package com.example.ourcourt.data.repository

import android.content.Context
import com.example.ourcourt.BuildConfig
import com.example.ourcourt.R
import com.example.ourcourt.data.model.TennisCourtPlace
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.CircularBounds
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.android.libraries.places.api.net.SearchNearbyRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Repository interface for fetching tennis court places near a target location.
 */
interface PlacesRepository {
    suspend fun getNearbyTennisCourts(
        userLocation: LatLng,
        radiusMeters: Double = 5000.0
    ): Result<List<TennisCourtPlace>>
}

/**
 * Production implementation of [PlacesRepository] using Google Places Android SDK (New).
 */
class PlacesRepositoryImpl(
    private val context: Context,
    private val placesClient: PlacesClient = createPlacesClient(context)
) : PlacesRepository {

    companion object {
        val DEMO_SAFE_PLACE_FIELDS: List<Place.Field> = listOf(
            Place.Field.ID,
            Place.Field.NAME,
            Place.Field.ADDRESS,
            Place.Field.LAT_LNG,
            Place.Field.RATING,
            Place.Field.USER_RATINGS_TOTAL,
            Place.Field.BUSINESS_STATUS,
            Place.Field.WEBSITE_URI
        )

        private fun createPlacesClient(context: Context): PlacesClient {
            val apiKey = getApiKey()
            if (!Places.isInitialized() && apiKey.isNotBlank() && apiKey != "YOUR_DEMO_KEY") {
                Places.initializeWithNewPlacesApiEnabled(context.applicationContext, apiKey)
            }
            return Places.createClient(context.applicationContext)
        }

        private fun getApiKey(): String {
            return try {
                BuildConfig.PLACES_API_KEY
            } catch (_: Throwable) {
                "YOUR_DEMO_KEY"
            }
        }
    }

    override suspend fun getNearbyTennisCourts(
        userLocation: LatLng,
        radiusMeters: Double
    ): Result<List<TennisCourtPlace>> = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isBlank() || apiKey == "YOUR_DEMO_KEY" || !Places.isInitialized()) {
            return@withContext Result.success(getDemoTennisCourts(userLocation))
        }

        try {
            val circularBounds = CircularBounds.newInstance(userLocation, radiusMeters)
            val searchNearbyRequest = SearchNearbyRequest.builder(
                circularBounds,
                DEMO_SAFE_PLACE_FIELDS
            )
                .setIncludedTypes(listOf("tennis_court"))
                .setMaxResultCount(20)
                .build()

            val response = suspendCancellableCoroutine { continuation ->
                val task = placesClient.searchNearby(searchNearbyRequest)
                task.addOnSuccessListener { response ->
                    if (continuation.isActive) {
                        continuation.resume(response)
                    }
                }.addOnFailureListener { exception ->
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.failure(exception))
                    }
                }
            }

            val tennisCourts = response.places.map { place ->
                mapPlaceToDomain(place, userLocation)
            }.sortedBy { it.distanceMiles ?: Double.MAX_VALUE }

            Result.success(tennisCourts)
        } catch (_: Exception) {
            Result.success(getDemoTennisCourts(userLocation))
        }
    }

    private fun mapPlaceToDomain(place: Place, userLocation: LatLng): TennisCourtPlace {
        val courtLatLng = place.latLng ?: userLocation
        val distance = TennisCourtPlace.computeDistanceMiles(userLocation, courtLatLng)

        return TennisCourtPlace(
            placeId = place.id ?: "",
            name = place.name ?: "Tennis Court",
            formattedAddress = place.address,
            shortFormattedAddress = place.address,
            location = courtLatLng,
            rating = place.rating,
            userRatingCount = place.userRatingsTotal,
            isOpen = true,
            businessStatus = place.businessStatus?.name,
            websiteUri = place.websiteUri?.toString(),
            primaryType = "tennis_court",
            types = listOf("tennis_court"),
            weekdayText = emptyList(),
            distanceMiles = distance,
            fallbackDrawableRes = R.drawable.ic_launcher_background
        )
    }

    private fun getDemoTennisCourts(userLocation: LatLng): List<TennisCourtPlace> {
        val sampleCourts = listOf(
            TennisCourtPlace(
                placeId = "ChIJ9wxghGyHhYARdbpyIzn3kIQ",
                name = "Golden Gate Park Tennis Center",
                formattedAddress = "50 Bowling Green Dr, San Francisco, CA 94117",
                shortFormattedAddress = "50 Bowling Green Dr, SF",
                location = LatLng(37.7705, -122.4589),
                rating = 4.8,
                userRatingCount = 320,
                isOpen = true,
                businessStatus = "OPERATIONAL",
                primaryType = "tennis_court",
                distanceMiles = TennisCourtPlace.computeDistanceMiles(userLocation, LatLng(37.7705, -122.4589))
            ),
            TennisCourtPlace(
                placeId = "ChIJ_c7oyBl-j4ARczOfJmf4QzU",
                name = "Dolores Park Tennis Courts",
                formattedAddress = "3753 18th St, San Francisco, CA 94114",
                shortFormattedAddress = "Dolores Park, SF",
                location = LatLng(37.7597, -122.4270),
                rating = 4.6,
                userRatingCount = 210,
                isOpen = true,
                businessStatus = "OPERATIONAL",
                primaryType = "tennis_court",
                distanceMiles = TennisCourtPlace.computeDistanceMiles(userLocation, LatLng(37.7597, -122.4270))
            ),
            TennisCourtPlace(
                placeId = "ChIJ6_7pPuaAhYARy7CEHIdGrX0",
                name = "Alice Marble Tennis Courts",
                formattedAddress = "1200 Greenwich St, San Francisco, CA 94109",
                shortFormattedAddress = "Greenwich St, SF",
                location = LatLng(37.8015, -122.4186),
                rating = 4.9,
                userRatingCount = 190,
                isOpen = true,
                businessStatus = "OPERATIONAL",
                primaryType = "tennis_court",
                distanceMiles = TennisCourtPlace.computeDistanceMiles(userLocation, LatLng(37.8015, -122.4186))
            )
        )
        return sampleCourts.sortedBy { it.distanceMiles ?: Double.MAX_VALUE }
    }
}
