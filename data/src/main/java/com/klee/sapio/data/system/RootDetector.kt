package com.klee.sapio.data.system

import android.content.Context
import com.scottyab.rootbeer.RootBeer
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RootDetector @Inject constructor(
    @ApplicationContext context: Context
) {

    private val rootBeer = RootBeer(context)

    fun isRooted(): Boolean {
        return hasRootManagementApp() || hasRootBinary() || hasWritableSystemPath()
    }

    private fun hasRootManagementApp(): Boolean {
        return rootBeer.detectRootManagementApps(ADDITIONAL_ROOT_MANAGEMENT_APPS)
    }

    private fun hasRootBinary(): Boolean {
        return rootBeer.checkForSuBinary() ||
            rootBeer.checkForMagiskBinary() ||
            rootBeer.checkSuExists() ||
            rootBeer.checkForRootNative()
    }

    private fun hasWritableSystemPath(): Boolean = rootBeer.checkForRWPaths()

    private companion object {
        val ADDITIONAL_ROOT_MANAGEMENT_APPS = arrayOf(
            "me.weishu.kernelsu",
            "com.rifsxd.ksunext",
            "me.bmax.apatch",
            "io.github.huskydg.magisk",
            "io.github.vvb2060.magisk"
        )
    }
}
