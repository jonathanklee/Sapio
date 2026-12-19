package com.klee.sapio.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klee.sapio.domain.ListLatestEvaluationsUseCase
import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.ui.state.FeedUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val listLatestEvaluationsUseCase: ListLatestEvaluationsUseCase
) : ViewModel() {

    private var currentPage = 0
    private var hasMorePages = true
    private var lastLoadedUnsafeLevel: Int? = null

    private val _uiState = MutableStateFlow(FeedUiState(isLoading = true))
    val uiState = _uiState.asStateFlow()

    init {
        reload()
    }

    fun syncUnsafeConfiguration(currentLevel: Int) {
        val last = lastLoadedUnsafeLevel
        if (last == null) {
            lastLoadedUnsafeLevel = currentLevel
        } else if (last != currentLevel) {
            lastLoadedUnsafeLevel = currentLevel
            reload()
        }
    }

    fun refresh() {
        if (_uiState.value.isRefreshing) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, isLoadingMore = false, hasError = false) }
            loadFirstPage()
        }
    }

    fun loadNextPage() {
        if (!canLoadNextPage()) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            loadPage(currentPage + 1, previousItems = _uiState.value.items)
        }
    }

    private fun canLoadNextPage(): Boolean {
        val state = _uiState.value
        val isBusy = state.isLoading || state.isLoadingMore || state.isRefreshing
        return hasMorePages && !isBusy
    }

    private fun reload() {
        viewModelScope.launch {
            _uiState.update { it.copy(items = emptyList(), isLoading = true, isLoadingMore = false, hasError = false) }
            loadFirstPage()
        }
    }

    private suspend fun loadFirstPage() {
        loadPage(FIRST_PAGE, previousItems = emptyList())
    }

    private suspend fun loadPage(page: Int, previousItems: List<Evaluation>) {
        val result = listLatestEvaluationsUseCase(page)
        if (result.isFailure) {
            _uiState.update { it.copy(isLoading = false, isLoadingMore = false, isRefreshing = false, hasError = true) }
            return
        }

        val items = (previousItems + result.getOrDefault(emptyList())).distinctBy { item ->
            Triple(item.packageName, item.microg, item.secure)
        }
        currentPage = page
        hasMorePages = items.size > previousItems.size
        _uiState.update {
            it.copy(items = items, isLoading = false, isLoadingMore = false, isRefreshing = false)
        }
    }

    private companion object {
        const val FIRST_PAGE = 1
    }
}
