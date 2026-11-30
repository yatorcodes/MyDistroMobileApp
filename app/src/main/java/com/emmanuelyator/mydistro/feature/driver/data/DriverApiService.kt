package com.emmanuelyator.mydistro.feature.driver.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path

data class DriverResponseDto(
    val id: String,
    val fullName: String,
    val email: String? = null,
    val phoneNumber: String? = null,
    val status: String? = null,
    val approvalStatus: String? = null,
    val nationalId: String? = null,
    val licenseExpiryDate: String? = null,
    val licenseNumber: String? = null,
    val available: Boolean? = null,
    val currentLat: Double? = null,
    val currentLng: Double? = null,
    val lastLocationAt: String? = null,
    val pendingFullName: String? = null,
    val pendingPhoneNumber: String? = null
)

data class UpdateDriverRequestDto(
    val fullName: String? = null,
    val email: String? = null,
    val phoneNumber: String? = null,
    val licenseNumber: String? = null
)

data class UpdateDriverAvailabilityRequestDto(
    val available: Boolean
)

interface DriverApiService {
    @GET("api/v1/drivers/{driverId}")
    suspend fun getDriver(@Path("driverId") driverId: String): Response<DriverResponseDto>

    @PATCH("api/v1/drivers/{driverId}")
    suspend fun updateDriver(
        @Path("driverId") driverId: String,
        @Body request: UpdateDriverRequestDto
    ): Response<DriverResponseDto>

    @PATCH("api/v1/drivers/{driverId}/availability")
    suspend fun updateAvailability(
        @Path("driverId") driverId: String,
        @Body request: UpdateDriverAvailabilityRequestDto
    ): Response<DriverResponseDto>
}
