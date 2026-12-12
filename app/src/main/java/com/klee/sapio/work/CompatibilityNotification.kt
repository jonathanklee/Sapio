package com.klee.sapio.work

import com.klee.sapio.domain.model.InstalledApplication

data class CompatibilityNotification(
    val mode: CompatibilityNotificationMode,
    val app: InstalledApplication
)
