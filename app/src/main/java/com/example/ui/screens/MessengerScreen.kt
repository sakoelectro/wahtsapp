package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountSyncStatus
import com.example.data.model.QuickTemplateEntity
import com.example.ui.components.SyncStatusPill
import com.example.ui.state.MainUiState
import com.example.ui.state.ToolDestination
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.webview.WhatsAppSessionPool
import com.example.webview.WhatsAppWebViewHost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessengerScreen(
    state: MainUiState,
    sessionPool: WhatsAppSessionPool,
    darkMode: Boolean,
    onSelectAccount: (Long) -> Unit,
    onAddAccount: () -> Unit,
    onStatusChanged: (Long, AccountSyncStatus) -> Unit,
    onDirectUrlConsumed: () -> Unit,
    onInsertTemplate: (QuickTemplateEntity, Boolean) -> Unit,
    onOpenDirectChatTool: () -> Unit,
    onTogglePrivacy: () -> Unit,
    onRevealSession: () -> Unit,
    onChangeZoom: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccount = state.accounts.firstOrNull { it.id == state.selectedAccountId }
        ?: state.accounts.firstOrNull()

    var reloadToken by remember { mutableIntStateOf(0) }
    var showQuickInsertSheet by remember { mutableStateOf(false) }

    if (activeAccount == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(28.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Aucun compte à afficher",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Liez un ou plusieurs comptes WhatsApp via le guide officiel pour basculer entre toutes vos discussions ici.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onAddAccount,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("messenger_add_account_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Lier mon premier compte")
                    }
                }
            }
        }
        return
    }

    val isPrivacyCurtailed = state.prefs.privacyModeEnabled && !state.focusRevealedInSession

    Column(modifier = modifier.fillMaxSize()) {
        // Multi-Account Switcher Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    state.accounts.forEach { account ->
                        val selected = account.id == activeAccount.id
                        val status = AccountSyncStatus.fromCode(account.syncStatus)
                        val dotColor = when (status) {
                            AccountSyncStatus.CONNECTED -> StatusGreen
                            AccountSyncStatus.AWAITING_QR -> StatusAmber
                            else -> MaterialTheme.colorScheme.outline
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (selected) {
                                Color(account.colorArgb)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) Color(account.colorArgb) else MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .clickable { onSelectAccount(account.id) }
                                .testTag("switcher_chip_${account.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) Color.White else dotColor)
                                )
                                Text(
                                    text = account.displayName,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Quick Add Account Chip
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onAddAccount)
                            .testTag("switcher_add_account")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Ajouter un compte",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Compte",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Compact Action Toolbar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, bottom = 4.dp)
                ) {
                    SyncStatusPill(status = AccountSyncStatus.fromCode(activeAccount.syncStatus))
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = { showQuickInsertSheet = true },
                        modifier = Modifier.testTag("messenger_quick_insert_button")
                    ) {
                        Icon(
                            Icons.Rounded.Bolt,
                            contentDescription = "Insérer une réponse rapide",
                            tint = StatusAmber
                        )
                    }
                    IconButton(onClick = onOpenDirectChatTool) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Message direct sans contact",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { onChangeZoom(state.prefs.webZoomPercent - 10) }) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Réduire le zoom")
                    }
                    IconButton(onClick = { onChangeZoom(state.prefs.webZoomPercent + 10) }) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Agrandir le zoom")
                    }
                    IconButton(onClick = onTogglePrivacy) {
                        Icon(
                            imageVector = if (state.prefs.privacyModeEnabled) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Visibility
                            },
                            contentDescription = "Basculer le mode discret"
                        )
                    }
                    IconButton(onClick = { reloadToken += 1 }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser la session")
                    }
                }
            }
        }

        // Main WebView Container
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val pendingForThis = state.pendingDirectNav
                ?.takeIf { it.accountId == activeAccount.id }
                ?.url

            WhatsAppWebViewHost(
                account = activeAccount,
                sessionPool = sessionPool,
                darkMode = darkMode,
                zoomPercent = state.prefs.webZoomPercent,
                pendingDirectUrl = pendingForThis,
                onDirectUrlConsumed = onDirectUrlConsumed,
                reloadToken = reloadToken,
                onStatusChanged = { status ->
                    onStatusChanged(activeAccount.id, status)
                }
            )

            // Optional Privacy Focus Curtain
            if (isPrivacyCurtailed) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Aperçu masqué (Mode discret)",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Appuyez ci-dessous pour afficher temporairement « ${activeAccount.displayName} ».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onRevealSession) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Afficher la discussion")
                        }
                    }
                }
            }
        }
    }

    // Floating Quick-Insert Bottom Sheet right inside Messenger
    if (showQuickInsertSheet) {
        ModalBottomSheet(onDismissRequest = { showQuickInsertSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "Insérer dans « ${activeAccount.displayName} »",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Touchez un modèle pour l'injecter directement dans la zone de saisie active (ou le copier).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    items(state.templates, key = { it.id }) { template ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    showQuickInsertSheet = false
                                    onInsertTemplate(template, activeAccount.autoSignatureEnabled)
                                }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = template.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = template.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = template.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
