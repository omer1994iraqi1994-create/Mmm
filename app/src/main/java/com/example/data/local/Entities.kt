package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object AccountRole {
    const val USER = "USER"
    const val ADMIN = "ADMIN"
}

object AccountStatus {
    const val ACTIVE = "ACTIVE"
    const val FROZEN = "FROZEN"
    const val BANNED = "BANNED"
}

object KycStatus {
    const val UNVERIFIED = "UNVERIFIED"
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

object LedgerDirection {
    const val DEBIT = "DEBIT"
    const val CREDIT = "CREDIT"
}

object LedgerAccountCode {
    const val USER_POINTS = "USER_POINTS"
    const val USER_CASH_USD = "USER_CASH_USD"
    const val PLATFORM_REVENUE = "PLATFORM_REVENUE"
    const val PLATFORM_PAYABLE = "PLATFORM_PAYABLE"
    const val WITHDRAWAL_HOLD = "WITHDRAWAL_HOLD"
    const val COMMISSION_FEE = "COMMISSION_FEE"
}

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["email"], unique = true),
        Index(value = ["phone"], unique = true),
        Index(value = ["referralCode"], unique = true),
        Index(value = ["deviceFingerprintHash"])
    ]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String?,
    val phone: String?,
    val countryCode: String,
    val birthYear: Int,
    val ageVerified18Plus: Boolean,
    val passwordHash: String,
    val passwordSalt: String,
    val role: String = AccountRole.USER,
    val status: String = AccountStatus.ACTIVE,
    val kycStatus: String = KycStatus.UNVERIFIED,
    val referralCode: String,
    /** Single-level referral only (no multi-level/pyramid hierarchy allowed). */
    val referredByUserId: String? = null,
    val deviceFingerprintHash: String,
    val streakDays: Int = 0,
    val lastCheckInEpochDay: Long = 0L,
    val dailyEarnedPoints: Long = 0L,
    val totalActualRevenueCents: Long = 0L,
    val taxFormRequired: Boolean = false,
    val termsAcceptedAt: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "device_bindings",
    indices = [
        Index(value = ["deviceFingerprintHash"], unique = true),
        Index(value = ["userId"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class DeviceBindingEntity(
    @PrimaryKey val deviceFingerprintHash: String,
    val userId: String,
    val deviceModel: String,
    val osVersion: String,
    val vpnFlagged: Boolean = false,
    val rootFlagged: Boolean = false,
    val emulatorFlagged: Boolean = false,
    val lastRiskScore: Int = 0,
    val boundAt: Long = System.currentTimeMillis(),
    val lastSeenAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "kyc_submissions",
    indices = [Index(value = ["userId"])],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class KycSubmissionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val documentType: String,
    /** Encrypted via Android Keystore AES-256-GCM. Never stored in plaintext. */
    val encryptedDocNumber: String,
    val maskedDocNumber: String,
    val idFrontUri: String,
    val selfieUri: String,
    val status: String = KycStatus.PENDING,
    val reviewerNote: String? = null,
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
)

/**
 * Immutable double-entry journal header. No UPDATE or DELETE queries permitted.
 */
@Entity(
    tableName = "journal_transactions",
    indices = [
        Index(value = ["idempotencyKey"], unique = true),
        Index(value = ["userId"]),
        Index(value = ["createdAt"])
    ]
)
data class JournalTransactionEntity(
    @PrimaryKey val id: String,
    val idempotencyKey: String,
    val userId: String,
    val type: String,
    val referenceId: String?,
    val descriptionAr: String,
    val descriptionEn: String,
    /** Verified ad/offerwall revenue in USD cents supporting the economic rule. */
    val actualRevenueCents: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Immutable double-entry ledger line. Sum of DEBITs and CREDITs per journalId must balance.
 * No UPDATE or DELETE queries permitted — reversals append compensating entries.
 */
@Entity(
    tableName = "ledger_entries",
    indices = [
        Index(value = ["journalId"]),
        Index(value = ["userId", "accountCode"]),
        Index(value = ["createdAt"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = JournalTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["journalId"],
            onDelete = ForeignKey.RESTRICT
        )
    ]
)
data class LedgerEntryEntity(
    @PrimaryKey val id: String,
    val journalId: String,
    val userId: String,
    val accountCode: String,
    val direction: String,
    val pointsAmount: Long,
    val usdCentsAmount: Long,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Reward tasks catalog (populated & executed in Module 3 with S2S postback contract).
 */
@Entity(tableName = "reward_tasks")
data class RewardTaskEntity(
    @PrimaryKey val id: String,
    val network: String,
    val category: String,
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionEn: String,
    val rewardPoints: Long,
    val estimatedRevenueCents: Long,
    val dailyLimit: Int,
    val active: Boolean = true
)

/**
 * Flexible Telecom & Payout Provider registry.
 * New carriers (e.g., Zain Iraq, Korek) can be activated from Admin without code changes.
 */
@Entity(
    tableName = "telecom_providers",
    indices = [Index(value = ["code"], unique = true)]
)
data class TelecomProviderEntity(
    @PrimaryKey val id: String,
    val code: String,
    val nameAr: String,
    val nameEn: String,
    val countryCode: String,
    val phoneRegex: String,
    val supportsDirectTopUp: Boolean,
    val supportsVoucherPin: Boolean,
    val apiAdapter: String,
    /** Comma-separated IQD amounts configured by Admin, e.g. "5000,10000,25000". */
    val availableDenominationsIqd: String,
    val providerBalanceUsdCents: Long,
    val lowBalanceThresholdCents: Long,
    val active: Boolean = true
)

/**
 * Withdrawal requests table (executed in Module 4).
 * Never stores raw card PANs — only provider tokens and AES-256-GCM encrypted voucher PINs.
 */
@Entity(
    tableName = "withdrawal_requests",
    indices = [
        Index(value = ["userId"]),
        Index(value = ["targetPhone"]),
        Index(value = ["status"])
    ]
)
data class WithdrawalRequestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val method: String,
    val providerCode: String,
    val targetPhone: String?,
    val amountPoints: Long,
    val grossUsdCents: Long,
    val feeUsdCents: Long,
    val netUsdCents: Long,
    val amountIqd: Long?,
    val status: String,
    /** Encrypted via Android Keystore AES-256-GCM; shown once prominently then accessible from history. */
    val encryptedVoucherPin: String? = null,
    val pinRevealedOnce: Boolean = false,
    /** Opaque token returned by licensed card/top-up provider (never raw card number). */
    val providerToken: String? = null,
    val failureReason: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "fraud_alerts",
    indices = [Index(value = ["userId"]), Index(value = ["createdAt"])]
)
data class FraudAlertEntity(
    @PrimaryKey val id: String,
    val userId: String?,
    val deviceFingerprintHash: String,
    val ruleCode: String,
    val severity: String,
    val detailsAr: String,
    val detailsEn: String,
    val autoFrozen: Boolean = false,
    val resolved: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Immutable security & compliance audit log. Insert-only.
 */
@Entity(
    tableName = "audit_logs",
    indices = [Index(value = ["userId"]), Index(value = ["createdAt"])]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val userId: String?,
    val actorRole: String,
    val action: String,
    val targetEntity: String,
    val targetId: String,
    val summaryAr: String,
    val summaryEn: String,
    val deviceHash: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Singleton economic & compliance configuration controlled by Admin.
 */
@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: Int = 1,
    val pointsPerUsd: Long = 1000L,
    val iqdPerUsd: Long = 1310L,
    val minProfitMarginPercent: Double = 25.0,
    val minWithdrawalUsdCents: Long = 500L,
    val withdrawalFeePercent: Double = 2.5,
    val dailyEarningCapPoints: Long = 5000L,
    val dailyTopUpLimit: Int = 3,
    val singleLevelReferralBonusPoints: Long = 250L,
    val requireKycBeforeWithdrawal: Boolean = true,
    val taxThresholdUsdCents: Long = 60000L,
    val strictEmulatorBlock: Boolean = false
)
