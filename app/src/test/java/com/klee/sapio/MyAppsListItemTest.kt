package com.klee.sapio

import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.ui.model.InstalledAppWithRating
import com.klee.sapio.ui.model.MyAppsListItem
import com.klee.sapio.ui.model.Rating
import com.klee.sapio.ui.model.RatingGroup
import com.klee.sapio.ui.model.toMyAppsListItems
import org.junit.Assert.assertEquals
import org.junit.Test

class MyAppsListItemTest {

    @Test
    fun `lists unusable apps first and unrated apps last`() {
        val perfect = app("Perfect", Rating.GOOD)
        val unrated = app("Unrated", null)
        val unusable = app("Unusable", Rating.BAD)
        val partial = app("Partial", Rating.AVERAGE)

        val items = listOf(perfect, unrated, unusable, partial).toMyAppsListItems()

        assertEquals(
            listOf(
                MyAppsListItem.Header(RatingGroup.UNUSABLE),
                MyAppsListItem.App(unusable),
                MyAppsListItem.Header(RatingGroup.PARTIAL),
                MyAppsListItem.App(partial),
                MyAppsListItem.Header(RatingGroup.PERFECT),
                MyAppsListItem.App(perfect),
                MyAppsListItem.Header(RatingGroup.NOT_RATED),
                MyAppsListItem.App(unrated)
            ),
            items.drop(1)
        )
    }

    @Test
    fun `starts with a summary counting every group`() {
        val items = listOf(
            app("A", Rating.GOOD),
            app("B", Rating.GOOD),
            app("C", Rating.BAD)
        ).toMyAppsListItems()

        val expectedCounts = mapOf(
            RatingGroup.UNUSABLE to 1,
            RatingGroup.PARTIAL to 0,
            RatingGroup.PERFECT to 2,
            RatingGroup.NOT_RATED to 0
        )
        assertEquals(MyAppsListItem.Summary(expectedCounts), items.first())
    }

    @Test
    fun `skips the header of an empty group`() {
        val items = listOf(app("A", Rating.GOOD)).toMyAppsListItems()

        assertEquals(listOf(MyAppsListItem.Header(RatingGroup.PERFECT)), items.filterIsInstance<MyAppsListItem.Header>())
    }

    @Test
    fun `keeps the order of the apps inside a group`() {
        val first = app("B", Rating.GOOD)
        val second = app("A", Rating.GOOD)

        val apps = listOf(first, second).toMyAppsListItems().filterIsInstance<MyAppsListItem.App>()

        assertEquals(listOf(first, second), apps.map { it.app })
    }

    @Test
    fun `returns nothing when there is no app`() {
        assertEquals(emptyList<MyAppsListItem>(), emptyList<InstalledAppWithRating>().toMyAppsListItems())
    }

    private fun app(name: String, rating: Int?): InstalledAppWithRating {
        val installedApp = InstalledApplication(name, "com.$name", versionName = null)
        val evaluation = rating?.let {
            Evaluation(
                name = name,
                packageName = "com.$name",
                iconUrl = null,
                rating = it,
                microg = 0,
                secure = 0,
                updatedAt = null,
                createdAt = null,
                publishedAt = null,
                versionName = null,
                brokenFeatures = null
            )
        }
        return InstalledAppWithRating(installedApp, evaluation)
    }
}
