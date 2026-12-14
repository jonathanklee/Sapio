package com.klee.sapio.domain

import com.klee.sapio.domain.model.Environment
import com.klee.sapio.domain.model.Evaluation
import javax.inject.Inject

open class SearchEvaluationUseCase @Inject constructor(
    private val evaluationRepository: EvaluationRepository,
    private val deviceInfo: DeviceInfo
) {

    open suspend operator fun invoke(pattern: String): Result<List<Evaluation>> {
        val deviceEnvironment = Environment(deviceInfo.getGmsType(), deviceInfo.isPermissive())

        return evaluationRepository.searchEvaluations(pattern).map { evaluations ->
            evaluations
                .groupBy { it.packageName }
                .values
                .map { appEvaluations -> appEvaluations.closestTo(deviceEnvironment) }
        }
    }

    private fun List<Evaluation>.closestTo(environment: Environment): Evaluation {
        return firstOrNull { it.matches(environment) } ?: first()
    }

    private fun Evaluation.matches(environment: Environment): Boolean {
        return microg == environment.gmsType && secure == environment.userType
    }
}
