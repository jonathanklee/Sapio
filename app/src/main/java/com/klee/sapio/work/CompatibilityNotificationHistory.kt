package com.klee.sapio.work

import android.content.Context

class CompatibilityNotificationHistory(context: Context) {

    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun nextMode(): CompatibilityNotificationMode {
        val lastModeName = preferences.getString(KEY_LAST_MODE, null)
        val lastMode = CompatibilityNotificationMode.entries.firstOrNull { it.name == lastModeName }
            ?: return CompatibilityNotificationMode.INCOMPATIBLE_APP

        return lastMode.other()
    }

    fun lastRequestedPackage(): String? {
        return preferences.getString(KEY_LAST_REQUESTED_PACKAGE, null)
    }

    fun record(notification: CompatibilityNotification) {
        val editor = preferences.edit().putString(KEY_LAST_MODE, notification.mode.name)
        if (notification.mode == CompatibilityNotificationMode.EVALUATION_REQUEST) {
            editor.putString(KEY_LAST_REQUESTED_PACKAGE, notification.app.packageName)
        }

        editor.apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "compatibility_check"
        const val KEY_LAST_MODE = "last_mode"
        const val KEY_LAST_REQUESTED_PACKAGE = "last_requested_package"
    }
}
