package com.example.data.repository

import com.example.core.security.DeviceIntegrityReport
import com.example.core.security.InputValidators
import com.example.core.security.KeystoreCryptoManager
import com.example.data.local.AccountRole
import com.example.data.local.AccountStatus
import com.example.data.local.AppConfigEntity
import com.example.data.local.AppDatabase
import com.example.data.local.AuditLogEntity
import com.example.data.local.DeviceBindingEntity
import com.example.data.local.FraudAlertEntity
import com.example.data.local.KycStatus
import com.example.data.local.KycSubmissionEntity
import com.example.data.local.TelecomProviderEntity
import com.example.data.local.UserEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class AuthErrorCode {
    INVALID_NAME,
    INVALID_EMAIL,
    INVALID_PHONE,
    WEAK_PASSWORD,
    UNDERAGE_18,
    UNSUPPORTED_COUNTRY,
    TERMS_REQUIRED,
    OTP_REQUIRED,
    OTP_INVALID,
    OTP_EXPIRED,
    ACCOUNT_EXISTS,
    DEVICE_ALREADY_BOUND,
    INVALID_CREDENTIALS,
    ACCOUNT_FROZEN_OR_BANNED,
    RATE_LIMITED,
    INVALID_KYC_DOCUMENT,
    KYC_PHOTOS_REQUIRED,
    UNKNOWN_USER
}

class DomainException(val code: AuthErrorCode) : Exception(code.name)

data class LocalOtpSession(
    val normalizedPhone: String,
    val code: String,
    val expiresAtMillis: Long
)

class AuthAndComplianceRepository(
    private val db: AppDatabase
) {
    private val userDao = db.userDao()
    private val deviceDao = db.deviceBindingDao()
    private val kycDao = db.kycDao()
    private val ledgerDao = db.ledgerDao()
    private val fraudDao = db.fraudAlertDao()
    private val auditDao = db.auditLogDao()
    private val configDao = db.appConfigDao()
    private val providerDao = db.providerSeedDao()

    // In-memory sliding window rate limiter (max 5 failed auth attempts per 60s)
    private val failedAttempts = ConcurrentHashMap<String, MutableList<Long>>()
    private val otpSessions = ConcurrentHashMap<String, LocalOtpSession>()

    suspend fun ensureSeeded() {
        AppDatabase.ensureSeeded(db)
    }

    fun observeUser(userId: String): Flow<UserEntity?> = userDao.observeUser(userId)

    fun observeDeviceBinding(userId: String): Flow<DeviceBindingEntity?> = deviceDao.observeByUser(userId)

    fun observeLatestKyc(userId: String): Flow<KycSubmissionEntity?> = kycDao.observeLatestForUser(userId)

    fun observePointsBalance(userId: String): Flow<Long> = ledgerDao.observeUserPointsBalance(userId)

    fun observeLedgerEntryCount(userId: String): Flow<Int> = ledgerDao.observeEntryCount(userId)

    fun observeFraudAlerts(userId: String, deviceHash: String): Flow<List<FraudAlertEntity>> =
        fraudDao.observeAlerts(userId, deviceHash)

    fun observeAuditLogs(userId: String): Flow<List<AuditLogEntity>> = auditDao.observeUserLogs(userId)

    fun observeConfig(): Flow<AppConfigEntity?> = configDao.observeConfig()

    fun observeProviders(): Flow<List<TelecomProviderEntity>> = providerDao.observeProviders()

    fun getRemainingRateLimitAttempts(deviceHash: String): Int {
        val now = System.currentTimeMillis()
        val window = failedAttempts[deviceHash]?.filter { now - it < RATE_LIMIT_WINDOW_MS }.orEmpty()
        return (MAX_AUTH_ATTEMPTS - window.size).coerceAtLeast(0)
    }

    suspend fun requestLocalOtp(
        rawPhone: String,
        dialCode: String,
        deviceHash: String
    ): Result<LocalOtpSession> = runCatching {
        val normalized = InputValidators.normalizePhone(rawPhone, dialCode)
        if (!InputValidators.isValidPhone(normalized)) {
            throw DomainException(AuthErrorCode.INVALID_PHONE)
        }
        val code = KeystoreCryptoManager.generateSecureOtp(6)
        val session = LocalOtpSession(
            normalizedPhone = normalized,
            code = code,
            expiresAtMillis = System.currentTimeMillis() + OTP_TTL_MS
        )
        otpSessions[normalized] = session
        auditDao.insertLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                userId = null,
                actorRole = "SYSTEM",
                action = "OTP_ISSUED_PREVIEW",
                targetEntity = "phone",
                targetId = maskPhone(normalized),
                summaryAr = "إصدار رمز تحقق محلي للهاتف ${maskPhone(normalized)}",
                summaryEn = "Issued local verification OTP for ${maskPhone(normalized)}",
                deviceHash = deviceHash
            )
        )
        session
    }

    suspend fun registerUser(
        fullName: String,
        usePhoneAuth: Boolean,
        email: String,
        phone: String,
        dialCode: String,
        otpCode: String,
        password: String,
        countryCode: String,
        birthYear: Int,
        acceptedTerms: Boolean,
        referralCodeInput: String,
        integrityReport: DeviceIntegrityReport
    ): Result<UserEntity> = runCatching {
        checkRateLimit(integrityReport.fingerprintHash)

        val trimmedName = fullName.trim()
        if (trimmedName.length < 3) throw DomainException(AuthErrorCode.INVALID_NAME)
        if (!InputValidators.isSupportedCountry(countryCode)) throw DomainException(AuthErrorCode.UNSUPPORTED_COUNTRY)
        if (!InputValidators.isAtLeast18(birthYear)) throw DomainException(AuthErrorCode.UNDERAGE_18)
        if (!acceptedTerms) throw DomainException(AuthErrorCode.TERMS_REQUIRED)
        if (!InputValidators.isStrongPassword(password)) throw DomainException(AuthErrorCode.WEAK_PASSWORD)

        val cleanEmail: String?
        val cleanPhone: String?

        if (usePhoneAuth) {
            val normalized = InputValidators.normalizePhone(phone, dialCode)
            if (!InputValidators.isValidPhone(normalized)) throw DomainException(AuthErrorCode.INVALID_PHONE)
            val session = otpSessions[normalized] ?: throw DomainException(AuthErrorCode.OTP_REQUIRED)
            if (System.currentTimeMillis() > session.expiresAtMillis) {
                otpSessions.remove(normalized)
                throw DomainException(AuthErrorCode.OTP_EXPIRED)
            }
            if (otpCode.trim() != session.code) {
                recordFailedAttempt(integrityReport.fingerprintHash, null)
                throw DomainException(AuthErrorCode.OTP_INVALID)
            }
            if (userDao.getUserByPhone(normalized) != null) throw DomainException(AuthErrorCode.ACCOUNT_EXISTS)
            cleanPhone = normalized
            cleanEmail = email.trim().takeIf { it.isNotBlank() && InputValidators.isValidEmail(it) }
            otpSessions.remove(normalized)
        } else {
            val trimmedEmail = email.trim().lowercase()
            if (!InputValidators.isValidEmail(trimmedEmail)) throw DomainException(AuthErrorCode.INVALID_EMAIL)
            if (userDao.getUserByEmail(trimmedEmail) != null) throw DomainException(AuthErrorCode.ACCOUNT_EXISTS)
            cleanEmail = trimmedEmail
            cleanPhone = phone.trim().takeIf { it.isNotBlank() }?.let {
                InputValidators.normalizePhone(it, dialCode)
            }
        }

        // Enforce single-account-per-device anti-fraud binding
        val existingBinding = deviceDao.getByFingerprint(integrityReport.fingerprintHash)
        if (existingBinding != null) {
            fraudDao.insertAlert(
                FraudAlertEntity(
                    id = UUID.randomUUID().toString(),
                    userId = existingBinding.userId,
                    deviceFingerprintHash = integrityReport.fingerprintHash,
                    ruleCode = "MULTI_ACCOUNT_DEVICE",
                    severity = "HIGH",
                    detailsAr = "محاولة إنشاء حساب ثانٍ على جهاز مرتبط مسبقاً بحساب آخر.",
                    detailsEn = "Attempted to create a second account on an already bound device.",
                    autoFrozen = false
                )
            )
            throw DomainException(AuthErrorCode.DEVICE_ALREADY_BOUND)
        }

        // Single-level referral lookup (strictly flat — never multi-level)
        val referrer = referralCodeInput.trim().uppercase().takeIf { it.isNotBlank() }?.let { code ->
            userDao.getUserByReferralCode(code)
        }

        val isFirstUser = userDao.countUsers() == 0
        val salt = KeystoreCryptoManager.generateSalt()
        val passwordHash = KeystoreCryptoManager.hashPassword(password, salt)
        val userId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val user = UserEntity(
            id = userId,
            fullName = trimmedName,
            email = cleanEmail,
            phone = cleanPhone,
            countryCode = countryCode.uppercase(),
            birthYear = birthYear,
            ageVerified18Plus = true,
            passwordHash = passwordHash,
            passwordSalt = salt,
            role = if (isFirstUser) AccountRole.ADMIN else AccountRole.USER,
            status = AccountStatus.ACTIVE,
            kycStatus = KycStatus.UNVERIFIED,
            referralCode = KeystoreCryptoManager.generateReferralCode(),
            referredByUserId = referrer?.id,
            deviceFingerprintHash = integrityReport.fingerprintHash,
            termsAcceptedAt = now,
            createdAt = now
        )

        userDao.insertUser(user)
        deviceDao.insertBinding(
            DeviceBindingEntity(
                deviceFingerprintHash = integrityReport.fingerprintHash,
                userId = userId,
                deviceModel = integrityReport.deviceModel,
                osVersion = integrityReport.osVersion,
                vpnFlagged = integrityReport.vpnActive,
                rootFlagged = integrityReport.rootDetected,
                emulatorFlagged = integrityReport.emulatorDetected,
                lastRiskScore = integrityReport.riskScore,
                boundAt = now,
                lastSeenAt = now
            )
        )

        recordIntegrityAlerts(userId, integrityReport)

        auditDao.insertLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                actorRole = user.role,
                action = "ACCOUNT_REGISTERED",
                targetEntity = "users",
                targetId = userId,
                summaryAr = "إنشاء الحساب وربطه ببصمة الجهاز مع قبول الشروط وتأكيد العمر (+18).",
                summaryEn = "Account registered, bound to device fingerprint, 18+ & legal terms accepted.",
                deviceHash = integrityReport.fingerprintHash
            )
        )

        failedAttempts.remove(integrityReport.fingerprintHash)
        user
    }

    suspend fun login(
        identifier: String,
        password: String,
        dialCode: String,
        integrityReport: DeviceIntegrityReport
    ): Result<UserEntity> = runCatching {
        checkRateLimit(integrityReport.fingerprintHash)

        val trimmed = identifier.trim()
        val user = if (trimmed.contains("@")) {
            userDao.getUserByEmail(trimmed.lowercase())
        } else {
            val normalized = InputValidators.normalizePhone(trimmed, dialCode)
            userDao.getUserByPhone(normalized) ?: userDao.getUserByPhone(trimmed)
        }

        if (user == null || !KeystoreCryptoManager.verifyPassword(password, user.passwordSalt, user.passwordHash)) {
            recordFailedAttempt(integrityReport.fingerprintHash, user?.id)
            throw DomainException(AuthErrorCode.INVALID_CREDENTIALS)
        }

        if (user.status == AccountStatus.BANNED || user.status == AccountStatus.FROZEN) {
            throw DomainException(AuthErrorCode.ACCOUNT_FROZEN_OR_BANNED)
        }

        deviceDao.updateTelemetry(
            hash = integrityReport.fingerprintHash,
            seenAt = System.currentTimeMillis(),
            vpn = integrityReport.vpnActive,
            root = integrityReport.rootDetected,
            emulator = integrityReport.emulatorDetected,
            riskScore = integrityReport.riskScore
        )

        recordIntegrityAlerts(user.id, integrityReport)

        auditDao.insertLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                userId = user.id,
                actorRole = user.role,
                action = "AUTH_LOGIN_SUCCESS",
                targetEntity = "users",
                targetId = user.id,
                summaryAr = "تسجيل دخول ناجح من الجهاز المرتبط (${integrityReport.shortFingerprint}).",
                summaryEn = "Successful sign-in from bound device (${integrityReport.shortFingerprint}).",
                deviceHash = integrityReport.fingerprintHash
            )
        )

        failedAttempts.remove(integrityReport.fingerprintHash)
        user
    }

    suspend fun persistDeviceScan(userId: String, report: DeviceIntegrityReport) {
        deviceDao.updateTelemetry(
            hash = report.fingerprintHash,
            seenAt = report.scannedAtMillis,
            vpn = report.vpnActive,
            root = report.rootDetected,
            emulator = report.emulatorDetected,
            riskScore = report.riskScore
        )
        recordIntegrityAlerts(userId, report)
        auditDao.insertLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                actorRole = "SYSTEM",
                action = "DEVICE_INTEGRITY_SCAN",
                targetEntity = "device_bindings",
                targetId = report.shortFingerprint,
                summaryAr = "فحص سلامة الجهاز: درجة المخاطر ${report.riskScore}/100 (الشبكة: ${report.networkTransport}).",
                summaryEn = "Device integrity scan: risk score ${report.riskScore}/100 (network: ${report.networkTransport}).",
                deviceHash = report.fingerprintHash
            )
        )
    }

    suspend fun submitKyc(
        userId: String,
        documentType: String,
        documentNumber: String,
        idFrontUri: String,
        selfieUri: String,
        deviceHash: String
    ): Result<KycSubmissionEntity> = runCatching {
        val user = userDao.getUserById(userId) ?: throw DomainException(AuthErrorCode.UNKNOWN_USER)
        val cleanDoc = documentNumber.trim().uppercase()
        if (!InputValidators.isValidDocumentNumber(cleanDoc)) {
            throw DomainException(AuthErrorCode.INVALID_KYC_DOCUMENT)
        }
        if (idFrontUri.isBlank() || selfieUri.isBlank()) {
            throw DomainException(AuthErrorCode.KYC_PHOTOS_REQUIRED)
        }

        // Encrypt document number using Android Keystore AES-256-GCM before persisting
        val encryptedDoc = KeystoreCryptoManager.encrypt(cleanDoc)
        val maskedDoc = if (cleanDoc.length > 4) {
            "•".repeat(cleanDoc.length - 4) + cleanDoc.takeLast(4)
        } else {
            "••••"
        }

        val submission = KycSubmissionEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            documentType = documentType,
            encryptedDocNumber = encryptedDoc,
            maskedDocNumber = maskedDoc,
            idFrontUri = idFrontUri,
            selfieUri = selfieUri,
            status = KycStatus.PENDING
        )

        kycDao.insertSubmission(submission)
        userDao.updateKycStatus(userId, KycStatus.PENDING)

        auditDao.insertLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                actorRole = user.role,
                action = "KYC_SUBMITTED",
                targetEntity = "kyc_submissions",
                targetId = submission.id,
                summaryAr = "تم إرسال طلب توثيق الهوية ($documentType - $maskedDoc) مع تشفير رقم الوثيقة بـ AES-256-GCM.",
                summaryEn = "Submitted KYC verification ($documentType - $maskedDoc) with AES-256-GCM encrypted ID.",
                deviceHash = deviceHash
            )
        )
        submission
    }

    /**
     * Deletes user personal data & device binding on request (GDPR / Google Play data deletion).
     * Immutable ledger lines (if any) are never deleted; an anonymized audit event is appended.
     */
    suspend fun deleteUserData(userId: String, deviceHash: String): Result<Unit> = runCatching {
        val user = userDao.getUserById(userId) ?: throw DomainException(AuthErrorCode.UNKNOWN_USER)
        val anonRef = KeystoreCryptoManager.sha256Hex(userId).take(12)

        kycDao.deleteByUser(userId)
        fraudDao.deleteByUser(userId)
        deviceDao.deleteByUser(userId)
        userDao.deleteUserById(userId)

        auditDao.insertLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                userId = null,
                actorRole = user.role,
                action = "USER_DATA_DELETED",
                targetEntity = "users",
                targetId = "anon_$anonRef",
                summaryAr = "تم حذف البيانات الشخصية وربط الجهاز ووثائق KYC بناءً على طلب المستخدم.",
                summaryEn = "Personal profile, device binding, and KYC documents deleted per user request.",
                deviceHash = deviceHash
            )
        )
    }

    private suspend fun recordIntegrityAlerts(userId: String, report: DeviceIntegrityReport) {
        val oneHourAgo = System.currentTimeMillis() - ALERT_DEDUP_MS
        if (report.vpnActive && fraudDao.countRecentByRule(report.fingerprintHash, "VPN_DETECTED", oneHourAgo) == 0) {
            fraudDao.insertAlert(
                FraudAlertEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    deviceFingerprintHash = report.fingerprintHash,
                    ruleCode = "VPN_DETECTED",
                    severity = "HIGH",
                    detailsAr = "تم اكتشاف اتصال VPN أو واجهة نفق نشطة (قد يوقف الكسب والسحب).",
                    detailsEn = "Active VPN or tunnel interface detected (may restrict earning & payouts)."
                )
            )
        }
        if (report.rootDetected && fraudDao.countRecentByRule(report.fingerprintHash, "ROOT_DETECTED", oneHourAgo) == 0) {
            fraudDao.insertAlert(
                FraudAlertEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    deviceFingerprintHash = report.fingerprintHash,
                    ruleCode = "ROOT_DETECTED",
                    severity = "CRITICAL",
                    detailsAr = "تم رصد مؤشرات صلاحيات Root أو test-keys على الجهاز.",
                    detailsEn = "Root binary or test-keys indicators detected on this device."
                )
            )
        }
        if (report.emulatorDetected && fraudDao.countRecentByRule(report.fingerprintHash, "EMULATOR_DETECTED", oneHourAgo) == 0) {
            fraudDao.insertAlert(
                FraudAlertEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    deviceFingerprintHash = report.fingerprintHash,
                    ruleCode = "EMULATOR_DETECTED",
                    severity = "MEDIUM",
                    detailsAr = "يعمل التطبيق داخل محاكي أندرويد (مسموح في وضع المعاينة، يُقيد في الإنتاج).",
                    detailsEn = "App running on an Android emulator (allowed in preview, restricted in production)."
                )
            )
        }
    }

    private fun checkRateLimit(deviceHash: String) {
        val now = System.currentTimeMillis()
        val recent = failedAttempts.compute(deviceHash) { _, list ->
            (list ?: mutableListOf()).filter { now - it < RATE_LIMIT_WINDOW_MS }.toMutableList()
        }.orEmpty()
        if (recent.size >= MAX_AUTH_ATTEMPTS) {
            throw DomainException(AuthErrorCode.RATE_LIMITED)
        }
    }

    private suspend fun recordFailedAttempt(deviceHash: String, userId: String?) {
        val now = System.currentTimeMillis()
        val updated = failedAttempts.compute(deviceHash) { _, list ->
            val target = (list ?: mutableListOf()).filter { now - it < RATE_LIMIT_WINDOW_MS }.toMutableList()
            target.add(now)
            target
        }.orEmpty()

        if (updated.size >= MAX_AUTH_ATTEMPTS) {
            fraudDao.insertAlert(
                FraudAlertEntity(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    deviceFingerprintHash = deviceHash,
                    ruleCode = "RATE_LIMIT",
                    severity = "HIGH",
                    detailsAr = "تم تجاوز الحد المسموح لمحاولات الدخول الفاشلة (5 محاولات/دقيقة).",
                    detailsEn = "Exceeded failed sign-in attempt limit (5 attempts/minute)."
                )
            )
        }
    }

    private fun maskPhone(phone: String): String {
        return if (phone.length > 6) {
            phone.take(4) + "••••" + phone.takeLast(3)
        } else {
            "••••"
        }
    }

    companion object {
        private const val RATE_LIMIT_WINDOW_MS = 60_000L
        private const val MAX_AUTH_ATTEMPTS = 5
        private const val OTP_TTL_MS = 5 * 60_000L
        private const val ALERT_DEDUP_MS = 60 * 60_000L
    }
}
