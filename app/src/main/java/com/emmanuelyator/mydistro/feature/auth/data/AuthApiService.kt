package com.emmanuelyator.mydistro.feature.auth.data

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part

interface AuthApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

    @POST("api/auth/verify-account")
    suspend fun verifyAccount(@Body request: VerifyOtpRequest): Response<AuthResponse>

    @POST("api/auth/resend-verification")
    suspend fun resendVerification(@Body request: IdentifierRequest): Response<MessageResponse>

    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(@Body request: IdentifierRequest): Response<MessageResponse>

    @POST("api/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<MessageResponse>

    @GET("api/users/me")
    suspend fun currentUser(): Response<UserProfileDto>

    @PUT("api/users/me")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): Response<UserProfileDto>

    @POST("api/users/me/password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<MessageResponse>

    @Multipart
    @POST("api/users/me/avatar")
    suspend fun uploadAvatar(@Part avatar: MultipartBody.Part): Response<UserProfileDto>

    @GET("api/v1/drivers/me")
    suspend fun driverProfile(): Response<DriverSelfProfileDto>

    @DELETE("api/users/me")
    suspend fun deleteAccount(): Response<Unit>
}

data class LoginRequest(
    val identifier: String,
    val password: String
)

data class AuthResponse(
    val accessToken: String,
    val user: UserResponseDto
)

data class UserResponseDto(
    val id: String,
    val role: String? = null,
    val fullName: String? = null
)

data class RegisterRequest(
    val fullName: String,
    val email: String?,
    val phoneNumber: String,
    val password: String,
    val role: String = "CUSTOMER"
)

data class RegisterResponse(
    val userId: String? = null,
    val message: String? = null
)

data class IdentifierRequest(
    val identifier: String
)

data class VerifyOtpRequest(
    val identifier: String,
    val otp: String
)

data class ResetPasswordRequest(
    val identifier: String,
    val otp: String,
    val newPassword: String
)

data class MessageResponse(
    val message: String? = null
)

data class UpdateProfileRequest(
    val fullName: String,
    val email: String?,
    val phoneNumber: String,
    val shopName: String? = null
)

data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String
)

data class DriverSelfProfileDto(
    val id: String,
    val fullName: String? = null,
    val phoneNumber: String? = null,
    val email: String? = null,
    val approvalStatus: String? = null,
    val available: Boolean? = null,
    val pendingFullName: String? = null,
    val pendingPhoneNumber: String? = null,
    val vehicleRegistration: String? = null,
    val vehicleMake: String? = null,
    val vehicleModel: String? = null,
    val vehicleType: String? = null,
    val vehicleImageUrl: String? = null,
    val avatarUrl: String? = null
)

data class UserProfileDto(
    val id: String? = null,
    val fullName: String? = null,
    val email: String? = null,
    val phoneNumber: String? = null,
    val role: String? = null,
    val organizationName: String? = null,
    val avatarUrl: String? = null
)
