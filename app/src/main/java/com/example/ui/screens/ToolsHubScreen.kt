package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BundledIllustration
import com.example.ui.state.MainUiState
import com.example.ui.state.ToolDestination
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen

@Composable
fun ToolsHubScreen(
    state: MainUiState,
    onOpenTool: (ToolDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingReminders = state.scheduledMessages.count { it.status == "PENDING" }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            item {
                Column {
                    Text(
                        text = "Boîte à outils",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Fonctionnalités intelligentes pour accélérer vos échanges",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 8.5f)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    BundledIllustration(
                        resId = R.drawable.img_tools_banner_1798105314764,
                        contentDescription = "Outils intelligents de messagerie MultiLink",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xD90A1F18)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Communication plus fluide",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Modèles à variables, envoi direct, rappels, formatage et suivi client.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        )
                    }
                }
            }

            item {
                ToolHubCard(
                    title = "Message direct sans contact",
                    subtitle = "Écrivez à n'importe quel numéro international depuis le compte de votre choix, sans polluer votre répertoire.",
                    badge = "${state.recentDirectLogs.size} récent(s)",
                    icon = Icons.AutoMirrored.Rounded.Send,
                    accent = MaterialTheme.colorScheme.primary,
                    testTag = "tool_card_direct_chat",
                    onClick = { onOpenTool(ToolDestination.DIRECT_CHAT) }
                )
            }

            item {
                ToolHubCard(
                    title = "Réponses rapides & Variables",
                    subtitle = "Modèles prêts à l'emploi avec champs dynamiques {prenom}, {date}, {heure} et signature automatique par compte.",
                    badge = "${state.templates.size} modèles",
                    icon = Icons.Rounded.Bolt,
                    accent = StatusAmber,
                    testTag = "tool_card_quick_replies",
                    onClick = { onOpenTool(ToolDestination.QUICK_REPLIES) }
                )
            }

            item {
                ToolHubCard(
                    title = "Rappels d'envoi programmés",
                    subtitle = "Planifiez vos relances : recevez une notification à l'heure exacte et ouvrez le message pré-rempli en 1 clic.",
                    badge = "$pendingReminders programmé(s)",
                    icon = Icons.Rounded.Schedule,
                    accent = StatusGreen,
                    testTag = "tool_card_scheduled",
                    onClick = { onOpenTool(ToolDestination.SCHEDULED) }
                )
            }

            item {
                ToolHubCard(
                    title = "Formateur & Brouillons",
                    subtitle = "Aperçu en direct du gras, italique, barré, code et citations WhatsApp, avec sauvegarde locale des brouillons.",
                    badge = "${state.drafts.size} brouillon(s)",
                    icon = Icons.Rounded.TextFormat,
                    accent = Color(0xFF7C3AED),
                    testTag = "tool_card_formatter",
                    onClick = { onOpenTool(ToolDestination.FORMATTER) }
                )
            }

            item {
                ToolHubCard(
                    title = "Notes Contacts & Suivis CRM",
                    subtitle = "Associez des notes, priorités (VIP, Urgent, Devis) et tags à vos contacts selon le compte WhatsApp utilisé.",
                    badge = "${state.contactNotes.size} fiche(s)",
                    icon = Icons.Rounded.Contacts,
                    accent = Color(0xFF2563EB),
                    testTag = "tool_card_contacts",
                    onClick = { onOpenTool(ToolDestination.CONTACT_NOTES) }
                )
            }
        }
    }
}

@Composable
private fun ToolHubCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.13f))
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.1f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Ouvrir $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
