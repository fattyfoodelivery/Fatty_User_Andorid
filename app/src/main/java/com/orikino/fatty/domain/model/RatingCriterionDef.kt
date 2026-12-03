package com.orikino.fatty.domain.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/** One thing the user scores on the Rate Your Experience screen (e.g. "Taste"). */
data class RatingCriterionDef(
    /** Stable key, unique across the screen (e.g. "restaurant_taste"). */
    val key: String,
    @StringRes val labelRes: Int,
    /** Small icon before the label; null until the icon assets are added. */
    @DrawableRes val iconRes: Int? = null
)
