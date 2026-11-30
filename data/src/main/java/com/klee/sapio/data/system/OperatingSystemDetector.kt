package com.klee.sapio.data.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.klee.sapio.domain.OperatingSystemInfo
import com.klee.sapio.domain.model.OperatingSystem
import com.klee.sapio.domain.model.OperatingSystemName
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OperatingSystemDetector @Inject constructor(
    @ApplicationContext private val context: Context
) : OperatingSystemInfo {

    override fun getOperatingSystem(): OperatingSystem = cachedOperatingSystem

    private val cachedOperatingSystem: OperatingSystem by lazy { detectOperatingSystem() }

    private fun detectOperatingSystem(): OperatingSystem {
        return OperatingSystem(detectNameOrFallback(), Build.VERSION.SDK_INT)
    }

    private fun detectNameOrFallback(): String {
        return try {
            detectName()
        } catch (ignored: RuntimeException) {
            OperatingSystemName.OTHER
        }
    }

    private fun detectName(): String = when {
        hasSystemApp(E_OS_APP_STORE_PACKAGE) -> OperatingSystemName.E_OS
        hasSystemApp(IODE_OS_APP_PACKAGE) -> OperatingSystemName.IODE_OS
        hasSystemApp(CALYX_OS_WORK_PROFILE_APP_PACKAGE) -> OperatingSystemName.CALYX_OS
        hasSystemApp(GRAPHENE_OS_APP_STORE_PACKAGE) -> OperatingSystemName.GRAPHENE_OS
        context.packageManager.hasSystemFeature(LINEAGE_OS_FEATURE) -> OperatingSystemName.LINEAGE_OS
        else -> OperatingSystemName.OTHER
    }

    @SuppressLint("InlinedApi")
    private fun hasSystemApp(packageName: String): Boolean {
        return try {
            val application = context.packageManager.getApplicationInfo(
                packageName,
                PackageManager.MATCH_UNINSTALLED_PACKAGES
            )
            application.flags and ApplicationInfo.FLAG_SYSTEM != 0
        } catch (ignored: PackageManager.NameNotFoundException) {
            false
        }
    }

    private companion object {
        const val E_OS_APP_STORE_PACKAGE = "foundation.e.apps"
        const val IODE_OS_APP_PACKAGE = "com.iode.app"
        const val CALYX_OS_WORK_PROFILE_APP_PACKAGE = "org.calyxos.bellis"
        const val GRAPHENE_OS_APP_STORE_PACKAGE = "app.grapheneos.apps"
        const val LINEAGE_OS_FEATURE = "org.lineageos.android"
    }
}
