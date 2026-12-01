package com.bloodnetwork.bangladesh.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    @SerialName("firstName") val firstName: String,
    @SerialName("lastName") val lastName: String,
    @SerialName("phoneNumber") val phoneNumber: String,
    @SerialName("password") val password: String,
    @SerialName("email") val email: String? = null,
    @SerialName("role") val role: UserRole = UserRole.Requester,
)

@Serializable
data class LoginRequest(
    @SerialName("phoneNumber") val phoneNumber: String,
    @SerialName("password") val password: String,
)

@Serializable
data class RefreshTokenRequest(
    @SerialName("refreshToken") val refreshToken: String,
)

@Serializable
data class AuthResponse(
    @SerialName("accessToken") val accessToken: String,
    @SerialName("refreshToken") val refreshToken: String,
    @SerialName("user") val user: UserDto,
)

@Serializable
data class UserDto(
    @SerialName("id") val id: String,
    @SerialName("firstName") val firstName: String,
    @SerialName("lastName") val lastName: String,
    @SerialName("phoneNumber") val phoneNumber: String,
    @SerialName("email") val email: String? = null,
    @SerialName("role") val role: UserRole = UserRole.Requester,
    @SerialName("isPhoneVerified") val isPhoneVerified: Boolean = false,
    @SerialName("mustChangePassword") val mustChangePassword: Boolean = false,
    @SerialName("createdAt") val createdAt: String = "",
    @SerialName("photoUrl") val photoUrl: String? = null,
    @SerialName("isEmailVerified") val isEmailVerified: Boolean = false,
) {
    val fullName: String get() = "$firstName $lastName"
}

@Serializable
data class UpdateProfileRequest(
    @SerialName("currentPassword") val currentPassword: String,
    @SerialName("newEmail") val newEmail: String? = null,
    @SerialName("newPhoneNumber") val newPhoneNumber: String? = null,
    @SerialName("newPassword") val newPassword: String? = null,
    @SerialName("newPhotoUrl") val newPhotoUrl: String? = null,
)

/** Permanent account + data deletion (Play "account deletion" policy). Password re-confirms the user. */
@Serializable
data class DeleteAccountRequest(
    @SerialName("currentPassword") val currentPassword: String,
)

/** User-submitted abuse report; the backend's POST api/reports contract. */
@Serializable
data class CreateReportRequest(
    /** Omitted when only [bloodRequestId] is known (a donor isn't given the requester's user id). */
    @SerialName("reportedUserId") val reportedUserId: String? = null,
    @SerialName("bloodRequestId") val bloodRequestId: String? = null,
    @SerialName("reason") val reason: String,
    @SerialName("description") val description: String? = null,
)

/** Reply to PUT api/photos/me: the address the new picture is served from. */
@Serializable
data class PhotoUploadResponse(
    @SerialName("photoUrl") val photoUrl: String? = null,
)

@Serializable
data class ApiError(
    @SerialName("message") val message: String? = null,
)


/** /auth/register answers either with a signed-in session or "check your email for a code". */
@Serializable
data class RegisterResponse(
    @SerialName("accessToken") val accessToken: String? = null,
    @SerialName("refreshToken") val refreshToken: String? = null,
    @SerialName("user") val user: UserDto? = null,
    @SerialName("emailVerificationRequired") val emailVerificationRequired: Boolean = false,
    @SerialName("email") val email: String? = null,
    @SerialName("message") val message: String? = null,
)

@Serializable
data class VerifyEmailRequest(
    @SerialName("phoneNumber") val phoneNumber: String,
    @SerialName("code") val code: String,
)

@Serializable
data class ResendCodeRequest(@SerialName("phoneNumber") val phoneNumber: String)

@Serializable
data class ForgotPasswordRequest(@SerialName("identifier") val identifier: String)

@Serializable
data class ResetPasswordRequest(
    @SerialName("identifier") val identifier: String,
    @SerialName("code") val code: String,
    @SerialName("newPassword") val newPassword: String,
)

@Serializable
data class CodeSentResponse(
    @SerialName("email") val email: String? = null,
    @SerialName("message") val message: String? = null,
)

@Serializable
data class GoogleSignInRequest(
    @SerialName("idToken") val idToken: String,
    @SerialName("phoneNumber") val phoneNumber: String? = null,
    @SerialName("role") val role: UserRole? = null,
)

@Serializable
data class FirstLoginChangeRequest(
    @SerialName("newEmail") val newEmail: String,
    @SerialName("newPassword") val newPassword: String,
    @SerialName("currentPassword") val currentPassword: String,
)

@Serializable
data class DonationRecordDto(
    @SerialName("id") val id: String = "",
    @SerialName("donationDate") val donationDate: String = "",
    @SerialName("donationLocation") val donationLocation: String? = null,
    @SerialName("units") val units: Int? = null,
    @SerialName("bloodRequestId") val bloodRequestId: String? = null,
)
