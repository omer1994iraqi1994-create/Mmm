package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.security.RiskLevel
import com.example.data.local.AuditLogEntity
import com.example.data.local.FraudAlertEntity
import com.example.data.local.KycStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.ModuleOneUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KycTab(
    state: ModuleOneUiState,
    onSubmitKyc: (docType: String, docNumber: String, idUri: String, selfieUri: String, toast: String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val user = state.session.user ?: return
    val latest = state.session.latestKyc

    var docType by rememberSaveable { mutableStateOf("NATIONAL_ID") }
    var docNumber by rememberSaveable { mutableStateOf("") }
    var idUriString by rememberSaveable { mutableStateOf("") }
    var selfieUriString by rememberSaveable { mutableStateOf("") }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val idPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            idUriString = uri.toString()
            onClearError()
        }
    }

    val selfiePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selfieUriString = uri.toString()
            onClearError()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(strings.kycScreenTitle, style = MaterialTheme.typography.headlineSmall)
                Text(
                    strings.kycScreenSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Current KYC Status Card
        item {
            val (statusText, statusColor, icon) = when (user.kycStatus) {
                KycStatus.APPROVED -> Triple(strings.kycBannerApproved, ext.success, Icons.Rounded.CheckCircle)
                KycStatus.PENDING -> Triple(strings.kycBannerPending, ext.warning, Icons.Rounded.HourglassTop)
                KycStatus.REJECTED -> Triple(strings.kycBannerRejected, MaterialTheme.colorScheme.error, Icons.Rounded.GppBad)
                else -> Triple(strings.kycBannerUnverified, MaterialTheme.colorScheme.primary, Icons.Rounded.Badge)
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = statusColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(statusText, style = MaterialTheme.typography.titleSmall, color = statusColor)
                        if (latest != null) {
                            Text(
                                text = "${latest.documentType} • ${latest.maskedDocNumber} • AES-256-GCM",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatTimestamp(latest.submittedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (state.ui.errorCode != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.errorText(state.ui.errorCode),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Document Type Chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val options = listOf(
                            "NATIONAL_ID" to strings.docTypeNationalId,
                            "PASSPORT" to strings.docTypePassport,
                            "DRIVING_LICENSE" to strings.docTypeDriving
                        )
                        options.forEach { (code, label) ->
                            FilterChip(
                                selected = docType == code,
                                onClick = { docType = code },
                                label = { Text(label, maxLines = 1, fontSize = 12.sp) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kyc_type_$code")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = docNumber,
                        onValueChange = { docNumber = it.uppercase().take(24); onClearError() },
                        label = { Text(strings.docNumberLabel) },
                        supportingText = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.EnhancedEncryption,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(strings.docEncryptionHint)
                            }
                        },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kyc_doc_number_input")
                    )

                    // Photo pickers side-by-side
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KycPhotoSlot(
                            title = strings.pickIdPhoto,
                            selectedLabel = strings.photoSelected,
                            uriString = idUriString,
                            contentDescription = stringResource(R.string.cd_kyc_id_preview),
                            icon = Icons.Rounded.PhotoLibrary,
                            testTag = "kyc_pick_id_button",
                            onClick = {
                                idPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        KycPhotoSlot(
                            title = strings.pickSelfiePhoto,
                            selectedLabel = strings.photoSelected,
                            uriString = selfieUriString,
                            contentDescription = stringResource(R.string.cd_kyc_selfie_preview),
                            icon = Icons.Rounded.Face,
                            testTag = "kyc_pick_selfie_button",
                            onClick = {
                                selfiePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = strings.photoPickerPrivacyNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            onSubmitKyc(docType, docNumber, idUriString, selfieUriString, strings.kycSubmittedToast)
                        },
                        enabled = !state.ui.isLoading,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 15.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kyc_submit_button")
                    ) {
                        if (state.ui.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.EnhancedEncryption, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.submitKycBtn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KycPhotoSlot(
    title: String,
    selectedLabel: String,
    uriString: String,
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(
            width = 1.dp,
            color = if (uriString.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .height(136.dp)
            .testTag(testTag)
    ) {
        if (uriString.isNotBlank()) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = Uri.parse(uriString),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun SecurityTab(
    state: ModuleOneUiState,
    onRescan: () -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val clipboard = LocalClipboardManager.current
    val report = state.integrityReport

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(strings.securityTitle, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        strings.securitySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onRescan,
                    enabled = !state.ui.isLoading,
                    modifier = Modifier.testTag("rescan_security_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_scan),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(strings.rescanNow)
                }
            }
        }

        if (report != null) {
            item {
                val gaugeColor = when (report.riskLevel) {
                    RiskLevel.LOW -> ext.success
                    RiskLevel.MEDIUM -> ext.warning
                    RiskLevel.HIGH, RiskLevel.CRITICAL -> MaterialTheme.colorScheme.error
                }
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                                drawArc(
                                    color = gaugeColor,
                                    startAngle = -90f,
                                    sweepAngle = (report.riskScore / 100f) * 360f,
                                    useCenter = false,
                                    style = stroke
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${report.riskScore}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = gaugeColor
                                )
                                Text(
                                    text = "/100",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${strings.riskScoreLabel} • ${report.riskLevel.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = gaugeColor
                            )
                            Text(
                                text = "${report.deviceModel} • ${report.osVersion}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${report.networkTransport} • ${formatTimestamp(report.scannedAtMillis)}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 4 live hardware check tiles
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        IntegrityCheckTile(
                            label = strings.checkVpn,
                            flagged = report.vpnActive,
                            statusText = if (report.vpnActive) strings.statusFlagged else strings.statusClean,
                            modifier = Modifier.weight(1f)
                        )
                        IntegrityCheckTile(
                            label = strings.checkRoot,
                            flagged = report.rootDetected,
                            statusText = if (report.rootDetected) strings.statusFlagged else strings.statusClean,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        IntegrityCheckTile(
                            label = strings.checkEmulator,
                            flagged = report.emulatorDetected,
                            statusText = if (report.emulatorDetected) strings.statusFlagged else strings.statusClean,
                            modifier = Modifier.weight(1f)
                        )
                        IntegrityCheckTile(
                            label = strings.checkDeviceBind,
                            flagged = state.session.deviceBinding == null,
                            statusText = strings.statusBound,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Device Fingerprint copy card
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.deviceFingerprintLabel, style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = report.fingerprintHash.take(32) + "…",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(report.fingerprintHash))
                                onCopied()
                            },
                            modifier = Modifier.testTag("copy_device_hash_button")
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_code)
                            )
                        }
                    }
                }
            }
        }

        // Fraud alerts section
        item {
            Text(
                text = strings.fraudAlertsTitle,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (state.session.fraudAlerts.isEmpty()) {
            item {
                EmptyInfoCard(text = strings.noFraudAlerts, icon = Icons.Rounded.Shield)
            }
        } else {
            items(state.session.fraudAlerts, key = { it.id }) { alert ->
                FraudAlertRow(alert = alert, isArabic = strings.isArabic)
            }
        }

        // Immutable Audit Logs section
        item {
            Text(
                text = strings.auditLogTitle,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (state.session.auditLogs.isEmpty()) {
            item {
                EmptyInfoCard(text = strings.noAuditLogs, icon = Icons.Rounded.History)
            }
        } else {
            items(state.session.auditLogs, key = { it.id }) { log ->
                AuditLogRow(log = log, isArabic = strings.isArabic)
            }
        }
    }
}

@Composable
private fun IntegrityCheckTile(
    label: String,
    flagged: Boolean,
    statusText: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val tint = if (flagged) ext.warning else ext.success
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (flagged) Icons.Rounded.Warning else Icons.Rounded.GppGood,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Text(statusText, style = MaterialTheme.typography.labelMedium, color = tint, fontWeight = FontWeight.Bold)
            }
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun FraudAlertRow(alert: FraudAlertEntity, isArabic: Boolean) {
    val ext = LocalExtendedColors.current
    val accent = when (alert.severity) {
        "CRITICAL", "HIGH" -> MaterialTheme.colorScheme.error
        else -> ext.warning
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${alert.ruleCode} • ${alert.severity}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Text(
                    text = formatTimestamp(alert.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (isArabic) alert.detailsAr else alert.detailsEn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AuditLogRow(log: AuditLogEntity, isArabic: Boolean) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = log.action,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = formatTimestamp(log.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (isArabic) log.summaryAr else log.summaryEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyInfoCard(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatTimestamp(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    return fmt.format(Date(millis))
}
