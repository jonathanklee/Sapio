package com.klee.sapio.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klee.sapio.domain.DeviceAppCacheRepository
import com.klee.sapio.domain.DeviceInfo
import com.klee.sapio.domain.FetchAppEvaluationUseCase
import com.klee.sapio.domain.InstalledApplicationsDataSource
import com.klee.sapio.domain.model.CachedDeviceApp
import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.ui.model.InstalledAppWithRating
import com.klee.sapio.ui.state.MyAppsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

@HiltViewModel
class MyAppsViewModel @Inject constructor(
    private val installedApplicationsDataSource: InstalledApplicationsDataSource,
    private val fetchAppEvaluationUseCase: FetchAppEvaluationUseCase,
    private val deviceInfo: DeviceInfo,
    private val deviceAppCacheRepository: DeviceAppCacheRepository
) : ViewModel() {

    internal var ioDispatcher: CoroutineDispatcher = Dispatchers.IO

    private val _uiState = MutableStateFlow(MyAppsUiState())
    val uiState = _uiState.asStateFlow()

    private var lastLoadTime: Long? = null

    private fun isCacheValid(timestamp: Long?): Boolean {
        val last = timestamp ?: return false
        return System.currentTimeMillis() - last < CACHE_VALIDITY_MS
    }

    fun loadApps(forceRefresh: Boolean = false) {
        if (_uiState.value.isLoading || _uiState.value.isRefreshing) return
        if (!forceRefresh && _uiState.value.items.isNotEmpty() && isCacheValid(lastLoadTime)) return

        viewModelScope.launch {
            if (forceRefresh) {
                _uiState.update { it.copy(isLoading = true, isRefreshing = true, progress = 0) }
                fetchFromWebAndSave()
            } else {
                _uiState.update { it.copy(isLoading = true, progress = 0) }
                val entities = withContext(ioDispatcher) { deviceAppCacheRepository.getAll() }
                val oldestCachedAt = entities.minOfOrNull { it.cachedAt }

                if (entities.isNotEmpty() && isCacheValid(oldestCachedAt)) {
                    val result = buildListFromEntities(entities)
                    lastLoadTime = oldestCachedAt
                    _uiState.update { it.copy(items = result, isLoading = false) }
                } else {
                    fetchFromWebAndSave()
                }
            }
        }
    }

    private suspend fun buildListFromEntities(
        entities: List<CachedDeviceApp>
    ): List<InstalledAppWithRating> {
        val installedMap = withContext(ioDispatcher) {
            installedApplicationsDataSource.listInstalledApplications().associateBy { it.packageName }
        }
        val total = entities.size
        val result = mutableListOf<InstalledAppWithRating>()
        entities.forEachIndexed { index, entity ->
            val installedApp = installedMap[entity.packageName] ?: return@forEachIndexed
            result.add(InstalledAppWithRating(installedApp, cachedEvaluation(installedApp, entity)))
            _uiState.update { it.copy(progress = ((index + 1) * 100) / total) }
        }
        return result
    }

    private fun cachedEvaluation(installedApp: InstalledApplication, cachedApp: CachedDeviceApp?): Evaluation? {
        return cachedApp?.rating?.let {
            Evaluation(
                name = installedApp.name,
                packageName = installedApp.packageName,
                iconUrl = null,
                rating = it,
                microg = 0,
                secure = 0,
                updatedAt = cachedApp.updatedAt,
                createdAt = null,
                publishedAt = null,
                versionName = null,
                brokenFeatures = null
            )
        }
    }

    private suspend fun fetchFromWebAndSave() {
        val previousApps = withContext(ioDispatcher) {
            deviceAppCacheRepository.getAll().associateBy { it.packageName }
        }
        val lookups = lookUpInstalledApps()
        val now = System.currentTimeMillis()
        val items = lookups.map { lookup -> lookup.toItem(previousApps) }
        val entities = lookups.map { lookup -> lookup.toCachedApp(previousApps, now) }

        withContext(ioDispatcher) {
            deviceAppCacheRepository.replaceAll(entities)
        }

        lastLoadTime = if (lookups.all { it.result.isSuccess }) now else null
        _uiState.update { it.copy(items = items, isLoading = false, isRefreshing = false) }
    }

    private suspend fun lookUpInstalledApps(): List<AppLookup> {
        val gmsType = deviceInfo.getGmsType()
        val userType = deviceInfo.isPermissive()
        val installedApps = withContext(ioDispatcher) {
            installedApplicationsDataSource.listInstalledApplications()
        }
        val total = installedApps.size
        val semaphore = Semaphore(PARALLEL_REQUESTS)
        val completed = AtomicInteger(0)

        return coroutineScope {
            installedApps.map { app ->
                async(ioDispatcher) {
                    semaphore.withPermit {
                        val result = fetchAppEvaluationUseCase(app.packageName, gmsType, userType)
                        _uiState.update { state ->
                            state.copy(progress = (completed.incrementAndGet() * 100) / total)
                        }
                        AppLookup(app, result)
                    }
                }
            }.awaitAll()
        }
    }

    private fun AppLookup.toItem(previousApps: Map<String, CachedDeviceApp>): InstalledAppWithRating {
        val evaluation = result.getOrElse { cachedEvaluation(app, previousApps[app.packageName]) }
        return InstalledAppWithRating(app, evaluation)
    }

    private fun AppLookup.toCachedApp(previousApps: Map<String, CachedDeviceApp>, now: Long): CachedDeviceApp {
        if (result.isFailure) {
            val previousApp = previousApps[app.packageName]
            return CachedDeviceApp(app.packageName, previousApp?.rating, cachedAt = STALE, previousApp?.updatedAt)
        }

        val evaluation = result.getOrNull()
        return CachedDeviceApp(app.packageName, evaluation?.rating, cachedAt = now, evaluation?.updatedAt)
    }

    private class AppLookup(
        val app: InstalledApplication,
        val result: Result<Evaluation?>
    )

    companion object {
        private const val CACHE_VALIDITY_MS = 86_400_000L
        private const val PARALLEL_REQUESTS = 4
        private const val STALE = 0L
    }
}
