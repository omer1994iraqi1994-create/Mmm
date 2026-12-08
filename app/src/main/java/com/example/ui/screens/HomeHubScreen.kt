package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.data.local.AccountRole
import com.example.data.local.KycStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.viewmodel.HomeTab
import com.example.ui.viewmodel.LegalDocType
import com.example.ui.viewmodel.ModuleOneUiState
import java.util.Locale

private data class NavDestination(
    val tab: HomeTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeHubScreen(
    state: ModuleOneUiState,
    onSelectTab: (HomeTab) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    onRescanDevice: () -> Unit,
    onSubmitKyc: (docType: String, docNumber: String, idUri: String, selfieUri: String, toast: String) -> Unit,
    onClearError: () -> Unit,
    onCopied: () -> Unit,
    onSignOut: () -> Unit,
    onRequestDeleteDialog: (Boolean) -> Unit,
    onConfirmDeleteAccount: () -> Unit,
    snackbarHost: @Composable () -> Unit
) {
    val strings = LocalAppStrings.current
    val activeTab = state.ui.activeTab

    // Return to Overview when pressing Back on any secondary tab
    BackHandler(enabled = activeTab != HomeTab.OVERVIEW) {
        onSelectTab(HomeTab.OVERVIEW)
    }

    val destinations = listOf(
        NavDestination(HomeTab.OVERVIEW, strings.tabHome, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_home"),
        NavDestination(HomeTab.KYC, strings.tabKyc, Icons.Filled.Badge, Icons.Outlined.Badge, "nav_kyc"),
        NavDestination(HomeTab.SECURITY, strings.tabSecurity, Icons.Filled.Security, Icons.Outlined.Security, "nav_security"),
        NavDestination(HomeTab.SETTINGS, strings.tabSettings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
    )

    if (state.ui.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { onRequestDeleteDialog(false) },
            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(strings.deleteDialogTitle) },
            text = { Text(strings.deleteDialogBody) },
            confirmButton = {
                Button(
                    onClick = onConfirmDeleteAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text(strings.confirmDelete)
                }
            },
            dismissButton = {
                TextButton(onClick = { onRequestDeleteDialog(false) }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = snackbarHost,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_makafat_clean),
                                contentDescription = stringResource(R.string.cd_brand_logo),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = state.session.user?.fullName.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        Surface(
                            onClick = onToggleLanguage,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("topbar_language_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Language,
                                    contentDescription = stringResource(R.string.cd_language_switch),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(strings.switchLangLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        destinations.forEach { dest ->
                            val selected = dest.tab == activeTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        destinations.forEach { dest ->
                            val selected = dest.tab == activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentMod = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                    when (activeTab) {
                        HomeTab.OVERVIEW -> OverviewTab(
                            state = state,
                            onOpenKyc = { onSelectTab(HomeTab.KYC) },
                            onOpenSecurity = { onSelectTab(HomeTab.SECURITY) },
                            onOpenSchema = { onOpenLegal(LegalDocType.SCHEMA_AND_API) },
                            onCopied = onCopied,
                            modifier = contentMod
                        )
                        HomeTab.KYC -> KycTab(
                            state = state,
                            onSubmitKyc = onSubmitKyc,
                            onClearError = onClearError,
                            modifier = contentMod
                        )
                        HomeTab.SECURITY -> SecurityTab(
                            state = state,
                            onRescan = onRescanDevice,
                            onCopied = onCopied,
                            modifier = contentMod
                        )
                        HomeTab.SETTINGS -> SettingsTab(
                            state = state,
                            onToggleLanguage = onToggleLanguage,
                            onToggleDarkTheme = onToggleDarkTheme,
                            onOpenLegal = onOpenLegal,
                            onSignOut = onSignOut,
                            onRequestDelete = { onRequestDeleteDialog(true) },
                            modifier = contentMod
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewTab(
    state: ModuleOneUiState,
    onOpenKyc: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenSchema: () -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ext = LocalExtendedColors.current
    val clipboard = LocalClipboardManager.current
    val user = state.session.user ?: return
    val cfg = state.config
    val usdValue = state.session.pointsBalance.toDouble() / cfg.pointsPerUsd.coerceAtLeast(1L).toDouble()
    val revenueUsd = user.totalActualRevenueCents.toDouble() / 100.0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Luxury Sovereign Emerald Vault Card
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, ext.glassStroke),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_vault_1796754776589),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ext.vaultStart.copy(alpha = 0.88f),
                                        ext.vaultEnd.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (user.role == AccountRole.ADMIN) Icons.Rounded.AdminPanelSettings else Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = ext.goldOnVault,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (user.role == AccountRole.ADMIN) strings.roleAdminBadge else strings.roleUserBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.heroText
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ext.goldOnVault.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, ext.goldOnVault.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = strings.conversionRateChip(cfg.pointsPerUsd),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.goldOnVault,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.totalPoints,
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.heroSubtext
                            )
                            Text(
                                text = String.format(Locale.US, "%,d pts", state.session.pointsBalance),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp,
                                color = ext.heroText
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.15f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(strings.cashEquivalent, style = MaterialTheme.typography.labelSmall, color = ext.heroSubtext)
                                Text(
                                    text = String.format(Locale.US, "$%.2f", usdValue),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = ext.goldOnVault
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(strings.verifiedRevenueLabel, style = MaterialTheme.typography.labelSmall, color = ext.heroSubtext)
                                Text(
                                    text = String.format(Locale.US, "$%.2f", revenueUsd),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp,
                                    color = ext.heroText
                                )
                            }
                        }

                        Text(
                            text = "${strings.ledgerEntriesCount(state.session.ledgerEntryCount)} • ${strings.profitMarginLabel(cfg.minProfitMarginPercent)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.heroSubtext.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        // KYC Action Banner
        item {
            val kycColor = when (user.kycStatus) {
                KycStatus.APPROVED -> ext.success
                KycStatus.PENDING -> ext.warning
                KycStatus.REJECTED -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.primary
            }
            val kycText = when (user.kycStatus) {
                KycStatus.APPROVED -> strings.kycBannerApproved
                KycStatus.PENDING -> strings.kycBannerPending
                KycStatus.REJECTED -> strings.kycBannerRejected
                else -> strings.kycBannerUnverified
            }
            Surface(
                onClick = onOpenKyc,
                shape = MaterialTheme.shapes.large,
                color = kycColor.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, kycColor.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_kyc_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Badge, contentDescription = null, tint = kycColor)
                    Text(
                        text = kycText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = null,
                        tint = kycColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Single-level referral card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = ext.goldAccent)
                        Text(strings.referralCardTitle, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = strings.referralCardBody(cfg.singleLevelReferralBonusPoints),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = user.referralCode,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(user.referralCode))
                                    onCopied()
                                },
                                modifier = Modifier.testTag("copy_referral_button")
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_code),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Economic Rule & Live Anti-Fraud Quick Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.economicRuleTitle, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = strings.economicRuleBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenSecurity,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_open_security_btn")
                        ) {
                            Text(strings.tabSecurity, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenSchema,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_open_schema_btn")
                        ) {
                            Text(if (strings.isArabic) "المخطط و API" else "Schema & API", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Flexible Providers already seeded in schema
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.SimCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.providersReadyTitle, style = MaterialTheme.typography.titleSmall)
                    }
                    state.providers.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isArabic) p.nameAr else p.nameEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${p.apiAdapter} • ${p.availableDenominationsIqd} IQD",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (p.active) ext.success.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (p.active) strings.activeLabel else strings.standbyLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (p.active) ext.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Step-by-step Module Progress Card
        item {
            val steps = if (strings.isArabic) {
                listOf(
                    true to "الوحدة 1: التأسيس، القيد المزدوج، المصادقة، ربط الجهاز، و KYC",
                    false to "الوحدة 2: المحفظة الكاملة وسجل المعاملات غير القابل للتعديل",
                    false to "الوحدة 3: نظام الكسب، المهام، السلسلة اليومية، وعجلة الحظ",
                    false to "الوحدة 4: السحب (آسيا سيل Top-up وكروت مشفرة + بطاقات دفع)",
                    false to "الوحدة 5: لوحة الإدارة، تقرير الإيرادات، والاختبارات الآلية"
                )
            } else {
                listOf(
                    true to "Module 1: Core, Ledger Schema, Auth, Device Lock & KYC",
                    false to "Module 2: Full Wallet & Immutable Double-Entry History",
                    false to "Module 3: Tasks, S2S Postback Contract, Streak & Daily Wheel",
                    false to "Module 4: Asiacell Top-up/Encrypted PINs & Prepaid Cards",
                    false to "Module 5: Admin Console, Revenue Margin Report & Tests"
                )
            }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.roadmapTitle, style = MaterialTheme.typography.titleSmall)
                    steps.forEach { (done, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (done) ext.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (done) FontWeight.Bold else FontWeight.Normal,
                                color = if (done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    state: ModuleOneUiState,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    onSignOut: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val taxThresholdUsd = state.config.taxThresholdUsdCents / 100L

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.settingsTitle, style = MaterialTheme.typography.headlineSmall)
        }

        // Appearance & Language
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.languageSetting, style = MaterialTheme.typography.bodyMedium)
                        }
                        OutlinedButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("settings_language_button")
                        ) {
                            Text(if (strings.isArabic) "العربية (RTL)" else "English (LTR)")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.darkModeSetting, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = state.darkTheme,
                            onCheckedChange = onToggleDarkTheme,
                            modifier = Modifier.testTag("settings_dark_mode_switch")
                        )
                    }
                }
            }
        }

        // Legal & Schema Docs
        item {
            Text(
                text = strings.legalSectionTitle,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsActionRow(
                        icon = Icons.Rounded.Gavel,
                        title = strings.viewTerms,
                        testTag = "settings_terms_row",
                        onClick = { onOpenLegal(LegalDocType.TERMS) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = strings.viewPrivacy,
                        testTag = "settings_privacy_row",
                        onClick = { onOpenLegal(LegalDocType.PRIVACY) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        icon = Icons.Rounded.DataObject,
                        title = strings.viewSchemaAndApi,
                        testTag = "settings_schema_row",
                        onClick = { onOpenLegal(LegalDocType.SCHEMA_AND_API) }
                    )
                }
            }
        }

        // Tax & Storage Info
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.storageModeTitle, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        text = strings.storageModeBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = strings.taxComplianceNote(taxThresholdUsd),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Sign Out & Account Data Deletion
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut)
                }

                OutlinedButton(
                    onClick = onRequestDelete,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_button")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.deleteAccount)
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
