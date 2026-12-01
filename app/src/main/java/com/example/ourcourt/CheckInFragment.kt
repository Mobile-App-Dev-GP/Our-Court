package com.example.ourcourt

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.ourcourt.data.model.TennisCourtPlace
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CheckInFragment : Fragment() {

    private var courtPlace: TennisCourtPlace? = null
    private var courtItem: CourtItem? = null

    private var currentCalendar: Calendar? = null
    private var selectedHour = -1
    private var selectedMinute = -1
    private var selectedAmPm = ""

    private lateinit var tvSelectedDate: TextView
    private lateinit var tvSelectedTime: TextView

    private lateinit var rgPlayReason: RadioGroup
    private lateinit var switchMatchSimilar: SwitchCompat
    private lateinit var btnConfirmCheckIn: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        courtPlace = arguments?.getSerializable("court_place") as? TennisCourtPlace
        courtItem = arguments?.getSerializable("court_item") as? CourtItem
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_check_in, container, false)

        val btnBack = view.findViewById<View>(R.id.btn_back)
        val tvCourtName = view.findViewById<TextView>(R.id.tv_court_name)

        tvSelectedDate = view.findViewById(R.id.tv_selected_date)
        tvSelectedTime = view.findViewById(R.id.tv_selected_time)

        rgPlayReason = view.findViewById(R.id.rg_play_reason)
        switchMatchSimilar = view.findViewById(R.id.switch_match_similar)
        btnConfirmCheckIn = view.findViewById(R.id.btn_confirm_check_in)

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        val courtNameStr = courtPlace?.name ?: courtItem?.name ?: "Randall Tennis Courts"
        tvCourtName.text = courtNameStr

        updateDateDisplay()
        updateTimeDisplay()

        tvSelectedDate.setOnClickListener {
            showCalendarBottomSheet()
        }

        tvSelectedTime.setOnClickListener {
            showTimeBottomSheet()
        }

        btnConfirmCheckIn.setOnClickListener {
            val cId = courtPlace?.placeId ?: courtItem?.id ?: "randall_tennis"
            val cName = courtPlace?.name ?: courtItem?.name ?: "Randall Tennis Courts"
            val cLocation = courtPlace?.shortFormattedAddress ?: courtPlace?.formattedAddress ?: courtItem?.address ?: "Washington, DC"

            val selectedRadioButtonId = rgPlayReason.checkedRadioButtonId
            if (selectedRadioButtonId == -1) {
                Toast.makeText(requireContext(), "Please select what brings you to the court.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val rb = view.findViewById<RadioButton>(selectedRadioButtonId)
            val playReason = rb?.text?.toString() ?: "Looking for Partner"

            val userId = AuthSessionManager.getCurrentUserId(requireContext())
            val prefs = requireContext().getSharedPreferences("our_court_prefs_$userId", Context.MODE_PRIVATE)
            val defaultName = if (userId == "jordan_smith") "Jordan Smith" else "Alex Rivera"
            val userName = prefs.getString("profile_display_name", defaultName) ?: defaultName
            val userSkill = prefs.getString("profile_skill", "NTRP 3.5 / UTR 5.2") ?: "UTR 5.2"
            val initials = if (userName.isNotEmpty()) {
                val parts = userName.trim().split(" ")
                if (parts.size >= 2) "${parts[0].take(1)}${parts[1].take(1)}".uppercase() else userName.take(2).uppercase()
            } else "AR"

            val dateSelectionStr = tvSelectedDate.text.toString()
            val timeOfDayStr = tvSelectedTime.text.toString()

            // 1. Upsert check-in in Daily Sign-Up Sheet
            CheckInDataStore.addOrUpdateCheckIn(
                context = requireContext(),
                courtId = cId,
                courtName = cName,
                userName = userName,
                userSkill = userSkill,
                avatarInitials = initials,
                dateSelection = dateSelectionStr,
                timeOfDay = timeOfDayStr,
                playReason = playReason,
                matchSimilar = switchMatchSimilar.isChecked
            )

            // 2. Record to Court History and Hit List
            val now = System.currentTimeMillis()
            val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            val dateStr = dateFormat.format(java.util.Date(now))
            CourtHistoryManager.recordCourtView(requireContext(), cId, cName)
            HitListDataStore.recordVisit(
                courtId = cId,
                courtName = cName,
                location = cLocation,
                dateStr = dateStr,
                timestamp = now
            )

            // 3. Upsert Community Post
            val communityPost = PostItem(
                initials = initials,
                authorName = userName,
                skillBadge = userSkill,
                timestampCategory = "$dateSelectionStr at $timeOfDayStr",
                content = "Checked in for $playReason at $cName.",
                courtName = cName,
                commentsCount = "0"
            )
            CommunityDataStore.addOrUpdatePost(requireContext(), communityPost)

            Toast.makeText(requireContext(), "Check-in confirmed and shared!", Toast.LENGTH_SHORT).show()

            parentFragmentManager.popBackStack()
        }

        return view
    }

    private fun updateDateDisplay() {
        currentCalendar?.let {
            val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            tvSelectedDate.text = formatter.format(it.time)
        } ?: run {
            tvSelectedDate.text = "Today"
        }
    }

    private fun updateTimeDisplay() {
        if (selectedHour == -1) {
            val calOneHourAhead = Calendar.getInstance().apply {
                add(Calendar.HOUR_OF_DAY, 1)
            }
            var hour12 = calOneHourAhead.get(Calendar.HOUR)
            if (hour12 == 0) hour12 = 12
            selectedHour = hour12
            selectedMinute = calOneHourAhead.get(Calendar.MINUTE)
            selectedAmPm = if (calOneHourAhead.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
        }

        val minStr = String.format(Locale.getDefault(), "%02d", selectedMinute)
        tvSelectedTime.text = "$selectedHour:$minStr $selectedAmPm"
    }

    private fun showCalendarBottomSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val popupView = layoutInflater.inflate(R.layout.panel_custom_calendar, null)
        dialog.setContentView(popupView)

        val btnPrevMonth = popupView.findViewById<ImageButton>(R.id.btn_prev_month)
        val btnNextMonth = popupView.findViewById<ImageButton>(R.id.btn_next_month)
        val tvMonthYear = popupView.findViewById<TextView>(R.id.tv_month_year)
        val containerWeeks = popupView.findViewById<ViewGroup>(R.id.container_calendar_weeks)
        val btnDone = popupView.findViewById<TextView>(R.id.btn_date_done)
        val btnCancel = popupView.findViewById<TextView>(R.id.btn_date_cancel)

        val tempCal = (currentCalendar ?: Calendar.getInstance()).clone() as Calendar
        val monthFormat = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        tvMonthYear.text = monthFormat.format(tempCal.time)

        var selectedDayNum = tempCal.get(Calendar.DAY_OF_MONTH)

        fun renderWeeks() {
            containerWeeks.removeAllViews()
            val year = tempCal.get(Calendar.YEAR)
            val month = tempCal.get(Calendar.MONTH)
            val firstDayOfWeek = Calendar.getInstance().apply { set(year, month, 1) }.get(Calendar.DAY_OF_WEEK) - 1
            val maxDays = Calendar.getInstance().apply { set(year, month, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)

            val daysList = mutableListOf<Int?>()
            repeat(firstDayOfWeek) { daysList.add(null) }
            for (d in 1..maxDays) { daysList.add(d) }
            while (daysList.size % 7 != 0) { daysList.add(null) }

            val weeks = daysList.chunked(7)
            val rowHeightPx = (36 * resources.displayMetrics.density).toInt()
            val circleSizePx = (32 * resources.displayMetrics.density).toInt()

            for (week in weeks) {
                val weekRow = LinearLayout(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, rowHeightPx)
                    orientation = LinearLayout.HORIZONTAL
                    weightSum = 7f
                }
                for (day in week) {
                    val cellFrame = FrameLayout(requireContext()).apply {
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                    }
                    if (day != null) {
                        val tv = TextView(requireContext()).apply {
                            layoutParams = FrameLayout.LayoutParams(circleSizePx, circleSizePx).apply {
                                gravity = Gravity.CENTER
                            }
                            gravity = Gravity.CENTER
                            text = day.toString()
                            textSize = 13f
                            if (day == selectedDayNum) {
                                setBackgroundResource(R.drawable.bg_selected_day)
                                setTextColor(Color.parseColor("#FFFFFF"))
                            } else {
                                background = null
                                setTextColor(Color.parseColor("#272727"))
                            }
                            setOnClickListener {
                                selectedDayNum = day
                                tempCal.set(Calendar.DAY_OF_MONTH, day)
                                tvMonthYear.text = monthFormat.format(tempCal.time)
                                renderWeeks()
                            }
                        }
                        cellFrame.addView(tv)
                    }
                    weekRow.addView(cellFrame)
                }
                containerWeeks.addView(weekRow)
            }
        }

        renderWeeks()

        btnPrevMonth.setOnClickListener {
            tempCal.add(Calendar.MONTH, -1)
            tvMonthYear.text = monthFormat.format(tempCal.time)
            selectedDayNum = 1
            renderWeeks()
        }

        btnNextMonth.setOnClickListener {
            tempCal.add(Calendar.MONTH, 1)
            tvMonthYear.text = monthFormat.format(tempCal.time)
            selectedDayNum = 1
            renderWeeks()
        }

        btnDone.setOnClickListener {
            tempCal.set(Calendar.DAY_OF_MONTH, selectedDayNum)
            currentCalendar = tempCal
            updateDateDisplay()
            dialog.dismiss()
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showTimeBottomSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val popupView = layoutInflater.inflate(R.layout.panel_custom_time, null)
        dialog.setContentView(popupView)

        val recyclerHour = popupView.findViewById<RecyclerView>(R.id.recycler_hour)
        val recyclerMinute = popupView.findViewById<RecyclerView>(R.id.recycler_minute)
        val recyclerAmpm = popupView.findViewById<RecyclerView>(R.id.recycler_ampm)
        val btnDone = popupView.findViewById<TextView>(R.id.btn_time_done)
        val btnCancel = popupView.findViewById<TextView>(R.id.btn_time_cancel)

        val hours = (1..12).map { it.toString() }
        val minutes = (0..59).map { String.format(Locale.getDefault(), "%02d", it) }
        val ampmList = listOf("AM", "PM")

        if (selectedHour == -1) {
            val calOneHourAhead = Calendar.getInstance().apply {
                add(Calendar.HOUR_OF_DAY, 1)
            }
            var hour12 = calOneHourAhead.get(Calendar.HOUR)
            if (hour12 == 0) hour12 = 12
            selectedHour = hour12
            selectedMinute = calOneHourAhead.get(Calendar.MINUTE)
            selectedAmPm = if (calOneHourAhead.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
        }

        val hourSnap = LinearSnapHelper()
        val minuteSnap = LinearSnapHelper()
        val ampmSnap = LinearSnapHelper()

        recyclerHour.layoutManager = LinearLayoutManager(requireContext())
        recyclerHour.adapter = TimeWheelAdapter(hours) { item ->
            selectedHour = item.toInt()
            val pos = hours.indexOf(item)
            if (pos >= 0) recyclerHour.smoothScrollToPosition(pos)
        }
        hourSnap.attachToRecyclerView(recyclerHour)

        recyclerMinute.layoutManager = LinearLayoutManager(requireContext())
        recyclerMinute.adapter = TimeWheelAdapter(minutes) { item ->
            selectedMinute = item.toInt()
            val pos = minutes.indexOf(item)
            if (pos >= 0) recyclerMinute.smoothScrollToPosition(pos)
        }
        minuteSnap.attachToRecyclerView(recyclerMinute)

        recyclerAmpm.layoutManager = LinearLayoutManager(requireContext())
        recyclerAmpm.adapter = TimeWheelAdapter(ampmList) { item ->
            selectedAmPm = item
            val pos = ampmList.indexOf(item)
            if (pos >= 0) recyclerAmpm.smoothScrollToPosition(pos)
        }
        ampmSnap.attachToRecyclerView(recyclerAmpm)

        recyclerHour.post {
            val targetPos = (selectedHour - 1).coerceIn(0, 11)
            (recyclerHour.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(targetPos, 0)
        }

        recyclerMinute.post {
            val targetPos = selectedMinute.coerceIn(0, 59)
            (recyclerMinute.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(targetPos, 0)
        }

        recyclerAmpm.post {
            val targetPos = if (selectedAmPm == "AM") 0 else 1
            (recyclerAmpm.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(targetPos, 0)
        }

        recyclerHour.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val view = hourSnap.findSnapView(recyclerView.layoutManager)
                    view?.let {
                        val pos = recyclerView.getChildAdapterPosition(it)
                        if (pos != RecyclerView.NO_POSITION) {
                            selectedHour = hours[pos].toInt()
                        }
                    }
                }
            }
        })

        recyclerMinute.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val view = minuteSnap.findSnapView(recyclerView.layoutManager)
                    view?.let {
                        val pos = recyclerView.getChildAdapterPosition(it)
                        if (pos != RecyclerView.NO_POSITION) {
                            selectedMinute = minutes[pos].toInt()
                        }
                    }
                }
            }
        })

        recyclerAmpm.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val view = ampmSnap.findSnapView(recyclerView.layoutManager)
                    view?.let {
                        val pos = recyclerView.getChildAdapterPosition(it)
                        if (pos != RecyclerView.NO_POSITION) {
                            selectedAmPm = ampmList[pos]
                        }
                    }
                }
            }
        })

        btnDone.setOnClickListener {
            updateTimeDisplay()
            dialog.dismiss()
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
