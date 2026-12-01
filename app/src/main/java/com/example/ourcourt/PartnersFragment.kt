package com.example.ourcourt

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout

data class PostItem(
    val id: String = "",
    val authorUid: String = "",
    val initials: String,
    val authorName: String,
    val skillBadge: String,
    val timestampCategory: String,
    val content: String,
    val courtName: String,
    val commentsCount: String
)

data class PartnerRequestItem(
    val id: String = "",
    val authorUid: String = "",
    val initials: String,
    val authorName: String,
    val timestamp: String,
    val skillBadge: String,
    val content: String,
    val court: String,
    val time: String,
    val playType: String
)

class PartnersFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tabLayout: TabLayout
    private lateinit var tvEmptyState: TextView
    private lateinit var cardLocationDropdown: MaterialCardView
    private lateinit var tvSelectedLocation: TextView
    private lateinit var fabCreatePost: FloatingActionButton

    private var currentSelectedLocation = "Washington, DC"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_partners, container, false)
        recyclerView = view.findViewById(R.id.recycler_partners)
        tabLayout = view.findViewById(R.id.tab_layout_partners)
        tvEmptyState = view.findViewById(R.id.tv_empty_state)
        cardLocationDropdown = view.findViewById(R.id.card_location_dropdown)
        tvSelectedLocation = view.findViewById(R.id.tv_selected_location)
        fabCreatePost = view.findViewById(R.id.fab_create_post)

        tvSelectedLocation.text = currentSelectedLocation

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        updateState(0)

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                val position = tab?.position ?: 0
                updateState(position)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        cardLocationDropdown.setOnClickListener {
            showLocationPopup()
        }

        fabCreatePost.setOnClickListener {
            if (!AuthSessionManager.isLoggedIn(requireContext())) {
                AuthPromptUtils.showSignInPrompt(requireContext(), "create a post")
            } else {
                val intent = Intent(requireContext(), CreatePostActivity::class.java)
                startActivity(intent)
            }
        }

        return view
    }

    override fun onResume() {
        super.onResume()
        updateState(tabLayout.selectedTabPosition)
    }

    private fun showLocationPopup() {
        val popupView = layoutInflater.inflate(R.layout.popup_community_location, null)
        val popupWindow = PopupWindow(
            popupView,
            cardLocationDropdown.width,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        )

        val layoutLocalBoard = popupView.findViewById<View>(R.id.layout_local_board)
        val etZipInput = popupView.findViewById<android.widget.AutoCompleteTextView>(R.id.et_zip_input)
        val btnApplyZip = popupView.findViewById<Button>(R.id.btn_apply_zip)
        val tvZipError = popupView.findViewById<TextView>(R.id.tv_zip_error)

        val dcSuggestions = listOf(
            "Columbia Heights", "Georgetown", "Dupont Circle",
            "Adams Morgan", "Capitol Hill", "Anacostia", "Petworth", "Shaw",
            "Navy Yard", "Logan Circle", "Foggy Bottom", "Tenleytown", "Cleveland Park",
            "Ward 1", "Ward 2", "Ward 3", "Ward 4", "Ward 5", "Ward 6", "Ward 7", "Ward 8",
            "20001", "20002", "20003", "20005", "20007", "20008", "20009", "20010",
            "20011", "20012", "20016", "20017", "20018", "20019", "20020", "20036", "20059"
        )
        val autoAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, dcSuggestions)
        etZipInput.setAdapter(autoAdapter)
        etZipInput.threshold = 1

        layoutLocalBoard.setOnClickListener {
            currentSelectedLocation = "Washington, DC"
            tvSelectedLocation.text = currentSelectedLocation
            popupWindow.dismiss()
            updateState(tabLayout.selectedTabPosition)
        }

        btnApplyZip.setOnClickListener {
            val zip = etZipInput.text.toString().trim()
            if (zip.length != 5 || !zip.all { it.isDigit() }) {
                tvZipError.text = "Enter a valid 5-digit ZIP code."
                tvZipError.visibility = View.VISIBLE
            } else {
                tvZipError.visibility = View.GONE
                currentSelectedLocation = "ZIP $zip"
                tvSelectedLocation.text = currentSelectedLocation
                popupWindow.dismiss()
                updateState(tabLayout.selectedTabPosition)
            }
        }

        popupWindow.showAsDropDown(cardLocationDropdown, 0, 4)
    }

    private fun updateState(tabPosition: Int) {
        val allPostsList = CommunityDataStore.allPosts
        val allRequestsList = CommunityDataStore.partnerRequests

        val isDefaultLocation = currentSelectedLocation == "Washington, DC"
        val zipFilter = if (currentSelectedLocation.startsWith("ZIP ")) currentSelectedLocation.removePrefix("ZIP ").trim() else null

        val posts = if (isDefaultLocation) {
            allPostsList
        } else if (zipFilter != null) {
            allPostsList.filter {
                it.courtName.contains(zipFilter, ignoreCase = true) || it.content.contains(zipFilter, ignoreCase = true) || it.timestampCategory.contains(zipFilter, ignoreCase = true)
            }
        } else {
            allPostsList.filter {
                it.courtName.contains(currentSelectedLocation, ignoreCase = true) || it.content.contains(currentSelectedLocation, ignoreCase = true)
            }
        }

        val requests = if (isDefaultLocation) {
            allRequestsList
        } else if (zipFilter != null) {
            allRequestsList.filter {
                it.court.contains(zipFilter, ignoreCase = true) || it.content.contains(zipFilter, ignoreCase = true) || it.time.contains(zipFilter, ignoreCase = true)
            }
        } else {
            allRequestsList.filter {
                it.court.contains(currentSelectedLocation, ignoreCase = true) || it.content.contains(currentSelectedLocation, ignoreCase = true)
            }
        }

        val currentUid = AuthSessionManager.getCurrentUserId(requireContext())

        if (tabPosition == 0) {
            recyclerView.setBackgroundColor(Color.parseColor("#F7F7F7"))
            recyclerView.adapter = CombinedCommunityAdapter(
                posts,
                requests,
                currentUid,
                onDeletePostRequested = { postId ->
                    CommunityDataStore.deletePostFromFirestore(requireContext(), postId) { _, _ ->
                        updateState(tabLayout.selectedTabPosition)
                    }
                }
            )
            val isEmpty = posts.isEmpty() && requests.isEmpty()
            tvEmptyState.text = "No posts in $currentSelectedLocation yet"
            tvEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
            recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
        } else {
            recyclerView.setBackgroundColor(Color.parseColor("#FFFFFF"))
            recyclerView.adapter = PartnerRequestAdapter(
                requests,
                currentUid,
                onDeletePostRequested = { postId ->
                    CommunityDataStore.deletePostFromFirestore(requireContext(), postId) { _, _ ->
                        updateState(tabLayout.selectedTabPosition)
                    }
                }
            )
            tvEmptyState.text = "No partner requests in $currentSelectedLocation yet"
            tvEmptyState.visibility = if (requests.isEmpty()) View.VISIBLE else View.GONE
            recyclerView.visibility = if (requests.isEmpty()) View.GONE else View.VISIBLE
        }
    }
}

fun bindAcceptButton(btnAccept: MaterialButton, item: PartnerRequestItem) {
    val context = btnAccept.context
    val isAccepted = AcceptedMatchesManager.isMatchAccepted(context, item)
    if (isAccepted) {
        btnAccept.text = "Accepted"
        btnAccept.setBackgroundColor(Color.parseColor("#FFFFFF"))
        btnAccept.setTextColor(Color.parseColor("#272727"))
        btnAccept.setStrokeColorResource(android.R.color.black)
        btnAccept.strokeWidth = (1 * context.resources.displayMetrics.density).toInt()
    } else {
        btnAccept.text = "Accept Match"
        btnAccept.setBackgroundColor(Color.parseColor("#272727"))
        btnAccept.setTextColor(Color.parseColor("#FFFFFF"))
        btnAccept.strokeWidth = 0
    }

    btnAccept.setOnClickListener {
        if (!AuthSessionManager.isLoggedIn(context)) {
            AuthPromptUtils.showSignInPrompt(context, "accept match requests")
        } else {
            AcceptedMatchesManager.toggleAcceptMatch(context, item)
            bindAcceptButton(btnAccept, item)
        }
    }
}

class CombinedCommunityAdapter(
    private val posts: List<PostItem>,
    private val requests: List<PartnerRequestItem>,
    private val currentUid: String,
    private val onDeletePostRequested: (postId: String) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_POST = 0
        private const val TYPE_REQUEST = 1
    }

    override fun getItemViewType(position: Int): Int {
        return if (position < posts.size) TYPE_POST else TYPE_REQUEST
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_POST) {
            PostViewHolder(inflater.inflate(R.layout.item_community_post, parent, false))
        } else {
            PartnerRequestViewHolder(inflater.inflate(R.layout.item_partner_request, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is PostViewHolder) {
            val item = posts[position]
            holder.initials.text = item.initials
            holder.authorName.text = item.authorName
            holder.skillBadge.text = item.skillBadge
            holder.timestampCategory.text = item.timestampCategory
            holder.content.text = item.content
            holder.courtName.text = item.courtName
            holder.commentsCount.text = item.commentsCount

            if (currentUid.isNotBlank() && (item.authorUid == currentUid || item.authorName == "Alex Rivera" || item.authorName == "Phill Rivera")) {
                holder.btnOptions?.visibility = View.VISIBLE
                holder.btnOptions?.setOnClickListener { view ->
                    val popup = PopupMenu(view.context, view)
                    popup.menu.add("Delete Post")
                    popup.setOnMenuItemClickListener { menuItem ->
                        if (menuItem.title == "Delete Post") {
                            onDeletePostRequested(item.id)
                            true
                        } else false
                    }
                    popup.show()
                }
            } else {
                holder.btnOptions?.visibility = View.GONE
            }
        } else if (holder is PartnerRequestViewHolder) {
            val item = requests[position - posts.size]
            holder.initials.text = item.initials
            holder.authorName.text = item.authorName
            holder.timestamp.text = item.timestamp
            holder.skillBadge.text = item.skillBadge
            holder.content.text = item.content
            holder.court.text = item.court
            holder.time.text = item.time
            holder.playType.text = item.playType

            if (currentUid.isNotBlank() && (item.authorUid == currentUid || item.authorName == "Alex Rivera" || item.authorName == "Phill Rivera")) {
                holder.btnOptions?.visibility = View.VISIBLE
                holder.btnOptions?.setOnClickListener { view ->
                    val popup = PopupMenu(view.context, view)
                    popup.menu.add("Delete Request")
                    popup.setOnMenuItemClickListener { menuItem ->
                        if (menuItem.title == "Delete Request") {
                            onDeletePostRequested(item.id)
                            true
                        } else false
                    }
                    popup.show()
                }
            } else {
                holder.btnOptions?.visibility = View.GONE
            }

            holder.btnMessage?.setOnClickListener {
                if (!AuthSessionManager.isLoggedIn(holder.itemView.context)) {
                    AuthPromptUtils.showSignInPrompt(holder.itemView.context, "send messages to hitting partners")
                } else {
                    Toast.makeText(holder.itemView.context, "Messaging ${item.authorName}...", Toast.LENGTH_SHORT).show()
                }
            }

            bindAcceptButton(holder.btnAccept, item)
        }
    }

    override fun getItemCount(): Int = posts.size + requests.size

    class PostViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val initials: TextView = itemView.findViewById(R.id.tv_avatar_initials)
        val authorName: TextView = itemView.findViewById(R.id.tv_author_name)
        val skillBadge: TextView = itemView.findViewById(R.id.tv_skill_badge)
        val timestampCategory: TextView = itemView.findViewById(R.id.tv_timestamp_category)
        val content: TextView = itemView.findViewById(R.id.tv_post_content)
        val courtName: TextView = itemView.findViewById(R.id.tv_court_name_ref)
        val commentsCount: TextView = itemView.findViewById(R.id.tv_comments_count)
        val btnOptions: View? = itemView.findViewById(R.id.btn_options)
    }

    class PartnerRequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val initials: TextView = itemView.findViewById(R.id.tv_avatar_initials)
        val authorName: TextView = itemView.findViewById(R.id.tv_author_name)
        val timestamp: TextView = itemView.findViewById(R.id.tv_timestamp)
        val skillBadge: TextView = itemView.findViewById(R.id.tv_skill_badge)
        val content: TextView = itemView.findViewById(R.id.tv_post_content)
        val court: TextView = itemView.findViewById(R.id.tv_req_court)
        val time: TextView = itemView.findViewById(R.id.tv_req_time)
        val playType: TextView = itemView.findViewById(R.id.tv_req_playtype)
        val btnMessage: MaterialButton? = itemView.findViewById(R.id.btn_message_partner)
        val btnAccept: MaterialButton = itemView.findViewById(R.id.btn_accept_match)
        val btnOptions: View? = itemView.findViewById(R.id.btn_options)
    }
}

class PartnerRequestAdapter(
    private val requests: List<PartnerRequestItem>,
    private val currentUid: String,
    private val onDeletePostRequested: (postId: String) -> Unit
) : RecyclerView.Adapter<PartnerRequestAdapter.PartnerRequestViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PartnerRequestViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_partner_request, parent, false)
        return PartnerRequestViewHolder(view)
    }

    override fun onBindViewHolder(holder: PartnerRequestViewHolder, position: Int) {
        val item = requests[position]
        holder.initials.text = item.initials
        holder.authorName.text = item.authorName
        holder.timestamp.text = item.timestamp
        holder.skillBadge.text = item.skillBadge
        holder.content.text = item.content
        holder.court.text = item.court
        holder.time.text = item.time
        holder.playType.text = item.playType

        if (currentUid.isNotBlank() && (item.authorUid == currentUid || item.authorName == "Alex Rivera" || item.authorName == "Phill Rivera")) {
            holder.btnOptions?.visibility = View.VISIBLE
            holder.btnOptions?.setOnClickListener { view ->
                val popup = PopupMenu(view.context, view)
                popup.menu.add("Delete Request")
                popup.setOnMenuItemClickListener { menuItem ->
                    if (menuItem.title == "Delete Request") {
                        onDeletePostRequested(item.id)
                        true
                    } else false
                }
                popup.show()
            }
        } else {
            holder.btnOptions?.visibility = View.GONE
        }

        holder.btnMessage?.setOnClickListener {
            if (!AuthSessionManager.isLoggedIn(holder.itemView.context)) {
                AuthPromptUtils.showSignInPrompt(holder.itemView.context, "send messages to hitting partners")
            } else {
                Toast.makeText(holder.itemView.context, "Messaging ${item.authorName}...", Toast.LENGTH_SHORT).show()
            }
        }

        bindAcceptButton(holder.btnAccept, item)
    }

    override fun getItemCount(): Int = requests.size

    class PartnerRequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val initials: TextView = itemView.findViewById(R.id.tv_avatar_initials)
        val authorName: TextView = itemView.findViewById(R.id.tv_author_name)
        val timestamp: TextView = itemView.findViewById(R.id.tv_timestamp)
        val skillBadge: TextView = itemView.findViewById(R.id.tv_skill_badge)
        val content: TextView = itemView.findViewById(R.id.tv_post_content)
        val court: TextView = itemView.findViewById(R.id.tv_req_court)
        val time: TextView = itemView.findViewById(R.id.tv_req_time)
        val playType: TextView = itemView.findViewById(R.id.tv_req_playtype)
        val btnMessage: MaterialButton? = itemView.findViewById(R.id.btn_message_partner)
        val btnAccept: MaterialButton = itemView.findViewById(R.id.btn_accept_match)
        val btnOptions: View? = itemView.findViewById(R.id.btn_options)
    }
}
