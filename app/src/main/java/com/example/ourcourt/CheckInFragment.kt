package com.example.ourcourt

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.example.ourcourt.data.model.TennisCourtPlace
import java.util.Calendar
import java.util.Locale

class CheckInFragment : Fragment() {

    private var courtPlace: TennisCourtPlace? = null
    private var courtItem: CourtItem? = null

    private var selectedDateOption: String = "Tomorrow"
    private var selectedExactTime: String = "06:30 PM"

    private lateinit var btnDateToday: MaterialButton
    private lateinit var btnDateTomorrow: MaterialButton
    private lateinit var btnDateCustom: MaterialButton
    private lateinit var btnExactTime: MaterialButton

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

        btnDateToday = view.findViewById(R.id.btn_date_today)
        btnDateTomorrow = view.findViewById(R.id.btn_date_tomorrow)
        btnDateCustom = view.findViewById(R.id.btn_date_custom)
        btnExactTime = view.findViewById(R.id.btn_time_evening)

        btnExactTime.text = selectedExactTime

        rgPlayReason = view.findViewById(R.id.rg_play_reason)
        switchMatchSimilar = view.findViewById(R.id.switch_match_similar)
        btnConfirmCheckIn = view.findViewById(R.id.btn_confirm_check_in)

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        val courtNameStr = courtPlace?.name ?: courtItem?.name ?: "Randall Tennis Courts"
        tvCourtName.text = courtNameStr

        setupDateButtons()
        setupTimePicker()

        btnConfirmCheckIn.setOnClickListener {
            val context = requireContext()
            val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            if (!AuthSessionManager.isLoggedIn(context) || firebaseUser == null) {
                Toast.makeText(context, "Please sign in or register to check in to courts.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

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
                ?: firebaseUser.displayName?.ifBlank { null }
                ?: firebaseUser.email?.substringBefore("@")?.replaceFirstChar { it.uppercase() }
                ?: "Tennis Player"

            val userSkill = prefs.getString("profile_skill", "NTRP 3.5 / UTR 5.2") ?: "UTR 5.2"

            val initials = if (userName.isNotBlank()) {
                val parts = userName.trim().split(" ")
                if (parts.size >= 2) "${parts[0].take(1)}${parts[1].take(1)}".uppercase() else userName.take(2).uppercase()
            } else "TP"

            // 1. Upsert check-in in Firestore Daily Sign-Up Sheet
            CheckInDataStore.addOrUpdateCheckInInFirestore(
                context = context,
                userUid = firebaseUser.uid,
                courtId = cId,
                courtName = cName,
                userName = userName,
                userSkill = userSkill,
                avatarInitials = initials,
                dateSelection = selectedDateOption,
                timeOfDay = selectedExactTime,
                playReason = playReason,
                matchSimilar = switchMatchSimilar.isChecked
            ) { success, err ->
                if (!success && err != null) {
                    Toast.makeText(context, "Check-in saved locally ($err)", Toast.LENGTH_SHORT).show()
                }
            }

            // 2. Record to Court History and Hit List (added once for completed visit)
            val now = System.currentTimeMillis()
            val dateFormat = java.text.SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            val dateStr = dateFormat.format(java.util.Date(now))
            CourtHistoryManager.recordCourtView(requireContext(), cId, cName)
            HitListDataStore.recordVisit(
                courtId = cId,
                courtName = cName,
                location = cLocation,
                dateStr = dateStr,
                timestamp = now
            )

            // 3. Upsert Community Post (with deterministic ID to prevent duplicates)
            val sanitizedDate = selectedDateOption.replace("[^a-zA-Z0-9]".toRegex(), "_")
            val checkInDocId = "${firebaseUser.uid}_${cId}_$sanitizedDate"
            val communityPostId = "post_$checkInDocId"

            val communityPost = PostItem(
                id = communityPostId,
                authorUid = firebaseUser.uid,
                initials = initials,
                authorName = userName,
                skillBadge = userSkill,
                timestampCategory = "$selectedDateOption at $selectedExactTime",
                content = "Checked in for $playReason at $cName.",
                courtName = cName,
                commentsCount = "0 comments"
            )
            CommunityDataStore.addOrUpdateCheckInPostInFirestore(requireContext(), communityPostId, communityPost) { _, _ -> }

            Toast.makeText(requireContext(), "Check-in confirmed and shared!", Toast.LENGTH_SHORT).show()

            // Report on cross-device visibility:
            // "Check-ins and posts are stored locally/shared via SharedPreferences on device. Cross-device synchronization across different physical devices requires a cloud backend like Firebase Firestore."

            parentFragmentManager.popBackStack()
        }

        return view
    }

    private fun setupDateButtons() {
        val selectedBg = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#272727"))
        val selectedText = android.graphics.Color.parseColor("#FFFFFF")
        val unselectedBg = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFFFFF"))
        val unselectedText = android.graphics.Color.parseColor("#272727")
        val strokeColor = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#D4D4D4"))
        val transparentStroke = android.content.res.ColorStateList.valueOf(android.graphics.Color.TRANSPARENT)

        fun updateDateUi(selected: String) {
            selectedDateOption = selected
            val buttons = listOf(btnDateToday, btnDateTomorrow, btnDateCustom)
            buttons.forEachIndexed { index, btn ->
                val isSelected = when (index) {
                    0 -> selected == "Today"
                    1 -> selected == "Tomorrow"
                    2 -> selected != "Today" && selected != "Tomorrow"
                    else -> false
                }
                if (isSelected) {
                    btn.backgroundTintList = selectedBg
                    btn.setTextColor(selectedText)
                    btn.strokeColor = transparentStroke
                    btn.strokeWidth = 0
                } else {
                    btn.backgroundTintList = unselectedBg
                    btn.setTextColor(unselectedText)
                    btn.strokeColor = strokeColor
                    btn.strokeWidth = 2
                }
            }
        }

        btnDateToday.setOnClickListener { updateDateUi("Today") }
        btnDateTomorrow.setOnClickListener { updateDateUi("Tomorrow") }
        btnDateCustom.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    val cal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                    val sdf = java.text.SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                    val formatted = sdf.format(cal.time)
                    btnDateCustom.text = formatted
                    updateDateUi(formatted)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
        updateDateUi("Tomorrow")
    }

    private fun setupTimePicker() {
        val btnMorning = view?.findViewById<MaterialButton>(R.id.btn_time_morning)
        val btnAfternoon = view?.findViewById<MaterialButton>(R.id.btn_time_afternoon)
        btnMorning?.visibility = View.GONE
        btnAfternoon?.visibility = View.GONE

        btnExactTime.text = selectedExactTime
        btnExactTime.layoutParams.width = ViewGroup.LayoutParams.MATCH_PARENT

        btnExactTime.setOnClickListener {
            val cal = Calendar.getInstance()
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val minute = cal.get(Calendar.MINUTE)

            TimePickerDialog(
                requireContext(),
                { _, hourOfDay, minuteOfHour ->
                    val c = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, hourOfDay)
                        set(Calendar.MINUTE, minuteOfHour)
                    }
                    val sdf = java.text.SimpleDateFormat("hh:mm a", Locale.getDefault())
                    selectedExactTime = sdf.format(c.time)
                    btnExactTime.text = selectedExactTime
                },
                hour,
                minute,
                false
            ).show()
        }
    }
}
