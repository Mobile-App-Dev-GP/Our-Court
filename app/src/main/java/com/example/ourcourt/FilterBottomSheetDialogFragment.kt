package com.example.ourcourt

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip

data class FilterCriteria(
    val maxDistanceMiles: Int = 25,
    val minRatingStars: Int = 0,
    val isFreeChecked: Boolean = false,
    val isPaidChecked: Boolean = false,
    val isMembershipChecked: Boolean = false,
    val isOpenNowChecked: Boolean = false,
    val isFiltersActive: Boolean = false,
    val accessTypes: List<String> = emptyList()
)

class FilterBottomSheetDialogFragment : BottomSheetDialogFragment() {

    var currentCriteria = FilterCriteria()
    var onFilterChangedListener: ((FilterCriteria) -> Unit)? = null

    var distanceMiles: Double
        get() = currentCriteria.maxDistanceMiles.toDouble()
        set(value) {
            currentCriteria = currentCriteria.copy(maxDistanceMiles = value.toInt())
        }

    var selectedRating: Int
        get() = currentCriteria.minRatingStars
        set(value) {
            currentCriteria = currentCriteria.copy(minRatingStars = value)
        }

    var onFilterAppliedListener: ((maxDistanceMiles: Int, minRatingStars: Int) -> Unit)? = null

    private lateinit var starButtons: List<Button>
    private lateinit var tvRatingValue: TextView
    private lateinit var btnApplyFilters: MaterialButton
    private lateinit var seekBarDistance: SeekBar
    private lateinit var tvDistanceValue: TextView

    private lateinit var chipPublic: Chip
    private lateinit var chipLights: Chip
    private lateinit var chipSurfaceHard: Chip
    private lateinit var chipSurfaceConcrete: Chip
    private lateinit var chipSurfaceClay: Chip
    private lateinit var chipSurfaceGrass: Chip
    private lateinit var switchOpenNow: SwitchCompat

    private var isInitializing = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            val dist = it.getDouble("max_distance", 25.0).toInt()
            val rating = it.getInt("min_rating", 0)
            val openNow = it.getBoolean("open_now", false)
            val active = it.getBoolean("is_filters_active", false)
            val access = it.getStringArrayList("access_types") ?: arrayListOf()
            currentCriteria = FilterCriteria(
                maxDistanceMiles = dist,
                minRatingStars = rating,
                isOpenNowChecked = openNow,
                isFiltersActive = active,
                accessTypes = access
            )
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_filter_bottom_sheet, container, false)

        val btnClose = view.findViewById<ImageButton>(R.id.btn_close)
        btnApplyFilters = view.findViewById(R.id.btn_apply_filters)
        tvDistanceValue = view.findViewById(R.id.tv_distance_value)
        seekBarDistance = view.findViewById(R.id.seekbar_distance)
        tvRatingValue = view.findViewById(R.id.tv_rating_value)

        chipPublic = view.findViewById(R.id.chip_public)
        chipLights = view.findViewById(R.id.chip_lights)
        chipSurfaceHard = view.findViewById(R.id.chip_surface_hard)
        chipSurfaceConcrete = view.findViewById(R.id.chip_surface_concrete)
        chipSurfaceClay = view.findViewById(R.id.chip_surface_clay)
        chipSurfaceGrass = view.findViewById(R.id.chip_surface_grass)
        switchOpenNow = view.findViewById(R.id.switch_open_now)

        starButtons = listOf(
            view.findViewById(R.id.btn_star_1),
            view.findViewById(R.id.btn_star_2),
            view.findViewById(R.id.btn_star_3),
            view.findViewById(R.id.btn_star_4),
            view.findViewById(R.id.btn_star_5)
        )

        isInitializing = true

        val dist = currentCriteria.maxDistanceMiles
        seekBarDistance.progress = (dist - 1).coerceIn(0, 24)
        updateDistanceLabel(dist)

        chipPublic.isChecked = currentCriteria.accessTypes.contains("Public courts")
        chipLights.isChecked = currentCriteria.accessTypes.contains("Lights available")
        chipSurfaceHard.isChecked = currentCriteria.accessTypes.contains("Hard / Asphalt")
        chipSurfaceConcrete.isChecked = currentCriteria.accessTypes.contains("Concrete")
        chipSurfaceClay.isChecked = currentCriteria.accessTypes.contains("Clay")
        chipSurfaceGrass.isChecked = currentCriteria.accessTypes.contains("Grass")
        switchOpenNow.isChecked = currentCriteria.isOpenNowChecked

        updateStarSelection(currentCriteria.minRatingStars)
        updateButtonVisualState(currentCriteria.isFiltersActive)

        isInitializing = false

        seekBarDistance.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val newDist = progress + 1
                updateDistanceLabel(newDist)
                if (fromUser && !isInitializing) {
                    onControlInteracted(newDist = newDist)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        starButtons.forEachIndexed { index, button ->
            val rating = index + 1
            button.setOnClickListener {
                // Tapping an already selected rating unselects it (reverts to 0 / Any rating)
                val targetRating = if (currentCriteria.minRatingStars == rating) 0 else rating
                updateStarSelection(targetRating)
                if (!isInitializing) {
                    onControlInteracted(newRating = targetRating)
                }
            }
        }

        val chipListener = { _: View, _: Boolean ->
            if (!isInitializing) {
                onControlInteracted()
            }
        }
        chipPublic.setOnCheckedChangeListener(chipListener)
        chipLights.setOnCheckedChangeListener(chipListener)
        chipSurfaceHard.setOnCheckedChangeListener(chipListener)
        chipSurfaceConcrete.setOnCheckedChangeListener(chipListener)
        chipSurfaceClay.setOnCheckedChangeListener(chipListener)
        chipSurfaceGrass.setOnCheckedChangeListener(chipListener)

        switchOpenNow.setOnCheckedChangeListener { _, _ ->
            if (!isInitializing) {
                onControlInteracted()
            }
        }

        btnClose.setOnClickListener { dismiss() }

        btnApplyFilters.setOnClickListener {
            if (currentCriteria.isFiltersActive) {
                currentCriteria = currentCriteria.copy(isFiltersActive = false)
                updateButtonVisualState(false)
                notifyFilterUpdated()
            } else {
                currentCriteria = buildCurrentCriteria(active = true)
                updateButtonVisualState(true)
                notifyFilterUpdated()
            }
        }

        return view
    }

    private fun onControlInteracted(
        newDist: Int = seekBarDistance.progress + 1,
        newRating: Int = currentCriteria.minRatingStars
    ) {
        currentCriteria = buildCurrentCriteria(
            active = true,
            dist = newDist,
            rating = newRating
        )
        updateButtonVisualState(true)
        notifyFilterUpdated()
    }

    private fun buildCurrentCriteria(
        active: Boolean,
        dist: Int = seekBarDistance.progress + 1,
        rating: Int = currentCriteria.minRatingStars
    ): FilterCriteria {
        val access = mutableListOf<String>()
        if (chipPublic.isChecked) access.add("Public courts")
        if (chipLights.isChecked) access.add("Lights available")
        if (chipSurfaceHard.isChecked) access.add("Hard / Asphalt")
        if (chipSurfaceConcrete.isChecked) access.add("Concrete")
        if (chipSurfaceClay.isChecked) access.add("Clay")
        if (chipSurfaceGrass.isChecked) access.add("Grass")

        return FilterCriteria(
            maxDistanceMiles = dist,
            minRatingStars = rating,
            isFreeChecked = chipPublic.isChecked,
            isPaidChecked = chipLights.isChecked,
            isOpenNowChecked = switchOpenNow.isChecked,
            isFiltersActive = active,
            accessTypes = access
        )
    }

    private fun notifyFilterUpdated() {
        onFilterChangedListener?.invoke(currentCriteria)
        if (currentCriteria.isFiltersActive) {
            onFilterAppliedListener?.invoke(currentCriteria.maxDistanceMiles, currentCriteria.minRatingStars)
        } else {
            onFilterAppliedListener?.invoke(25, 0)
        }

        val resultBundle = Bundle().apply {
            putBoolean("is_filters_active", currentCriteria.isFiltersActive)
            putDouble("max_distance", currentCriteria.maxDistanceMiles.toDouble())
            putInt("min_rating", currentCriteria.minRatingStars)
            putBoolean("open_now", currentCriteria.isOpenNowChecked)
            putStringArrayList("access_types", ArrayList(currentCriteria.accessTypes))
        }
        parentFragmentManager.setFragmentResult("filter_result", resultBundle)
    }

    private fun updateDistanceLabel(miles: Int) {
        tvDistanceValue.text = if (miles == 1) "1 mile" else "$miles miles"
    }

    private fun updateButtonVisualState(isFiltersActive: Boolean) {
        if (isFiltersActive) {
            btnApplyFilters.text = "Disable Filters"
            btnApplyFilters.setBackgroundColor(Color.parseColor("#FFFFFF"))
            btnApplyFilters.setTextColor(Color.parseColor("#272727"))
        } else {
            btnApplyFilters.text = "Apply Filters"
            btnApplyFilters.setBackgroundColor(Color.parseColor("#272727"))
            btnApplyFilters.setTextColor(Color.parseColor("#FFFFFF"))
        }
    }

    private fun updateStarSelection(rating: Int) {
        currentCriteria = currentCriteria.copy(minRatingStars = rating)
        tvRatingValue.text = if (rating <= 0) "Any rating" else "$rating stars & up"
        starButtons.forEachIndexed { index, button ->
            val starLevel = index + 1
            if (rating > 0 && starLevel == rating) {
                button.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#272727"))
                button.setTextColor(Color.parseColor("#FFFFFF"))
            } else {
                button.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FFFFFF"))
                button.setTextColor(Color.parseColor("#272727"))
            }
        }
    }
}
