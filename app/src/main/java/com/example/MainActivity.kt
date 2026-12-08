package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeHubScreen
import com.example.ui.screens.LegalDocumentSheet
import com.example.ui.theme.MakafatTheme
import com.example.ui.viewmodel.ModuleOneViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MakafatAppRoot()
        }
    }
}

@Composable
private fun MakafatAppRoot() {
    val context = LocalContext.current
    val viewModel: ModuleOneViewModel = viewModel(
        factory = remember(context) { ModuleOneViewModel.provideFactory(context) }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = remember(state.language) { stringsFor(state.language) }
    val layoutDirection = if (state.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.ui.snackbarMessage) {
        val message = state.ui.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    MakafatTheme(
        darkTheme = state.darkTheme,
        isArabic = strings.isArabic
    ) {
        CompositionLocalProvider(
            LocalAppStrings provides strings,
            LocalLayoutDirection provides layoutDirection
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                when {
                    !state.isInitialized -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    state.session.user == null -> {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AuthScreen(
                                state = state,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onRequestOtp = viewModel::requestOtp,
                                onLogin = viewModel::login,
                                onRegister = viewModel::register,
                                onOpenLegal = viewModel::openLegalDoc,
                                onClearError = viewModel::clearError
                            )
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    else -> {
                        HomeHubScreen(
                            state = state,
                            onSelectTab = viewModel::selectTab,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onToggleDarkTheme = viewModel::setDarkTheme,
                            onOpenLegal = viewModel::openLegalDoc,
                            onRescanDevice = {
                                val doneMsg = if (strings.isArabic) {
                                    "تم تحديث فحص سلامة الجهاز بنجاح."
                                } else {
                                    "Device integrity scan refreshed."
                                }
                                viewModel.rescanDevice(doneMsg)
                            },
                            onSubmitKyc = viewModel::submitKyc,
                            onClearError = viewModel::clearError,
                            onCopied = { viewModel.showMessage(strings.copySuccess) },
                            onSignOut = viewModel::signOut,
                            onRequestDeleteDialog = viewModel::setDeleteDialogVisible,
                            onConfirmDeleteAccount = {
                                val msg = if (strings.isArabic) {
                                    "تم حذف بياناتك الشخصية بنجاح."
                                } else {
                                    "Your personal data has been deleted."
                                }
                                viewModel.deleteAccount(msg)
                            },
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                        )
                    }
                }

                state.ui.openLegalDoc?.let { doc ->
                    LegalDocumentSheet(
                        docType = doc,
                        onDismiss = { viewModel.openLegalDoc(null) }
                    )
                }
            }
        }
    }
}
