package com.example.ourcourt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityAuthTest {

    @Test
    fun testInitialsCalculation() {
        fun calculateInitials(name: String): String {
            if (name.isBlank()) return "TP"
            val parts = name.trim().split(" ")
            return if (parts.size >= 2) {
                "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
            } else {
                name.take(2).uppercase()
            }
        }

        assertEquals("JD", calculateInitials("John Doe"))
        assertEquals("AL", calculateInitials("Alex"))
        assertEquals("TP", calculateInitials(""))
        assertEquals("MR", calculateInitials("Maya Rivera"))
    }

    @Test
    fun testPostItemAuthorAttribution() {
        val post = PostItem(
            initials = "JD",
            authorName = "John Doe",
            skillBadge = "NTRP 4.0",
            timestampCategory = "Just now · General",
            content = "Looking for a match!",
            courtName = "Banneker Recreation Center Courts",
            commentsCount = "0 comments"
        )

        assertEquals("John Doe", post.authorName)
        assertEquals("JD", post.initials)
        assertEquals("NTRP 4.0", post.skillBadge)
        assertNotNull(post.content)
    }

    @Test
    fun testPartnerRequestItemAttribution() {
        val request = PartnerRequestItem(
            initials = "JS",
            authorName = "Jordan Smith",
            timestamp = "Just now",
            skillBadge = "UTR 6.0",
            content = "Need a rally partner for 5 PM.",
            court = "Banneker Recreation Center Courts",
            time = "Today, 5:00 PM",
            playType = "Casual Rally / Match"
        )

        assertEquals("Jordan Smith", request.authorName)
        assertEquals("JS", request.initials)
        assertEquals("UTR 6.0", request.skillBadge)
    }

    @Test
    fun testUserProfileDataHashMapStructure() {
        val uid = "user123"
        val email = "player@example.com"
        val displayName = "Alex Rivera"
        val skill = "NTRP 4.0 / UTR 6.0"
        val court = "Banneker Recreation Center Courts"
        val bio = "Avid player"

        val profileData = hashMapOf(
            "uid" to uid,
            "email" to email,
            "displayName" to displayName,
            "skill" to skill,
            "court" to court,
            "bio" to bio
        )

        assertEquals("user123", profileData["uid"])
        assertEquals("player@example.com", profileData["email"])
        assertEquals("Alex Rivera", profileData["displayName"])
        assertEquals("NTRP 4.0 / UTR 6.0", profileData["skill"])
    }

    @Test
    fun testPasswordResetEmailValidation() {
        fun isValidEmail(email: String): Boolean {
            return email.isNotBlank() && email.contains("@") && email.contains(".") && !email.contains(" ")
        }

        assertTrue(isValidEmail("user@example.com"))
        assertTrue(isValidEmail("tennis.player@ourcourt.org"))
        assertFalse(isValidEmail(""))
        assertFalse(isValidEmail("invalidemail"))
        assertFalse(isValidEmail("user@com"))
    }

    @Test
    fun testCheckInItemDeterministicIdAndOwnership() {
        val uid = "user_abc"
        val courtId = "banneker_courts"
        val dateSelection = "Tomorrow"
        val sanitizedDate = dateSelection.replace("[^a-zA-Z0-9]".toRegex(), "_")
        val expectedDocId = "${uid}_${courtId}_$sanitizedDate"

        assertEquals("user_abc_banneker_courts_Tomorrow", expectedDocId)

        val checkIn = CheckInItem(
            checkInId = expectedDocId,
            userUid = uid,
            courtId = courtId,
            courtName = "Banneker Recreation Center Courts",
            userName = "Alex Rivera",
            userSkill = "UTR 5.2",
            avatarInitials = "AR",
            dateSelection = dateSelection,
            timeOfDay = "06:30 PM",
            playReason = "Looking for Partner"
        )

        assertEquals("user_abc", checkIn.userUid)
        assertEquals(expectedDocId, checkIn.checkInId)
    }

    @Test
    fun testCourtReviewAverages() {
        val reviews = listOf(
            CourtReview(reviewId = "r1", courtId = "c1", userUid = "u1", rating = 5, reviewText = "Great courts!"),
            CourtReview(reviewId = "r2", courtId = "c1", userUid = "u2", rating = 4, reviewText = "Good lighting.")
        )

        val avg = reviews.sumOf { it.rating.toDouble() } / reviews.size
        assertEquals(4.5, avg, 0.01)
        assertEquals(2, reviews.size)
    }

    @Test
    fun testSharedPreferencesNamePerUser() {
        fun getSavedCourtsPrefsName(uid: String) = "saved_courts_prefs_$uid"
        fun getHistoryPrefsName(uid: String) = "court_history_prefs_$uid"
        fun getHitListPrefsName(uid: String) = "hit_list_prefs_$uid"

        val uid1 = "user_111"
        val uid2 = "user_222"

        assertEquals("saved_courts_prefs_user_111", getSavedCourtsPrefsName(uid1))
        assertEquals("saved_courts_prefs_user_222", getSavedCourtsPrefsName(uid2))

        assertEquals("court_history_prefs_user_111", getHistoryPrefsName(uid1))
        assertEquals("court_history_prefs_user_222", getHistoryPrefsName(uid2))

        assertEquals("hit_list_prefs_user_111", getHitListPrefsName(uid1))
        assertEquals("hit_list_prefs_user_222", getHitListPrefsName(uid2))
    }

    @Test
    fun testMultipleVisitsToSameCourtPreserved() {
        val historyList = mutableListOf<CourtHistoryItem>()
        val courtId = "banneker_courts"

        val visit1 = CourtHistoryItem(
            visitId = "${courtId}_1000",
            courtId = courtId,
            courtName = "Banneker Courts",
            lastViewedTimestamp = 1000L,
            dateString = "Nov 1, 2026",
            year = 2026, month = 10, day = 1
        )
        val visit2 = CourtHistoryItem(
            visitId = "${courtId}_2000",
            courtId = courtId,
            courtName = "Banneker Courts",
            lastViewedTimestamp = 2000L,
            dateString = "Nov 15, 2026",
            year = 2026, month = 10, day = 15
        )

        historyList.add(0, visit1)
        historyList.add(0, visit2)

        assertEquals(2, historyList.size)
        assertEquals("banneker_courts_2000", historyList[0].visitId)
        assertEquals("banneker_courts_1000", historyList[1].visitId)
    }
}
