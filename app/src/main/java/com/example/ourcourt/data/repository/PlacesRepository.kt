package com.example.ourcourt.data.repository

import com.example.ourcourt.data.model.LatLng
import com.example.ourcourt.data.model.TennisCourtPlace

/**
 * Backwards compatibility alias repository delegating to [CourtRepository].
 */
typealias PlacesRepository = CourtRepository

class PlacesRepositoryImpl(
    private val localRepo: CourtRepository
) : CourtRepository by localRepo {

    constructor(context: android.content.Context) : this(LocalCourtRepositoryImpl(context))
}
