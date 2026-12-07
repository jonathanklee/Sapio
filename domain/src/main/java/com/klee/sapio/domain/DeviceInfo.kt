package com.klee.sapio.domain

interface DeviceInfo {
    fun getGmsType(): Int
    suspend fun isPermissive(): Int
}
