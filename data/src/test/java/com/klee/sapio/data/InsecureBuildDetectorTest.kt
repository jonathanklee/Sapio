package com.klee.sapio.data

import android.os.Build
import com.klee.sapio.data.system.InsecureBuildDetector
import com.klee.sapio.data.system.SystemPropertyReader
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowBuild

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [Build.VERSION_CODES.P])
class InsecureBuildDetectorTest {

    private val systemProperties: SystemPropertyReader = Mockito.mock(SystemPropertyReader::class.java)

    @Before
    fun setUp() {
        ShadowBuild.setTags("release-keys")
        givenProperty("ro.debuggable", "0")
        givenProperty("ro.secure", "1")
    }

    @Test
    fun `a user build signed with release keys is secure`() {
        assertFalse(detector().isInsecureBuild())
    }

    @Test
    fun `a build signed with test keys is insecure`() {
        ShadowBuild.setTags("test-keys")

        assertTrue(detector().isInsecureBuild())
    }

    @Test
    fun `a debuggable build is insecure`() {
        givenProperty("ro.debuggable", "1")

        assertTrue(detector().isInsecureBuild())
    }

    @Test
    fun `a build with secure mode disabled is insecure`() {
        givenProperty("ro.secure", "0")

        assertTrue(detector().isInsecureBuild())
    }

    @Test
    fun `a build without tags or properties is secure`() {
        ShadowBuild.setTags(null)
        givenProperty("ro.debuggable", "")
        givenProperty("ro.secure", "")

        assertFalse(detector().isInsecureBuild())
    }

    private fun givenProperty(name: String, value: String) {
        Mockito.`when`(systemProperties.read(name)).thenReturn(value)
    }

    private fun detector() = InsecureBuildDetector(systemProperties)
}
