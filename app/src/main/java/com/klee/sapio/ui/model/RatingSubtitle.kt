package com.klee.sapio.ui.model

import android.content.res.Resources
import com.klee.sapio.R
import java.util.Date

fun ratingSubtitle(resources: Resources, rating: Int?, date: Date?): String {
    val label = resources.getString(RatingGroup.of(rating).title)
    val age = relativeDate(date, resources)
    if (age.isEmpty()) {
        return label
    }

    return resources.getString(R.string.rating_subtitle, label, age)
}
