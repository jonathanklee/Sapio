package com.klee.sapio.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.toBitmap
import com.klee.sapio.R
import com.klee.sapio.domain.model.InstalledApplication
import com.klee.sapio.ui.view.MainActivity

class CompatibilityNotificationManager(
    private val context: Context
) {
    fun show(notification: CompatibilityNotification) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(notificationManager)
        notificationManager.notify(NOTIFICATION_ID, build(notification))
    }

    private fun build(notification: CompatibilityNotification): Notification {
        return when (notification.mode) {
            CompatibilityNotificationMode.INCOMPATIBLE_APP -> buildIncompatibleAppNotification(notification.app)
            CompatibilityNotificationMode.EVALUATION_REQUEST -> buildEvaluationRequestNotification(notification.app)
        }
    }

    private fun ensureChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.compatibility_check_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.compatibility_check_channel_description)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildIncompatibleAppNotification(app: InstalledApplication): Notification {
        val body = context.getString(R.string.compatibility_check_notification_body, app.name)

        return createBuilder(app)
            .setContentTitle(context.getString(R.string.compatibility_check_notification_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(createEvaluationsPendingIntent(app, shareImmediately = false))
            .addAction(
                android.R.drawable.ic_menu_share,
                context.getString(R.string.compatibility_check_notification_share_action),
                createEvaluationsPendingIntent(app, shareImmediately = true)
            )
            .build()
    }

    private fun buildEvaluationRequestNotification(app: InstalledApplication): Notification {
        val body = context.getString(R.string.evaluation_request_notification_body, app.name)

        return createBuilder(app)
            .setContentTitle(context.getString(R.string.evaluation_request_notification_title, app.name))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(createEvaluatePendingIntent(app))
            .addAction(
                android.R.drawable.ic_menu_edit,
                context.getString(R.string.evaluation_request_notification_action),
                createEvaluatePendingIntent(app)
            )
            .build()
    }

    private fun createBuilder(app: InstalledApplication): NotificationCompat.Builder {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_info)
            .setAutoCancel(false)
        val icon = getAppIcon(app.packageName)
        if (icon != null) {
            builder.setLargeIcon(icon)
        }

        return builder
    }

    private fun createEvaluationsPendingIntent(
        app: InstalledApplication,
        shareImmediately: Boolean
    ): PendingIntent {
        val intent = createMainActivityIntent(app).apply {
            if (shareImmediately) {
                putExtra(MainActivity.EXTRA_SHARE_IMMEDIATELY, true)
                putExtra(MainActivity.EXTRA_NOTIFICATION_ID, NOTIFICATION_ID)
            }
        }
        val requestCode = if (shareImmediately) {
            app.packageName.hashCode() + SHARE_REQUEST_OFFSET
        } else {
            app.packageName.hashCode()
        }

        return createPendingIntent(intent, requestCode)
    }

    private fun createEvaluatePendingIntent(app: InstalledApplication): PendingIntent {
        val intent = createMainActivityIntent(app).apply {
            putExtra(MainActivity.EXTRA_EVALUATE, true)
            putExtra(MainActivity.EXTRA_NOTIFICATION_ID, NOTIFICATION_ID)
        }

        return createPendingIntent(intent, app.packageName.hashCode() + EVALUATE_REQUEST_OFFSET)
    }

    private fun createMainActivityIntent(app: InstalledApplication): Intent {
        return Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_PACKAGE_NAME, app.packageName)
            putExtra(MainActivity.EXTRA_APP_NAME, app.name)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
    }

    private fun createPendingIntent(intent: Intent, requestCode: Int): PendingIntent {
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getAppIcon(packageName: String): Bitmap? {
        return try {
            val icon: Drawable? = context.packageManager.getApplicationIcon(packageName)
            icon?.toBitmap()
        } catch (ignored: PackageManager.NameNotFoundException) {
            null
        }
    }

    private companion object {
        const val CHANNEL_ID = "compatibility_check"
        const val NOTIFICATION_ID = 2201
        const val SHARE_REQUEST_OFFSET = 1
        const val EVALUATE_REQUEST_OFFSET = 2
    }
}
