package com.klee.sapio

import android.os.Build
import com.klee.sapio.domain.InstalledApplicationsDataSource
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.ui.viewmodel.ChooseAppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.Config.NONE

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = NONE, sdk = [Build.VERSION_CODES.M])
class ChooseAppViewModelTest {

    private val appContext = RuntimeEnvironment.getApplication()

    private val fakeApp = InstalledApplication(
        name = "Test App",
        packageName = "com.test.app",
        versionName = null
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `no app is selected at first`() {
        assertNull(buildViewModel().uiState.value.selectedApp)
    }

    @Test
    fun `the selected app is exposed`() {
        val vm = buildViewModel()

        vm.selectApp(fakeApp)

        assertEquals(fakeApp, vm.uiState.value.selectedApp)
    }

    @Test
    fun `the selection can be cleared`() {
        val vm = buildViewModel()
        vm.selectApp(fakeApp)

        vm.clearSelection()

        assertNull(vm.uiState.value.selectedApp)
    }

    private fun buildViewModel(): ChooseAppViewModel {
        val dataSource = object : InstalledApplicationsDataSource {
            override fun listInstalledApplications() = listOf(fakeApp)
            override fun getInstalledApplication(packageName: String) = fakeApp
        }

        return ChooseAppViewModel(dataSource, appContext)
    }
}
