package com.klee.sapio.data.system

import android.annotation.SuppressLint
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SystemPropertyReader @Inject constructor() {

    @SuppressLint("PrivateApi")
    fun read(name: String): String {
        return try {
            val systemProperties = Class.forName(SYSTEM_PROPERTIES_CLASS)
            val get = systemProperties.getMethod("get", String::class.java, String::class.java)
            (get.invoke(null, name, "") as String).trim()
        } catch (ignored: ReflectiveOperationException) {
            ""
        } catch (ignored: IllegalArgumentException) {
            ""
        }
    }

    private companion object {
        const val SYSTEM_PROPERTIES_CLASS = "android.os.SystemProperties"
    }
}
