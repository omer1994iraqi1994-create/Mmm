package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.security.DeviceIntegrityReport
import com.example.core.security.DeviceIntegrityScanner
import com.example.data.local.AppConfigEntity
import com.example.data.local.AppDatabase
import com.example.data.local.AppLanguage
import com.example.data.local.AuditLogEntity
import com.example.data.local.DeviceBindingEntity
import com.example.data.local.FraudAlertEntity
import com.example.data.local.KycSubmissionEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.TelecomProviderEntity
import com.example.data.local.UserEntity
import com.example.data.repository.AuthAndComplianceRepository
import com.example.data.repository.AuthErrorCode
import com.example.data.repository.DomainException
import com.example.data.repository.LocalOtpSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LegalDocType {
    TERMS, PRIVACY, SCHEMA_AND_API
}

enum class HomeTab {
    OVERVIEW, KYC, SECURITY, SETTINGS
}

data class UserSessionData(
    val user: UserEntity? = null,
    val deviceBinding: DeviceBindingEntity? = null,
    val latestKyc: KycSubmissionEntity? = null,
    val pointsBalance: Long = 0L,
    val ledgerEntryCount: Int = 0,
    val fraudAlerts: List<FraudAlertEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList()
)

data class EphemeralUiState(
    val isLoading: Boolean = false,
    val activeTab: HomeTab = HomeTab.OVERVIEW,
    val errorCode: AuthErrorCode? = null,
    val snackbarMessage: String? = null,
    val activeOtpSession: LocalOtpSession? = null,
    val openLegalDoc: LegalDocType? = null,
    val showDeleteDialog: Boolean = false,
    val remainingAttempts: Int = 5
)

data class ModuleOneUiState(
    val isInitialized: Boolean = false,
    val language: AppLanguage = AppLanguage.AR,
    val darkTheme: Boolean = false,
    val integrityReport: DeviceIntegrityReport? = null,
    val config: AppConfigEntity = AppConfigEntity(),
    val providers: List<TelecomProviderEntity> = emptyList(),
    val session: UserSessionData = UserSessionData(),
    val ui: EphemeralUiState = EphemeralUiState()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ModuleOneViewModel(
    private val appContext: Context,
    private val repository: AuthAndComplianceRepository,
    private val prefs: PreferencesManager
) : ViewModel() {

    private val _integrity = MutableStateFlow<DeviceIntegrityReport?>(null)
    private val _ui = MutableStateFlow(EphemeralUiState())
    private val _initialized = MutableStateFlow(false)

    val integrity: StateFlow<DeviceIntegrityReport?> = _integrity.asStateFlow()

    private val sessionFlow: StateFlow<UserSessionData> = combine(
        prefs.activeUserIdFlow,
        _integrity
    ) { userId, report -> userId to report?.fingerprintHash.orEmpty() }
        .flatMapLatest { (userId, deviceHash) ->
            if (userId.isNullOrBlank()) {
                flowOf(UserSessionData())
            } else {
                val baseFlow = combine(
                    repository.observeUser(userId),
                    repository.observeDeviceBinding(userId),
                    repository.observeLatestKyc(userId),
                    repository.observePointsBalance(userId),
                    repository.observeLedgerEntryCount(userId)
                ) { user, binding, kyc, points, entryCount ->
                    UserSessionData(
                        user = user,
                        deviceBinding = binding,
                        latestKyc = kyc,
                        pointsBalance = points,
                        ledgerEntryCount = entryCount
                    )
                }
                combine(
                    baseFlow,
                    repository.observeFraudAlerts(userId, deviceHash),
                    repository.observeAuditLogs(userId)
                ) { base, alerts, logs ->
                    base.copy(fraudAlerts = alerts, auditLogs = logs)
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSessionData()
        )

    private val basePrefsFlow = combine(
        _initialized,
        prefs.languageFlow,
        prefs.darkThemeFlow,
        _integrity
    ) { initialized, language, darkTheme, report ->
        Quad(initialized, language, darkTheme, report)
    }

    val state: StateFlow<ModuleOneUiState> = combine(
        basePrefsFlow,
        repository.observeConfig(),
        repository.observeProviders(),
        sessionFlow,
        _ui
    ) { base, config, providers, session, ui ->
        ModuleOneUiState(
            isInitialized = base.first,
            language = base.second,
            darkTheme = base.third,
            integrityReport = base.fourth,
            config = config ?: AppConfigEntity(),
            providers = providers,
            session = session,
            ui = ui
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ModuleOneUiState()
    )

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.ensureSeeded()
                val report = DeviceIntegrityScanner.scan(appContext)
                _integrity.value = report
                _ui.update {
                    it.copy(remainingAttempts = repository.getRemainingRateLimitAttempts(report.fingerprintHash))
                }
            }
            _initialized.value = true
        }
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (state.value.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
            prefs.setLanguage(next)
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setDarkTheme(enabled)
        }
    }

    fun selectTab(tab: HomeTab) {
        _ui.update { it.copy(activeTab = tab, errorCode = null) }
    }

    fun openLegalDoc(doc: LegalDocType?) {
        _ui.update { it.copy(openLegalDoc = doc) }
    }

    fun setDeleteDialogVisible(visible: Boolean) {
        _ui.update { it.copy(showDeleteDialog = visible) }
    }

    fun clearError() {
        _ui.update { it.copy(errorCode = null) }
    }

    fun showMessage(message: String) {
        _ui.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _ui.update { it.copy(snackbarMessage = null) }
    }

    fun rescanDevice(doneMessage: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true) }
            val report = withContext(Dispatchers.IO) {
                val scanned = DeviceIntegrityScanner.scan(appContext)
                val uid = state.value.session.user?.id
                if (!uid.isNullOrBlank()) {
                    repository.persistDeviceScan(uid, scanned)
                }
                scanned
            }
            _integrity.value = report
            _ui.update {
                it.copy(
                    isLoading = false,
                    snackbarMessage = doneMessage,
                    remainingAttempts = repository.getRemainingRateLimitAttempts(report.fingerprintHash)
                )
            }
        }
    }

    fun requestOtp(phone: String, dialCode: String) {
        val report = _integrity.value ?: return
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, errorCode = null) }
            val result = withContext(Dispatchers.IO) {
                repository.requestLocalOtp(phone, dialCode, report.fingerprintHash)
            }
            result.fold(
                onSuccess = { otp ->
                    _ui.update { it.copy(isLoading = false, activeOtpSession = otp) }
                },
                onFailure = { err ->
                    val code = (err as? DomainException)?.code ?: AuthErrorCode.INVALID_PHONE
                    _ui.update { it.copy(isLoading = false, errorCode = code) }
                }
            )
        }
    }

    fun register(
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
        referralCode: String
    ) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, errorCode = null) }
            val report = withContext(Dispatchers.IO) {
                _integrity.value ?: DeviceIntegrityScanner.scan(appContext).also { _integrity.value = it }
            }
            val result = withContext(Dispatchers.IO) {
                repository.registerUser(
                    fullName = fullName,
                    usePhoneAuth = usePhoneAuth,
                    email = email,
                    phone = phone,
                    dialCode = dialCode,
                    otpCode = otpCode,
                    password = password,
                    countryCode = countryCode,
                    birthYear = birthYear,
                    acceptedTerms = acceptedTerms,
                    referralCodeInput = referralCode,
                    integrityReport = report
                )
            }
            result.fold(
                onSuccess = { user ->
                    prefs.setActiveUserId(user.id)
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            activeOtpSession = null,
                            activeTab = HomeTab.OVERVIEW,
                            remainingAttempts = repository.getRemainingRateLimitAttempts(report.fingerprintHash)
                        )
                    }
                },
                onFailure = { err ->
                    val code = (err as? DomainException)?.code ?: AuthErrorCode.INVALID_CREDENTIALS
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            errorCode = code,
                            remainingAttempts = repository.getRemainingRateLimitAttempts(report.fingerprintHash)
                        )
                    }
                }
            )
        }
    }

    fun login(identifier: String, password: String, dialCode: String) {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, errorCode = null) }
            val report = withContext(Dispatchers.IO) {
                _integrity.value ?: DeviceIntegrityScanner.scan(appContext).also { _integrity.value = it }
            }
            val result = withContext(Dispatchers.IO) {
                repository.login(identifier, password, dialCode, report)
            }
            result.fold(
                onSuccess = { user ->
                    prefs.setActiveUserId(user.id)
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            activeTab = HomeTab.OVERVIEW,
                            remainingAttempts = repository.getRemainingRateLimitAttempts(report.fingerprintHash)
                        )
                    }
                },
                onFailure = { err ->
                    val code = (err as? DomainException)?.code ?: AuthErrorCode.INVALID_CREDENTIALS
                    _ui.update {
                        it.copy(
                            isLoading = false,
                            errorCode = code,
                            remainingAttempts = repository.getRemainingRateLimitAttempts(report.fingerprintHash)
                        )
                    }
                }
            )
        }
    }

    fun submitKyc(
        documentType: String,
        documentNumber: String,
        idFrontUri: String,
        selfieUri: String,
        successMessage: String
    ) {
        val userId = state.value.session.user?.id ?: return
        val deviceHash = _integrity.value?.fingerprintHash.orEmpty()
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, errorCode = null) }
            val result = withContext(Dispatchers.IO) {
                repository.submitKyc(
                    userId = userId,
                    documentType = documentType,
                    documentNumber = documentNumber,
                    idFrontUri = idFrontUri,
                    selfieUri = selfieUri,
                    deviceHash = deviceHash
                )
            }
            result.fold(
                onSuccess = {
                    _ui.update { it.copy(isLoading = false, snackbarMessage = successMessage) }
                },
                onFailure = { err ->
                    val code = (err as? DomainException)?.code ?: AuthErrorCode.INVALID_KYC_DOCUMENT
                    _ui.update { it.copy(isLoading = false, errorCode = code) }
                }
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            prefs.setActiveUserId(null)
            _ui.update { EphemeralUiState(remainingAttempts = it.remainingAttempts) }
        }
    }

    fun deleteAccount(confirmMessage: String) {
        val userId = state.value.session.user?.id ?: return
        val deviceHash = _integrity.value?.fingerprintHash.orEmpty()
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, showDeleteDialog = false) }
            val result = withContext(Dispatchers.IO) {
                repository.deleteUserData(userId, deviceHash)
            }
            result.fold(
                onSuccess = {
                    prefs.setActiveUserId(null)
                    _ui.update {
                        EphemeralUiState(
                            snackbarMessage = confirmMessage,
                            remainingAttempts = repository.getRemainingRateLimitAttempts(deviceHash)
                        )
                    }
                },
                onFailure = { err ->
                    val code = (err as? DomainException)?.code ?: AuthErrorCode.UNKNOWN_USER
                    _ui.update { it.copy(isLoading = false, errorCode = code) }
                }
            )
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val db = AppDatabase.getInstance(appCtx)
                val repo = AuthAndComplianceRepository(db)
                val prefs = PreferencesManager(appCtx)
                ModuleOneViewModel(appCtx, repo, prefs)
            }
        }
    }
}
