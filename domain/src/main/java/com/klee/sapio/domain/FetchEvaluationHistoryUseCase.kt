package com.klee.sapio.domain

import com.klee.sapio.domain.model.Environment
import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.EvaluationHistory
import com.klee.sapio.domain.model.EvaluationHistoryUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

open class FetchEvaluationHistoryUseCase @Inject constructor(
    private val evaluationRepository: EvaluationRepository
) {

    open operator fun invoke(packageName: String): Flow<EvaluationHistoryUpdate> = flow {
        val cached = evaluationRepository.cachedEvaluationHistory(packageName)
        if (cached.isNotEmpty()) {
            emit(EvaluationHistoryUpdate.Saved(cached.groupByEnvironment()))
        }

        val fetched = evaluationRepository.fetchEvaluationHistory(packageName).map { it.groupByEnvironment() }
        emit(EvaluationHistoryUpdate.Fetched(fetched))
    }

    private fun List<Evaluation>.groupByEnvironment(): Map<Environment, EvaluationHistory> {
        return groupBy { Environment(it.microg, it.secure) }
            .mapNotNull { (environment, group) ->
                EvaluationHistory.of(group)?.let { environment to it }
            }
            .toMap()
    }
}
