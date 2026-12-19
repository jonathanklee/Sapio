package com.klee.sapio.domain

import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.GmsType
import com.klee.sapio.domain.model.Icon
import com.klee.sapio.domain.model.UploadEvaluation
import com.klee.sapio.domain.model.UserType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class SearchEvaluationUseCaseTest {

    @Test
    fun `returns list from repository on success`() = runTest {
        val evaluations = listOf(evaluation("App A"), evaluation("App B"))
        val useCase = SearchEvaluationUseCase(fakeRepo(Result.success(evaluations)), FakeDeviceInfo())

        val result = useCase("app")

        assertTrue(result.isSuccess)
        assertEquals(evaluations, result.getOrNull())
    }

    @Test
    fun `returns empty list when no results`() = runTest {
        val useCase = SearchEvaluationUseCase(fakeRepo(Result.success(emptyList())), FakeDeviceInfo())

        val result = useCase("unknown")

        assertTrue(result.isSuccess)
        assertTrue(result.getOrNull()!!.isEmpty())
    }

    @Test
    fun `propagates failure from repository`() = runTest {
        val error = RuntimeException("network error")
        val useCase = SearchEvaluationUseCase(fakeRepo(Result.failure(error)), FakeDeviceInfo())

        val result = useCase("app")

        assertTrue(result.isFailure)
        assertEquals(error, result.exceptionOrNull())
    }

    @Test
    fun `passes pattern to repository`() = runTest {
        val repo = RecordingFakeRepo()
        val useCase = SearchEvaluationUseCase(repo, FakeDeviceInfo())

        useCase("firefox")

        assertEquals("firefox", repo.lastPattern)
    }

    @Test
    fun `keeps the evaluation matching the device environment`() = runTest {
        val bareAosp = evaluation("App", microg = GmsType.BARE_AOSP)
        val microg = evaluation("App", microg = GmsType.MICROG)
        val useCase = SearchEvaluationUseCase(
            fakeRepo(Result.success(listOf(bareAosp, microg))),
            FakeDeviceInfo(GmsType.MICROG, UserType.STANDARD)
        )

        val result = useCase("app")

        assertEquals(listOf(microg), result.getOrNull())
    }

    @Test
    fun `falls back to the first evaluation when none matches the device environment`() = runTest {
        val latest = evaluation("App", microg = GmsType.BARE_AOSP, secure = UserType.STANDARD)
        val older = evaluation("App", microg = GmsType.BARE_AOSP, secure = UserType.PERMISSIVE)
        val useCase = SearchEvaluationUseCase(
            fakeRepo(Result.success(listOf(latest, older))),
            FakeDeviceInfo(GmsType.MICROG, UserType.STANDARD)
        )

        val result = useCase("app")

        assertEquals(listOf(latest), result.getOrNull())
    }

    @Test
    fun `keeps one evaluation per application in the repository order`() = runTest {
        val appB = evaluation("App B")
        val appA = evaluation("App A")
        val appBOther = evaluation("App B", microg = GmsType.BARE_AOSP)
        val useCase = SearchEvaluationUseCase(
            fakeRepo(Result.success(listOf(appB, appA, appBOther))),
            FakeDeviceInfo()
        )

        val result = useCase("app")

        assertEquals(listOf(appB, appA), result.getOrNull())
    }

    private fun fakeRepo(result: Result<List<Evaluation>>) = object : EvaluationRepository {
        override suspend fun searchEvaluations(pattern: String) = result
        override suspend fun listLatestEvaluations(pageNumber: Int) = Result.success(emptyList<Evaluation>())
        override suspend fun addEvaluation(evaluation: UploadEvaluation) = Result.success(Unit)
        override suspend fun fetchEvaluation(appPackageName: String, gmsType: Int, userType: Int) = Result.success(null)
        override suspend fun fetchEvaluationHistory(packageName: String) = Result.success(emptyList<com.klee.sapio.domain.model.Evaluation>())
        override suspend fun cachedEvaluationHistory(packageName: String) = emptyList<com.klee.sapio.domain.model.Evaluation>()
        override suspend fun uploadIcon(packageName: String) = Result.success(emptyList<Icon>())
        override suspend fun existingIcon(iconName: String) = Result.success(emptyList<Icon>())
        override suspend fun deleteIcon(id: Int) = Result.success(Unit)
    }

    private class RecordingFakeRepo : EvaluationRepository {
        var lastPattern: String = ""
        override suspend fun searchEvaluations(pattern: String): Result<List<Evaluation>> {
            lastPattern = pattern
            return Result.success(emptyList())
        }
        override suspend fun listLatestEvaluations(pageNumber: Int) = Result.success(emptyList<Evaluation>())
        override suspend fun addEvaluation(evaluation: UploadEvaluation) = Result.success(Unit)
        override suspend fun fetchEvaluation(appPackageName: String, gmsType: Int, userType: Int) = Result.success(null)
        override suspend fun fetchEvaluationHistory(packageName: String) = Result.success(emptyList<com.klee.sapio.domain.model.Evaluation>())
        override suspend fun cachedEvaluationHistory(packageName: String) = emptyList<com.klee.sapio.domain.model.Evaluation>()
        override suspend fun uploadIcon(packageName: String) = Result.success(emptyList<Icon>())
        override suspend fun existingIcon(iconName: String) = Result.success(emptyList<Icon>())
        override suspend fun deleteIcon(id: Int) = Result.success(Unit)
    }

    private class FakeDeviceInfo(
        private val gmsType: Int = GmsType.MICROG,
        private val userType: Int = UserType.STANDARD
    ) : DeviceInfo {
        override fun getGmsType() = gmsType
        override suspend fun isPermissive() = userType
    }

    private fun evaluation(
        name: String = "App",
        microg: Int = GmsType.MICROG,
        secure: Int = UserType.STANDARD
    ) = Evaluation(
        name = name, packageName = "com.${name.lowercase().replace(" ", "")}", iconUrl = null,
        rating = 1, microg = microg, secure = secure,
        updatedAt = Date(), createdAt = null, publishedAt = null, versionName = null, brokenFeatures = null
    )
}
