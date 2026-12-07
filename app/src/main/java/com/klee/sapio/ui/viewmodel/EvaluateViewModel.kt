package com.klee.sapio.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klee.sapio.domain.DeviceInfo
import com.klee.sapio.ui.state.EvaluateUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EvaluateViewModel @Inject constructor(
    private val deviceInfo: DeviceInfo
) : ViewModel() {

    private val _uiState = MutableStateFlow(EvaluateUiState(gmsType = deviceInfo.getGmsType()))
    val uiState = _uiState.asStateFlow()

    init {
        loadUserType()
    }

    private fun loadUserType() {
        viewModelScope.launch {
            val userType = deviceInfo.isPermissive()
            _uiState.update { it.copy(userType = userType) }
        }
    }
}
