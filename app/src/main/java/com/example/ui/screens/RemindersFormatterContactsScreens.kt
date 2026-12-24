package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ContactNoteEntity
import com.example.data.model.ContactNoteTags
import com.example.data.model.DraftMessageEntity
import com.example.data.model.ScheduledMessageEntity
import com.example.ui.components.parseWhatsAppMarkdown
import com.example.ui.state.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ScheduledMessagesScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onCreateReminder: (accountId: Long, recipient: String, phone: String, body: String, triggerAtMillis: Long) -> Unit,
    onSendNow: (ScheduledMessageEntity) -> Unit,
    onDelete: (ScheduledMessageEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val dateFormat = remember { SimpleDateFormat("EEE dd MMM · HH:mm", Locale.FRENCH) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "Programmer un rappel")
            }
        }
    ) { innerPad ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPad),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxSize()
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                        }
                        Column {
                            Text("Rappels d'envoi", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Notification à l'heure prévue avec ouverture pré-remplie",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Autoriser les notifications", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Indispensable pour recevoir vos rappels d'envoi à l'heure.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Button(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                    Text("Activer")
                                }
                            }
                        }
                    }
                }

                if (state.scheduledMessages.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(28.dp)
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                                Spacer(Modifier.height(10.dp))
                                Text("Aucun rappel programmé", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Planifiez vos suivis clients ou messages d'anniversaire. Par respect des règles WhatsApp, un clic final confirme toujours l'envoi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(state.scheduledMessages, key = { it.id }) { msg ->
                        val accountName = state.accounts.firstOrNull { it.id == msg.accountId }?.displayName ?: "Compte libre"
                        val (statusText, statusColor) = when (msg.status) {
                            "PENDING" -> "Programmé" to StatusAmber
                            "NOTIFIED" -> "Notifié" to StatusBlue
                            else -> "Ouvert" to StatusGreen
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = msg.recipientName.ifBlank { msg.phoneNumber.ifBlank { "Message programmé" } },
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${dateFormat.format(Date(msg.triggerAtMillis))} · $accountName",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = statusColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onSendNow(msg) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Envoyer")
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { onDelete(msg) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Supprimer",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var recipient by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var accountId by remember { mutableLongStateOf(state.selectedAccountId ?: state.accounts.firstOrNull()?.id ?: -1L) }
        var delayPreset by remember { mutableStateOf("1h") }

        val triggerMillis = remember(delayPreset) {
            val cal = Calendar.getInstance()
            when (delayPreset) {
                "5m" -> cal.add(Calendar.MINUTE, 5)
                "30m" -> cal.add(Calendar.MINUTE, 30)
                "1h" -> cal.add(Calendar.HOUR_OF_DAY, 1)
                "3h" -> cal.add(Calendar.HOUR_OF_DAY, 3)
                else -> {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 9)
                    cal.set(Calendar.MINUTE, 0)
                }
            }
            cal.timeInMillis
        }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Programmer un rappel") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = { Text("Nom du contact") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Téléphone (optionnel)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.accounts.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            state.accounts.forEach { acc ->
                                FilterChip(
                                    selected = accountId == acc.id,
                                    onClick = { accountId = acc.id },
                                    label = { Text(acc.displayName) }
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf("5m" to "5 min", "30m" to "30 min", "1h" to "1 heure", "3h" to "3 heures", "tmr" to "Demain 9h").forEach { (key, label) ->
                            FilterChip(
                                selected = delayPreset == key,
                                onClick = { delayPreset = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Message à envoyer") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateReminder(accountId, recipient, phone, body, triggerMillis)
                        showCreateDialog = false
                    },
                    enabled = body.isNotBlank()
                ) {
                    Text("Programmer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Annuler") }
            }
        )
    }
}

@Composable
fun FormatterDraftsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSaveDraft: (DraftMessageEntity) -> Unit,
    onDeleteDraft: (DraftMessageEntity) -> Unit,
    onInsertIntoWhatsApp: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var editingDraftId by remember { mutableLongStateOf(0L) }

    val wordCount = remember(text) {
        text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize()
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                    Column {
                        Text("Formateur & Brouillons", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Aperçu en direct de la mise en forme WhatsApp",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Titre du brouillon (optionnel)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Formatting Toolbar
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            IconButton(onClick = { text += "*texte gras*" }) {
                                Icon(Icons.Rounded.FormatBold, contentDescription = "Gras")
                            }
                            IconButton(onClick = { text += "_italique_" }) {
                                Icon(Icons.Rounded.FormatItalic, contentDescription = "Italique")
                            }
                            IconButton(onClick = { text += "~barré~" }) {
                                Icon(Icons.Rounded.FormatStrikethrough, contentDescription = "Barré")
                            }
                            IconButton(onClick = { text += "```code```" }) {
                                Text(
                                    "</>",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            IconButton(onClick = { text += "\n• Point" }) {
                                Icon(Icons.Rounded.FormatListBulleted, contentDescription = "Liste")
                            }
                            IconButton(onClick = { text += "\n> Citation" }) {
                                Icon(Icons.Rounded.FormatQuote, contentDescription = "Citation")
                            }
                            IconButton(
                                onClick = {
                                    text = text.lines()
                                        .joinToString("\n") { it.trim().replace(Regex(" {2,}"), " ") }
                                        .trim()
                                }
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = "Nettoyer les espaces")
                            }
                        }

                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            label = { Text("Composez votre message") },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "${text.length} caractères · $wordCount mot(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (text.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        "Aperçu WhatsApp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = parseWhatsAppMarkdown(text, MaterialTheme.colorScheme.primary),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onInsertIntoWhatsApp(text) },
                                enabled = text.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Insérer")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveDraft(
                                        DraftMessageEntity(
                                            id = editingDraftId,
                                            title = title.trim().ifBlank { "Brouillon" },
                                            body = text.trim()
                                        )
                                    )
                                    editingDraftId = 0L
                                },
                                enabled = text.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sauver")
                            }
                            IconButton(onClick = { onCopy(text) }, enabled = text.isNotBlank()) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier")
                            }
                            IconButton(onClick = { onShare(text) }, enabled = text.isNotBlank()) {
                                Icon(Icons.Rounded.Share, contentDescription = "Partager")
                            }
                        }
                    }
                }
            }

            if (state.drafts.isNotEmpty()) {
                item {
                    Text("Brouillons enregistrés", style = MaterialTheme.typography.titleMedium)
                }
                items(state.drafts, key = { it.id }) { draft ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                editingDraftId = draft.id
                                title = draft.title
                                text = draft.body
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(draft.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    draft.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteDraft(draft) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Supprimer le brouillon",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactNotesScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSaveNote: (ContactNoteEntity) -> Unit,
    onDeleteNote: (ContactNoteEntity) -> Unit,
    onOpenChatForContact: (accountId: Long?, phone: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var showDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<ContactNoteEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "Nouvelle note contact")
            }
        }
    ) { innerPad ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPad),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxSize()
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                        }
                        Column {
                            Text("Notes contacts", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Mini-suivi client local classé par compte",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (state.contactNotes.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                Text("Aucune note contact", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Ajoutez des fiches mémo (VIP, Urgent, Devis, Suivi…) pour ne jamais perdre le fil d'une discussion.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(state.contactNotes, key = { it.id }) { note ->
                        val account = state.accounts.firstOrNull { it.id == note.accountId }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = buildString {
                                                if (note.phoneNumber.isNotBlank()) append(note.phoneNumber)
                                                if (account != null) {
                                                    if (isNotEmpty()) append(" · ")
                                                    append(account.displayName)
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            note.tag,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    note.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (note.phoneNumber.isNotBlank()) {
                                        Button(
                                            onClick = { onOpenChatForContact(note.accountId.takeIf { it > 0 }, note.phoneNumber) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Écrire")
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { editingNote = note }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Modifier")
                                    }
                                    IconButton(onClick = { onDeleteNote(note) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Supprimer",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog || editingNote != null) {
        ContactNoteDialog(
            initial = editingNote,
            accounts = state.accounts,
            onDismiss = {
                showDialog = false
                editingNote = null
            },
            onSave = { entity ->
                onSaveNote(entity)
                showDialog = false
                editingNote = null
            }
        )
    }
}

@Composable
private fun ContactNoteDialog(
    initial: ContactNoteEntity?,
    accounts: List<com.example.data.model.WhatsAppAccountEntity>,
    onDismiss: () -> Unit,
    onSave: (ContactNoteEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var phone by remember { mutableStateOf(initial?.phoneNumber ?: "") }
    var tag by remember { mutableStateOf(initial?.tag ?: "Client") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var accountId by remember { mutableLongStateOf(initial?.accountId ?: accounts.firstOrNull()?.id ?: -1L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nouvelle note contact" else "Modifier la note") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom du contact") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Téléphone (optionnel)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ContactNoteTags.forEach { t ->
                        FilterChip(selected = tag == t, onClick = { tag = t }, label = { Text(t) })
                    }
                }
                if (accounts.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        accounts.forEach { acc ->
                            FilterChip(
                                selected = accountId == acc.id,
                                onClick = { accountId = acc.id },
                                label = { Text(acc.displayName) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note de suivi") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (initial ?: ContactNoteEntity(accountId = accountId, name = "", phoneNumber = "", tag = tag, note = "")).copy(
                            accountId = accountId,
                            name = name.trim().ifBlank { "Contact" },
                            phoneNumber = phone.trim(),
                            tag = tag,
                            note = note.trim()
                        )
                    )
                },
                enabled = name.isNotBlank() || note.isNotBlank()
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
