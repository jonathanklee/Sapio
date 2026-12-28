package com.klee.sapio.data.system

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.klee.sapio.data.attestation.HardwareAttestationClient
import com.klee.sapio.domain.DeviceInfo
import com.klee.sapio.domain.model.GmsType
import com.klee.sapio.domain.model.UserType
import com.klee.sapio.domain.model.VerifiedBootState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class DeviceConfiguration @Inject constructor(
    @ApplicationContext private val mContext: Context,
    private val attestationClient: HardwareAttestationClient = HardwareAttestationClient(),
    private val rootDetector: RootDetector = RootDetector(mContext),
    systemProperties: SystemPropertyReader = SystemPropertyReader(),
    private val verifiedBootStateProperty: VerifiedBootStateProperty = VerifiedBootStateProperty(systemProperties),
    private val insecureBuildDetector: InsecureBuildDetector = InsecureBuildDetector(systemProperties)
) : DeviceInfo {
    companion object {
        const val GMS_SERVICES_PACKAGE_NAME = "com.google.android.gms"
    }

    private var packageManager: PackageManager = mContext.packageManager

    override fun getGmsType(): Int = cachedGmsType

    private val cachedGmsType: Int by lazy { computeGmsType() }

    private val cachedBootloaderState: VerifiedBootState by lazy { readVerifiedBootState() }

    private fun computeGmsType(): Int {
        val gmsApp = findGmsApplication() ?: return GmsType.BARE_AOSP

        return gmsTypeOf(gmsApp)
    }

    private fun findGmsApplication(): ApplicationInfo? {
        val apps = try {
            packageManager.getInstalledApplications(0)
        } catch (ignored: RuntimeException) {
            emptyList()
        }

        return apps.firstOrNull { it.packageName == GMS_SERVICES_PACKAGE_NAME }
    }

    private fun gmsTypeOf(gmsApp: ApplicationInfo): Int {
        return try {
            if (packageManager.getApplicationLabel(gmsApp).toString().contains("Google", true)) {
                GmsType.GOOGLE_PLAY_SERVICES
            } else {
                GmsType.MICROG
            }
        } catch (ignored: RuntimeException) {
            GmsType.BARE_AOSP
        }
    }

    override suspend fun isPermissive(): Int = withContext(Dispatchers.IO) { cachedUserType }

    private val cachedUserType: Int by lazy { computeUserType() }

    private fun computeUserType(): Int {
        return if (isLockedDown()) {
            UserType.STANDARD
        } else {
            UserType.PERMISSIVE
        }
    }

    private fun isLockedDown(): Boolean {
        return isBootloaderLocked() && !rootDetector.isRooted() && !insecureBuildDetector.isInsecureBuild()
    }

    private fun isBootloaderLocked(): Boolean {
        return cachedBootloaderState == VerifiedBootState.GREEN ||
            cachedBootloaderState == VerifiedBootState.YELLOW
    }

    private fun readVerifiedBootState(): VerifiedBootState {
        val attestedState = attestationClient.readVerifiedBootState()
        if (attestedState != VerifiedBootState.UNKNOWN) {
            return attestedState
        }

        return verifiedBootStateProperty.read()
    }
}
