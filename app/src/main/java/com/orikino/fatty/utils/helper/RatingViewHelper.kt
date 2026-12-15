package com.orikino.fatty.utils.helper

import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ItemRatingCriteriaBinding
import com.orikino.fatty.domain.model.RatingCriteriaVO
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Fills [container] with one row per criterion: its label on the left and `star` filled stars on the right. */
fun bindRatingCriteria(container: LinearLayout, criteria: List<RatingCriteriaVO>) {
    container.removeAllViews()
    val context = container.context
    val inflater = LayoutInflater.from(context)
    val starSize = (18 * context.resources.displayMetrics.density).toInt()
    criteria.forEach { criterion ->
        val row = ItemRatingCriteriaBinding.inflate(inflater, container, false)
        row.tvCriteria.text = criterion.name
        repeat(criterion.star) {
            row.llStars.addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_star)
                layoutParams = LinearLayout.LayoutParams(starSize, starSize)
            })
        }
        container.addView(row.root)
    }
}

/** The API's "yyyy-MM-dd HH:mm:ss" rating time as "08 Dec 2026 | 11:56 AM"; unparsable text is kept. */
fun formatRatedAt(ratedAt: String?, pattern: String = "dd MMM yyyy | h:mm a"): String {
    if (ratedAt.isNullOrBlank()) return ""
    return try {
        val parsed = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(ratedAt)
        SimpleDateFormat(pattern, Locale.US).format(parsed!!)
    } catch (e: ParseException) {
        ratedAt
    }
}

/** The star chip in a restaurant screen's header: "★ 4.2", or "No review" when unrated. */
fun bindRatingChip(chip: View, star: View, label: TextView, rating: Double) {
    chip.visibility = View.VISIBLE
    if (rating > 0) {
        star.visibility = View.VISIBLE
        label.text = String.format(Locale.US, "%.1f", rating)
    } else {
        star.visibility = View.GONE
        label.setText(R.string.no_review)
    }
}

/** The API's UTC "2026-12-08T11:17:28.000000Z" in the phone's time zone, formatted like [formatRatedAt]. */
fun formatUtcTimestamp(timestamp: String?): String {
    if (timestamp.isNullOrBlank()) return ""
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        parser.timeZone = TimeZone.getTimeZone("UTC")
        val parsed = parser.parse(timestamp) // ignores the fraction and "Z" after the seconds
        SimpleDateFormat("dd MMM yyyy | h:mm a", Locale.US).format(parsed!!)
    } catch (e: ParseException) {
        timestamp
    }
}
