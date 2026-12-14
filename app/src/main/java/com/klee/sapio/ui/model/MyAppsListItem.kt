package com.klee.sapio.ui.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.klee.sapio.R

sealed class MyAppsListItem {

    data class Summary(val counts: Map<RatingGroup, Int>) : MyAppsListItem()

    data class Header(val group: RatingGroup) : MyAppsListItem()

    data class App(val app: InstalledAppWithRating) : MyAppsListItem()
}

enum class RatingGroup(@StringRes val title: Int, @DrawableRes val icon: Int) {
    UNUSABLE(R.string.bad_short, R.drawable.ic_status_red),
    PARTIAL(R.string.average_short, R.drawable.ic_status_yellow),
    PERFECT(R.string.good_short, R.drawable.ic_status_green),
    NOT_RATED(R.string.not_rated, R.drawable.ic_add);

    companion object {

        fun of(app: InstalledAppWithRating): RatingGroup {
            return of(app.evaluation?.rating)
        }

        fun of(rating: Int?): RatingGroup {
            return when (rating) {
                null -> NOT_RATED
                Rating.GOOD -> PERFECT
                Rating.AVERAGE -> PARTIAL
                else -> UNUSABLE
            }
        }
    }
}

fun List<InstalledAppWithRating>.toMyAppsListItems(): List<MyAppsListItem> {
    if (isEmpty()) {
        return emptyList()
    }

    val appsByGroup = groupBy { RatingGroup.of(it) }
    val counts = RatingGroup.entries.associateWith { appsByGroup[it].orEmpty().size }

    return listOf(MyAppsListItem.Summary(counts)) + RatingGroup.entries.flatMap { group ->
        sectionOf(group, appsByGroup[group].orEmpty())
    }
}

private fun sectionOf(group: RatingGroup, apps: List<InstalledAppWithRating>): List<MyAppsListItem> {
    if (apps.isEmpty()) {
        return emptyList()
    }

    return listOf(MyAppsListItem.Header(group)) + apps.map { MyAppsListItem.App(it) }
}
