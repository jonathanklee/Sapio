package com.klee.sapio

import com.klee.sapio.domain.DeviceAppCacheRepository
import com.klee.sapio.domain.DeviceInfo
import com.klee.sapio.domain.EvaluationRepository
import com.klee.sapio.domain.FetchAppEvaluationUseCase
import com.klee.sapio.domain.InstalledApplicationsDataSource
import com.klee.sapio.domain.model.CachedDeviceApp
import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.GmsType
import com.klee.sapio.domain.model.Icon
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.domain.model.UploadEvaluation
import com.klee.sapio.domain.model.UserType
import com.klee.sapio.ui.viewmodel.MyAppsViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Date

@OptIn(ExperimentalCoroutinesApi::class)
class MyAppsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loadApps reads a fresh cache without hitting the network`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = 1, cachedAt = System.currentTimeMillis())))
        val evaluations = FakeEvaluations()
        val vm = buildViewModel(cache = cache, evaluations = evaluations)

        vm.loadApps()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, state.items.size)
        assertEquals(1, state.items.single().evaluation?.rating)
        assertFalse(state.isLoading)
        assertEquals(0, evaluations.calls)
    }

    @Test
    fun `loadApps drops cached entries for applications no longer installed`() = runTest(dispatcher) {
        val cache = FakeCache(
            listOf(
                cached("pkg.one", rating = 1, cachedAt = System.currentTimeMillis()),
                cached("pkg.gone", rating = 2, cachedAt = System.currentTimeMillis())
            )
        )
        val vm = buildViewModel(cache = cache)

        vm.loadApps()
        advanceUntilIdle()

        assertEquals(listOf("pkg.one"), vm.uiState.value.items.map { it.installedApp.packageName })
    }

    @Test
    fun `loadApps keeps a cached application that has never been evaluated`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = null, cachedAt = System.currentTimeMillis())))
        val vm = buildViewModel(cache = cache)

        vm.loadApps()
        advanceUntilIdle()

        assertNull(vm.uiState.value.items.single().evaluation)
    }

    @Test
    fun `loadApps falls back to the network when the cache is stale`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = 1, cachedAt = STALE_TIMESTAMP)))
        val evaluations = FakeEvaluations(rating = 3)
        val vm = buildViewModel(cache = cache, evaluations = evaluations)

        vm.loadApps()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(3, state.items.single().evaluation?.rating)
        assertEquals(1, evaluations.calls)
        assertEquals(100, state.progress)
        assertEquals(listOf("pkg.one"), cache.saved.map { it.packageName })
    }

    @Test
    fun `loadApps fetches from the network when the cache is empty`() = runTest(dispatcher) {
        val cache = FakeCache(emptyList())
        val evaluations = FakeEvaluations(rating = 2)
        val vm = buildViewModel(cache = cache, evaluations = evaluations)

        vm.loadApps()
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.items.single().evaluation?.rating)
        assertEquals(1, evaluations.calls)
    }

    @Test
    fun `loadApps ignores a second call while the cache is still fresh`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = 1, cachedAt = System.currentTimeMillis())))
        val evaluations = FakeEvaluations()
        val vm = buildViewModel(cache = cache, evaluations = evaluations)

        vm.loadApps()
        advanceUntilIdle()
        cache.reads = 0

        vm.loadApps()
        advanceUntilIdle()

        assertEquals(0, cache.reads)
        assertEquals(0, evaluations.calls)
    }

    @Test
    fun `forced refresh goes to the network and clears the refreshing flag`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = 1, cachedAt = System.currentTimeMillis())))
        val evaluations = FakeEvaluations(rating = 3)
        val vm = buildViewModel(cache = cache, evaluations = evaluations)

        vm.loadApps(forceRefresh = true)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(3, state.items.single().evaluation?.rating)
        assertEquals(1, evaluations.calls)
        assertFalse(state.isRefreshing)
        assertTrue(cache.saved.isNotEmpty())
    }

    @Test
    fun `forced refresh keeps the displayed list until the new ratings arrive`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = 1, cachedAt = System.currentTimeMillis())))
        val gate = CompletableDeferred<Unit>()
        val vm = buildViewModel(cache = cache, evaluations = FakeEvaluations(rating = 3, gate = gate))
        vm.loadApps()
        advanceUntilIdle()

        vm.loadApps(forceRefresh = true)
        runCurrent()

        val refreshingState = vm.uiState.value
        assertTrue(refreshingState.isRefreshing)
        assertFalse(refreshingState.isLoading)
        assertEquals(1, refreshingState.items.single().evaluation?.rating)

        gate.complete(Unit)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isRefreshing)
        assertEquals(3, vm.uiState.value.items.single().evaluation?.rating)
    }

    @Test
    fun `an unevaluated application is reported without a rating`() = runTest(dispatcher) {
        val vm = buildViewModel(cache = FakeCache(emptyList()), evaluations = FakeEvaluations(rating = null))

        vm.loadApps()
        advanceUntilIdle()

        assertNull(vm.uiState.value.items.single().evaluation)
        assertNull(vm.uiState.value.items.single().evaluation?.rating)
    }

    @Test
    fun `a failed lookup keeps the previously cached rating`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = 2, cachedAt = 0L)))
        val vm = buildViewModel(cache = cache, evaluations = FakeEvaluations(failure = IllegalStateException()))

        vm.loadApps(forceRefresh = true)
        advanceUntilIdle()

        assertEquals(2, vm.uiState.value.items.single().evaluation?.rating)
        assertEquals(2, cache.saved.single().rating)
    }

    @Test
    fun `a failed lookup is cached as stale so the next load retries it`() = runTest(dispatcher) {
        val cache = FakeCache(emptyList())
        val vm = buildViewModel(cache = cache, evaluations = FakeEvaluations(failure = IllegalStateException()))

        vm.loadApps(forceRefresh = true)
        advanceUntilIdle()

        assertNull(vm.uiState.value.items.single().evaluation)
        assertEquals(0L, cache.saved.single().cachedAt)
    }

    @Test
    fun `loadApps goes to the network when one cached entry is stale`() = runTest(dispatcher) {
        val now = System.currentTimeMillis()
        val cache = FakeCache(
            listOf(cached("pkg.one", rating = 1, cachedAt = now), cached("pkg.two", rating = null, cachedAt = 0L))
        )
        val evaluations = FakeEvaluations()
        val installed = FakeInstalledApplications(ONE, TWO)
        val vm = buildViewModel(cache = cache, evaluations = evaluations, installed = installed)

        vm.loadApps()
        advanceUntilIdle()

        assertEquals(2, evaluations.calls)
    }

    @Test
    fun `a stale entry of an uninstalled application does not trigger the network`() = runTest(dispatcher) {
        val now = System.currentTimeMillis()
        val cache = FakeCache(
            listOf(cached("pkg.one", rating = 1, cachedAt = now), cached("pkg.gone", rating = null, cachedAt = 0L))
        )
        val evaluations = FakeEvaluations()
        val vm = buildViewModel(cache = cache, evaluations = evaluations)

        vm.loadApps()
        advanceUntilIdle()

        assertEquals(0, evaluations.calls)
    }

    @Test
    fun `an application uninstalled after loading is removed from the list`() = runTest(dispatcher) {
        val now = System.currentTimeMillis()
        val cache = FakeCache(
            listOf(cached("pkg.one", rating = 1, cachedAt = now), cached("pkg.two", rating = 2, cachedAt = now))
        )
        val installed = FakeInstalledApplications(ONE, TWO)
        val evaluations = FakeEvaluations()
        val vm = buildViewModel(cache = cache, evaluations = evaluations, installed = installed)
        vm.loadApps()
        advanceUntilIdle()

        installed.apps = listOf(ONE)
        vm.loadApps()
        advanceUntilIdle()

        assertEquals(listOf("pkg.one"), vm.uiState.value.items.map { it.installedApp.packageName })
        assertEquals(0, evaluations.calls)
    }

    @Test
    fun `an application installed after loading is added to the list`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = 1, cachedAt = System.currentTimeMillis())))
        val installed = FakeInstalledApplications(ONE)
        val vm = buildViewModel(cache = cache, installed = installed)
        vm.loadApps()
        advanceUntilIdle()

        installed.apps = listOf(ONE, TWO)
        vm.loadApps()
        advanceUntilIdle()

        assertEquals(listOf("pkg.one", "pkg.two"), vm.uiState.value.items.map { it.installedApp.packageName })
    }

    @Test
    fun `an installed application missing from the cache triggers the network`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = 1, cachedAt = System.currentTimeMillis())))
        val evaluations = FakeEvaluations()
        val installed = FakeInstalledApplications(ONE, TWO)
        val vm = buildViewModel(cache = cache, evaluations = evaluations, installed = installed)

        vm.loadApps()
        advanceUntilIdle()

        assertEquals(2, evaluations.calls)
        assertEquals(listOf("pkg.one", "pkg.two"), vm.uiState.value.items.map { it.installedApp.packageName })
    }

    @Test
    fun `a fetched evaluation date is saved in the cache`() = runTest(dispatcher) {
        val cache = FakeCache(emptyList())
        val vm = buildViewModel(cache = cache, evaluations = FakeEvaluations(updatedAt = EVALUATION_DATE))

        vm.loadApps(forceRefresh = true)
        advanceUntilIdle()

        assertEquals(EVALUATION_DATE, cache.saved.single().updatedAt)
    }

    @Test
    fun `a cached evaluation date is shown without hitting the network`() = runTest(dispatcher) {
        val now = System.currentTimeMillis()
        val cache = FakeCache(listOf(cached("pkg.one", rating = 1, cachedAt = now, updatedAt = EVALUATION_DATE)))
        val vm = buildViewModel(cache = cache)

        vm.loadApps()
        advanceUntilIdle()

        assertEquals(EVALUATION_DATE, vm.uiState.value.items.single().evaluation?.updatedAt)
    }

    @Test
    fun `a failed lookup keeps the previously cached evaluation date`() = runTest(dispatcher) {
        val cache = FakeCache(listOf(cached("pkg.one", rating = 2, cachedAt = 0L, updatedAt = EVALUATION_DATE)))
        val vm = buildViewModel(cache = cache, evaluations = FakeEvaluations(failure = IllegalStateException()))

        vm.loadApps(forceRefresh = true)
        advanceUntilIdle()

        assertEquals(EVALUATION_DATE, vm.uiState.value.items.single().evaluation?.updatedAt)
        assertEquals(EVALUATION_DATE, cache.saved.single().updatedAt)
    }

    private fun buildViewModel(
        cache: FakeCache,
        evaluations: FakeEvaluations = FakeEvaluations(),
        installed: FakeInstalledApplications = FakeInstalledApplications(ONE)
    ): MyAppsViewModel {
        return MyAppsViewModel(
            installed,
            evaluations,
            FakeDeviceInfo(),
            cache
        ).apply {
            ioDispatcher = dispatcher
        }
    }

    private fun cached(packageName: String, rating: Int?, cachedAt: Long, updatedAt: Date? = null) =
        CachedDeviceApp(packageName, rating, cachedAt, updatedAt)

    private class FakeInstalledApplications(vararg initial: InstalledApplication) : InstalledApplicationsDataSource {
        var apps: List<InstalledApplication> = initial.toList()

        override fun listInstalledApplications() = apps

        override fun getInstalledApplication(packageName: String) =
            listInstalledApplications().firstOrNull { it.packageName == packageName }
    }

    private class FakeDeviceInfo : DeviceInfo {
        override fun getGmsType() = GmsType.MICROG
        override suspend fun isPermissive() = UserType.STANDARD
    }

    private class FakeCache(initial: List<CachedDeviceApp>) : DeviceAppCacheRepository {
        private val entries = initial
        var saved: List<CachedDeviceApp> = emptyList()
        var reads = 0

        override suspend fun getAll(): List<CachedDeviceApp> {
            reads++
            return entries
        }

        override suspend fun replaceAll(items: List<CachedDeviceApp>) {
            saved = items
        }
    }

    private class FakeEvaluations(
        private val rating: Int? = 1,
        private val failure: Throwable? = null,
        private val updatedAt: Date? = null,
        private val gate: CompletableDeferred<Unit>? = null
    ) : FetchAppEvaluationUseCase(NoopRepository()) {
        var calls = 0

        override suspend fun invoke(
            packageName: String,
            gmsType: Int,
            userType: Int
        ): Result<Evaluation?> {
            calls++
            gate?.await()
            if (failure != null) {
                return Result.failure(failure)
            }

            val evaluation = rating?.let {
                Evaluation(
                    name = packageName,
                    packageName = packageName,
                    iconUrl = null,
                    rating = it,
                    microg = gmsType,
                    secure = userType,
                    updatedAt = updatedAt,
                    createdAt = null,
                    publishedAt = null,
                    versionName = null,
                    brokenFeatures = null
                )
            }
            return Result.success(evaluation)
        }
    }

    private class NoopRepository : EvaluationRepository {
        override suspend fun listLatestEvaluations(pageNumber: Int) = Result.success(emptyList<Evaluation>())
        override suspend fun searchEvaluations(pattern: String) = Result.success(emptyList<Evaluation>())
        override suspend fun addEvaluation(evaluation: UploadEvaluation) = Result.success(Unit)
        override suspend fun fetchEvaluation(appPackageName: String, gmsType: Int, userType: Int) =
            Result.success(null)
        override suspend fun fetchEvaluationHistory(packageName: String) = Result.success(emptyList<Evaluation>())
        override suspend fun cachedEvaluationHistory(packageName: String) = emptyList<Evaluation>()
        override suspend fun uploadIcon(packageName: String) = Result.success(emptyList<Icon>())
        override suspend fun existingIcon(iconName: String) = Result.success(emptyList<Icon>())
        override suspend fun deleteIcon(id: Int) = Result.success(Unit)
    }

    private companion object {
        const val STALE_TIMESTAMP = 1_000L
        val EVALUATION_DATE = Date(1_700_000_000_000L)
        val ONE = InstalledApplication("One", "pkg.one", "1.0")
        val TWO = InstalledApplication("Two", "pkg.two", "1.0")
    }
}
