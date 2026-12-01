package com.example.ourcourt

import android.content.Context
import com.google.firebase.auth.FirebaseAuth

object AuthSessionManager {
    private const val PREF_NAME = "auth_session_prefs"
    private const val KEY_IS_LOGGED_IN = "key_is_logged_in"
    private const val KEY_CURRENT_USER_ID = "key_current_user_id"

    fun isLoggedIn(context: Context): Boolean {
        val firebaseUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Throwable) { null }
        if (firebaseUser != null) {
            return true
        }
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    fun setLoggedIn(context: Context, loggedIn: Boolean) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_IS_LOGGED_IN, loggedIn).apply()
    }

    fun getCurrentUserId(context: Context): String {
        val firebaseUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Throwable) { null }
        if (firebaseUser != null) {
            return firebaseUser.uid
        }
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_CURRENT_USER_ID, "alex_rivera") ?: "alex_rivera"
    }

    fun setCurrentUserId(context: Context, userId: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CURRENT_USER_ID, userId).apply()
    }

    fun logout(context: Context) {
        signOut(context)
    }

    fun signOut(context: Context) {
        try {
            FirebaseAuth.getInstance().signOut()
        } catch (_: Throwable) {}
        setLoggedIn(context, false)
        setCurrentUserId(context, "")

        // Clear all in-memory caches and local stores on sign-out or account switch
        ReviewDataStore.clearAll()
        CommunityDataStore.clearAll(context)
        AcceptedMatchesManager.clearAll(context)
        HitListDataStore.clearAll(context)
        SavedCourtsManager.clearAll(context)
        CourtHistoryManager.clearAll(context)
        CheckInDataStore.clearAll(context)
    }
}
