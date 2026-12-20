package com.klee.sapio.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klee.sapio.domain.AppSettings
import com.klee.sapio.domain.DeviceInfo
import com.klee.sapio.domain.FetchEvaluationHistoryUseCase
import com.klee.sapio.domain.InstalledApplicationsDataSource
import com.klee.sapio.domain.model.Environment
import com.klee.sapio.domain.model.EvaluationHistory
import com.klee.sapio.domain.model.EvaluationHistoryUpdate
import com.klee.sapio.domain.model.GmsType
import com.klee.sapio.domain.model.UserType
import com.klee.sapio.ui.state.AppEvaluationsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppEvaluationsViewModel @Inject constructor(
    private val fetchEvaluationHistoryUseCase: FetchEvaluationHistoryUseCase,
    private val settings: AppSettings,
    private val installedApplicationsDataSource: InstalledApplicationsDataSource,
    private val deviceInfo: DeviceInfo
) : ViewModel() {

    internal var ioDispatcher: CoroutineDispatcher = Dispatchers.IO

    private val _uiState = MutableStateFlow(AppEvaluationsUiState())
    val uiState = _uiState.asStateFlow()

    private var loadingJob: Job? = null

    companion object {
        private const val PENDING_EVALUATIONS = 1
        private const val PENDING_ICON = 1
    }

    fun listEvaluations(packageName: String) {
        loadingJob?.cancel()
        _uiState.value = AppEvaluationsUiState(pendingCount = PENDING_EVALUATIONS + PENDING_ICON)

        loadingJob = viewModelScope.launch(ioDispatcher) {
            val canEvaluate = canEvaluate(packageName)
            fetchEvaluationHistoryUseCase(packageName).collect { update ->
                _uiState.update { it.apply(update).copy(canEvaluate = canEvaluate) }
            }
        }
    }

    private fun canEvaluate(packageName: String): Boolean {
        return deviceInfo.getGmsType() != GmsType.GOOGLE_PLAY_SERVICES &&
            installedApplicationsDataSource.getInstalledApplication(packageName) != null
    }

    private fun AppEvaluationsUiState.apply(update: EvaluationHistoryUpdate): AppEvaluationsUiState {
        return when (update) {
            is EvaluationHistoryUpdate.Saved -> applySavedHistories(update.histories)
            is EvaluationHistoryUpdate.Fetched -> applyFetchedHistories(update.histories)
        }
    }

    private fun AppEvaluationsUiState.applySavedHistories(
        histories: Map<Environment, EvaluationHistory>
    ) = withHistories(histories).copy(hasSavedEvaluations = true)

    private fun AppEvaluationsUiState.applyFetchedHistories(
        histories: Result<Map<Environment, EvaluationHistory>>
    ) = withHistories(histories.getOrNull()).copy(
        pendingCount = pendingCount - PENDING_EVALUATIONS,
        evaluationsLoaded = true,
        hasError = histories.isFailure
    )

    private fun AppEvaluationsUiState.withHistories(histories: Map<Environment, EvaluationHistory>?) = copy(
        microgUser = histories?.get(Environment(GmsType.MICROG, UserType.STANDARD)),
        microgRoot = permissiveOrNull(histories, GmsType.MICROG),
        bareAospUser = histories?.get(Environment(GmsType.BARE_AOSP, UserType.STANDARD)),
        bareAospRoot = permissiveOrNull(histories, GmsType.BARE_AOSP),
        iconUrl = latestIconUrl(histories)
    )

    private fun latestIconUrl(histories: Map<Environment, EvaluationHistory>?): String {
        return histories?.values
            ?.flatMap { history -> history.evaluations }
            ?.filterNot { evaluation -> evaluation.iconUrl.isNullOrEmpty() }
            ?.maxByOrNull { evaluation -> evaluation.updatedAt?.time ?: 0L }
            ?.iconUrl
            .orEmpty()
    }

    private fun permissiveOrNull(
        histories: Map<Environment, EvaluationHistory>?,
        gmsType: Int
    ): EvaluationHistory? {
        if (!settings.isUnsafeConfigurationEnabled()) {
            return null
        }

        return histories?.get(Environment(gmsType, UserType.PERMISSIVE))
    }

    fun onIconDisplayed() {
        _uiState.update { it.copy(pendingCount = it.pendingCount - PENDING_ICON) }
    }
}
