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
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class FilterBottomSheetDialogFragment : BottomSheetDialogFragment() {

    private var distanceMiles = 25.0
    private var selectedRating = 1
    private var openNow = false
    private var isFiltersActive = false
    private var selectedAccessTypes = mutableSetOf<String>()

    private lateinit var starButtons: List<Button>
    private lateinit var tvRatingValue: TextView
    private lateinit var seekBarDistance: SeekBar
    private lateinit var tvDistanceValue: TextView
    private lateinit var switchOpenNow: SwitchCompat
    private lateinit var chipGroupAccess: ChipGroup
    private lateinit var btnApply: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            distanceMiles = it.getDouble("max_distance", 25.0)
            selectedRating = it.getInt("min_rating", 1)
            openNow = it.getBoolean("open_now", false)
            isFiltersActive = it.getBoolean("is_filters_active", false)
            selectedAccessTypes = it.getStringArrayList("access_types")?.toMutableSet() ?: mutableSetOf()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_filter_bottom_sheet, container, false)

        val btnClose = view.findViewById<ImageButton>(R.id.btn_close)
        btnApply = view.findViewById<Button>(R.id.btn_apply_filters)
        tvDistanceValue = view.findViewById(R.id.tv_distance_value)
        seekBarDistance = view.findViewById<SeekBar>(R.id.seekbar_distance)
        tvRatingValue = view.findViewById<TextView>(R.id.tv_rating_value)
        switchOpenNow = view.findViewById(R.id.switch_open_now)
        chipGroupAccess = view.findViewById(R.id.chip_group_access)

        starButtons = listOf(
            view.findViewById(R.id.btn_star_1),
            view.findViewById(R.id.btn_star_2),
            view.findViewById(R.id.btn_star_3),
            view.findViewById(R.id.btn_star_4),
            view.findViewById(R.id.btn_star_5)
        )

        val progress = (distanceMiles - 1).toInt().coerceIn(0, 24)
        seekBarDistance.progress = progress
        tvDistanceValue.text = "${distanceMiles.toInt()} miles"
        switchOpenNow.isChecked = openNow

        // Restore chip selections
        for (i in 0 until chipGroupAccess.childCount) {
            val chip = chipGroupAccess.getChildAt(i) as? Chip
            if (chip != null && selectedAccessTypes.contains(chip.text.toString())) {
                chip.isChecked = true
            }
        }

        updateButtonState(isFiltersActive)

        seekBarDistance.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    distanceMiles = (progress + 1).toDouble()
                    tvDistanceValue.text = "${distanceMiles.toInt()} miles"
                    if (isFiltersActive) {
                        sendFilterResult()
                    }
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        starButtons.forEachIndexed { index, button ->
            val rating = index + 1
            button.setOnClickListener {
                selectedRating = if (selectedRating == rating && rating == 1) 1 else rating
                updateStarSelection(selectedRating)
                if (isFiltersActive) {
                    sendFilterResult()
                }
            }
        }

        switchOpenNow.setOnCheckedChangeListener { _, _ ->
            openNow = switchOpenNow.isChecked
            if (isFiltersActive) {
                sendFilterResult()
            }
        }

        chipGroupAccess.setOnCheckedChangeListener { _, _ ->
            if (isFiltersActive) {
                sendFilterResult()
            }
        }

        updateStarSelection(selectedRating)

        btnClose.setOnClickListener { dismiss() }

        btnApply.setOnClickListener {
            if (!isFiltersActive) {
                // When filters are off, tapping Apply Filters turns filters ON and applies them
                isFiltersActive = true
                updateButtonState(true)
                sendFilterResult()
            } else {
                // When filters are on, tapping Disable Filters turns filters OFF, restores full list, remembers selections
                isFiltersActive = false
                updateButtonState(false)
                sendFilterResult()
            }
        }

        return view
    }

    private fun sendFilterResult() {
        val accessTypes = ArrayList<String>()
        val checkedIds = chipGroupAccess.checkedChipIds
        for (id in checkedIds) {
            val chip = chipGroupAccess.findViewById<Chip>(id)
            chip?.text?.toString()?.let { accessTypes.add(it) }
        }

        val resultBundle = Bundle().apply {
            putBoolean("is_filters_active", isFiltersActive)
            putDouble("max_distance", distanceMiles)
            putInt("min_rating", selectedRating)
            putBoolean("open_now", switchOpenNow.isChecked)
            putStringArrayList("access_types", accessTypes)
        }
        parentFragmentManager.setFragmentResult("filter_result", resultBundle)
    }

    private fun updateButtonState(active: Boolean) {
        if (active) {
            btnApply.text = "Disable Filters"
            btnApply.setBackgroundColor(Color.parseColor("#FFFFFF"))
            btnApply.setTextColor(Color.parseColor("#272727"))
        } else {
            btnApply.text = "Apply Filters"
            btnApply.setBackgroundColor(Color.parseColor("#272727"))
            btnApply.setTextColor(Color.parseColor("#FFFFFF"))
        }
    }

    private fun updateStarSelection(rating: Int) {
        tvRatingValue.text = if (rating <= 1) "Any rating" else "$rating stars & up"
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
