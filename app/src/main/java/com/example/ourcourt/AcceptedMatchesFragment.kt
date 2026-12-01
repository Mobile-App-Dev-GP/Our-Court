package com.example.ourcourt

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AcceptedMatchesFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var tvCountLabel: TextView
    private lateinit var tvEmpty: TextView

    private val acceptedMatches = mutableListOf<PartnerRequestItem>()
    private lateinit var adapter: AcceptedMatchesAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_accepted_matches, container, false)

        val btnBack = view.findViewById<View>(R.id.btn_back)
        tvCountLabel = view.findViewById(R.id.tv_accepted_count_label)
        tvEmpty = view.findViewById(R.id.tv_empty_accepted)
        recyclerView = view.findViewById(R.id.recycler_accepted_matches)

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        adapter = AcceptedMatchesAdapter(acceptedMatches) { item ->
            AcceptedMatchesManager.removeMatch(requireContext(), item)
            loadData()
        }

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        loadData()

        return view
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val list = AcceptedMatchesManager.getAcceptedMatches(requireContext())
        acceptedMatches.clear()
        acceptedMatches.addAll(list)
        adapter.notifyDataSetChanged()

        val count = list.size
        tvCountLabel.text = if (count == 1) "1 match" else "$count matches"
        if (count == 0) {
            recyclerView.visibility = View.GONE
            tvEmpty.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            tvEmpty.visibility = View.GONE
        }
    }
}

class AcceptedMatchesAdapter(
    private val items: List<PartnerRequestItem>,
    private val onUnacceptClicked: (PartnerRequestItem) -> Unit
) : RecyclerView.Adapter<AcceptedMatchesAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val initials: TextView = itemView.findViewById(R.id.tv_avatar_initials)
        val authorName: TextView = itemView.findViewById(R.id.tv_author_name)
        val timestamp: TextView = itemView.findViewById(R.id.tv_timestamp)
        val skillBadge: TextView = itemView.findViewById(R.id.tv_skill_badge)
        val content: TextView = itemView.findViewById(R.id.tv_post_content)
        val court: TextView = itemView.findViewById(R.id.tv_req_court)
        val time: TextView = itemView.findViewById(R.id.tv_req_time)
        val playType: TextView = itemView.findViewById(R.id.tv_req_playtype)
        val btnAccept: com.google.android.material.button.MaterialButton = itemView.findViewById(R.id.btn_accept_match)
        val btnMessage: com.google.android.material.button.MaterialButton = itemView.findViewById(R.id.btn_message_partner)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_partner_request, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.initials.text = item.initials
        holder.authorName.text = item.authorName
        holder.timestamp.text = item.timestamp
        holder.skillBadge.text = item.skillBadge
        holder.content.text = item.content
        holder.court.text = item.court
        holder.time.text = item.time
        holder.playType.text = item.playType

        // Style Accept Match button as inverted "Accepted" button
        holder.btnAccept.text = "Accepted"
        holder.btnAccept.setBackgroundColor(android.graphics.Color.parseColor("#FFFFFF"))
        holder.btnAccept.setTextColor(android.graphics.Color.parseColor("#272727"))
        holder.btnAccept.setStrokeColorResource(android.R.color.black)
        holder.btnAccept.strokeWidth = (1 * holder.itemView.resources.displayMetrics.density).toInt()

        holder.btnAccept.setOnClickListener {
            onUnacceptClicked(item)
        }
    }

    override fun getItemCount(): Int = items.size
}
