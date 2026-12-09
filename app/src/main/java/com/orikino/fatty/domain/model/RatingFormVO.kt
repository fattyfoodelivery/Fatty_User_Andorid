package com.orikino.fatty.domain.model

// The rating form the backend builds for an order. Parsed by Moshi's reflective adapter, which
// matches JSON keys by property name, so these are named exactly as the API sends them.

/** A name in the three app languages. The API has used both "my"/"zh" and "mm"/"ch" as keys. */
data class LocalizedNameVO(
    var en: String? = null,
    var my: String? = null,
    var zh: String? = null,
    var mm: String? = null,
    var ch: String? = null
) {
    /** The name for the app language ("en", "zh", otherwise Burmese), falling back to English. */
    fun forLanguage(language: String?): String {
        val localized = when (language) {
            "en" -> en
            "zh" -> zh ?: ch
            else -> my ?: mm
        }
        return localized?.takeIf { it.isNotBlank() } ?: en.orEmpty()
    }
}

/** One thing to score, e.g. TASTE. */
data class RatingSectionVO(
    var rating_service_id: Int = 0,
    var name: LocalizedNameVO? = null,
    var code: String? = null,
    /** File name in the `rating-service` image folder; null when the section has no image. */
    var image: String? = null,
    var sequence_id: Int = 0
)

data class RatingTargetInfoVO(
    var id: Int = 0,
    var name: String? = null,
    var profile_image: String? = null
)

data class ExistingRatingDetailVO(
    var rating_service_id: Int = 0,
    var service_name: LocalizedNameVO? = null,
    var stars: Int = 0
)

/** What the customer already gave a target. */
data class ExistingRatingVO(
    var order_rating_id: String? = null,
    var average_rating: Double = 0.0,
    /** UTC, e.g. "2026-12-08T11:17:28.000000Z" */
    var created_at: String? = null,
    var details: List<ExistingRatingDetailVO>? = null
)

/** The restaurant or rider to be rated. */
data class RatingFormTargetVO(
    var target_type: String? = null,
    var target_id: Int = 0,
    var info: RatingTargetInfoVO? = null,
    var can_rate: Boolean = false,
    var is_rated: Boolean = false,
    var rating_sections: List<RatingSectionVO>? = null,
    var existing_rating: ExistingRatingVO? = null
) {
    /** Whether this target should appear on the form. */
    val isRatable: Boolean get() = can_rate && !is_rated && !rating_sections.isNullOrEmpty()
}

data class RatingFormVO(
    var order_id: Int = 0,
    /** "FOOD" or "PARCEL" */
    var order_type: String? = null,
    var order_status_id: Int = 0,
    var can_rate: Boolean = false,
    var rider: RatingFormTargetVO? = null,
    var restaurant: RatingFormTargetVO? = null
)
