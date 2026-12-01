package com.example.ourcourt

import java.io.Serializable

data class CheckInItem(
    val checkInId: String = "",
    val userUid: String = "",
    val courtId: String,
    val courtName: String,
    val userName: String,
    val userSkill: String,
    val avatarInitials: String,
    val dateSelection: String, // "Today", "Tomorrow", or date string
    val timeOfDay: String,     // e.g. "06:30 PM"
    val playReason: String,    // e.g. "Looking for Partner"
    val matchSimilar: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
) : Serializable
