package com.klee.sapio.domain.model

enum class VerifiedBootState {
    GREEN,
    YELLOW,
    ORANGE,
    RED,
    UNKNOWN;

    companion object {
        private const val ATTESTATION_GREEN = 0
        private const val ATTESTATION_YELLOW = 1
        private const val ATTESTATION_ORANGE = 2
        private const val ATTESTATION_RED = 3
        private const val PROPERTY_GREEN = "green"
        private const val PROPERTY_YELLOW = "yellow"
        private const val PROPERTY_ORANGE = "orange"
        private const val PROPERTY_RED = "red"

        fun fromAttestationValue(value: Int): VerifiedBootState {
            return when (value) {
                ATTESTATION_GREEN -> GREEN
                ATTESTATION_YELLOW -> YELLOW
                ATTESTATION_ORANGE -> ORANGE
                ATTESTATION_RED -> RED
                else -> UNKNOWN
            }
        }

        fun fromPropertyValue(value: String): VerifiedBootState {
            return when (value) {
                PROPERTY_GREEN -> GREEN
                PROPERTY_YELLOW -> YELLOW
                PROPERTY_ORANGE -> ORANGE
                PROPERTY_RED -> RED
                else -> UNKNOWN
            }
        }
    }
}
