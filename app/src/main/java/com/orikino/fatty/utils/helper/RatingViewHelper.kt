package com.orikino.fatty.utils.helper

import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import com.orikino.fatty.R
import com.orikino.fatty.databinding.ItemRatingCriteriaBinding
import com.orikino.fatty.domain.model.RatingCriteriaVO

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
