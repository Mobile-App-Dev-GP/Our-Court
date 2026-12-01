package com.example.ourcourt

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import org.json.JSONArray
import org.json.JSONObject

object CommunityDataStore {
    private const val PREF_NAME = "community_posts_prefs"
    private const val KEY_POSTS = "key_posts_json"
    private const val KEY_REQUESTS = "key_requests_json"
    private const val COLLECTION_NAME = "community_posts"

    private var cachedContext: Context? = null
    val cachedPosts = mutableListOf<PostItem>()
    val cachedPartnerRequests = mutableListOf<PartnerRequestItem>()
    private var isLoaded = false
    private var firestoreListener: ListenerRegistration? = null

    fun init(context: Context) {
        cachedContext = context.applicationContext
        if (!isLoaded) {
            loadFromPrefs(context)
            isLoaded = true
        }
    }

    val allPosts: MutableList<PostItem>
        get() = cachedPosts

    val partnerRequests: MutableList<PartnerRequestItem>
        get() = cachedPartnerRequests

    fun observeCommunityPosts(
        context: Context,
        onUpdated: (List<PostItem>, List<PartnerRequestItem>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        init(context)
        firestoreListener?.remove()

        try {
            firestoreListener = FirebaseFirestore.getInstance()
                .collection(COLLECTION_NAME)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, e ->
                    if (e != null) {
                        onError(e)
                        onUpdated(cachedPosts, cachedPartnerRequests)
                        return@addSnapshotListener
                    }

                    if (snapshot != null) {
                        val postsList = mutableListOf<PostItem>()
                        val requestsList = mutableListOf<PartnerRequestItem>()

                        for (doc in snapshot.documents) {
                            val id = doc.id
                            val postType = doc.getString("postType") ?: "GENERAL"
                            val authorUid = doc.getString("authorUid") ?: ""
                            val initials = doc.getString("initials") ?: "TP"
                            val authorName = doc.getString("authorName") ?: "Tennis Player"
                            val skillBadge = doc.getString("skillBadge") ?: "UTR 5.0"
                            val content = doc.getString("content") ?: ""

                            if (postType == "PARTNER_REQUEST") {
                                val timestamp = doc.getString("timestamp") ?: "Just now"
                                val court = doc.getString("court") ?: doc.getString("courtName") ?: "Local Court"
                                val time = doc.getString("time") ?: "Today, 5:00 PM"
                                val playType = doc.getString("playType") ?: "Casual Rally / Match"

                                requestsList.add(
                                    PartnerRequestItem(
                                        id = id,
                                        authorUid = authorUid,
                                        initials = initials,
                                        authorName = authorName,
                                        timestamp = timestamp,
                                        skillBadge = skillBadge,
                                        content = content,
                                        court = court,
                                        time = time,
                                        playType = playType
                                    )
                                )
                            } else {
                                val timestampCategory = doc.getString("timestampCategory") ?: "Just now · General"
                                val courtName = doc.getString("courtName") ?: doc.getString("court") ?: "Local Court"
                                val commentsCount = doc.getString("commentsCount") ?: "0 comments"

                                postsList.add(
                                    PostItem(
                                        id = id,
                                        authorUid = authorUid,
                                        initials = initials,
                                        authorName = authorName,
                                        skillBadge = skillBadge,
                                        timestampCategory = timestampCategory,
                                        content = content,
                                        courtName = courtName,
                                        commentsCount = commentsCount
                                    )
                                )
                            }
                        }

                        cachedPosts.clear()
                        cachedPosts.addAll(postsList)

                        cachedPartnerRequests.clear()
                        cachedPartnerRequests.addAll(requestsList)

                        saveToPrefs(context)
                        onUpdated(cachedPosts, cachedPartnerRequests)
                    }
                }
        } catch (ex: Exception) {
            onError(ex)
            onUpdated(cachedPosts, cachedPartnerRequests)
        }
    }

    fun addPostToFirestore(
        context: Context,
        post: PostItem,
        onComplete: (Boolean, String?) -> Unit
    ) {
        init(context)
        val data = hashMapOf(
            "postType" to "GENERAL",
            "authorUid" to post.authorUid,
            "initials" to post.initials,
            "authorName" to post.authorName,
            "skillBadge" to post.skillBadge,
            "timestampCategory" to post.timestampCategory,
            "content" to post.content,
            "courtName" to post.courtName,
            "commentsCount" to post.commentsCount,
            "createdAt" to System.currentTimeMillis()
        )

        FirebaseFirestore.getInstance().collection(COLLECTION_NAME)
            .add(data)
            .addOnSuccessListener { docRef ->
                val newPostWithId = post.copy(id = docRef.id)
                cachedPosts.add(0, newPostWithId)
                saveToPrefs(context)
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e("CommunityDataStore", "addPostToFirestore failed: ${e.message}", e)
                onComplete(false, e.localizedMessage)
            }
    }

    fun addOrUpdateCheckInPostInFirestore(
        context: Context,
        postId: String,
        post: PostItem,
        onComplete: (Boolean, String?) -> Unit
    ) {
        init(context)
        val data = hashMapOf(
            "postType" to "GENERAL",
            "authorUid" to post.authorUid,
            "initials" to post.initials,
            "authorName" to post.authorName,
            "skillBadge" to post.skillBadge,
            "timestampCategory" to post.timestampCategory,
            "content" to post.content,
            "courtName" to post.courtName,
            "commentsCount" to post.commentsCount,
            "createdAt" to System.currentTimeMillis()
        )

        FirebaseFirestore.getInstance().collection(COLLECTION_NAME)
            .document(postId)
            .set(data, com.google.firebase.firestore.SetOptions.merge())
            .addOnSuccessListener {
                val newPostWithId = post.copy(id = postId)
                cachedPosts.removeAll { it.id == postId }
                cachedPosts.add(0, newPostWithId)
                saveToPrefs(context)
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e("CommunityDataStore", "addOrUpdateCheckInPostInFirestore failed: ${e.message}", e)
                onComplete(false, e.localizedMessage)
            }
    }

    fun addPartnerRequestToFirestore(
        context: Context,
        request: PartnerRequestItem,
        onComplete: (Boolean, String?) -> Unit
    ) {
        init(context)
        val data = hashMapOf(
            "postType" to "PARTNER_REQUEST",
            "authorUid" to request.authorUid,
            "initials" to request.initials,
            "authorName" to request.authorName,
            "timestamp" to request.timestamp,
            "skillBadge" to request.skillBadge,
            "content" to request.content,
            "court" to request.court,
            "courtName" to request.court,
            "time" to request.time,
            "playType" to request.playType,
            "createdAt" to System.currentTimeMillis()
        )

        FirebaseFirestore.getInstance().collection(COLLECTION_NAME)
            .add(data)
            .addOnSuccessListener { docRef ->
                val newReqWithId = request.copy(id = docRef.id)
                cachedPartnerRequests.add(0, newReqWithId)
                saveToPrefs(context)
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e("CommunityDataStore", "addPartnerRequestToFirestore failed: ${e.message}", e)
                onComplete(false, e.localizedMessage)
            }
    }

    fun deletePostFromFirestore(
        context: Context,
        postId: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        init(context)
        if (postId.isBlank()) {
            cachedPosts.removeAll { it.id.isBlank() }
            cachedPartnerRequests.removeAll { it.id.isBlank() }
            saveToPrefs(context)
            onComplete(true, null)
            return
        }

        FirebaseFirestore.getInstance().collection(COLLECTION_NAME)
            .document(postId)
            .delete()
            .addOnSuccessListener {
                cachedPosts.removeAll { it.id == postId }
                cachedPartnerRequests.removeAll { it.id == postId }
                saveToPrefs(context)
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e("CommunityDataStore", "deletePostFromFirestore failed: ${e.message}", e)
                onComplete(false, e.localizedMessage)
            }
    }

    fun addOrUpdatePost(context: Context, newPost: PostItem) {
        init(context)
        val existingIndex = cachedPosts.indexOfFirst { it.authorName == newPost.authorName && it.courtName == newPost.courtName }
        if (existingIndex >= 0) {
            cachedPosts[existingIndex] = newPost
        } else {
            cachedPosts.add(0, newPost)
        }
        saveToPrefs(context)
    }

    private fun loadFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonStr = prefs.getString(KEY_POSTS, null)
        cachedPosts.clear()
        if (jsonStr != null) {
            try {
                val jsonArray = JSONArray(jsonStr)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    cachedPosts.add(
                        PostItem(
                            id = obj.optString("id", ""),
                            authorUid = obj.optString("authorUid", ""),
                            initials = obj.optString("initials", "TP"),
                            authorName = obj.optString("authorName", "Tennis Player"),
                            skillBadge = obj.optString("skillBadge", "UTR 5.0"),
                            timestampCategory = obj.optString("timestampCategory", "Just now · General"),
                            content = obj.optString("content", ""),
                            courtName = obj.optString("courtName", "Local Court"),
                            commentsCount = obj.optString("commentsCount", "0 comments")
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        val reqsStr = prefs.getString(KEY_REQUESTS, null)
        cachedPartnerRequests.clear()
        if (reqsStr != null) {
            try {
                val jsonArray = JSONArray(reqsStr)
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    cachedPartnerRequests.add(
                        PartnerRequestItem(
                            id = obj.optString("id", ""),
                            authorUid = obj.optString("authorUid", ""),
                            initials = obj.optString("initials", "TP"),
                            authorName = obj.optString("authorName", "Tennis Player"),
                            timestamp = obj.optString("timestamp", "Just now"),
                            skillBadge = obj.optString("skillBadge", "UTR 5.0"),
                            content = obj.optString("content", ""),
                            court = obj.optString("court", "Local Court"),
                            time = obj.optString("time", "Today, 5:00 PM"),
                            playType = obj.optString("playType", "Casual Rally / Match")
                        )
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveToPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val jsonArray = JSONArray()
        for (item in cachedPosts) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("authorUid", item.authorUid)
                put("initials", item.initials)
                put("authorName", item.authorName)
                put("skillBadge", item.skillBadge)
                put("timestampCategory", item.timestampCategory)
                put("content", item.content)
                put("courtName", item.courtName)
                put("commentsCount", item.commentsCount)
            }
            jsonArray.put(obj)
        }

        val reqArray = JSONArray()
        for (item in cachedPartnerRequests) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("authorUid", item.authorUid)
                put("initials", item.initials)
                put("authorName", item.authorName)
                put("timestamp", item.timestamp)
                put("skillBadge", item.skillBadge)
                put("content", item.content)
                put("court", item.court)
                put("time", item.time)
                put("playType", item.playType)
            }
            reqArray.put(obj)
        }

        prefs.edit()
            .putString(KEY_POSTS, jsonArray.toString())
            .putString(KEY_REQUESTS, reqArray.toString())
            .apply()
    }

    fun clearAll(context: Context) {
        cachedPosts.clear()
        cachedPartnerRequests.clear()
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
}
