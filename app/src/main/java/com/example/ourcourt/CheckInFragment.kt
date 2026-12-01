package com.example.ourcourt

import android.content.Context
import android.graphics.Color
import android.os.Build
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
import android.widget.TimePicker
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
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
            val context = requireContext()
            if (!AuthSessionManager.isLoggedIn(context)) {
                AuthPromptUtils.showSignInPrompt(context, "check in to courts")
                return@setOnClickListener
            }

            val firebaseUser = try { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser } catch (_: Throwable) { null }

            val cId = courtPlace?.placeId ?: courtItem?.id ?: "randall_tennis"
            val cName = courtPlace?.name ?: courtItem?.name ?: "Randall Tennis Courts"
            val cLocation = courtPlace?.shortFormattedAddress ?: courtPlace?.formattedAddress ?: courtItem?.address ?: "Washington, DC"

            val selectedRadioButtonId = rgPlayReason.checkedRadioButtonId
            if (selectedRadioButtonId == -1) {
                Toast.makeText(context, "Please select what brings you to the court.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val rb = view.findViewById<RadioButton>(selectedRadioButtonId)
            val playReason = rb?.text?.toString() ?: "Looking for Partner"

            val userId = AuthSessionManager.getCurrentUserId(context)
            val prefs = context.getSharedPreferences("our_court_prefs_$userId", Context.MODE_PRIVATE)

            val userName = prefs.getString("profile_display_name", null)?.ifBlank { null }
                ?: firebaseUser?.displayName?.ifBlank { null }
                ?: firebaseUser?.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
                ?: if (userId == "jordan_smith") "Jordan Smith" else "Alex Rivera"

            val userSkill = prefs.getString("profile_skill", "NTRP 3.5 / UTR 5.2") ?: "UTR 5.2"

            val initials = if (userName.isNotBlank()) {
                val parts = userName.trim().split(" ")
                if (parts.size >= 2) "${parts[0].take(1)}${parts[1].take(1)}".uppercase() else userName.take(2).uppercase()
            } else "TP"

            val dateSelectionStr = tvSelectedDate.text.toString()
            val timeOfDayStr = tvSelectedTime.text.toString()

            // 1. Upsert check-in in Daily Sign-Up Sheet
            if (firebaseUser != null) {
                CheckInDataStore.addOrUpdateCheckInInFirestore(
                    context = context,
                    userUid = firebaseUser.uid,
                    courtId = cId,
                    courtName = cName,
                    userName = userName,
                    userSkill = userSkill,
                    avatarInitials = initials,
                    dateSelection = dateSelectionStr,
                    timeOfDay = timeOfDayStr,
                    playReason = playReason,
                    matchSimilar = switchMatchSimilar.isChecked
                ) { _, _ -> }
            } else {
                CheckInDataStore.addOrUpdateCheckIn(
                    context = context,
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
            }

            // 2. Record to Court History and Hit List (added once for completed visit)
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
            val sanitizedDate = dateSelectionStr.replace("[^a-zA-Z0-9]".toRegex(), "_")
            val checkInDocId = "${firebaseUser?.uid ?: userId}_${cId}_$sanitizedDate"
            val communityPostId = "post_$checkInDocId"

            val communityPost = PostItem(
                id = communityPostId,
                authorUid = firebaseUser?.uid ?: userId,
                initials = initials,
                authorName = userName,
                skillBadge = userSkill,
                timestampCategory = "$dateSelectionStr at $timeOfDayStr",
                content = "Checked in for $playReason at $cName.",
                courtName = cName,
                commentsCount = "0 comments"
            )

            if (firebaseUser != null) {
                CommunityDataStore.addOrUpdateCheckInPostInFirestore(requireContext(), communityPostId, communityPost) { _, _ -> }
            } else {
                CommunityDataStore.addOrUpdatePost(requireContext(), communityPost)
            }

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

        val timePicker = popupView.findViewById<TimePicker>(R.id.time_picker_spinner)
        val btnDone = popupView.findViewById<TextView>(R.id.btn_time_done)
        val btnCancel = popupView.findViewById<TextView>(R.id.btn_time_cancel)

        timePicker.setIs24HourView(false)

        if (selectedHour == -1) {
            val calOneHourAhead = Calendar.getInstance().apply {
                add(Calendar.HOUR_OF_DAY, 1)
            }
            val hour24 = calOneHourAhead.get(Calendar.HOUR_OF_DAY)
            val minute = calOneHourAhead.get(Calendar.MINUTE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                timePicker.hour = hour24
                timePicker.minute = minute
            } else {
                @Suppress("DEPRECATION")
                timePicker.currentHour = hour24
                @Suppress("DEPRECATION")
                timePicker.currentMinute = minute
            }
        } else {
            val amPmOffset = if (selectedAmPm == "PM" && selectedHour < 12) 12 else if (selectedAmPm == "AM" && selectedHour == 12) -12 else 0
            val hour24 = (selectedHour + amPmOffset).coerceIn(0, 23)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                timePicker.hour = hour24
                timePicker.minute = selectedMinute.coerceIn(0, 59)
            } else {
                @Suppress("DEPRECATION")
                timePicker.currentHour = hour24
                @Suppress("DEPRECATION")
                timePicker.currentMinute = selectedMinute.coerceIn(0, 59)
            }
        }

        btnDone.setOnClickListener {
            val hour24 = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) timePicker.hour else @Suppress("DEPRECATION") timePicker.currentHour
            val minute = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) timePicker.minute else @Suppress("DEPRECATION") timePicker.currentMinute

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour24)
                set(Calendar.MINUTE, minute)
            }

            var h12 = cal.get(Calendar.HOUR)
            if (h12 == 0) h12 = 12
            selectedHour = h12
            selectedMinute = cal.get(Calendar.MINUTE)
            selectedAmPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"

            updateTimeDisplay()
            dialog.dismiss()
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
