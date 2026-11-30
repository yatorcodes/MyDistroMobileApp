package com.emmanuelyator.mydistro.feature.driver.data

import com.emmanuelyator.mydistro.core.common.AppError
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.core.model.Driver
import com.emmanuelyator.mydistro.feature.driver.domain.DriverRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkDriverRepository @Inject constructor(
    private val api: DriverApiService
) : DriverRepository {

    override suspend fun getDriver(driverId: String): DataResult<Driver> {
        return try {
            val response = api.getDriver(driverId)
            if (response.isSuccessful && response.body() != null) {
                DataResult.Success(response.body()!!.toDriver())
            } else {
                DataResult.Failure(AppError.Network("Driver profile failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun updateAvailability(driverId: String, available: Boolean): DataResult<Driver> {
        return try {
            val response = api.updateAvailability(driverId, UpdateDriverAvailabilityRequestDto(available))
            if (response.isSuccessful && response.body() != null) {
                DataResult.Success(response.body()!!.toDriver())
            } else {
                DataResult.Failure(AppError.Network("Availability update failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun updateProfile(
        driverId: String,
        fullName: String?,
        email: String?,
        phoneNumber: String?,
        licenseNumber: String?
    ): DataResult<Driver> {
        return try {
            val response = api.updateDriver(
                driverId,
                UpdateDriverRequestDto(
                    fullName = fullName,
                    email = email,
                    phoneNumber = phoneNumber,
                    licenseNumber = licenseNumber
                )
            )
            if (response.isSuccessful && response.body() != null) {
                DataResult.Success(response.body()!!.toDriver())
            } else {
                DataResult.Failure(AppError.Network("Profile update failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }
}

fun DriverResponseDto.toDriver(): Driver = Driver(
    id = id,
    fullName = fullName,
    phoneNumber = phoneNumber.orEmpty(),
    vehicleRegistration = licenseNumber.orEmpty().ifBlank { "—" },
    email = email,
    available = available ?: true,
    approvalStatus = approvalStatus,
    pendingFullName = pendingFullName,
    pendingPhoneNumber = pendingPhoneNumber
)
