package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountSyncStatus
import com.example.data.model.WhatsAppAccountEntity
import com.example.data.subscription.SubscriptionPlan
import com.example.ui.components.AccountAvatarBadge
import com.example.ui.components.BundledIllustration
import com.example.ui.components.SectionHeader
import com.example.ui.components.SyncStatusPill
import com.example.ui.state.MainUiState
import com.example.ui.state.ToolDestination
import com.example.ui.theme.AccountColorPresets
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountsHomeScreen(
    state: MainUiState,
    onAddAccount: () -> Unit,
    onOpenAccount: (Long) -> Unit,
    onRelinkAccount: (Long) -> Unit,
    onEditAccount: (WhatsAppAccountEntity) -> Unit,
    onSetDefault: (Long) -> Unit,
    onDeleteAccount: (WhatsAppAccountEntity) -> Unit,
    onTogglePrivacy: () -> Unit,
    onOpenTool: (ToolDestination) -> Unit,
    onOpenSubscription: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var accountToDelete by remember { mutableStateOf<WhatsAppAccountEntity?>(null) }
    var accountToEdit by remember { mutableStateOf<WhatsAppAccountEntity?>(null) }

    val connectedCount = state.accounts.count {
        AccountSyncStatus.fromCode(it.syncStatus) == AccountSyncStatus.CONNECTED
    }
    val pendingAccountsCount = state.accounts.size - connectedCount
    val pendingRemindersCount = state.scheduledMessages.count { it.status == "PENDING" }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            // Branded Top Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "MultiLink",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (state.subscription.active) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StatusGreen.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "PRO",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = StatusGreen,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Appareils connectés WhatsApp · Multi-comptes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onTogglePrivacy,
                        modifier = Modifier.testTag("toggle_privacy_button")
                    ) {
                        Icon(
                            imageVector = if (state.prefs.privacyModeEnabled) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Visibility
                            },
                            contentDescription = if (state.prefs.privacyModeEnabled) {
                                "Désactiver le mode discret"
                            } else {
                                "Activer le mode discret"
                            }
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onAddAccount,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("header_add_account_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lier")
                    }
                }
            }

            // Live Multi-Profile Isolation Banner
            item {
                val multiSupported = state.diagnostics?.multiProfileSupported == true
                val accent = if (multiSupported) StatusGreen else StatusAmber
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = accent.copy(alpha = 0.11f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (multiSupported) Icons.Rounded.VerifiedUser else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (multiSupported) {
                                    "Isolation multi-profils active (${state.diagnostics?.webViewVersion})"
                                } else {
                                    "Mode profil unique détecté"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (multiSupported) {
                                    "Chaque compte WhatsApp dispose de ses propres cookies, stockage et session chiffrée indépendante."
                                } else {
                                    "Mettez à jour Android System WebView (Chrome 119+) pour séparer plusieurs sessions simultanées."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Stats Strip
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatTile(
                        value = connectedCount.toString(),
                        label = "Synchronisés",
                        accent = StatusGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        value = pendingAccountsCount.toString(),
                        label = "En attente",
                        accent = StatusAmber,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        value = pendingRemindersCount.toString(),
                        label = "Rappels",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        value = state.templates.size.toString(),
                        label = "Modèles",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Compact Pro Subscription Card
            item {
                val isPro = state.subscription.active
                val cardBg = if (isPro) {
                    StatusGreen.copy(alpha = 0.10f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                }
                val borderTint = if (isPro) {
                    StatusGreen.copy(alpha = 0.30f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, borderTint, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenSubscription)
                        .testTag("home_pro_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isPro) StatusGreen.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = if (isPro) StatusGreen else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Abonnement actif · ${state.subscription.daysRemaining} j restants",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${SubscriptionPlan.PRICE_LABEL} / mois · Comptes WhatsApp illimités",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Ouvrir l'abonnement MultiLink Pro",
                            tint = if (isPro) StatusGreen else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Accounts Section
            item {
                SectionHeader(
                    title = "Vos comptes WhatsApp",
                    subtitle = if (state.accounts.isEmpty()) {
                        "Reliez Perso, Pro, Support ou Boutique"
                    } else {
                        "${state.accounts.size} profil(s) configuré(s) sur cet appareil"
                    },
                    trailing = {
                        if (state.accounts.isNotEmpty()) {
                            TextButton(onClick = onAddAccount) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Ajouter")
                            }
                        }
                    }
                )
            }

            if (state.accounts.isEmpty()) {
                item {
                    EmptyAccountsHeroCard(onStartGuide = onAddAccount)
                }
            } else {
                items(state.accounts, key = { it.id }) { account ->
                    AccountDashboardCard(
                        account = account,
                        privacyMode = state.prefs.privacyModeEnabled,
                        onOpen = { onOpenAccount(account.id) },
                        onRelink = { onRelinkAccount(account.id) },
                        onEdit = { accountToEdit = account },
                        onSetDefault = { onSetDefault(account.id) },
                        onDelete = { accountToDelete = account }
                    )
                }
            }

            // Quick Daily Tools Strip
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Raccourcis du quotidien",
                    subtitle = "Gagnez du temps sur chaque échange"
                )
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    QuickShortcutChip(
                        title = "Message direct",
                        subtitle = "Sans enregistrer",
                        icon = Icons.AutoMirrored.Rounded.Send,
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = { onOpenTool(ToolDestination.DIRECT_CHAT) }
                    )
                    QuickShortcutChip(
                        title = "Réponses rapides",
                        subtitle = "${state.templates.size} modèles",
                        icon = Icons.Rounded.Bolt,
                        tint = StatusAmber,
                        onClick = { onOpenTool(ToolDestination.QUICK_REPLIES) }
                    )
                    QuickShortcutChip(
                        title = "Rappels d'envoi",
                        subtitle = "$pendingRemindersCount actif(s)",
                        icon = Icons.Rounded.Schedule,
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = { onOpenTool(ToolDestination.SCHEDULED) }
                    )
                    QuickShortcutChip(
                        title = "Formateur",
                        subtitle = "Gras · Italique",
                        icon = Icons.Rounded.TextFormat,
                        tint = Color(0xFF7C3AED),
                        onClick = { onOpenTool(ToolDestination.FORMATTER) }
                    )
                }
            }

            // Subtle privacy assurance
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Connexion directe sur web.whatsapp.com · Aucun mot de passe stocké sur des serveurs tiers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    accountToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { accountToDelete = null },
            title = { Text("Déconnecter « ${target.displayName} » ?") },
            text = {
                Text("La session locale WebView (cookies et cache isolé) de ce compte sera définitivement supprimée de cet appareil.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount(target)
                        accountToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { accountToDelete = null }) {
                    Text("Annuler")
                }
            }
        )
    }

    accountToEdit?.let { target ->
        EditAccountDialog(
            account = target,
            onDismiss = { accountToEdit = null },
            onSave = { updated ->
                onEditAccount(updated)
                accountToEdit = null
            }
        )
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
            RoundedCornerShape(18.dp)
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = accent,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyAccountsHeroCard(
    onStartGuide: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(26.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            BundledIllustration(
                resId = R.drawable.img_empty_accounts_1798105314889,
                contentDescription = "Comptes WhatsApp en attente de liaison",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(20.dp))
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Aucun compte lié pour le moment",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Liez réellement plusieurs comptes WhatsApp (Perso, Pro, Boutique…) grâce au mode Appareils connectés officiel. L'assistant vous guide étape par étape jusqu'à la synchronisation.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onStartGuide,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("empty_start_guide_button")
            ) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Lancer le guide étape par étape")
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AccountDashboardCard(
    account: WhatsAppAccountEntity,
    privacyMode: Boolean,
    onOpen: () -> Unit,
    onRelink: () -> Unit,
    onEdit: () -> Unit,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit
) {
    val syncStatus = AccountSyncStatus.fromCode(account.syncStatus)
    val accentColor = Color(account.colorArgb)
    val lastSyncLabel = remember(account.lastSyncedAt) {
        if (account.lastSyncedAt > 0L) {
            val fmt = SimpleDateFormat("dd MMM · HH:mm", Locale.FRENCH)
            "Dernière sync : ${fmt.format(Date(account.lastSyncedAt))}"
        } else {
            "Prêt pour le scan QR officiel"
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (account.isDefault) 1.5.dp else 1.dp,
                color = if (account.isDefault) accentColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(24.dp)
            )
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpen)
            .testTag("account_card_${account.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccountAvatarBadge(
                    name = account.displayName,
                    colorArgb = account.colorArgb,
                    syncStatus = syncStatus,
                    size = 52.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = account.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (account.isDefault) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Compte principal",
                                tint = StatusAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(account.roleLabel)
                            if (account.phoneHint.isNotBlank() && !privacyMode) {
                                append(" · ")
                                append(account.phoneHint)
                            } else if (privacyMode && account.phoneHint.isNotBlank()) {
                                append(" · ••••")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SyncStatusPill(status = syncStatus)
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = lastSyncLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AnimatedVisibility(visible = account.signature.isNotBlank() && !privacyMode) {
                Text(
                    text = "Signature : « ${account.signature} »",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (syncStatus == AccountSyncStatus.CONNECTED) {
                    Button(
                        onClick = onOpen,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Ouvrir")
                    }
                } else {
                    Button(
                        onClick = onRelink,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Connecter")
                    }
                }
                FilledTonalButton(
                    onClick = onRelink,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Guide QR")
                }
                IconButton(onClick = onSetDefault) {
                    Icon(
                        imageVector = if (account.isDefault) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "Définir comme principal",
                        tint = if (account.isDefault) StatusAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Modifier le compte",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Supprimer le compte",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .width(156.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.2f), tint.copy(alpha = 0.08f))))
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EditAccountDialog(
    account: WhatsAppAccountEntity,
    onDismiss: () -> Unit,
    onSave: (WhatsAppAccountEntity) -> Unit
) {
    var name by remember { mutableStateOf(account.displayName) }
    var role by remember { mutableStateOf(account.roleLabel) }
    var phoneHint by remember { mutableStateOf(account.phoneHint) }
    var signature by remember { mutableStateOf(account.signature) }
    var autoSig by remember { mutableStateOf(account.autoSignatureEnabled) }
    var selectedColor by remember { mutableIntStateOf(account.colorArgb) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modifier le compte") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom du compte") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Catégorie (Perso, Pro…)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phoneHint,
                    onValueChange = { phoneHint = it },
                    label = { Text("Numéro indicatif (optionnel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = signature,
                    onValueChange = { signature = it },
                    label = { Text("Signature automatique") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ajouter aux modèles / envois directs",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = autoSig, onCheckedChange = { autoSig = it })
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    AccountColorPresets.forEach { preset ->
                        val isSelected = preset == selectedColor
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(preset))
                                .then(
                                    if (isSelected) Modifier.border(
                                        3.dp,
                                        MaterialTheme.colorScheme.onSurface,
                                        CircleShape
                                    ) else Modifier
                                )
                                .clickable { selectedColor = preset }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        account.copy(
                            displayName = name.trim().ifBlank { account.displayName },
                            roleLabel = role.trim().ifBlank { account.roleLabel },
                            phoneHint = phoneHint.trim(),
                            signature = signature.trim(),
                            autoSignatureEnabled = autoSig,
                            colorArgb = selectedColor
                        )
                    )
                }
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler")
            }
        }
    )
}
