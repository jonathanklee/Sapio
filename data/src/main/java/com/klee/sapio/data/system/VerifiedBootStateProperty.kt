package com.klee.sapio.data.system

import com.klee.sapio.domain.model.VerifiedBootState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VerifiedBootStateProperty @Inject constructor(
    private val systemProperties: SystemPropertyReader
) {

    fun read(): VerifiedBootState {
        return VerifiedBootState.fromPropertyValue(systemProperties.read(VERIFIED_BOOT_STATE_PROPERTY))
    }

    private companion object {
        const val VERIFIED_BOOT_STATE_PROPERTY = "ro.boot.verifiedbootstate"
    }
}
