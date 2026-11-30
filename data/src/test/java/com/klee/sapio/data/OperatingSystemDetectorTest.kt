package com.klee.sapio.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.PackageManager.MATCH_UNINSTALLED_PACKAGES
import android.os.Build
import com.klee.sapio.data.system.OperatingSystemDetector
import com.klee.sapio.domain.model.OperatingSystemName
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [Build.VERSION_CODES.P])
class OperatingSystemDetectorTest {

    private val context: Context = Mockito.mock(Context::class.java)
    private val packageManager: PackageManager = Mockito.mock(PackageManager::class.java)

    @Before
    fun setUp() {
        Mockito.`when`(context.packageManager).thenReturn(packageManager)
        Mockito.`when`(packageManager.getApplicationInfo(anyString(), anyInt()))
            .thenThrow(PackageManager.NameNotFoundException())
    }

    @Test
    fun `detects eos from its preinstalled app store before lineageos`() {
        givenSystemApp(E_OS_APP_STORE)
        givenLineageOsFeature()

        assertEquals(OperatingSystemName.E_OS, detector().getOperatingSystem().name)
    }

    @Test
    fun `detects iodeos before lineageos`() {
        givenSystemApp(IODE_OS_APP)
        givenLineageOsFeature()

        assertEquals(OperatingSystemName.IODE_OS, detector().getOperatingSystem().name)
    }

    @Test
    fun `detects calyxos from its preinstalled work profile app`() {
        givenSystemApp(CALYX_OS_WORK_PROFILE_APP)

        assertEquals(OperatingSystemName.CALYX_OS, detector().getOperatingSystem().name)
    }

    @Test
    fun `detects grapheneos from its preinstalled app store`() {
        givenSystemApp(GRAPHENE_OS_APP_STORE)

        assertEquals(OperatingSystemName.GRAPHENE_OS, detector().getOperatingSystem().name)
    }

    @Test
    fun `detects lineageos from its system feature`() {
        givenLineageOsFeature()

        assertEquals(OperatingSystemName.LINEAGE_OS, detector().getOperatingSystem().name)
    }

    @Test
    fun `ignores sideloaded system specific apps`() {
        givenUserApp(E_OS_APP_STORE)
        givenUserApp(IODE_OS_APP)
        givenUserApp(CALYX_OS_WORK_PROFILE_APP)
        givenUserApp(GRAPHENE_OS_APP_STORE)

        assertEquals(OperatingSystemName.OTHER, detector().getOperatingSystem().name)
    }

    @Test
    fun `falls back to other`() {
        assertEquals(OperatingSystemName.OTHER, detector().getOperatingSystem().name)
    }

    @Test
    fun `falls back to other when the package manager fails`() {
        Mockito.doThrow(IllegalStateException("package manager died"))
            .`when`(packageManager).getApplicationInfo(IODE_OS_APP, MATCH_UNINSTALLED_PACKAGES)

        val operatingSystem = detector().getOperatingSystem()

        assertEquals(OperatingSystemName.OTHER, operatingSystem.name)
        assertEquals(Build.VERSION_CODES.P, operatingSystem.androidVersion)
    }

    @Test
    fun `reports the android version`() {
        assertEquals(Build.VERSION_CODES.P, detector().getOperatingSystem().androidVersion)
    }

    private fun detector() = OperatingSystemDetector(context)

    private fun givenSystemApp(packageName: String) {
        givenInstalledApp(packageName, ApplicationInfo.FLAG_SYSTEM)
    }

    private fun givenUserApp(packageName: String) {
        givenInstalledApp(packageName, 0)
    }

    private fun givenInstalledApp(packageName: String, flags: Int) {
        val application = ApplicationInfo().apply { this.flags = flags }
        Mockito.doReturn(application).`when`(packageManager).getApplicationInfo(packageName, MATCH_UNINSTALLED_PACKAGES)
    }

    private fun givenLineageOsFeature() {
        Mockito.`when`(packageManager.hasSystemFeature(LINEAGE_OS_FEATURE)).thenReturn(true)
    }

    private companion object {
        const val E_OS_APP_STORE = "foundation.e.apps"
        const val IODE_OS_APP = "com.iode.app"
        const val CALYX_OS_WORK_PROFILE_APP = "org.calyxos.bellis"
        const val GRAPHENE_OS_APP_STORE = "app.grapheneos.apps"
        const val LINEAGE_OS_FEATURE = "org.lineageos.android"
    }
}
