package com.emmanuelyator.mydistro.feature.auth.domain

import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.core.model.Driver
import com.emmanuelyator.mydistro.core.model.UserRole
import kotlinx.coroutines.flow.StateFlow

/**
 * The signed-in user, as far as the app is concerned.
 *
 * Deliberately does not expose the raw token to the UI layer — the token goes
 * straight into [com.emmanuelyator.mydistro.core.network.TokenStore] and only
 * the interceptor reads it.
 */
data class AuthSession(
    val userId: String,
    val role: UserRole,
    val displayName: String
)

/** The signed-in account, loaded from `GET /api/users/me`. */
data class AccountProfile(
    val fullName: String,
    val phoneNumber: String,
    val email: String,
    val organizationName: String?,
    val avatarUrl: String? = null
)

/**
 * Authentication boundary. Implementations decide whether credentials are
 * checked locally (prototype) or against the Spring Boot backend (production);
 * neither the ViewModels nor the Composables can tell the difference.
 */
interface AuthRepository {

    /** Null when nobody is signed in. Drives the app's start destination. */
    val session: StateFlow<AuthSession?>

    /**
     * Drivers are provisioned by administrators, so there is no signup — only
     * sign-in, and later a first-time password setup flow.
     */
    suspend fun loginDriver(phoneOrEmail: String, password: String): DataResult<AuthSession>

    /** Customers can self-register; login uses the same credential formats. */
    suspend fun loginCustomer(phoneOrEmail: String, password: String): DataResult<AuthSession>

    suspend fun registerCustomer(
        fullName: String,
        phone: String,
        email: String?,
        password: String,
        preferredOtpMethod: String
    ): DataResult<Unit>

    suspend fun verifyOtp(identifier: String, otp: String): DataResult<AuthSession>

    suspend fun resendOtp(identifier: String): DataResult<Unit>

    suspend fun forgotPassword(identifier: String): DataResult<Unit>

    suspend fun resetPassword(identifier: String, otp: String, newPassword: String): DataResult<Unit>

    suspend fun acceptInvitation(token: String, phoneNumber: String, password: String): DataResult<Unit>

    suspend fun deleteAccount(): DataResult<Unit>

    /** Name, phone, and email of whoever is signed in. */
    suspend fun currentProfile(): DataResult<AccountProfile>

    /** Saves the signed-in customer's photo. Drivers cannot replace their own photo. */
    suspend fun uploadAvatar(bytes: ByteArray, mimeType: String): DataResult<AccountProfile>

    /**
     * Writes the signed-in person's name, phone, and email.
     * A driver's name and phone wait for the organization; the email is saved immediately.
     */
    suspend fun updateProfile(
        fullName: String,
        phoneNumber: String,
        email: String,
        shopName: String?
    ): DataResult<AccountProfile>

    /** Replaces the signed-in password. The current password may be a temporary one. */
    suspend fun changePassword(currentPassword: String, newPassword: String): DataResult<Unit>

    /** Profile of the signed-in driver, for the dashboard header. */
    suspend fun currentDriver(): DataResult<Driver>

    suspend fun logout()
}
