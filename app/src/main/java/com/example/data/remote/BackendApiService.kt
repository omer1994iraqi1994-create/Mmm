package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Typed REST API contract for connecting this Android client to an external HTTPS
 * Node.js/NestJS + PostgreSQL + Redis backend when deployed.
 *
 * All JWT secrets, SMS OTP keys, S2S postback HMAC secrets, Reloadly/DT One keys,
 * and Tremendous/Stripe Issuing keys remain strictly on the backend server.
 */
interface BackendApiService {

    // --- 1. Authentication, OTP & Device Binding ---
    @POST("auth/otp/request")
    suspend fun requestPhoneOtp(@Body body: OtpRequestDto): Response<OtpChallengeDto>

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): Response<AuthTokensDto>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): Response<AuthTokensDto>

    @POST("auth/google")
    suspend fun loginWithGoogle(@Body body: GoogleAuthDto): Response<AuthTokensDto>

    @POST("auth/refresh")
    suspend fun refreshTokens(@Body body: RefreshTokenDto): Response<AuthTokensDto>

    // --- 2. KYC Identity Verification ---
    @POST("kyc/submissions")
    suspend fun submitKyc(
        @Header("Authorization") bearer: String,
        @Body body: KycUploadDto
    ): Response<GenericStatusDto>

    @GET("kyc/status")
    suspend fun getKycStatus(@Header("Authorization") bearer: String): Response<GenericStatusDto>

    // --- 3. Wallet & Immutable Double-Entry Ledger ---
    @GET("wallet/balance")
    suspend fun getWalletBalance(@Header("Authorization") bearer: String): Response<WalletBalanceDto>

    @GET("wallet/ledger")
    suspend fun getLedgerHistory(@Header("Authorization") bearer: String): Response<List<LedgerJournalDto>>

    // --- 4. Earning & Server-Verified Tasks (S2S Postback processed server-side only) ---
    @GET("tasks")
    suspend fun getActiveTasks(@Header("Authorization") bearer: String): Response<List<TaskSummaryDto>>

    @POST("tasks/daily-checkin")
    suspend fun dailyCheckIn(@Header("Authorization") bearer: String): Response<GenericStatusDto>

    @POST("tasks/spin-wheel")
    suspend fun spinDailyWheel(@Header("Authorization") bearer: String): Response<GenericStatusDto>

    // --- 5. Flexible Telecom & Card Withdrawals ---
    @GET("providers")
    suspend fun getProviders(@Header("Authorization") bearer: String): Response<List<ProviderDto>>

    @POST("withdrawals/asiacell/topup")
    suspend fun requestAsiacellTopUp(
        @Header("Authorization") bearer: String,
        @Body body: TopUpWithdrawalDto
    ): Response<GenericStatusDto>

    @POST("withdrawals/asiacell/voucher")
    suspend fun requestAsiacellVoucher(
        @Header("Authorization") bearer: String,
        @Body body: TopUpWithdrawalDto
    ): Response<GenericStatusDto>

    @POST("withdrawals/prepaid-card")
    suspend fun requestPrepaidCard(
        @Header("Authorization") bearer: String,
        @Body body: CardWithdrawalDto
    ): Response<GenericStatusDto>

    @GET("withdrawals/{id}")
    suspend fun getWithdrawalStatus(
        @Header("Authorization") bearer: String,
        @Path("id") requestId: String
    ): Response<GenericStatusDto>

    // --- 6. Privacy & Compliance ---
    @DELETE("account/me")
    suspend fun requestAccountDeletion(@Header("Authorization") bearer: String): Response<GenericStatusDto>
}

@JsonClass(generateAdapter = true)
data class OtpRequestDto(val phone: String, val purpose: String, val deviceHash: String)

@JsonClass(generateAdapter = true)
data class OtpChallengeDto(val challengeId: String, val expiresInSeconds: Int)

@JsonClass(generateAdapter = true)
data class RegisterRequestDto(
    val fullName: String,
    val email: String?,
    val phone: String?,
    val otpCode: String?,
    val password: String,
    val countryCode: String,
    val birthYear: Int,
    val deviceHash: String,
    val referralCode: String?
)

@JsonClass(generateAdapter = true)
data class LoginRequestDto(val identifier: String, val password: String, val deviceHash: String)

@JsonClass(generateAdapter = true)
data class GoogleAuthDto(val idToken: String, val deviceHash: String)

@JsonClass(generateAdapter = true)
data class RefreshTokenDto(val refreshToken: String, val deviceHash: String)

@JsonClass(generateAdapter = true)
data class AuthTokensDto(val accessToken: String, val refreshToken: String, val userId: String)

@JsonClass(generateAdapter = true)
data class KycUploadDto(val documentType: String, val documentNumber: String, val idUploadToken: String, val selfieUploadToken: String)

@JsonClass(generateAdapter = true)
data class WalletBalanceDto(val points: Long, val cashUsdCents: Long, val pointsPerUsd: Long, val verifiedRevenueUsdCents: Long)

@JsonClass(generateAdapter = true)
data class LedgerJournalDto(val id: String, val type: String, val pointsDelta: Long, val usdCentsDelta: Long, val createdAtIso: String)

@JsonClass(generateAdapter = true)
data class TaskSummaryDto(val id: String, val network: String, val title: String, val rewardPoints: Long)

@JsonClass(generateAdapter = true)
data class ProviderDto(val code: String, val name: String, val denominationsIqd: List<Long>, val active: Boolean)

@JsonClass(generateAdapter = true)
data class TopUpWithdrawalDto(val providerCode: String, val targetPhone: String, val amountIqd: Long, val otpCode: String, val idempotencyKey: String)

@JsonClass(generateAdapter = true)
data class CardWithdrawalDto(val provider: String, val amountUsdCents: Long, val idempotencyKey: String)

@JsonClass(generateAdapter = true)
data class GenericStatusDto(val status: String, val message: String?)
