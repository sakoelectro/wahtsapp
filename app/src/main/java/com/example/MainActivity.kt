package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ThemeMode
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.AccountsHomeScreen
import com.example.ui.screens.ContactNotesScreen
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.FormatterDraftsScreen
import com.example.ui.screens.MessengerScreen
import com.example.ui.screens.PairingWizardScreen
import com.example.ui.screens.QuickRepliesScreen
import com.example.ui.screens.ScheduledMessagesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.state.AppTab
import com.example.ui.state.MainViewModel
import com.example.ui.state.ToolDestination
import com.example.ui.theme.MultiLinkTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.handleIncomingNotificationIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (state.prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            MultiLinkTheme(darkTheme = darkTheme) {
                MultiLinkAppRoot(
                    viewModel = viewModel,
                    darkTheme = darkTheme
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingNotificationIntent(intent)
    }
}

private data class NavDestinationItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NavItems = listOf(
    NavDestinationItem(AppTab.ACCOUNTS, "Comptes", Icons.Rounded.People, Icons.Outlined.People, "nav_accounts"),
    NavDestinationItem(AppTab.MESSENGER, "Messages", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_messenger"),
    NavDestinationItem(AppTab.TOOLS, "Outils", Icons.Rounded.Build, Icons.Outlined.Build, "nav_tools"),
    NavDestinationItem(AppTab.SETTINGS, "Réglages", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
private fun MultiLinkAppRoot(
    viewModel: MainViewModel,
    darkTheme: Boolean
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Wire zero-permission Android system file chooser for WhatsApp Web attachments
    val fileChooserLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val data = result.data!!
            val clipData = data.clipData
            when {
                clipData != null -> Array(clipData.itemCount) { i -> clipData.getItemAt(i).uri }
                data.data != null -> arrayOf(data.data!!)
                else -> null
            }
        } else {
            null
        }
        viewModel.sessionPool.deliverFileChooserResult(uris)
    }

    DisposableEffect(viewModel) {
        viewModel.sessionPool.setFileChooserHandler { intent ->
            runCatching { fileChooserLauncher.launch(intent) }
                .onFailure { viewModel.sessionPool.deliverFileChooserResult(null) }
        }
        onDispose {
            viewModel.sessionPool.setFileChooserHandler(null)
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    if (state.isAppLocked) {
        PinLockOverlay(
            errorText = state.pinError,
            onSubmitPin = viewModel::unlockWithPin
        )
        return
    }

    val requiresSubscriptionGate = !state.subscription.active
    if (requiresSubscriptionGate || state.isSubscriptionOpen) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { _ ->
            SubscriptionScreen(
                currentUser = state.currentUser,
                subscription = state.subscription,
                isRefreshing = state.isRefreshingSubscription,
                onBack = { if (!requiresSubscriptionGate) viewModel.closeSubscription() },
                onSignedIn = viewModel::onGoogleSignedIn,
                onSignedOut = viewModel::onGoogleSignedOut,
                onRefreshStatus = viewModel::refreshSubscriptionStatus,
                onCopyUid = { uid -> viewModel.copyText(uid, "Identifiant copié !") },
                onAuthError = viewModel::showMessage,
                isGateMode = requiresSubscriptionGate
            )
        }
        return
    }

    if (state.isWizardOpen) {
        val existing = state.wizardExistingAccountId?.let { id ->
            state.accounts.firstOrNull { it.id == id }
        }
        androidx.compose.runtime.key(state.wizardSessionNonce) {
            PairingWizardScreen(
                existingAccount = existing,
                sessionPool = viewModel.sessionPool,
                darkMode = darkTheme,
                zoomPercent = state.prefs.webZoomPercent,
                multiProfileSupported = state.diagnostics?.multiProfileSupported == true,
                onCreateAccount = viewModel::createAccountDraft,
                onStatusChanged = viewModel::updateAccountSyncStatus,
                onChangeZoom = viewModel::setWebZoomPercent,
                onClose = viewModel::closePairingWizard,
                onAddAnotherAccount = {
                    viewModel.requestAddAccount()
                }
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        NavItems.forEach { item ->
                            val selected = state.currentTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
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
                    NavigationRail {
                        NavItems.forEach { item ->
                            val selected = state.currentTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (state.currentTab) {
                        AppTab.ACCOUNTS -> AccountsHomeScreen(
                            state = state,
                            onAddAccount = viewModel::requestAddAccount,
                            onOpenAccount = { id -> viewModel.selectAccount(id, openMessenger = true) },
                            onRelinkAccount = { id -> viewModel.openPairingWizard(id) },
                            onEditAccount = viewModel::updateAccountDetails,
                            onSetDefault = viewModel::setDefaultAccount,
                            onDeleteAccount = viewModel::deleteAccount,
                            onTogglePrivacy = viewModel::togglePrivacyMode,
                            onOpenTool = viewModel::openTool,
                            onOpenSubscription = viewModel::openSubscription
                        )

                        AppTab.MESSENGER -> MessengerScreen(
                            state = state,
                            sessionPool = viewModel.sessionPool,
                            darkMode = darkTheme,
                            onSelectAccount = { id -> viewModel.selectAccount(id, openMessenger = false) },
                            onAddAccount = viewModel::requestAddAccount,
                            onStatusChanged = viewModel::updateAccountSyncStatus,
                            onDirectUrlConsumed = viewModel::consumePendingDirectNav,
                            onInsertTemplate = { tpl, autoSig ->
                                viewModel.markTemplateUsed(tpl.id)
                                viewModel.insertTextIntoSelectedAccount(
                                    text = tpl.body,
                                    appendSignature = autoSig,
                                    switchToMessenger = false
                                )
                            },
                            onOpenDirectChatTool = { viewModel.openTool(ToolDestination.DIRECT_CHAT) },
                            onTogglePrivacy = viewModel::togglePrivacyMode,
                            onRevealSession = viewModel::revealFocusSession,
                            onChangeZoom = viewModel::setWebZoomPercent
                        )

                        AppTab.TOOLS -> when (state.currentTool) {
                            ToolDestination.HUB -> ToolsHubScreen(
                                state = state,
                                onOpenTool = viewModel::openTool
                            )

                            ToolDestination.DIRECT_CHAT -> DirectChatScreen(
                                state = state,
                                onBack = { viewModel.openTool(ToolDestination.HUB) },
                                onSendInAccount = viewModel::openDirectChatInAccount,
                                onClearHistory = viewModel::clearDirectLogs,
                                onPrefillConsumed = viewModel::clearDirectPrefill
                            )

                            ToolDestination.QUICK_REPLIES -> QuickRepliesScreen(
                                state = state,
                                onBack = { viewModel.openTool(ToolDestination.HUB) },
                                onSaveTemplate = viewModel::saveTemplate,
                                onDeleteTemplate = viewModel::deleteTemplate,
                                onUseTemplate = { tpl, finalText, insert ->
                                    viewModel.markTemplateUsed(tpl.id)
                                    if (insert) {
                                        viewModel.insertTextIntoSelectedAccount(
                                            text = finalText,
                                            appendSignature = true,
                                            switchToMessenger = true
                                        )
                                    }
                                },
                                onCopy = { viewModel.copyText(it) },
                                onShare = viewModel::shareText
                            )

                            ToolDestination.SCHEDULED -> ScheduledMessagesScreen(
                                state = state,
                                onBack = { viewModel.openTool(ToolDestination.HUB) },
                                onCreateReminder = viewModel::scheduleReminder,
                                onSendNow = viewModel::triggerReminderNow,
                                onDelete = viewModel::cancelAndDeleteReminder
                            )

                            ToolDestination.FORMATTER -> FormatterDraftsScreen(
                                state = state,
                                onBack = { viewModel.openTool(ToolDestination.HUB) },
                                onSaveDraft = viewModel::saveDraft,
                                onDeleteDraft = viewModel::deleteDraft,
                                onInsertIntoWhatsApp = { text ->
                                    viewModel.insertTextIntoSelectedAccount(
                                        text = text,
                                        appendSignature = false,
                                        switchToMessenger = true
                                    )
                                },
                                onCopy = { viewModel.copyText(it) },
                                onShare = viewModel::shareText
                            )

                            ToolDestination.CONTACT_NOTES -> ContactNotesScreen(
                                state = state,
                                onBack = { viewModel.openTool(ToolDestination.HUB) },
                                onSaveNote = viewModel::saveContactNote,
                                onDeleteNote = viewModel::deleteContactNote,
                                onOpenChatForContact = { accountId, phone ->
                                    viewModel.openDirectChatInAccount(
                                        accountId = accountId,
                                        countryCode = state.prefs.defaultCountryCode,
                                        rawPhone = phone,
                                        message = "",
                                        appendSignature = false
                                    )
                                }
                            )
                        }

                        AppTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onSetThemeMode = viewModel::setThemeMode,
                            onTogglePrivacy = viewModel::togglePrivacyMode,
                            onSetPin = viewModel::setPinCode,
                            onLockNow = viewModel::lockNow,
                            onSetDefaultCountry = viewModel::setDefaultCountryCode,
                            onSetGlobalAutoSig = viewModel::setGlobalAutoSignature,
                            onChangeZoom = viewModel::setWebZoomPercent,
                            onRefreshDiagnostics = viewModel::refreshDiagnostics,
                            onExportTemplates = viewModel::exportTemplatesJson,
                            onClearDirectLogs = viewModel::clearDirectLogs,
                            onOpenSubscription = viewModel::openSubscription
                        )
                    }
                }
            }
        }
    }
}
