package com.klee.sapio

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.klee.sapio.data.attestation.HardwareAttestationClient
import com.klee.sapio.data.system.DeviceConfiguration
import com.klee.sapio.data.system.InsecureBuildDetector
import com.klee.sapio.data.system.RootDetector
import com.klee.sapio.data.system.VerifiedBootStateProperty
import com.klee.sapio.domain.model.GmsType
import com.klee.sapio.domain.model.UserType
import com.klee.sapio.domain.model.VerifiedBootState
import kotlinx.coroutines.runBlocking
import org.junit.Assert
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mock
import org.mockito.Mockito
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Config.NONE

@RunWith(RobolectricTestRunner::class)
@Config(manifest = NONE, sdk = [Build.VERSION_CODES.M])
class DeviceConfigurationTest {

    private lateinit var deviceConfiguration: DeviceConfiguration

    @Mock
    private lateinit var mockedContext: Context

    @Mock
    private lateinit var mockedPackageManager: PackageManager

    private lateinit var fakeGmsApp: ApplicationInfo
    private lateinit var fakeMicroGApp: ApplicationInfo
    private lateinit var fakeRegularApp: ApplicationInfo

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)

        fakeGmsApp = ApplicationInfo().apply {
            packageName = DeviceConfiguration.GMS_SERVICES_PACKAGE_NAME
            name = "Google Play Services"
        }

        fakeMicroGApp = ApplicationInfo().apply {
            packageName = DeviceConfiguration.GMS_SERVICES_PACKAGE_NAME
            name = "microG Services Core"
        }

        fakeRegularApp = ApplicationInfo().apply {
            packageName = "com.example.app"
            name = "Example App"
        }

        // Setup the mocked context and package manager BEFORE creating DeviceConfiguration
        Mockito.`when`(mockedContext.packageManager).thenReturn(mockedPackageManager)

        // Create DeviceConfiguration with mocked context
        deviceConfiguration = DeviceConfiguration(mockedContext)
    }

    @Test
    fun test_getGmsType_withGooglePlayServices() {
        // Setup the mock behavior BEFORE creating DeviceConfiguration
        val apps = listOf(fakeGmsApp, fakeRegularApp)
        Mockito.`when`(mockedPackageManager.getInstalledApplications(0))
            .thenReturn(apps)
        Mockito.`when`(mockedPackageManager.getApplicationLabel(eq(fakeGmsApp)))
            .thenReturn("Google Play Services")

        // Recreate DeviceConfiguration with the properly mocked context
        deviceConfiguration = DeviceConfiguration(mockedContext)

        val result = deviceConfiguration.getGmsType()
        Assert.assertEquals("Should return Google Play Services type", GmsType.GOOGLE_PLAY_SERVICES, result)
    }

    @Test
    fun test_getGmsType_withMicroG() {
        // Setup the mock behavior BEFORE creating DeviceConfiguration
        val apps = listOf(fakeMicroGApp, fakeRegularApp)
        Mockito.`when`(mockedPackageManager.getInstalledApplications(0))
            .thenReturn(apps)
        Mockito.`when`(mockedPackageManager.getApplicationLabel(eq(fakeMicroGApp)))
            .thenReturn("microG Services Core")

        // Recreate DeviceConfiguration with the properly mocked context
        deviceConfiguration = DeviceConfiguration(mockedContext)

        val result = deviceConfiguration.getGmsType()
        Assert.assertEquals("Should return microG type", GmsType.MICROG, result)
    }

    @Test
    fun test_getGmsType_withMicroGRenamedAsAppCompatibilityServices() {
        val renamedMicroGApp = ApplicationInfo().apply {
            packageName = DeviceConfiguration.GMS_SERVICES_PACKAGE_NAME
        }
        val apps = listOf(renamedMicroGApp, fakeRegularApp)
        Mockito.`when`(mockedPackageManager.getInstalledApplications(0))
            .thenReturn(apps)
        Mockito.`when`(mockedPackageManager.getApplicationLabel(eq(renamedMicroGApp)))
            .thenReturn("App compatibility Services")

        deviceConfiguration = DeviceConfiguration(mockedContext)

        val result = deviceConfiguration.getGmsType()
        Assert.assertEquals(GmsType.MICROG, result)
    }

    @Test
    fun test_getGmsType_withBareAosp() {
        // Setup the mock behavior BEFORE creating DeviceConfiguration
        val apps = listOf(fakeRegularApp)
        Mockito.`when`(mockedPackageManager.getInstalledApplications(0))
            .thenReturn(apps)

        // Recreate DeviceConfiguration with the properly mocked context
        deviceConfiguration = DeviceConfiguration(mockedContext)

        val result = deviceConfiguration.getGmsType()
        Assert.assertEquals("Should return bare AOSP type", GmsType.BARE_AOSP, result)
    }

    @Test
    fun test_isPermissive_withUnlockedBootloaderAndNoRoot() {
        Assert.assertEquals(UserType.PERMISSIVE, userTypeFor(VerifiedBootState.ORANGE, rooted = false))
    }

    @Test
    fun test_isPermissive_withFailedVerifiedBoot() {
        Assert.assertEquals(UserType.PERMISSIVE, userTypeFor(VerifiedBootState.RED, rooted = false))
    }

    @Test
    fun test_isPermissive_withLockedBootloaderAndRoot() {
        Assert.assertEquals(UserType.PERMISSIVE, userTypeFor(VerifiedBootState.GREEN, rooted = true))
    }

    @Test
    fun test_isPermissive_withUnknownBootloaderStateAndRoot() {
        Assert.assertEquals(UserType.PERMISSIVE, userTypeFor(VerifiedBootState.UNKNOWN, rooted = true))
    }

    @Test
    fun test_isPermissive_withLockedBootloaderAndNoRoot() {
        Assert.assertEquals(UserType.STANDARD, userTypeFor(VerifiedBootState.GREEN, rooted = false))
    }

    @Test
    fun test_isPermissive_withCustomKeyLockedBootloaderAndNoRoot() {
        Assert.assertEquals(UserType.STANDARD, userTypeFor(VerifiedBootState.YELLOW, rooted = false))
    }

    @Test
    fun test_isPermissive_withLockedBootloaderNoRootAndInsecureBuild() {
        val userType = userTypeFor(VerifiedBootState.GREEN, rooted = false, insecureBuild = true)

        Assert.assertEquals(UserType.PERMISSIVE, userType)
    }

    @Test
    fun test_isPermissive_withUnknownBootloaderStateAndNoRoot() {
        Assert.assertEquals(UserType.PERMISSIVE, userTypeFor(VerifiedBootState.UNKNOWN, rooted = false))
    }

    @Test
    fun test_isPermissive_withFailedAttestationAndUnlockedBootloaderProperty() {
        val userType = userTypeFor(VerifiedBootState.UNKNOWN, rooted = false, propertyState = VerifiedBootState.ORANGE)

        Assert.assertEquals(UserType.PERMISSIVE, userType)
    }

    @Test
    fun test_isPermissive_withFailedAttestationAndLockedBootloaderProperty() {
        val userType = userTypeFor(VerifiedBootState.UNKNOWN, rooted = false, propertyState = VerifiedBootState.GREEN)

        Assert.assertEquals(UserType.STANDARD, userType)
    }

    @Test
    fun test_isPermissive_prefersAttestationOverProperty() {
        val userType = userTypeFor(VerifiedBootState.GREEN, rooted = false, propertyState = VerifiedBootState.ORANGE)

        Assert.assertEquals(UserType.STANDARD, userType)
    }

    private fun userTypeFor(
        bootState: VerifiedBootState,
        rooted: Boolean,
        propertyState: VerifiedBootState = VerifiedBootState.UNKNOWN,
        insecureBuild: Boolean = false
    ): Int {
        val attestationClient = Mockito.mock(HardwareAttestationClient::class.java)
        Mockito.`when`(attestationClient.readVerifiedBootState()).thenReturn(bootState)

        val rootDetector = Mockito.mock(RootDetector::class.java)
        Mockito.`when`(rootDetector.isRooted()).thenReturn(rooted)

        val verifiedBootStateProperty = Mockito.mock(VerifiedBootStateProperty::class.java)
        Mockito.`when`(verifiedBootStateProperty.read()).thenReturn(propertyState)

        val insecureBuildDetector = Mockito.mock(InsecureBuildDetector::class.java)
        Mockito.`when`(insecureBuildDetector.isInsecureBuild()).thenReturn(insecureBuild)

        return runBlocking {
            DeviceConfiguration(
                mockedContext,
                attestationClient = attestationClient,
                rootDetector = rootDetector,
                verifiedBootStateProperty = verifiedBootStateProperty,
                insecureBuildDetector = insecureBuildDetector
            ).isPermissive()
        }
    }
}
