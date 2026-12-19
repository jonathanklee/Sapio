package com.klee.sapio.domain

import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.Icon
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.domain.model.OperatingSystem
import com.klee.sapio.domain.model.OperatingSystemName
import com.klee.sapio.domain.model.UploadEvaluation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluateAppUseCaseTest {

    private val app = InstalledApplication(name = "Test App", packageName = "com.test.app", versionName = null)
    private val icon = Icon(id = 42, name = "com.test.app.png", url = "http://icon/test.png")
    private val existingIcon = Icon(id = 7, name = "com.test.app.png", url = "http://icon/old.png")
    private val operatingSystem = OperatingSystem(OperatingSystemName.CALYX_OS, 36)

    @Test
    fun `returns failure when icon upload returns empty list`() = runTest {
        val repo = fakeRepo(uploadIconResult = Result.success(emptyList()))
        val useCase = EvaluateAppUseCase(repo, FakeDeviceInfo(), FakeOperatingSystemInfo())

        val result = useCase(app, rating = 1, brokenFeatures = null)

        assertTrue(result.isFailure)
    }

    @Test
    fun `returns failure when icon upload fails`() = runTest {
        val repo = fakeRepo(uploadIconResult = Result.failure(RuntimeException("network error")))
        val useCase = EvaluateAppUseCase(repo, FakeDeviceInfo(), FakeOperatingSystemInfo())

        val result = useCase(app, rating = 1, brokenFeatures = null)

        assertTrue(result.isFailure)
    }

    @Test
    fun `returns failure when add evaluation fails`() = runTest {
        val repo = fakeRepo(
            uploadIconResult = Result.success(listOf(icon)),
            addEvaluationResult = Result.failure(RuntimeException("server error"))
        )
        val useCase = EvaluateAppUseCase(repo, FakeDeviceInfo(), FakeOperatingSystemInfo())

        val result = useCase(app, rating = 1, brokenFeatures = null)

        assertTrue(result.isFailure)
    }

    @Test
    fun `returns success when upload and evaluation succeed`() = runTest {
        val repo = fakeRepo(
            uploadIconResult = Result.success(listOf(icon)),
            addEvaluationResult = Result.success(Unit)
        )
        val useCase = EvaluateAppUseCase(repo, FakeDeviceInfo(), FakeOperatingSystemInfo())

        val result = useCase(app, rating = 1, brokenFeatures = null)

        assertTrue(result.isSuccess)
    }

    @Test
    fun `deletes existing icons on success`() = runTest {
        val repo = fakeRepo(
            uploadIconResult = Result.success(listOf(icon)),
            addEvaluationResult = Result.success(Unit),
            existingIconResult = Result.success(listOf(existingIcon))
        )
        val useCase = EvaluateAppUseCase(repo, FakeDeviceInfo(), FakeOperatingSystemInfo())

        useCase(app, rating = 1, brokenFeatures = null)

        assertTrue(repo.deletedIconIds.contains(existingIcon.id))
    }

    @Test
    fun `does not fail when there are no existing icons to delete`() = runTest {
        val repo = fakeRepo(
            uploadIconResult = Result.success(listOf(icon)),
            addEvaluationResult = Result.success(Unit),
            existingIconResult = Result.success(emptyList())
        )
        val useCase = EvaluateAppUseCase(repo, FakeDeviceInfo(), FakeOperatingSystemInfo())

        val result = useCase(app, rating = 1, brokenFeatures = null)

        assertTrue(result.isSuccess)
        assertTrue(repo.deletedIconIds.isEmpty())
    }

    @Test
    fun `does not delete icons when evaluation fails`() = runTest {
        val repo = fakeRepo(
            uploadIconResult = Result.success(listOf(icon)),
            addEvaluationResult = Result.failure(RuntimeException()),
            existingIconResult = Result.success(listOf(existingIcon))
        )
        val useCase = EvaluateAppUseCase(repo, FakeDeviceInfo(), FakeOperatingSystemInfo())

        useCase(app, rating = 1, brokenFeatures = null)

        assertFalse(repo.deletedIconIds.contains(existingIcon.id))
    }

    @Test
    fun `uses device gmsType and userType when building evaluation`() = runTest {
        val deviceInfo = FakeDeviceInfo(gmsType = 2, userType = 4)
        val repo = fakeRepo(
            uploadIconResult = Result.success(listOf(icon)),
            addEvaluationResult = Result.success(Unit)
        )
        val useCase = EvaluateAppUseCase(repo, deviceInfo, FakeOperatingSystemInfo())

        useCase(app, rating = 1, brokenFeatures = null)

        val submitted = repo.lastSubmittedEvaluation
        assertTrue(submitted?.microg == 2)
        assertTrue(submitted?.rooted == 4)
    }

    @Test
    fun `uses detected operating system when building evaluation`() = runTest {
        val repo = fakeRepo(
            uploadIconResult = Result.success(listOf(icon)),
            addEvaluationResult = Result.success(Unit)
        )
        val useCase = EvaluateAppUseCase(repo, FakeDeviceInfo(), FakeOperatingSystemInfo())

        useCase(app, rating = 1, brokenFeatures = null)

        assertEquals(operatingSystem, repo.lastSubmittedEvaluation?.operatingSystem)
    }

    private fun fakeRepo(
        uploadIconResult: Result<List<Icon>> = Result.success(listOf(icon)),
        addEvaluationResult: Result<Unit> = Result.success(Unit),
        existingIconResult: Result<List<Icon>> = Result.success(emptyList())
    ) = FakeEvaluationRepository(
        uploadIconResult = uploadIconResult,
        addEvaluationResult = addEvaluationResult,
        existingIconResult = existingIconResult
    )

    private class FakeEvaluationRepository(
        private val uploadIconResult: Result<List<Icon>>,
        private val addEvaluationResult: Result<Unit>,
        private val existingIconResult: Result<List<Icon>>
    ) : EvaluationRepository {
        val deletedIconIds = mutableListOf<Int>()
        var lastSubmittedEvaluation: UploadEvaluation? = null

        override suspend fun uploadIcon(packageName: String) = uploadIconResult
        override suspend fun existingIcon(iconName: String) = existingIconResult
        override suspend fun addEvaluation(evaluation: UploadEvaluation): Result<Unit> {
            lastSubmittedEvaluation = evaluation
            return addEvaluationResult
        }
        override suspend fun deleteIcon(id: Int): Result<Unit> {
            deletedIconIds.add(id)
            return Result.success(Unit)
        }
        override suspend fun listLatestEvaluations(pageNumber: Int) = Result.success(emptyList<Evaluation>())
        override suspend fun searchEvaluations(pattern: String) = Result.success(emptyList<Evaluation>())
        override suspend fun fetchEvaluation(appPackageName: String, gmsType: Int, userType: Int) = Result.success(null)
        override suspend fun fetchEvaluationHistory(packageName: String) = Result.success(emptyList<com.klee.sapio.domain.model.Evaluation>())
        override suspend fun cachedEvaluationHistory(packageName: String) = emptyList<com.klee.sapio.domain.model.Evaluation>()
    }

    private class FakeDeviceInfo(
        private val gmsType: Int = 1,
        private val userType: Int = 3
    ) : DeviceInfo {
        override fun getGmsType() = gmsType
        override suspend fun isPermissive() = userType
    }

    private inner class FakeOperatingSystemInfo : OperatingSystemInfo {
        override fun getOperatingSystem() = operatingSystem
    }
}
