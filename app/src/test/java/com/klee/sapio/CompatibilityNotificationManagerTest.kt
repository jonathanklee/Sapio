package com.klee.sapio

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.work.CompatibilityNotification
import com.klee.sapio.work.CompatibilityNotificationManager
import com.klee.sapio.work.CompatibilityNotificationMode
import com.klee.sapio.ui.view.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.O])
class CompatibilityNotificationManagerTest {

    private val context = RuntimeEnvironment.getApplication()
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Test
    fun `show posts a notification naming the application`() {
        CompatibilityNotificationManager(context).show(incompatibleApp())

        val notification = shadowOf(notificationManager).allNotifications.single()
        val body = context.getString(R.string.compatibility_check_notification_body, APP_NAME)

        assertEquals(
            context.getString(R.string.compatibility_check_notification_title),
            shadowOf(notification).contentTitle
        )
        assertEquals(body, shadowOf(notification).contentText)
    }

    @Test
    fun `show creates the compatibility channel`() {
        CompatibilityNotificationManager(context).show(incompatibleApp())

        val channel = notificationManager.notificationChannels.single()

        assertEquals(
            context.getString(R.string.compatibility_check_channel_name),
            channel.name
        )
        assertEquals(
            context.getString(R.string.compatibility_check_channel_description),
            channel.description
        )
    }

    @Test
    fun `show offers a share action next to the content intent`() {
        CompatibilityNotificationManager(context).show(incompatibleApp())

        val notification = shadowOf(notificationManager).allNotifications.single()

        assertNotNull(notification.contentIntent)
        assertEquals(1, notification.actions.size)
        assertEquals(
            context.getString(R.string.compatibility_check_notification_share_action),
            notification.actions.single().title
        )
    }

    @Test
    fun `show survives an application whose icon cannot be read`() {
        CompatibilityNotificationManager(context).show(incompatibleApp())

        assertTrue(shadowOf(notificationManager).allNotifications.isNotEmpty())
    }

    @Test
    fun `content intent targets the application without sharing`() {
        CompatibilityNotificationManager(context).show(incompatibleApp())

        val intent = shadowOf(notification().contentIntent).savedIntent

        assertEquals(PACKAGE_NAME, intent.getStringExtra(MainActivity.EXTRA_PACKAGE_NAME))
        assertEquals(APP_NAME, intent.getStringExtra(MainActivity.EXTRA_APP_NAME))
        assertFalse(intent.getBooleanExtra(MainActivity.EXTRA_SHARE_IMMEDIATELY, false))
    }

    @Test
    fun `share action asks the activity to share straight away`() {
        CompatibilityNotificationManager(context).show(incompatibleApp())

        val intent = shadowOf(notification().actions.single().actionIntent).savedIntent

        assertEquals(PACKAGE_NAME, intent.getStringExtra(MainActivity.EXTRA_PACKAGE_NAME))
        assertTrue(intent.getBooleanExtra(MainActivity.EXTRA_SHARE_IMMEDIATELY, false))
        assertTrue(intent.getIntExtra(MainActivity.EXTRA_NOTIFICATION_ID, -1) > 0)
    }

    @Test
    fun `evaluation request asks whether the application works properly`() {
        CompatibilityNotificationManager(context).show(evaluationRequest())

        val notification = notification()

        assertEquals(
            context.getString(R.string.evaluation_request_notification_title, APP_NAME),
            shadowOf(notification).contentTitle
        )
        assertEquals(
            context.getString(R.string.evaluation_request_notification_body, APP_NAME),
            shadowOf(notification).contentText
        )
    }

    @Test
    fun `evaluation request opens the evaluation of the application`() {
        CompatibilityNotificationManager(context).show(evaluationRequest())

        val contentIntent = shadowOf(notification().contentIntent).savedIntent
        val actionIntent = shadowOf(notification().actions.single().actionIntent).savedIntent

        assertEquals(PACKAGE_NAME, contentIntent.getStringExtra(MainActivity.EXTRA_PACKAGE_NAME))
        assertTrue(contentIntent.getBooleanExtra(MainActivity.EXTRA_EVALUATE, false))
        assertTrue(actionIntent.getBooleanExtra(MainActivity.EXTRA_EVALUATE, false))
        assertFalse(contentIntent.getBooleanExtra(MainActivity.EXTRA_SHARE_IMMEDIATELY, false))
    }

    private fun notification() = shadowOf(notificationManager).allNotifications.single()

    private fun incompatibleApp() =
        CompatibilityNotification(CompatibilityNotificationMode.INCOMPATIBLE_APP, app())

    private fun evaluationRequest() =
        CompatibilityNotification(CompatibilityNotificationMode.EVALUATION_REQUEST, app())

    private fun app(packageName: String = PACKAGE_NAME) =
        InstalledApplication(APP_NAME, packageName, "1.0.0")

    private companion object {
        const val APP_NAME = "Sapio"
        const val PACKAGE_NAME = "com.klee.sapio.sample"
    }
}
