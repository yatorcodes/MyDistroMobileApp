package com.emmanuelyator.mydistro.feature.driver.domain

import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.core.model.Driver

interface DriverRepository {
    suspend fun getDriver(driverId: String): DataResult<Driver>
    suspend fun updateAvailability(driverId: String, available: Boolean): DataResult<Driver>
    suspend fun updateProfile(
        driverId: String,
        fullName: String?,
        email: String?,
        phoneNumber: String?,
        licenseNumber: String?
    ): DataResult<Driver>
}
