package com.klee.sapio.data.system

import android.annotation.SuppressLint
import com.klee.sapio.domain.model.VerifiedBootState
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VerifiedBootStateProperty @Inject constructor() {

    fun read(): VerifiedBootState {
        return VerifiedBootState.fromPropertyValue(readProperty())
    }

    @SuppressLint("PrivateApi")
    private fun readProperty(): String {
        return try {
            val systemProperties = Class.forName(SYSTEM_PROPERTIES_CLASS)
            val get = systemProperties.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, VERIFIED_BOOT_STATE_PROPERTY, "") as String).trim()
        } catch (ignored: ReflectiveOperationException) {
            ""
        } catch (ignored: IllegalArgumentException) {
            ""
        }
    }

    private companion object {
        const val SYSTEM_PROPERTIES_CLASS = "android.os.SystemProperties"
        const val VERIFIED_BOOT_STATE_PROPERTY = "ro.boot.verifiedbootstate"
    }
}
