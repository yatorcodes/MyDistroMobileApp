package com.emmanuelyator.mydistro.feature.auth.data

import com.emmanuelyator.mydistro.BuildConfig
import com.emmanuelyator.mydistro.core.common.AppError
import com.emmanuelyator.mydistro.core.common.DataResult
import com.emmanuelyator.mydistro.core.common.Validators
import com.emmanuelyator.mydistro.core.model.Driver
import com.emmanuelyator.mydistro.core.model.UserRole
import com.emmanuelyator.mydistro.core.network.TokenStore
import com.emmanuelyator.mydistro.feature.auth.domain.AccountProfile
import com.emmanuelyator.mydistro.feature.auth.domain.AuthRepository
import com.emmanuelyator.mydistro.feature.auth.domain.AuthSession
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.Response

@Singleton
class NetworkAuthRepository @Inject constructor(
    private val apiService: AuthApiService,
    private val invitationApi: InvitationApiService,
    private val tokenStore: TokenStore
) : AuthRepository {

    private val _session = MutableStateFlow<AuthSession?>(null)
    override val session: StateFlow<AuthSession?> = _session.asStateFlow()

    init {
        // Hydrate session if token exists
        // Note: For a robust implementation, we should also store the user details,
        // or fetch them with a /me endpoint using the token.
        // For now, we will do a simple check. If we need the real details, we would decode the JWT.
        val savedToken = tokenStore.accessToken()
        if (savedToken != null) {
            // Ideally we parse the JWT here, or load cached user details.
            // For now, we assume if we have a token, we are signed in, but we might lack details.
        }
    }

    override suspend fun loginDriver(
        phoneOrEmail: String,
        password: String
    ): DataResult<AuthSession> = performLogin(phoneOrEmail, password, UserRole.DRIVER)

    override suspend fun loginCustomer(
        phoneOrEmail: String,
        password: String
    ): DataResult<AuthSession> = performLogin(phoneOrEmail, password, UserRole.CUSTOMER)

    private suspend fun performLogin(
        phoneOrEmail: String,
        password: String,
        expectedRole: UserRole
    ): DataResult<AuthSession> {
        val identifier = phoneOrEmail.toLoginIdentifier()
        return try {
            val response = apiService.login(LoginRequest(identifier, password))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val actualRole = body.user.role.orEmpty().uppercase()
                if (actualRole != expectedRole.name) {
                    DataResult.Failure(AppError.Validation(wrongScreenMessage(actualRole, expectedRole)))
                } else {
                    DataResult.Success(saveSession(body, expectedRole))
                }
            } else {
                DataResult.Failure(
                    AppError.Validation(
                        response.errorMessage(
                            if (response.code() == 401) {
                                "Incorrect phone number or password."
                            } else {
                                "Sign-in was refused (${response.code()})"
                            }
                        )
                    )
                )
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun registerCustomer(
        fullName: String,
        phone: String,
        email: String?,
        password: String,
        preferredOtpMethod: String
    ): DataResult<Unit> {
        return try {
            val response = apiService.register(
                RegisterRequest(
                    fullName = fullName.trim(),
                    email = email?.trim()?.takeIf { it.isNotEmpty() },
                    phoneNumber = phone.trim(),
                    password = password,
                    role = "CUSTOMER"
                )
            )
            if (response.isSuccessful) DataResult.Success(Unit)
            else DataResult.Failure(AppError.Network(response.errorMessage("Registration failed")))
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun verifyOtp(identifier: String, otp: String): DataResult<AuthSession> {
        return try {
            val response = apiService.verifyAccount(VerifyOtpRequest(identifier.trim(), otp.trim()))
            if (response.isSuccessful && response.body() != null) {
                DataResult.Success(saveSession(response.body()!!, UserRole.CUSTOMER))
            } else {
                DataResult.Failure(AppError.Network(response.errorMessage("Verification failed")))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun resendOtp(identifier: String): DataResult<Unit> =
        messageCall { apiService.resendVerification(IdentifierRequest(identifier.trim())) }

    override suspend fun forgotPassword(identifier: String): DataResult<Unit> =
        messageCall { apiService.forgotPassword(IdentifierRequest(identifier.trim())) }

    override suspend fun resetPassword(
        identifier: String,
        otp: String,
        newPassword: String
    ): DataResult<Unit> = messageCall {
        apiService.resetPassword(
            ResetPasswordRequest(identifier.trim(), otp.trim(), newPassword)
        )
    }

    override suspend fun acceptInvitation(
        token: String,
        phoneNumber: String,
        password: String
    ): DataResult<Unit> {
        return try {
            val response = invitationApi.acceptInvitation(
                token,
                AcceptInvitationRequest(phoneNumber.trim(), password)
            )
            if (response.isSuccessful) DataResult.Success(Unit)
            else DataResult.Failure(AppError.Network(response.errorMessage("Could not accept invitation")))
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun currentProfile(): DataResult<AccountProfile> {
        return try {
            val response = apiService.currentUser()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                DataResult.Success(
                    body.toAccountProfile()
                )
            } else {
                DataResult.Failure(AppError.Network(response.errorMessage("Could not load your account")))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun deleteAccount(): DataResult<Unit> {
        return try {
            val response = apiService.deleteAccount()
            if (response.isSuccessful) {
                tokenStore.clear()
                _session.value = null
                DataResult.Success(Unit)
            } else {
                DataResult.Failure(AppError.Network(response.errorMessage("Could not delete account")))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    private suspend fun messageCall(call: suspend () -> Response<MessageResponse>): DataResult<Unit> {
        return try {
            val response = call()
            if (response.isSuccessful) DataResult.Success(Unit)
            else DataResult.Failure(AppError.Network(response.errorMessage("Request failed")))
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    private fun saveSession(body: AuthResponse, fallbackRole: UserRole): AuthSession {
        tokenStore.save(body.accessToken)
        val parsedRole = try {
            UserRole.valueOf(body.user.role.orEmpty().uppercase())
        } catch (_: Exception) {
            fallbackRole
        }
        return AuthSession(
            userId = body.user.id,
            role = parsedRole,
            displayName = body.user.fullName?.takeIf { it.isNotBlank() } ?: "Account"
        ).also { _session.value = it }
    }

    override suspend fun currentDriver(): DataResult<Driver> {
        val currentSession = _session.value
        if (currentSession == null || currentSession.role != UserRole.DRIVER) {
            return DataResult.Failure(AppError.Unauthorized)
        }
        
        return try {
            val response = apiService.driverProfile()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                DataResult.Success(
                    Driver(
                        id = body.id,
                        fullName = body.fullName?.takeIf { it.isNotBlank() } ?: currentSession.displayName,
                        phoneNumber = body.phoneNumber.orEmpty(),
                        vehicleRegistration = body.vehicleRegistration?.takeIf { it.isNotBlank() } ?: "—",
                        email = body.email,
                        available = body.available ?: true,
                        approvalStatus = body.approvalStatus,
                        pendingFullName = body.pendingFullName,
                        pendingPhoneNumber = body.pendingPhoneNumber,
                        vehicleMake = body.vehicleMake,
                        vehicleModel = body.vehicleModel,
                        vehicleType = body.vehicleType,
                        vehicleImageUrl = body.vehicleImageUrl.toAbsoluteUrl(),
                        avatarUrl = body.avatarUrl.toAbsoluteUrl()
                    )
                )
            } else {
                DataResult.Success(
                    Driver(
                        id = currentSession.userId,
                        fullName = currentSession.displayName,
                        phoneNumber = "",
                        vehicleRegistration = "—"
                    )
                )
            }
        } catch (_: Exception) {
            DataResult.Success(
                Driver(
                    id = currentSession.userId,
                    fullName = currentSession.displayName,
                    phoneNumber = "",
                    vehicleRegistration = "—"
                )
            )
        }
    }

    override suspend fun updateProfile(
        fullName: String,
        phoneNumber: String,
        email: String,
        shopName: String?
    ): DataResult<AccountProfile> {
        return try {
            val response = apiService.updateProfile(
                UpdateProfileRequest(
                    fullName = fullName.trim(),
                    email = email.trim().ifBlank { null },
                    phoneNumber = phoneNumber.trim(),
                    shopName = shopName?.trim()?.ifBlank { null }
                )
            )
            val body = response.body()
            if (response.isSuccessful && body != null) {
                val profile = body.toAccountProfile()
                _session.value = _session.value?.copy(displayName = profile.fullName)
                DataResult.Success(profile)
            } else {
                DataResult.Failure(AppError.Network(response.errorMessage("The profile could not be saved")))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): DataResult<Unit> =
        messageCall {
            apiService.changePassword(
                ChangePasswordRequest(currentPassword, newPassword)
            )
        }

    override suspend fun uploadAvatar(bytes: ByteArray, mimeType: String): DataResult<AccountProfile> {
        if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) {
            return DataResult.Failure(AppError.Network("Choose a photo up to 5 MB"))
        }
        return try {
            val body = bytes.toRequestBody((mimeType.ifBlank { "image/jpeg" }).toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("avatar", "avatar.jpg", body)
            val response = apiService.uploadAvatar(part)
            val profile = response.body()
            if (response.isSuccessful && profile != null) {
                DataResult.Success(profile.toAccountProfile())
            } else {
                DataResult.Failure(AppError.Network(response.errorMessage("The photo could not be saved")))
            }
        } catch (e: Exception) {
            DataResult.Failure(AppError.Network(e.message ?: "Connection failed"))
        }
    }

    override suspend fun logout() {
        tokenStore.clear()
        _session.value = null
    }
}

private fun UserProfileDto.toAccountProfile(): AccountProfile = AccountProfile(
    fullName = fullName.orEmpty().ifBlank { "Customer" },
    phoneNumber = phoneNumber.orEmpty(),
    email = email.orEmpty(),
    organizationName = organizationName?.takeIf { it.isNotBlank() },
    avatarUrl = avatarUrl.toAbsoluteUrl()
)

private fun String?.toAbsoluteUrl(): String? {
    val value = this?.takeIf { it.isNotBlank() } ?: return null
    if (value.startsWith("http://") || value.startsWith("https://")) {
        return value
    }
    val base = BuildConfig.BASE_URL.trimEnd('/')
    return if (value.startsWith("/")) base + value else "$base/$value"
}

private fun String.toLoginIdentifier(): String {
    val trimmed = trim()
    return if (Validators.isValidKenyanPhone(trimmed)) Validators.toE164Kenya(trimmed) else trimmed
}

private fun wrongScreenMessage(actualRole: String, expected: UserRole): String = when {
    expected == UserRole.DRIVER && actualRole == UserRole.CUSTOMER.name ->
        "This number is a customer account. Sign in from the customer screen."
    expected == UserRole.CUSTOMER && actualRole == UserRole.DRIVER.name ->
        "This number is a driver account. Open driver sign-in."
    expected == UserRole.DRIVER ->
        "This number is not a driver account."
    else ->
        "This number is not a customer account."
}

private fun Response<*>.errorMessage(fallback: String): String {
    val raw = try {
        errorBody()?.string()
    } catch (_: Exception) {
        null
    }
    val message = raw?.let {
        runCatching { JsonParser.parseString(it).asJsonObject.get("message")?.asString }.getOrNull()
    }
    return message?.takeIf { it.isNotBlank() } ?: fallback
}
