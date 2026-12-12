package com.klee.sapio.work

enum class CompatibilityNotificationMode {
    INCOMPATIBLE_APP,
    EVALUATION_REQUEST;

    fun other(): CompatibilityNotificationMode {
        return when (this) {
            INCOMPATIBLE_APP -> EVALUATION_REQUEST
            EVALUATION_REQUEST -> INCOMPATIBLE_APP
        }
    }
}
