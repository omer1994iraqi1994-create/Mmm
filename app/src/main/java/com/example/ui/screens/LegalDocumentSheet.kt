package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.LegalDocType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentSheet(
    docType: LegalDocType,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val title = when (docType) {
        LegalDocType.TERMS -> strings.viewTerms
        LegalDocType.PRIVACY -> strings.viewPrivacy
        LegalDocType.SCHEMA_AND_API -> strings.viewSchemaAndApi
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_legal_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (docType) {
                    LegalDocType.TERMS -> TermsContent(isArabic = strings.isArabic)
                    LegalDocType.PRIVACY -> PrivacyContent(isArabic = strings.isArabic)
                    LegalDocType.SCHEMA_AND_API -> SchemaAndApiContent(isArabic = strings.isArabic)
                }
            }
        }
    }
}

@Composable
private fun TermsContent(isArabic: Boolean) {
    val sections = if (isArabic) {
        listOf(
            "1. الأهلية والعمر (18+)" to "يُسمح باستخدام «مكافآت وأرباح» فقط للبالغين بعمر 18 سنة فأكثر والمقيمين في الدول المدعومة (العراق، السعودية، الإمارات، الأردن، مصر، الكويت، قطر، البحرين، عُمان).",
            "2. مصدر الأرباح والقاعدة الاقتصادية" to "تُمنح النقاط مقابل مهام حقيقية تتحقق منها الشبكات المعلنة عبر S2S Postback (مثل AdMob وAppLovin وCPX Research وBitLabs وAdGem). يجب أن تبقى قيمة أي سحب أقل من الإيراد الفعلي الموثّق من نشاط المستخدم.",
            "3. منع التسويق الهرمي والشبكي" to "نظام الإحالة مستوى واحد فقط بمكافأة ثابتة عند إكمال المدعو أول مهمة موثّقة. يُحظر تماماً إنشاء سلاسل هرمية أو حسابات وهمية.",
            "4. مكافحة الاحتيال وحساب واحد لكل جهاز" to "يُربط كل حساب ببصمة جهاز فريدة (SHA-256). استخدام VPN أو المحاكيات أو الروت أو تعدد الحسابات يؤدي إلى تجميد الحساب للمراجعة اليدوية.",
            "5. توثيق الهوية والسحب والضرائب" to "توثيق الهوية (KYC) إلزامي قبل أول سحب. يُطلب الإقرار الضريبي عند تجاوز الحد السنوي ($600). تُشفّر أرقام كروت الشحن السرية ولا تُخزّن أرقام البطاقات البنكية إطلاقاً."
        )
    } else {
        listOf(
            "1. Eligibility & 18+ Requirement" to "Makafat Rewards is strictly restricted to adults aged 18+ residing in supported countries (IQ, SA, AE, JO, EG, KW, QA, BH, OM).",
            "2. Revenue Source & Economic Rule" to "Points are awarded for genuine tasks verified via Server-to-Server (S2S) Postbacks (AdMob, AppLovin, CPX Research, BitLabs, AdGem). Any withdrawal value must remain strictly below verified actual user revenue.",
            "3. Anti-Pyramid & Flat Referral Policy" to "Referrals are strictly single-level with a flat fixed bonus after the invitee's first verified task. Multi-level marketing or pyramid chains are prohibited.",
            "4. Anti-Fraud & One Account Per Device" to "Each account is cryptographically bound to a unique SHA-256 device fingerprint. VPNs, emulators, root access, or duplicate accounts trigger review and potential freeze.",
            "5. KYC, Payouts & Tax Compliance" to "KYC verification is mandatory prior to your first withdrawal. Tax forms apply automatically above $600/year. Voucher PINs are AES-256-GCM encrypted and raw card PANs are never stored."
        )
    }
    sections.forEach { (heading, body) ->
        PolicySectionCard(heading, body)
    }
}

@Composable
private fun PrivacyContent(isArabic: Boolean) {
    val sections = if (isArabic) {
        listOf(
            "1. تشفير البيانات الحساسة" to "تُشفّر كلمات المرور بـ PBKDF2-HMAC-SHA256 مع Salt عشوائي، وتُشفّر أرقام وثائق الهوية وأرقام كروت التعبئة السرية بمفتاح Android Keystore AES-256-GCM.",
            "2. منتقي الصور بدون صلاحيات واسعة" to "لا يطلب التطبيق صلاحيات الوصول لكامل التخزين أو المعرض (READ_EXTERNAL_STORAGE / READ_MEDIA_IMAGES). تُختار صور KYC حصراً عبر Android Photo Picker.",
            "3. سجلات القيد المزدوج والتدقيق" to "دفتر الأستاذ (ledger_entries) وسجلات التدقيق (audit_logs) للإضافة فقط وغير قابلة للتعديل أو الحذف لضمان الشفافية المالية.",
            "4. عدم تخزين أرقام البطاقات" to "عند السحب إلى بطاقات Mastercard/Visa مسبقة الدفع، يُخزّن رمز المزود (Token) فقط دون أي رقم بطاقة أو CVV.",
            "5. حق حذف البيانات" to "يمكنك حذف ملفك الشخصي وربط الجهاز ووثائق KYC نهائياً في أي وقت من شاشة «الإعدادات»."
        )
    } else {
        listOf(
            "1. Encryption of Sensitive Data" to "Passwords use salted PBKDF2-HMAC-SHA256. KYC document numbers and secret voucher PINs are encrypted with hardware-backed Android Keystore AES-256-GCM.",
            "2. Zero-Permission Media Selection" to "This app never requests broad storage permissions. KYC photos are chosen exclusively through Android's privacy-preserving Photo Picker.",
            "3. Immutable Double-Entry & Audit Logs" to "Ledger entries and security audit logs are strictly append-only (no UPDATE/DELETE) for financial transparency and regulatory auditing.",
            "4. Zero Card PAN Storage" to "Prepaid Visa/Mastercard redemptions store opaque provider tokens only — never raw card numbers or CVV values.",
            "5. Data Deletion Right" to "You may permanently delete your profile, device binding, and KYC submission anytime from the Settings tab."
        )
    }
    sections.forEach { (heading, body) ->
        PolicySectionCard(heading, body)
    }
}

@Composable
private fun SchemaAndApiContent(isArabic: Boolean) {
    Text(
        text = if (isArabic) "جداول قاعدة البيانات (11 جدولاً — Room SQLite)" else "Database Tables (11 Entities — Room SQLite)",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
    CodeBlock(
        """
        • users (id, email*, phone*, countryCode, birthYear,
                 passwordHash/Salt, role, status, kycStatus,
                 referralCode*, referredByUserId [1-level],
                 deviceFingerprintHash, totalActualRevenueCents)
        • device_bindings (deviceFingerprintHash*, userId, riskScore)
        • kyc_submissions (id, userId, encryptedDocNumber [AES-GCM])
        • journal_transactions [APPEND-ONLY] (idempotencyKey*)
        • ledger_entries [APPEND-ONLY, BALANCED DEBIT==CREDIT]
        • reward_tasks (network, rewardPoints, estimatedRevenueCents)
        • telecom_providers (ASIACELL, ZAIN_IQ, KOREK — dynamic)
        • withdrawal_requests (encryptedVoucherPin, providerToken)
        • fraud_alerts (VPN, ROOT, EMULATOR, MULTI_ACCOUNT, RATE_LIMIT)
        • audit_logs [APPEND-ONLY] (action, actorRole, deviceHash)
        • app_config (pointsPerUsd=1000, minProfitMargin=25%)
        """.trimIndent()
    )

    Text(
        text = if (isArabic) "نقاط REST API الجاهزة (Retrofit 2 + Moshi)" else "Typed REST API Endpoints (Retrofit 2 + Moshi)",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
    CodeBlock(
        """
        POST   /v1/auth/otp/request
        POST   /v1/auth/register
        POST   /v1/auth/login
        POST   /v1/auth/google
        POST   /v1/auth/refresh
        POST   /v1/kyc/submissions
        GET    /v1/kyc/status
        GET    /v1/wallet/balance
        GET    /v1/wallet/ledger
        GET    /v1/tasks
        POST   /v1/tasks/daily-checkin
        POST   /v1/tasks/spin-wheel
        GET    /v1/providers
        POST   /v1/withdrawals/asiacell/topup
        POST   /v1/withdrawals/asiacell/voucher
        POST   /v1/withdrawals/prepaid-card
        GET    /v1/withdrawals/{id}
        DELETE /v1/account/me
        """.trimIndent()
    )
}

@Composable
private fun PolicySectionCard(heading: String, body: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CodeBlock(text: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp)
        )
    }
}
