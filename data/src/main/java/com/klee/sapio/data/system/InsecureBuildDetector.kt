package com.klee.sapio.data.system

import android.os.Build
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InsecureBuildDetector @Inject constructor(
    private val systemProperties: SystemPropertyReader
) {

    fun isInsecureBuild(): Boolean {
        return isSignedWithTestKeys() || isDebuggable() || isSecureModeDisabled()
    }

    private fun isSignedWithTestKeys(): Boolean = Build.TAGS.orEmpty().contains(TEST_KEYS_TAG)

    private fun isDebuggable(): Boolean = systemProperties.read(DEBUGGABLE_PROPERTY) == ENABLED

    private fun isSecureModeDisabled(): Boolean = systemProperties.read(SECURE_PROPERTY) == DISABLED

    private companion object {
        const val TEST_KEYS_TAG = "test-keys"
        const val DEBUGGABLE_PROPERTY = "ro.debuggable"
        const val SECURE_PROPERTY = "ro.secure"
        const val ENABLED = "1"
        const val DISABLED = "0"
    }
}
