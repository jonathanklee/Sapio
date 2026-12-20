package com.klee.sapio.domain.model

sealed interface EvaluationHistoryUpdate {

    data class Saved(val histories: Map<Environment, EvaluationHistory>) : EvaluationHistoryUpdate

    data class Fetched(val histories: Result<Map<Environment, EvaluationHistory>>) : EvaluationHistoryUpdate
}
