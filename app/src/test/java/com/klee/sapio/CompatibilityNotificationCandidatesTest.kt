package com.klee.sapio

import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.EvaluationRating
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.work.CompatibilityNotificationCandidates
import com.klee.sapio.work.CompatibilityNotificationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

class CompatibilityNotificationCandidatesTest {

    private val oldApp = app("old")
    private val recentApp = app("recent")
    private val newApp = app("new")
    private val badApp = app("bad")
    private val averageApp = app("average")

    @Test
    fun `incompatible app prefers an unusable app over a partial one`() {
        val candidates = CompatibilityNotificationCandidates(
            mapOf(
                averageApp to evaluation(EvaluationRating.AVERAGE, RECENT),
                badApp to evaluation(EvaluationRating.BAD, RECENT)
            )
        )

        assertEquals(badApp, candidates.select(CompatibilityNotificationMode.INCOMPATIBLE_APP, null)?.app)
    }

    @Test
    fun `incompatible app falls back to a partial app`() {
        val candidates = CompatibilityNotificationCandidates(
            mapOf(averageApp to evaluation(EvaluationRating.AVERAGE, RECENT))
        )

        assertEquals(averageApp, candidates.select(CompatibilityNotificationMode.INCOMPATIBLE_APP, null)?.app)
    }

    @Test
    fun `incompatible app is absent when every app works`() {
        val candidates = CompatibilityNotificationCandidates(
            mapOf(recentApp to evaluation(EvaluationRating.GOOD, RECENT))
        )

        assertNull(candidates.select(CompatibilityNotificationMode.INCOMPATIBLE_APP, null))
    }

    @Test
    fun `evaluation request prefers an app that was never evaluated`() {
        val candidates = CompatibilityNotificationCandidates(
            mapOf(
                oldApp to evaluation(EvaluationRating.GOOD, OLD),
                newApp to null
            )
        )

        assertEquals(newApp, candidates.select(CompatibilityNotificationMode.EVALUATION_REQUEST, null)?.app)
    }

    @Test
    fun `evaluation request picks the app with the oldest evaluation`() {
        val candidates = CompatibilityNotificationCandidates(
            mapOf(
                recentApp to evaluation(EvaluationRating.GOOD, RECENT),
                oldApp to evaluation(EvaluationRating.BAD, OLD)
            )
        )

        val notification = candidates.select(CompatibilityNotificationMode.EVALUATION_REQUEST, null)

        assertEquals(oldApp, notification?.app)
        assertEquals(CompatibilityNotificationMode.EVALUATION_REQUEST, notification?.mode)
    }

    @Test
    fun `evaluation request skips the app requested last time`() {
        val candidates = CompatibilityNotificationCandidates(
            mapOf(
                recentApp to evaluation(EvaluationRating.GOOD, RECENT),
                oldApp to evaluation(EvaluationRating.GOOD, OLD)
            )
        )

        assertEquals(
            recentApp,
            candidates.select(CompatibilityNotificationMode.EVALUATION_REQUEST, oldApp.packageName)?.app
        )
    }

    @Test
    fun `evaluation request keeps the app requested last time when it is the only one`() {
        val candidates = CompatibilityNotificationCandidates(
            mapOf(oldApp to evaluation(EvaluationRating.GOOD, OLD))
        )

        assertEquals(
            oldApp,
            candidates.select(CompatibilityNotificationMode.EVALUATION_REQUEST, oldApp.packageName)?.app
        )
    }

    @Test
    fun `nothing is selected without installed apps`() {
        val candidates = CompatibilityNotificationCandidates(emptyMap())

        assertNull(candidates.select(CompatibilityNotificationMode.EVALUATION_REQUEST, null))
    }

    private fun app(name: String) = InstalledApplication(name, "com.example.$name", "1.0")

    private fun evaluation(rating: Int, updatedAt: Date) = Evaluation(
        name = "app",
        packageName = "com.example.app",
        iconUrl = null,
        rating = rating,
        microg = 1,
        secure = 1,
        updatedAt = updatedAt,
        createdAt = null,
        publishedAt = null,
        versionName = null,
        brokenFeatures = null
    )

    private companion object {
        val OLD = Date(1_000L)
        val RECENT = Date(2_000_000L)
    }
}
