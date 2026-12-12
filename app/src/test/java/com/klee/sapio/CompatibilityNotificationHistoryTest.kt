package com.klee.sapio

import android.content.Context
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.work.CompatibilityNotification
import com.klee.sapio.work.CompatibilityNotificationHistory
import com.klee.sapio.work.CompatibilityNotificationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CompatibilityNotificationHistoryTest {

    private val context = RuntimeEnvironment.getApplication()
    private val app = InstalledApplication("App", "com.example.app", "1.0")

    @Before
    fun clearHistory() {
        context.getSharedPreferences("compatibility_check", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `first notification reports an incompatible app`() {
        assertEquals(CompatibilityNotificationMode.INCOMPATIBLE_APP, history().nextMode())
    }

    @Test
    fun `next mode alternates with the last notification shown`() {
        history().record(CompatibilityNotification(CompatibilityNotificationMode.INCOMPATIBLE_APP, app))

        assertEquals(CompatibilityNotificationMode.EVALUATION_REQUEST, history().nextMode())

        history().record(CompatibilityNotification(CompatibilityNotificationMode.EVALUATION_REQUEST, app))

        assertEquals(CompatibilityNotificationMode.INCOMPATIBLE_APP, history().nextMode())
    }

    @Test
    fun `only evaluation requests remember the requested app`() {
        history().record(CompatibilityNotification(CompatibilityNotificationMode.INCOMPATIBLE_APP, app))

        assertNull(history().lastRequestedPackage())

        history().record(CompatibilityNotification(CompatibilityNotificationMode.EVALUATION_REQUEST, app))

        assertEquals(app.packageName, history().lastRequestedPackage())
    }

    private fun history() = CompatibilityNotificationHistory(context)
}
