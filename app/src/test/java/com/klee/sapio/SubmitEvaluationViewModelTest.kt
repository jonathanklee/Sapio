package com.klee.sapio

import com.klee.sapio.data.system.OperatingSystemDetector
import android.os.Build
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.klee.sapio.data.system.DeviceConfiguration
import com.klee.sapio.domain.EvaluateAppUseCase
import com.klee.sapio.domain.InstalledApplicationsDataSource
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.ui.state.EvaluateEvent
import com.klee.sapio.ui.viewmodel.SubmitEvaluationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.Config.NONE

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = NONE, sdk = [Build.VERSION_CODES.M])
class SubmitEvaluationViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher = StandardTestDispatcher()
    private val appContext = RuntimeEnvironment.getApplication()
    private var evaluationCount = 0

    private val fakeApp = InstalledApplication(
        name = "Test App",
        packageName = "com.test.app",
        versionName = null
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `submit emits NavigateToSuccess on success`() = runTest(dispatcher) {
        val vm = buildViewModel(app = fakeApp, useCaseResult = Result.success(Unit))

        val events = mutableListOf<EvaluateEvent>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.events.collect { events.add(it) }
        }

        vm.submit("com.test.app", "Test App", rating = 1, brokenFeatures = null)
        advanceUntilIdle()

        val event = events.first()
        assertTrue(event is EvaluateEvent.NavigateToSuccess)
        assertEquals("com.test.app", (event as EvaluateEvent.NavigateToSuccess).packageName)
        assertEquals("Test App", event.appName)
        job.cancel()
    }

    @Test
    fun `submit emits ShowError on failure`() = runTest(dispatcher) {
        val vm = buildViewModel(
            app = fakeApp,
            useCaseResult = Result.failure(IllegalStateException("error"))
        )

        val events = mutableListOf<EvaluateEvent>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.events.collect { events.add(it) }
        }

        vm.submit("com.test.app", "Test App", rating = 1, brokenFeatures = null)
        advanceUntilIdle()

        assertTrue(events.first() is EvaluateEvent.ShowError)
        job.cancel()
    }

    @Test
    fun `submit emits ShowError when app not found`() = runTest(dispatcher) {
        val vm = buildViewModel(app = null, useCaseResult = Result.success(Unit))

        val events = mutableListOf<EvaluateEvent>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.events.collect { events.add(it) }
        }

        vm.submit("com.unknown.app", "Unknown", rating = 1, brokenFeatures = null)
        advanceUntilIdle()

        assertTrue(events.first() is EvaluateEvent.ShowError)
        job.cancel()
    }

    @Test
    fun `submit keeps the event until a collector subscribes`() = runTest(dispatcher) {
        val vm = buildViewModel(app = fakeApp, useCaseResult = Result.success(Unit))

        vm.submit("com.test.app", "Test App", rating = 1, brokenFeatures = null)
        advanceUntilIdle()

        assertTrue(vm.events.first() is EvaluateEvent.NavigateToSuccess)
    }

    @Test
    fun `submit evaluates the app only once when called again`() = runTest(dispatcher) {
        val vm = buildViewModel(app = fakeApp, useCaseResult = Result.success(Unit))

        vm.submit("com.test.app", "Test App", rating = 1, brokenFeatures = null)
        vm.submit("com.test.app", "Test App", rating = 1, brokenFeatures = null)
        advanceUntilIdle()

        assertEquals(1, evaluationCount)
    }

    private fun buildViewModel(
        app: InstalledApplication? = fakeApp,
        useCaseResult: Result<Unit> = Result.success(Unit)
    ): SubmitEvaluationViewModel {
        val fakeRepo = object : com.klee.sapio.domain.EvaluationRepository {
            override suspend fun listLatestEvaluations(pageNumber: Int) = Result.success(emptyList<com.klee.sapio.domain.model.Evaluation>())
            override suspend fun searchEvaluations(pattern: String) = Result.success(emptyList<com.klee.sapio.domain.model.Evaluation>())
            override suspend fun addEvaluation(evaluation: com.klee.sapio.domain.model.UploadEvaluation) = Result.success(Unit)
            override suspend fun fetchEvaluation(appPackageName: String, gmsType: Int, userType: Int) = Result.success(null)
            override suspend fun fetchEvaluationHistory(packageName: String) = Result.success(emptyList<com.klee.sapio.domain.model.Evaluation>())
            override suspend fun cachedEvaluationHistory(packageName: String) = emptyList<com.klee.sapio.domain.model.Evaluation>()
            override suspend fun uploadIcon(packageName: String) = Result.success(emptyList<com.klee.sapio.domain.model.Icon>())
            override suspend fun existingIcon(iconName: String) = Result.success(emptyList<com.klee.sapio.domain.model.Icon>())
            override suspend fun deleteIcon(id: Int) = Result.success(Unit)
        }

        val fakeDeviceConfig = object : DeviceConfiguration(appContext) {
            override fun getGmsType() = 0
            override suspend fun isPermissive() = 0
        }

        val fakeInstalledAppsRepo = object : InstalledApplicationsDataSource {
            override fun listInstalledApplications(): List<InstalledApplication> {
                return emptyList()
            }

            override fun getInstalledApplication(packageName: String): InstalledApplication? {
                return app
            }
        }

        val fakeUseCase = object : EvaluateAppUseCase(fakeRepo, fakeDeviceConfig, OperatingSystemDetector(appContext)) {
            override suspend fun invoke(a: InstalledApplication, rating: Int, brokenFeatures: List<String>?): Result<Unit> {
                evaluationCount++
                return useCaseResult
            }
        }

        return SubmitEvaluationViewModel(fakeInstalledAppsRepo, fakeUseCase)
    }
}
