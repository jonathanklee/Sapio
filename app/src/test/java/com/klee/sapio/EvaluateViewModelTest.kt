package com.klee.sapio

import android.os.Build
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.klee.sapio.data.system.DeviceConfiguration
import com.klee.sapio.domain.model.GmsType
import com.klee.sapio.domain.model.UserType
import com.klee.sapio.ui.viewmodel.EvaluateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.Config.NONE

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = NONE, sdk = [Build.VERSION_CODES.M])
class EvaluateViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val appContext = RuntimeEnvironment.getApplication()

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `uiState initializes with device gmsType and no userType yet`() {
        val vm = buildViewModel(gmsType = GmsType.MICROG)

        assertEquals(GmsType.MICROG, vm.uiState.value.gmsType)
        assertNull(vm.uiState.value.userType)
    }

    @Test
    fun `uiState exposes the userType once it is loaded`() = runTest(dispatcher) {
        val vm = buildViewModel(userType = UserType.PERMISSIVE)

        advanceUntilIdle()

        assertEquals(UserType.PERMISSIVE, vm.uiState.value.userType)
    }

    private fun buildViewModel(gmsType: Int = GmsType.BARE_AOSP, userType: Int = UserType.STANDARD): EvaluateViewModel {
        val fakeDeviceConfig = object : DeviceConfiguration(appContext) {
            override fun getGmsType() = gmsType
            override suspend fun isPermissive() = userType
        }
        return EvaluateViewModel(fakeDeviceConfig)
    }
}
