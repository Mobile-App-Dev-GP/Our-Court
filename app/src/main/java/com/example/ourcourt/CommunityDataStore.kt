package com.example.ourcourt

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object CommunityDataStore {
    private const val PREF_NAME = "community_posts_prefs"
    private const val KEY_POSTS = "key_posts_json"

    private var cachedContext: Context? = null
    private val cachedPosts = mutableListOf<PostItem>()
    private var isLoaded = false

    fun init(context: Context) {
        cachedContext = context.applicationContext
        if (!isLoaded) {
            loadFromPrefs(context)
            isLoaded = true
        }
    }

    val allPosts: MutableList<PostItem>
        get() {
            cachedContext?.let { if (!isLoaded) { loadFromPrefs(it); isLoaded = true } }
            return object : MutableList<PostItem> by cachedPosts {
                override fun add(element: PostItem): Boolean {
                    val res = cachedPosts.add(element)
                    cachedContext?.let { saveToPrefs(it) }
                    return res
                }
                override fun add(index: Int, element: PostItem) {
                    cachedPosts.add(index, element)
                    cachedContext?.let { saveToPrefs(it) }
                }
                override fun addAll(elements: Collection<PostItem>): Boolean {
                    val res = cachedPosts.addAll(elements)
                    cachedContext?.let { saveToPrefs(it) }
                    return res
                }
                override fun addAll(index: Int, elements: Collection<PostItem>): Boolean {
                    val res = cachedPosts.addAll(index, elements)
                    cachedContext?.let { saveToPrefs(it) }
                    return res
                }
                override fun remove(element: PostItem): Boolean {
                    val res = cachedPosts.remove(element)
                    cachedContext?.let { saveToPrefs(it) }
                    return res
                }
                override fun removeAt(index: Int): PostItem {
                    val res = cachedPosts.removeAt(index)
                    cachedContext?.let { saveToPrefs(it) }
                    return res
                }
                override fun clear() {
                    cachedPosts.clear()
                    cachedContext?.let { saveToPrefs(it) }
                }
                override fun set(index: Int, element: PostItem): PostItem {
                    val res = cachedPosts.set(index, element)
                    cachedContext?.let { saveToPrefs(it) }
                    return res
                }
            }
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
                            initials = obj.getString("initials"),
                            authorName = obj.getString("authorName"),
                            skillBadge = obj.getString("skillBadge"),
                            timestampCategory = obj.getString("timestampCategory"),
                            content = obj.getString("content"),
                            courtName = obj.getString("courtName"),
                            commentsCount = obj.getString("commentsCount")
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
        prefs.edit().putString(KEY_POSTS, jsonArray.toString()).apply()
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

    val partnerRequests = mutableListOf<PartnerRequestItem>()
}
