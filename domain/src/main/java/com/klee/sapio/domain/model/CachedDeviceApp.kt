package com.klee.sapio.domain.model

import java.util.Date

data class CachedDeviceApp(
    val packageName: String,
    val rating: Int?,
    val cachedAt: Long,
    val updatedAt: Date? = null
)
