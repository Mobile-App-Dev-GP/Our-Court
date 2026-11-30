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
    val isFreeChecked: Boolean = true,
    val isPaidChecked: Boolean = false,
    val isMembershipChecked: Boolean = false,
    val isOpenNowChecked: Boolean = true,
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

    private var tempDistance = 10
    private var tempRating = 4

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

        // Initialize with preserved criteria values
        tempDistance = currentCriteria.maxDistanceMiles
        tempRating = currentCriteria.minRatingStars

        seekBarDistance.progress = (tempDistance - 1).coerceAtLeast(0)
        tvDistanceValue.text = "$tempDistance miles"

        chipFree.isChecked = currentCriteria.isFreeChecked
        chipPaid.isChecked = currentCriteria.isPaidChecked
        chipMembership.isChecked = currentCriteria.isMembershipChecked
        switchOpenNow.isChecked = currentCriteria.isOpenNowChecked

        seekBarDistance.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tempDistance = progress + 1
                tvDistanceValue.text = "$tempDistance miles"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        starButtons.forEachIndexed { index, button ->
            val rating = index + 1
            button.setOnClickListener {
                tempRating = rating
                updateStarSelection(tempRating)
            }
        }

        updateStarSelection(tempRating)
        updateButtonVisualState(currentCriteria.isFiltersActive)

        btnClose.setOnClickListener { dismiss() }

        btnApplyFilters.setOnClickListener {
            if (currentCriteria.isFiltersActive) {
                // User clicked "Disable Filters": remove filter constraints, preserve selections
                currentCriteria = currentCriteria.copy(
                    isFiltersActive = false
                )
                onFilterChangedListener?.invoke(currentCriteria)
                onFilterAppliedListener?.invoke(25, 1)
                dismiss()
            } else {
                // User clicked "Apply Filters": enable all selected filter criteria
                currentCriteria = currentCriteria.copy(
                    maxDistanceMiles = tempDistance,
                    minRatingStars = tempRating,
                    isFreeChecked = chipFree.isChecked,
                    isPaidChecked = chipPaid.isChecked,
                    isMembershipChecked = chipMembership.isChecked,
                    isOpenNowChecked = switchOpenNow.isChecked,
                    isFiltersActive = true
                )
                onFilterChangedListener?.invoke(currentCriteria)
                onFilterAppliedListener?.invoke(tempDistance, tempRating)
                dismiss()
            }
        }

        return view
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
        tvRatingValue.text = "$rating stars & up"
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
