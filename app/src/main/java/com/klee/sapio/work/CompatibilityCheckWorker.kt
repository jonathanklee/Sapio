package com.klee.sapio.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.klee.sapio.domain.DeviceInfo
import com.klee.sapio.domain.EvaluationRepository
import com.klee.sapio.domain.InstalledApplicationsDataSource
import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.GmsType
import com.klee.sapio.domain.model.InstalledApplication
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class CompatibilityCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val entryPoint by lazy {
        EntryPointAccessors.fromApplication(applicationContext, CompatibilityWorkerEntryPoint::class.java)
    }

    override suspend fun doWork(): Result {
        val deviceInfo = entryPoint.deviceConfiguration()
        val gmsType = deviceInfo.getGmsType()
        if (gmsType == GmsType.GOOGLE_PLAY_SERVICES) {
            return Result.success()
        }

        val latestEvaluations = fetchLatestEvaluations(gmsType, deviceInfo.isPermissive())
        val history = CompatibilityNotificationHistory(applicationContext)
        val notification = selectNotification(CompatibilityNotificationCandidates(latestEvaluations), history)
        if (notification != null) {
            CompatibilityNotificationManager(applicationContext).show(notification)
            history.record(notification)
        }

        return Result.success()
    }

    private suspend fun fetchLatestEvaluations(gmsType: Int, userType: Int): Map<InstalledApplication, Evaluation?> {
        val evaluationRepository = entryPoint.evaluationRepository()
        val latestEvaluations = mutableMapOf<InstalledApplication, Evaluation?>()
        for (app in listCandidateApplications()) {
            evaluationRepository.fetchEvaluation(app.packageName, gmsType, userType)
                .onSuccess { evaluation -> latestEvaluations[app] = evaluation }
        }

        return latestEvaluations
    }

    private fun listCandidateApplications(): List<InstalledApplication> {
        return entryPoint.installedApplicationsRepository()
            .listInstalledApplications()
            .filter { it.packageName != applicationContext.packageName }
    }

    private fun selectNotification(
        candidates: CompatibilityNotificationCandidates,
        history: CompatibilityNotificationHistory
    ): CompatibilityNotification? {
        val preferredMode = history.nextMode()
        val excludedPackage = history.lastRequestedPackage()

        return candidates.select(preferredMode, excludedPackage)
            ?: candidates.select(preferredMode.other(), excludedPackage)
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CompatibilityWorkerEntryPoint {
    fun installedApplicationsRepository(): InstalledApplicationsDataSource
    fun evaluationRepository(): EvaluationRepository
    fun deviceConfiguration(): DeviceInfo
}
