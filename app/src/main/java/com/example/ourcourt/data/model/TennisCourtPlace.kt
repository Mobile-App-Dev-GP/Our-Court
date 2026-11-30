package com.example.ourcourt.data.model

import com.example.ourcourt.R
import java.util.Locale

/**
 * In-memory domain model representing a Tennis Court place.
 * Powered by OpenStreetMap (OSM) data and local community check-ins.
 */
data class TennisCourtPlace(
    val courtId: String,
    val osmIds: List<String> = emptyList(),
    val name: String,
    val formattedAddress: String? = null,
    val shortFormattedAddress: String? = null,
    val location: LatLng? = null,
    val rating: Double? = null,
    val userRatingCount: Int? = null,
    val isOpen: Boolean? = null,
    val businessStatus: String? = null,
    val websiteUri: String? = null,
    val googleMapsUri: String? = null,
    val primaryType: String? = "Tennis court",
    val types: List<String> = emptyList(),
    val surface: String? = null,
    val hasLighting: Boolean? = null,
    val courtCount: Int = 1,
    val accessFee: String? = null,
    val openHours: String? = null,
    val weekdayText: List<String> = emptyList(),
    val distanceMiles: Double? = null,
    val fallbackDrawableRes: Int = R.drawable.ic_launcher_background
) {
    // Legacy getter for backwards compatibility with placeId references
    val placeId: String get() = courtId

    /**
     * Formatted distance string (e.g., "0.6 mi" or "N/A").
     */
    val formattedDistance: String
        get() = when {
            distanceMiles != null && distanceMiles >= 0 -> String.format(Locale.US, "%.1f mi", distanceMiles)
            else -> "N/A"
        }

    /**
     * Rating string representation (e.g., "4.8 (120)" or "Unrated").
     */
    val formattedRating: String
        get() = when {
            rating != null -> {
                val count = userRatingCount ?: 0
                String.format(Locale.US, "%.1f ★ (%d)", rating, count)
            }
            else -> "Unrated"
        }

    companion object {
        /**
         * Computes straight-line distance in miles between user LatLng and court LatLng using Haversine formula.
         */
        fun computeDistanceMiles(userLocation: LatLng, courtLocation: LatLng): Double {
            val earthRadiusMiles = 3958.8
            val dLat = Math.toRadians(courtLocation.latitude - userLocation.latitude)
            val dLon = Math.toRadians(courtLocation.longitude - userLocation.longitude)
            val a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0) +
                    Math.cos(Math.toRadians(userLocation.latitude)) * Math.cos(Math.toRadians(courtLocation.latitude)) *
                    Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0)
            val c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a))
            return earthRadiusMiles * c
        }
    }
}
