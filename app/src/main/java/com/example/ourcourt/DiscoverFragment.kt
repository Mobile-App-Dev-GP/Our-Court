package com.example.ourcourt

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ourcourt.data.model.LatLng
import com.example.ourcourt.data.model.TennisCourtPlace
import com.example.ourcourt.data.repository.CourtRepository
import com.example.ourcourt.data.repository.LocalCourtRepositoryImpl
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import java.util.Locale

class DiscoverFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var mapView: MapView
    private lateinit var tvCourtsSub: TextView
    private lateinit var tvLocationLabel: TextView
    private lateinit var layoutLocation: View
    private lateinit var layoutEmptyState: View
    private lateinit var etSearch: MaterialAutoCompleteTextView
    private lateinit var btnMapToggle: MaterialButton

    private lateinit var courtRepository: CourtRepository
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var allCourtsList = mutableListOf<TennisCourtPlace>()
    private var courtList = mutableListOf<TennisCourtPlace>()
    private lateinit var adapter: CourtAdapter

    private var filterCriteria = FilterCriteria()

    private var mapLibreMap: MapLibreMap? = null
    private var isMapViewActive = false

    // Default Washington, DC location
    private var currentLocation: LatLng = LatLng(38.9072, -77.0369)

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchDeviceLocationAndCourts()
        } else {
            updateLocationHeader("Washington, DC")
            loadNearbyCourts(currentLocation)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapLibre.getInstance(requireContext().applicationContext)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_discover, container, false)
        recyclerView = view.findViewById(R.id.recycler_courts)
        mapView = view.findViewById(R.id.map_view)
        tvCourtsSub = view.findViewById(R.id.tv_courts_sub)
        tvLocationLabel = view.findViewById(R.id.tv_location_label)
        layoutLocation = view.findViewById(R.id.layout_location)
        layoutEmptyState = view.findViewById(R.id.layout_empty_state)
        etSearch = view.findViewById(R.id.et_search)
        btnMapToggle = view.findViewById(R.id.btn_map_toggle)

        courtRepository = LocalCourtRepositoryImpl(requireContext())
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        var lastClickTime = 0L
        adapter = CourtAdapter(courtList) { selectedCourt ->
            val now = System.currentTimeMillis()
            if (now - lastClickTime > 600L) {
                lastClickTime = now
                val detailsFragment = CourtDetailsFragment.newInstance(selectedCourt)
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, detailsFragment)
                    .addToBackStack("CourtDetails")
                    .commit()
            }
        }

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        // Setup MapLibre Lifecycle
        mapView.onCreate(savedInstanceState)
        setupMapLibre()

        // Toggle List / Map View
        btnMapToggle.setOnClickListener {
            isMapViewActive = !isMapViewActive
            if (isMapViewActive) {
                btnMapToggle.text = "List View"
                recyclerView.visibility = View.GONE
                mapView.visibility = View.VISIBLE
                updateMapMarkers()
            } else {
                btnMapToggle.text = "Map View"
                mapView.visibility = View.GONE
                updateState()
            }
        }

        // Setup US Location Suggestions Dropdown
        val autocompleteAdapter = ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            mutableListOf()
        )
        etSearch.setAdapter(autocompleteAdapter)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val input = s?.toString()?.trim() ?: ""
                if (input.length >= 2) {
                    fetchLocalSuggestions(input, autocompleteAdapter)
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        etSearch.setOnItemClickListener { _, _, position, _ ->
            val selectedSuggestion = autocompleteAdapter.getItem(position) ?: return@setOnItemClickListener
            performLocationSearch(selectedSuggestion)
            hideKeyboard(etSearch)
        }

        // Reset to Current Location
        layoutLocation.setOnClickListener {
            clearSavedSearchLocation()
            etSearch.setText("")
            Toast.makeText(requireContext(), "Reverting to current location", Toast.LENGTH_SHORT).show()
            checkLocationPermissionAndFetch()
        }

        // Search Action Listener
        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                val query = etSearch.text.toString().trim()
                if (query.isNotBlank()) {
                    performLocationSearch(query)
                } else {
                    clearSavedSearchLocation()
                    checkLocationPermissionAndFetch()
                }
                hideKeyboard(etSearch)
                true
            } else {
                false
            }
        }

        // Setup Filter Bottom Sheet Listener
        val btnFilter = view.findViewById<View>(R.id.btn_filter)
        btnFilter.setOnClickListener {
            val sheet = FilterBottomSheetDialogFragment().apply {
                currentCriteria = this@DiscoverFragment.filterCriteria
                onFilterChangedListener = { newCriteria ->
                    this@DiscoverFragment.filterCriteria = newCriteria
                    applyLiveFiltering()
                }
            }
            sheet.show(parentFragmentManager, "FilterBottomSheet")
        }

        parentFragmentManager.setFragmentResultListener("filter_result", viewLifecycleOwner) { _, bundle ->
            val active = bundle.getBoolean("is_filters_active", false)
            val maxDist = bundle.getDouble("max_distance", 25.0).toInt()
            val minRating = bundle.getInt("min_rating", 1)
            val openNow = bundle.getBoolean("open_now", false)
            val access = bundle.getStringArrayList("access_types") ?: arrayListOf()

            filterCriteria = FilterCriteria(
                maxDistanceMiles = maxDist,
                minRatingStars = minRating,
                isOpenNowChecked = openNow,
                isFiltersActive = active,
                accessTypes = access
            )
            applyLiveFiltering()
        }

        updateState()

        val savedSearch = getSavedSearchLocation()
        if (savedSearch != null) {
            etSearch.setText(savedSearch.query)
            updateLocationHeader(savedSearch.cityLabel)
            currentLocation = savedSearch.latLng
            loadNearbyCourts(savedSearch.latLng)
        } else {
            checkLocationPermissionAndFetch()
        }

        return view
    }

    private fun applyLiveFiltering() {
        if (!filterCriteria.isFiltersActive) {
            courtList.clear()
            courtList.addAll(allCourtsList)
        } else {
            val filtered = allCourtsList.filter { court ->
                val distMatch = court.distanceMiles == null || court.distanceMiles <= filterCriteria.maxDistanceMiles
                val avgRating = ReviewDataStore.getAverageRating(court.courtId) ?: court.rating
                val ratingMatch = filterCriteria.minRatingStars <= 1 || (avgRating != null && avgRating >= filterCriteria.minRatingStars)
                val openMatch = !filterCriteria.isOpenNowChecked || court.isOpen == true || court.businessStatus == "OPERATIONAL"

                val accessMatch = if (filterCriteria.accessTypes.isEmpty()) {
                    true
                } else {
                    filterCriteria.accessTypes.all { filterOption ->
                        when (filterOption) {
                            "Public courts" -> court.accessFee == null || court.accessFee == "no" || court.accessFee == "free" || court.formattedAddress?.contains("Public", ignoreCase = true) == true
                            "Lights available" -> court.hasLighting == true
                            "Hard / Asphalt" -> court.surface?.contains("Hard", ignoreCase = true) == true || court.surface?.contains("Asphalt", ignoreCase = true) == true || court.primaryType?.contains("Hard", ignoreCase = true) == true || court.primaryType?.contains("Asphalt", ignoreCase = true) == true
                            "Concrete" -> court.surface?.contains("Concrete", ignoreCase = true) == true || court.primaryType?.contains("Concrete", ignoreCase = true) == true
                            "Clay" -> court.surface?.contains("Clay", ignoreCase = true) == true || court.primaryType?.contains("Clay", ignoreCase = true) == true
                            "Grass" -> court.surface?.contains("Grass", ignoreCase = true) == true || court.primaryType?.contains("Grass", ignoreCase = true) == true
                            else -> true
                        }
                    }
                }

                distMatch && ratingMatch && openMatch && accessMatch
            }

            courtList.clear()
            courtList.addAll(filtered)
        }

        adapter.notifyDataSetChanged()
        updateState()
        updateMapMarkers()
    }

    private fun setupMapLibre() {
        mapView.getMapAsync { map ->
            mapLibreMap = map
            map.setStyle("https://tiles.openfreemap.org/styles/liberty") {
                updateMapMarkers()
            }
            map.setOnMarkerClickListener { marker ->
                val court = courtList.find { it.name == marker.title }
                if (court != null) {
                    val detailsFragment = CourtDetailsFragment.newInstance(court)
                    parentFragmentManager.beginTransaction()
                        .replace(R.id.fragment_container, detailsFragment)
                        .addToBackStack("CourtDetails")
                        .commit()
                }
                true
            }
        }
    }

    private fun updateMapMarkers() {
        val map = mapLibreMap ?: return
        map.clear()

        if (courtList.isNotEmpty()) {
            for (court in courtList) {
                val courtLoc = court.location ?: continue
                map.addMarker(
                    MarkerOptions()
                        .position(org.maplibre.android.geometry.LatLng(courtLoc.latitude, courtLoc.longitude))
                        .title(court.name)
                        .snippet(court.formattedDistance)
                )
            }
            val firstLoc = courtList[0].location ?: currentLocation
            map.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    org.maplibre.android.geometry.LatLng(firstLoc.latitude, firstLoc.longitude),
                    12.0
                )
            )
        }
    }

    private fun fetchLocalSuggestions(query: String, adapter: ArrayAdapter<String>) {
        val filtered = allCourtsList.filter {
            it.name.contains(query, ignoreCase = true) || (it.formattedAddress?.contains(query, ignoreCase = true) == true)
        }.map { it.name }.distinct().take(5)

        adapter.clear()
        adapter.addAll(filtered)
        adapter.notifyDataSetChanged()
    }

    private fun performLocationSearch(query: String) {
        val filtered = allCourtsList.filter {
            it.name.contains(query, ignoreCase = true) || (it.formattedAddress?.contains(query, ignoreCase = true) == true)
        }

        if (filtered.isNotEmpty()) {
            courtList.clear()
            courtList.addAll(filtered)
            adapter.notifyDataSetChanged()
            updateState()
            updateMapMarkers()

            val firstMatch = filtered[0]
            if (firstMatch.location != null) {
                saveSearchedLocation(query, firstMatch.name, firstMatch.location)
                updateLocationHeader(firstMatch.name)
            }
            Toast.makeText(requireContext(), "Showing ${filtered.size} courts matching '$query'", Toast.LENGTH_SHORT).show()
        } else {
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val geocoder = Geocoder(requireContext(), Locale.US)
                    val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
                            geocoder.getFromLocationName(query, 1) { addrs ->
                                if (continuation.isActive) {
                                    continuation.resumeWith(Result.success(addrs))
                                }
                            }
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        geocoder.getFromLocationName(query, 1)
                    }

                    if (!addresses.isNullOrEmpty()) {
                        val match = addresses[0]
                        val searchLatLng = LatLng(match.latitude, match.longitude)
                        val cityLabel = match.locality ?: match.subAdminArea ?: match.adminArea ?: query

                        saveSearchedLocation(query, cityLabel, searchLatLng)

                        withContext(Dispatchers.Main) {
                            currentLocation = searchLatLng
                            updateLocationHeader(cityLabel)
                            loadNearbyCourts(searchLatLng)
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(requireContext(), "No courts found for '$query'", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(requireContext(), "No courts found for '$query'", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private data class SavedSearch(val query: String, val cityLabel: String, val latLng: LatLng)

    private fun saveSearchedLocation(query: String, cityLabel: String, latLng: LatLng) {
        val prefs = requireContext().getSharedPreferences("search_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("key_query", query)
            .putString("key_city_label", cityLabel)
            .putFloat("key_lat", latLng.latitude.toFloat())
            .putFloat("key_lng", latLng.longitude.toFloat())
            .apply()
    }

    private fun getSavedSearchLocation(): SavedSearch? {
        val prefs = requireContext().getSharedPreferences("search_prefs", Context.MODE_PRIVATE)
        val query = prefs.getString("key_query", null) ?: return null
        val cityLabel = prefs.getString("key_city_label", query) ?: query
        val lat = prefs.getFloat("key_lat", 0f).toDouble()
        val lng = prefs.getFloat("key_lng", 0f).toDouble()
        return SavedSearch(query, cityLabel, LatLng(lat, lng))
    }

    private fun clearSavedSearchLocation() {
        val prefs = requireContext().getSharedPreferences("search_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    private fun hideKeyboard(view: View) {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private fun checkLocationPermissionAndFetch() {
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineLocationGranted || coarseLocationGranted) {
            fetchDeviceLocationAndCourts()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun fetchDeviceLocationAndCourts() {
        val dcCenter = LatLng(38.9072, -77.0369)

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED && ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            currentLocation = dcCenter
            updateLocationHeader("Washington, DC")
            loadNearbyCourts(currentLocation)
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val gpsLoc = LatLng(location.latitude, location.longitude)
                val distFromDC = TennisCourtPlace.computeDistanceMiles(gpsLoc, dcCenter)
                // Use actual GPS if within 100 miles of DC; otherwise fallback to DC center so local distances are accurate
                currentLocation = if (distFromDC <= 100.0) gpsLoc else dcCenter
                resolveCityName(currentLocation)
            } else {
                currentLocation = dcCenter
                updateLocationHeader("Washington, DC")
            }
            loadNearbyCourts(currentLocation)
        }.addOnFailureListener {
            currentLocation = dcCenter
            updateLocationHeader("Washington, DC")
            loadNearbyCourts(currentLocation)
        }
    }

    private fun resolveCityName(latLng: LatLng) {
        if (Math.abs(latLng.latitude - 37.3861) < 0.5 && Math.abs(latLng.longitude - (-122.0839)) < 0.5) {
            updateLocationHeader("Washington, DC")
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(requireContext(), Locale.getDefault())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1) { addresses ->
                        val city = addresses.firstOrNull()?.locality
                            ?: addresses.firstOrNull()?.subAdminArea
                            ?: addresses.firstOrNull()?.adminArea
                            ?: "Washington, DC"
                        lifecycleScope.launch(Dispatchers.Main) {
                            updateLocationHeader(city)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
                    val city = addresses?.firstOrNull()?.locality
                        ?: addresses?.firstOrNull()?.subAdminArea
                        ?: addresses?.firstOrNull()?.adminArea
                        ?: "Washington, DC"
                    withContext(Dispatchers.Main) {
                        updateLocationHeader(city)
                    }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    updateLocationHeader("Washington, DC")
                }
            }
        }
    }

    private fun updateLocationHeader(cityName: String) {
        tvLocationLabel.text = cityName
    }

    private fun loadNearbyCourts(location: LatLng) {
        lifecycleScope.launch {
            val result = courtRepository.getNearbyTennisCourts(location)
            result.onSuccess { courts ->
                allCourtsList.clear()
                allCourtsList.addAll(courts)
                applyLiveFiltering()
            }.onFailure {
                updateState()
            }
        }
    }

    private fun updateState() {
        val count = courtList.size
        tvCourtsSub.text = "$count courts · Sorted by distance"
        if (courtList.isEmpty()) {
            if (!isMapViewActive) recyclerView.visibility = View.GONE
            layoutEmptyState.visibility = View.VISIBLE
        } else {
            if (!isMapViewActive) recyclerView.visibility = View.VISIBLE
            layoutEmptyState.visibility = View.GONE
        }
    }

    override fun onStart() {
        super.onStart()
        mapView.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        adapter.notifyDataSetChanged()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onStop() {
        super.onStop()
        mapView.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mapView.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView.onSaveInstanceState(outState)
    }
}

class CourtAdapter(
    private val courts: List<TennisCourtPlace>,
    private val onCourtClick: (TennisCourtPlace) -> Unit
) : RecyclerView.Adapter<CourtAdapter.CourtViewHolder>() {

    class CourtViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tv_court_name)
        val tvRating: TextView = itemView.findViewById(R.id.tv_rating)
        val tvDetails: TextView = itemView.findViewById(R.id.tv_court_details)
        val tvSurface: TextView = itemView.findViewById(R.id.tv_surface_tag)
        val tvOpenStatus: TextView = itemView.findViewById(R.id.tv_open_status)
        val ivThumb: ImageView = itemView.findViewById(R.id.iv_court_thumb)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CourtViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_court_card, parent, false)
        return CourtViewHolder(view)
    }

    override fun onBindViewHolder(holder: CourtViewHolder, position: Int) {
        val court = courts[position]
        holder.tvName.text = court.name

        val reviewCount = ReviewDataStore.getReviewCount(court.courtId)
        val avgRating = ReviewDataStore.getAverageRating(court.courtId)
        val ratingText = if (avgRating != null && reviewCount > 0) {
            String.format(Locale.US, "★ %.1f (%d)", avgRating, reviewCount)
        } else {
            "★ Unrated"
        }
        holder.tvRating.text = ratingText

        val addressOrDetails = court.shortFormattedAddress ?: court.formattedAddress ?: "Tennis Court"
        holder.tvDetails.text = "${court.formattedDistance} · $addressOrDetails"

        val surfaceText = court.surface ?: court.primaryType ?: "Tennis Court"
        holder.tvSurface.text = surfaceText

        val openText = when (court.isOpen) {
            true -> "Open"
            false -> "Closed"
            null -> court.businessStatus ?: "Available"
        }
        holder.tvOpenStatus.text = openText
        holder.ivThumb.setImageResource(court.fallbackDrawableRes)

        holder.itemView.setOnClickListener {
            onCourtClick(court)
        }
    }

    override fun getItemCount(): Int = courts.size
}
