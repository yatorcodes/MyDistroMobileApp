package com.emmanuelyator.mydistro.feature.auth.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class InvitationPublicResponse(
    val id: String? = null,
    val fullName: String? = null,
    val email: String? = null,
    val role: String? = null,
    val organizationName: String? = null,
    val organizationId: String? = null,
    val status: String? = null,
    val expiresAt: String? = null
)

data class AcceptInvitationRequest(
    val phoneNumber: String,
    val password: String
)

interface InvitationApiService {
    @GET("api/invitations/{token}")
    suspend fun getInvitation(@Path("token") token: String): Response<InvitationPublicResponse>

    @POST("api/invitations/{token}/accept")
    suspend fun acceptInvitation(
        @Path("token") token: String,
        @Body request: AcceptInvitationRequest
    ): Response<RegisterResponse>
}
