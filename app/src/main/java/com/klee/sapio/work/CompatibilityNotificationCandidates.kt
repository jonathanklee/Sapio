package com.klee.sapio.work

import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.EvaluationRating
import com.klee.sapio.domain.model.InstalledApplication
import kotlin.random.Random

class CompatibilityNotificationCandidates(
    private val latestEvaluations: Map<InstalledApplication, Evaluation?>,
    private val random: Random = Random.Default
) {

    fun select(mode: CompatibilityNotificationMode, excludedPackage: String?): CompatibilityNotification? {
        val app = when (mode) {
            CompatibilityNotificationMode.INCOMPATIBLE_APP -> findIncompatibleApp()
            CompatibilityNotificationMode.EVALUATION_REQUEST -> findAppToEvaluate(excludedPackage)
        }

        return app?.let { CompatibilityNotification(mode, it) }
    }

    private fun findIncompatibleApp(): InstalledApplication? {
        return pickRandomly(appsRated(EvaluationRating.BAD)) ?: pickRandomly(appsRated(EvaluationRating.AVERAGE))
    }

    private fun findAppToEvaluate(excludedPackage: String?): InstalledApplication? {
        val candidates = latestEvaluations.filterKeys { it.packageName != excludedPackage }
            .ifEmpty { latestEvaluations }

        return pickRandomly(neverEvaluatedApps(candidates)) ?: findLeastRecentlyEvaluatedApp(candidates)
    }

    private fun appsRated(rating: Int): List<InstalledApplication> {
        return latestEvaluations.filterValues { it?.rating == rating }.keys.toList()
    }

    private fun neverEvaluatedApps(candidates: Map<InstalledApplication, Evaluation?>): List<InstalledApplication> {
        return candidates.filterValues { it == null }.keys.toList()
    }

    private fun findLeastRecentlyEvaluatedApp(
        candidates: Map<InstalledApplication, Evaluation?>
    ): InstalledApplication? {
        return candidates.entries
            .minByOrNull { (_, evaluation) -> evaluation?.updatedAt?.time ?: 0L }
            ?.key
    }

    private fun pickRandomly(apps: List<InstalledApplication>): InstalledApplication? {
        if (apps.isEmpty()) {
            return null
        }

        return apps[random.nextInt(apps.size)]
    }
}
