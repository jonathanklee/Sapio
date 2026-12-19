package com.klee.sapio.domain

import com.klee.sapio.domain.model.Environment
import com.klee.sapio.domain.model.Evaluation
import com.klee.sapio.domain.model.EvaluationHistory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

open class FetchEvaluationHistoryUseCase @Inject constructor(
    private val evaluationRepository: EvaluationRepository
) {

    open operator fun invoke(packageName: String): Flow<Result<Map<Environment, EvaluationHistory>>> = flow {
        val cached = evaluationRepository.cachedEvaluationHistory(packageName)
        if (cached.isNotEmpty()) {
            emit(Result.success(cached.groupByEnvironment()))
        }

        emit(evaluationRepository.fetchEvaluationHistory(packageName).map { it.groupByEnvironment() })
    }

    private fun List<Evaluation>.groupByEnvironment(): Map<Environment, EvaluationHistory> {
        return groupBy { Environment(it.microg, it.secure) }
            .mapNotNull { (environment, group) ->
                EvaluationHistory.of(group)?.let { environment to it }
            }
            .toMap()
    }
}
