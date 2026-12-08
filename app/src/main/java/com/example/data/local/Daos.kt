package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUser(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    suspend fun getUserByPhone(phone: String): UserEntity?

    @Query("SELECT * FROM users WHERE referralCode = :code LIMIT 1")
    suspend fun getUserByReferralCode(code: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Query("UPDATE users SET kycStatus = :status WHERE id = :userId")
    suspend fun updateKycStatus(userId: String, status: String)

    @Query("UPDATE users SET status = :status WHERE id = :userId")
    suspend fun updateAccountStatus(userId: String, status: String)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: String)
}

@Dao
interface DeviceBindingDao {
    @Query("SELECT * FROM device_bindings WHERE deviceFingerprintHash = :hash LIMIT 1")
    suspend fun getByFingerprint(hash: String): DeviceBindingEntity?

    @Query("SELECT * FROM device_bindings WHERE userId = :userId LIMIT 1")
    fun observeByUser(userId: String): Flow<DeviceBindingEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBinding(binding: DeviceBindingEntity)

    @Query(
        """
        UPDATE device_bindings
        SET lastSeenAt = :seenAt,
            vpnFlagged = :vpn,
            rootFlagged = :root,
            emulatorFlagged = :emulator,
            lastRiskScore = :riskScore
        WHERE deviceFingerprintHash = :hash
        """
    )
    suspend fun updateTelemetry(
        hash: String,
        seenAt: Long,
        vpn: Boolean,
        root: Boolean,
        emulator: Boolean,
        riskScore: Int
    )

    @Query("DELETE FROM device_bindings WHERE userId = :userId")
    suspend fun deleteByUser(userId: String)
}

@Dao
interface KycDao {
    @Query("SELECT * FROM kyc_submissions WHERE userId = :userId ORDER BY submittedAt DESC LIMIT 1")
    fun observeLatestForUser(userId: String): Flow<KycSubmissionEntity?>

    @Query("SELECT * FROM kyc_submissions WHERE userId = :userId ORDER BY submittedAt DESC")
    fun observeHistoryForUser(userId: String): Flow<List<KycSubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubmission(submission: KycSubmissionEntity)

    @Query("DELETE FROM kyc_submissions WHERE userId = :userId")
    suspend fun deleteByUser(userId: String)
}

/**
 * STRICTLY IMMUTABLE double-entry ledger DAO.
 * Intentionally exposes NO @Update and NO @Delete operations.
 */
@Dao
interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertJournal(journal: JournalTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEntries(entries: List<LedgerEntryEntity>)

    @Transaction
    suspend fun postBalancedJournal(
        journal: JournalTransactionEntity,
        entries: List<LedgerEntryEntity>
    ) {
        val totalDebitPoints = entries.filter { it.direction == LedgerDirection.DEBIT }.sumOf { it.pointsAmount }
        val totalCreditPoints = entries.filter { it.direction == LedgerDirection.CREDIT }.sumOf { it.pointsAmount }
        val totalDebitCents = entries.filter { it.direction == LedgerDirection.DEBIT }.sumOf { it.usdCentsAmount }
        val totalCreditCents = entries.filter { it.direction == LedgerDirection.CREDIT }.sumOf { it.usdCentsAmount }
        require(entries.size >= 2) { "Double-entry journal requires at least 2 entries." }
        require(totalDebitPoints == totalCreditPoints && totalDebitCents == totalCreditCents) {
            "Unbalanced double-entry journal rejected."
        }
        insertJournal(journal)
        insertEntries(entries)
    }

    @Query(
        """
        SELECT COALESCE(SUM(
            CASE WHEN direction = 'CREDIT' THEN pointsAmount ELSE -pointsAmount END
        ), 0)
        FROM ledger_entries
        WHERE userId = :userId AND accountCode = 'USER_POINTS'
        """
    )
    fun observeUserPointsBalance(userId: String): Flow<Long>

    @Query("SELECT * FROM journal_transactions WHERE userId = :userId ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentJournals(userId: String, limit: Int = 25): Flow<List<JournalTransactionEntity>>

    @Query("SELECT COUNT(*) FROM ledger_entries WHERE userId = :userId")
    fun observeEntryCount(userId: String): Flow<Int>
}

@Dao
interface FraudAlertDao {
    @Query("SELECT * FROM fraud_alerts WHERE userId = :userId OR deviceFingerprintHash = :deviceHash ORDER BY createdAt DESC LIMIT 30")
    fun observeAlerts(userId: String, deviceHash: String): Flow<List<FraudAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAlert(alert: FraudAlertEntity)

    @Query("SELECT COUNT(*) FROM fraud_alerts WHERE deviceFingerprintHash = :deviceHash AND ruleCode = :ruleCode AND createdAt >= :sinceMillis")
    suspend fun countRecentByRule(deviceHash: String, ruleCode: String, sinceMillis: Long): Int

    @Query("DELETE FROM fraud_alerts WHERE userId = :userId")
    suspend fun deleteByUser(userId: String)
}

/**
 * STRICTLY IMMUTABLE audit log DAO. Insert-only for regulatory compliance.
 */
@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs WHERE userId = :userId ORDER BY createdAt DESC LIMIT 40")
    fun observeUserLogs(userId: String): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLog(log: AuditLogEntity)
}

@Dao
interface AppConfigDao {
    @Query("SELECT * FROM app_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefault(config: AppConfigEntity)
}

@Dao
interface ProviderSeedDao {
    @Query("SELECT * FROM telecom_providers ORDER BY active DESC, code ASC")
    fun observeProviders(): Flow<List<TelecomProviderEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(providers: List<TelecomProviderEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTasks(tasks: List<RewardTaskEntity>)
}
