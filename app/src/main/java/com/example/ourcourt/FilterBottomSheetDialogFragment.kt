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
    val maxDistanceMiles: Int = 10,
    val minRatingStars: Int = 4,
    val isFreeChecked: Boolean = false,
    val isPaidChecked: Boolean = false,
    val isMembershipChecked: Boolean = false,
    val isOpenNowChecked: Boolean = false,
    val isFiltersActive: Boolean = false
)

class FilterBottomSheetDialogFragment : BottomSheetDialogFragment() {

    var currentCriteria = FilterCriteria()
    var onFilterChangedListener: ((FilterCriteria) -> Unit)? = null

    // Backward compatibility properties if referenced elsewhere
    var distanceMiles: Int
        get() = currentCriteria.maxDistanceMiles
        set(value) {
            currentCriteria = currentCriteria.copy(maxDistanceMiles = value)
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
    private lateinit var chipFree: Chip
    private lateinit var chipPaid: Chip
    private lateinit var chipMembership: Chip
    private lateinit var switchOpenNow: SwitchCompat

    private var isInitializing = true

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

        chipFree = view.findViewById(R.id.chip_free)
        chipPaid = view.findViewById(R.id.chip_paid)
        chipMembership = view.findViewById(R.id.chip_membership)
        switchOpenNow = view.findViewById(R.id.switch_open_now)

        starButtons = listOf(
            view.findViewById(R.id.btn_star_1),
            view.findViewById(R.id.btn_star_2),
            view.findViewById(R.id.btn_star_3),
            view.findViewById(R.id.btn_star_4),
            view.findViewById(R.id.btn_star_5)
        )

        // Initialize view values with preserved criteria
        isInitializing = true

        val dist = currentCriteria.maxDistanceMiles
        seekBarDistance.progress = (dist - 1).coerceIn(0, 24)
        updateDistanceLabel(dist)

        chipFree.isChecked = currentCriteria.isFreeChecked
        chipPaid.isChecked = currentCriteria.isPaidChecked
        chipMembership.isChecked = currentCriteria.isMembershipChecked
        switchOpenNow.isChecked = currentCriteria.isOpenNowChecked

        updateStarSelection(currentCriteria.minRatingStars)
        updateButtonVisualState(currentCriteria.isFiltersActive)

        isInitializing = false

        // 1. Distance SeekBar Live Listener
        seekBarDistance.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val newDist = progress + 1
                updateDistanceLabel(newDist)
                if (!isInitializing) {
                    onControlInteracted(newDist = newDist)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 2. Rating Star Buttons Live Listener
        starButtons.forEachIndexed { index, button ->
            val rating = index + 1
            button.setOnClickListener {
                updateStarSelection(rating)
                if (!isInitializing) {
                    onControlInteracted(newRating = rating)
                }
            }
        }

        // 3. Facility Access Chips Live Listener
        val chipListener = { _: View, _: Boolean ->
            if (!isInitializing) {
                onControlInteracted()
            }
        }
        chipFree.setOnCheckedChangeListener(chipListener)
        chipPaid.setOnCheckedChangeListener(chipListener)
        chipMembership.setOnCheckedChangeListener(chipListener)

        // 4. Open Now Switch Live Listener
        switchOpenNow.setOnCheckedChangeListener { _, _ ->
            if (!isInitializing) {
                onControlInteracted()
            }
        }

        btnClose.setOnClickListener { dismiss() }

        // 5. Apply / Disable Button Click Action
        btnApplyFilters.setOnClickListener {
            if (currentCriteria.isFiltersActive) {
                // Clicked "Disable Filters": disable filtering, keep selected control values
                currentCriteria = currentCriteria.copy(isFiltersActive = false)
                updateButtonVisualState(false)
                notifyFilterUpdated()
            } else {
                // Clicked "Apply Filters": enable filtering with current selections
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
        return FilterCriteria(
            maxDistanceMiles = dist,
            minRatingStars = rating,
            isFreeChecked = chipFree.isChecked,
            isPaidChecked = chipPaid.isChecked,
            isMembershipChecked = chipMembership.isChecked,
            isOpenNowChecked = switchOpenNow.isChecked,
            isFiltersActive = active
        )
    }

    private fun notifyFilterUpdated() {
        onFilterChangedListener?.invoke(currentCriteria)
        if (currentCriteria.isFiltersActive) {
            onFilterAppliedListener?.invoke(currentCriteria.maxDistanceMiles, currentCriteria.minRatingStars)
        } else {
            onFilterAppliedListener?.invoke(25, 1)
        }
    }

    private fun updateDistanceLabel(miles: Int) {
        tvDistanceValue.text = if (miles == 1) "1 mile" else "$miles miles"
    }

    private fun updateButtonVisualState(isFiltersActive: Boolean) {
        if (isFiltersActive) {
            btnApplyFilters.text = "Disable Filters"
            btnApplyFilters.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FFFFFF"))
            btnApplyFilters.setTextColor(Color.parseColor("#272727"))
            btnApplyFilters.strokeColor = ColorStateList.valueOf(Color.parseColor("#272727"))
            btnApplyFilters.strokeWidth = (1 * resources.displayMetrics.density).toInt()
        } else {
            btnApplyFilters.text = "Apply Filters"
            btnApplyFilters.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#272727"))
            btnApplyFilters.setTextColor(Color.parseColor("#FFFFFF"))
            btnApplyFilters.strokeColor = ColorStateList.valueOf(Color.TRANSPARENT)
            btnApplyFilters.strokeWidth = 0
        }
    }

    private fun updateStarSelection(rating: Int) {
        currentCriteria = currentCriteria.copy(minRatingStars = rating)
        tvRatingValue.text = if (rating == 1) "1 star & up" else "$rating stars & up"
        starButtons.forEachIndexed { index, button ->
            val starLevel = index + 1
            if (starLevel == rating) {
                button.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#272727"))
                button.setTextColor(Color.parseColor("#FFFFFF"))
            } else {
                button.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FFFFFF"))
                button.setTextColor(Color.parseColor("#272727"))
            }
        }
    }
}
