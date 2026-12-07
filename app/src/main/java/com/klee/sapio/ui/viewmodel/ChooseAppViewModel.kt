package com.klee.sapio.ui.viewmodel

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klee.sapio.domain.InstalledApplicationsDataSource
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.ui.state.ChooseAppUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class ChooseAppViewModel @Inject constructor(
    private val installedApplicationsDataSource: InstalledApplicationsDataSource,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChooseAppUiState())
    val uiState = _uiState.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_PACKAGE_ADDED || intent.action == Intent.ACTION_PACKAGE_REMOVED) {
                loadApps()
            }
        }
    }

    init {
        loadApps()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    fun selectApp(app: InstalledApplication) {
        _uiState.update { it.copy(selectedApp = app) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedApp = null) }
    }

    override fun onCleared() {
        super.onCleared()
        context.unregisterReceiver(packageReceiver)
    }

    private fun loadApps() {
        viewModelScope.launch {
            val allApps = withContext(Dispatchers.IO) {
                installedApplicationsDataSource.listInstalledApplications()
            }
            _uiState.update { it.copy(apps = allApps, isLoading = false) }
        }
    }
}
