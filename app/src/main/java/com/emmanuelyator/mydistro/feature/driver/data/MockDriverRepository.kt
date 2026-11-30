package com.emmanuelyator.mydistro.feature.driver.data

import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.core.model.Driver
import com.emmanuelyator.mydistro.feature.driver.domain.DriverRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

@Singleton
class MockDriverRepository @Inject constructor() : DriverRepository {

    private val driver = MutableStateFlow(
        Driver(
            id = "drv-001",
            fullName = "Alex Mwangi",
            phoneNumber = "+254712345678",
            vehicleRegistration = "KDA 421X",
            email = "alex.mwangi@mydistro.co.ke",
            available = true,
            approvalStatus = "APPROVED"
        )
    )

    override suspend fun getDriver(driverId: String): DataResult<Driver> {
        delay(300)
        return DataResult.Success(driver.value.copy(id = driverId.ifBlank { driver.value.id }))
    }

    override suspend fun updateAvailability(driverId: String, available: Boolean): DataResult<Driver> {
        delay(300)
        driver.value = driver.value.copy(available = available)
        return DataResult.Success(driver.value)
    }

    override suspend fun updateProfile(
        driverId: String,
        fullName: String?,
        email: String?,
        phoneNumber: String?,
        licenseNumber: String?
    ): DataResult<Driver> {
        delay(400)
        driver.value = driver.value.copy(
            fullName = fullName ?: driver.value.fullName,
            email = email ?: driver.value.email,
            phoneNumber = phoneNumber ?: driver.value.phoneNumber,
            vehicleRegistration = licenseNumber ?: driver.value.vehicleRegistration
        )
        return DataResult.Success(driver.value)
    }
}
