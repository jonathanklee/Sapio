package com.klee.sapio.ui.state

data class EvaluateUiState(
    val gmsType: Int,
    val userType: Int? = null
)

sealed class EvaluateEvent {
    data class NavigateToSuccess(val packageName: String, val appName: String) : EvaluateEvent()
    object ShowError : EvaluateEvent()
}
