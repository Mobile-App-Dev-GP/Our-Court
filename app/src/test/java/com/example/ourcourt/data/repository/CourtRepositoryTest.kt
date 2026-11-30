package com.example.ourcourt.data.repository

import com.example.ourcourt.data.model.LatLng
import com.example.ourcourt.data.model.TennisCourtPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourtRepositoryTest {

    @Test
    fun testDistanceCalculation() {
        val dcPoint1 = LatLng(38.8951, -77.0364) // Washington Monument
        val dcPoint2 = LatLng(38.8895, -77.0502) // Lincoln Memorial

        val distanceMiles = TennisCourtPlace.computeDistanceMiles(dcPoint1, dcPoint2)
        assertTrue("Distance should be approximately 0.8 miles", distanceMiles in 0.7..1.1)
    }

    @Test
    fun testCourtPlaceFormatting() {
        val court = TennisCourtPlace(
            courtId = "dc_court_1",
            osmIds = listOf("way/12345"),
            name = "Dolores Park Courts",
            formattedAddress = "Washington, DC",
            location = LatLng(38.8951, -77.0364),
            courtCount = 6,
            surface = "Hard",
            hasLighting = true,
            distanceMiles = 0.5
        )

        assertEquals("dc_court_1", court.courtId)
        assertEquals("dc_court_1", court.placeId)
        assertEquals("0.5 mi", court.formattedDistance)
        assertEquals("Unrated", court.formattedRating)
        assertEquals("Dolores Park Courts", court.name)
    }
}
