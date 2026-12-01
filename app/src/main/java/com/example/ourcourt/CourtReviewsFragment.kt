package com.example.ourcourt

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CourtReviewsFragment : Fragment() {

    private var courtId: String = ""
    private var courtName: String = ""

    private lateinit var tvCourtName: TextView
    private lateinit var tvSummary: TextView
    private lateinit var tvEmpty: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var btnLeaveReview: MaterialButton

    private val reviewsList = mutableListOf<CourtReview>()
    private lateinit var adapter: CourtReviewsAdapter

    companion object {
        fun newInstance(courtId: String, courtName: String): CourtReviewsFragment {
            val fragment = CourtReviewsFragment()
            val args = Bundle().apply {
                putString("court_id", courtId)
                putString("court_name", courtName)
            }
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let {
            courtId = it.getString("court_id", "")
            courtName = it.getString("court_name", "Tennis Court")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_court_reviews, container, false)

        val btnBack = view.findViewById<View>(R.id.btn_back)
        tvCourtName = view.findViewById(R.id.tv_court_name)
        tvSummary = view.findViewById(R.id.tv_reviews_summary)
        tvEmpty = view.findViewById(R.id.tv_empty_reviews)
        recyclerView = view.findViewById(R.id.recycler_reviews)
        btnLeaveReview = view.findViewById(R.id.btn_leave_review_footer)

        btnBack.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        tvCourtName.text = courtName

        adapter = CourtReviewsAdapter(reviewsList)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        btnLeaveReview.setOnClickListener {
            val item = CourtItem(
                id = courtId,
                name = courtName,
                rating = "5.0",
                distance = "0.2 mi",
                details = courtName,
                surface = "Tennis Court",
                isOpen = true,
                address = "Washington, DC"
            )
            val fragment = LeaveReviewFragment()
            val bundle = Bundle().apply {
                putSerializable("court_item", item)
            }
            fragment.arguments = bundle
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack("LeaveReview")
                .commit()
        }

        loadReviews()

        return view
    }

    override fun onResume() {
        super.onResume()
        loadReviews()
    }

    private fun loadReviews() {
        val reviews = ReviewDataStore.getReviews(courtId)
        reviewsList.clear()
        reviewsList.addAll(reviews)
        adapter.notifyDataSetChanged()

        val count = reviews.size
        val avg = ReviewDataStore.getAverageRating(courtId)

        if (avg != null && count > 0) {
            tvSummary.text = String.format(Locale.US, "Our Court Rating: ★ %.1f (%d %s)", avg, count, if (count == 1) "review" else "reviews")
        } else {
            tvSummary.text = "Our Court Rating: Unrated"
        }

        if (count == 0) {
            recyclerView.visibility = View.GONE
            tvEmpty.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            tvEmpty.visibility = View.GONE
        }
    }
}

class CourtReviewsAdapter(
    private val reviews: List<CourtReview>
) : RecyclerView.Adapter<CourtReviewsAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val initials: TextView = itemView.findViewById(R.id.tv_review_initials)
        val authorName: TextView = itemView.findViewById(R.id.tv_review_author)
        val date: TextView = itemView.findViewById(R.id.tv_review_date)
        val ratingStars: TextView = itemView.findViewById(R.id.tv_review_rating_stars)
        val comment: TextView = itemView.findViewById(R.id.tv_review_comment)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_court_review, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val review = reviews[position]
        holder.authorName.text = review.authorName

        val initials = if (review.authorName.isNotBlank()) {
            val parts = review.authorName.trim().split(" ")
            if (parts.size >= 2) "${parts[0].take(1)}${parts[1].take(1)}".uppercase() else review.authorName.take(2).uppercase()
        } else "AR"
        holder.initials.text = initials

        val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        holder.date.text = sdf.format(Date(review.timestamp))
        holder.ratingStars.text = "★ ${review.rating}.0"
        holder.comment.text = review.reviewText
    }

    override fun getItemCount(): Int = reviews.size
}
