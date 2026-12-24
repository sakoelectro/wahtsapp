package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PopularCountryCodes
import com.example.data.model.QuickTemplateEntity
import com.example.data.model.TemplateCategories
import com.example.ui.components.parseWhatsAppMarkdown
import com.example.ui.state.MainUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.webview.WebViewProfileSupport

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectChatScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSendInAccount: (accountId: Long?, countryCode: String, phone: String, message: String, appendSignature: Boolean) -> Unit,
    onClearHistory: () -> Unit,
    onPrefillConsumed: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var countryCode by remember { mutableStateOf(state.prefs.defaultCountryCode) }
    var phone by remember { mutableStateOf(state.directPrefillPhone) }
    var message by remember { mutableStateOf(state.directPrefillMessage) }
    var selectedAccountId by remember { mutableStateOf(state.selectedAccountId ?: state.accounts.firstOrNull()?.id) }
    var appendSignature by remember { mutableStateOf(true) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var showTemplatePicker by remember { mutableStateOf(false) }

    val cleanDigits = remember(countryCode, phone) {
        WebViewProfileSupport.sanitizeInternationalDigits(countryCode, phone)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                    Column {
                        Text("Message direct", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Contactez un numéro sans l'enregistrer",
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
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { showCountryPicker = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.height(56.dp)
                            ) {
                                Text(
                                    text = countryCode,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                )
                            }
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Numéro de téléphone") },
                                placeholder = { Text("6 12 34 56 78") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("direct_phone_input")
                            )
                        }

                        if (state.accounts.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Compte expéditeur", style = MaterialTheme.typography.titleSmall)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    state.accounts.forEach { acc ->
                                        FilterChip(
                                            selected = selectedAccountId == acc.id,
                                            onClick = { selectedAccountId = acc.id },
                                            label = { Text(acc.displayName) }
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it },
                            label = { Text("Message (optionnel)") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("direct_message_input")
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { showTemplatePicker = true }) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Insérer un modèle")
                            }
                            Spacer(Modifier.weight(1f))
                            Text("Signature", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.width(6.dp))
                            Switch(checked = appendSignature, onCheckedChange = { appendSignature = it })
                        }

                        Button(
                            onClick = {
                                onPrefillConsumed()
                                onSendInAccount(selectedAccountId, countryCode, phone, message, appendSignature)
                            },
                            enabled = cleanDigits.length >= 7,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("direct_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (state.accounts.isNotEmpty()) {
                                    "Ouvrir dans le compte sélectionné"
                                } else {
                                    "Ouvrir dans WhatsApp"
                                }
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val waUrl = WebViewProfileSupport.buildExternalWaMeUrl(countryCode, phone, message)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)))
                                }
                            },
                            enabled = cleanDigits.length >= 7,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Lien externe wa.me")
                        }
                    }
                }
            }

            if (state.recentDirectLogs.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Envois récents",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearHistory) { Text("Effacer") }
                    }
                }
                items(state.recentDirectLogs, key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                countryCode = log.countryCode
                                phone = log.phoneNumber
                                message = log.messagePreview
                                selectedAccountId = log.accountId
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "${log.countryCode} ${log.phoneNumber}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                            if (log.messagePreview.isNotBlank()) {
                                Text(
                                    text = log.messagePreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCountryPicker) {
        ModalBottomSheet(onDismissRequest = { showCountryPicker = false }) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Text(
                        "Choisir l'indicatif pays",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
                items(PopularCountryCodes) { option ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                countryCode = option.dialCode
                                showCountryPicker = false
                            }
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(
                            option.iso,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(option.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            option.dialCode,
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                    }
                }
            }
        }
    }

    if (showTemplatePicker) {
        ModalBottomSheet(onDismissRequest = { showTemplatePicker = false }) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "Choisir un modèle",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                items(state.templates, key = { it.id }) { tpl ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                message = tpl.body
                                showTemplatePicker = false
                            }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(tpl.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                tpl.body,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickRepliesScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSaveTemplate: (QuickTemplateEntity) -> Unit,
    onDeleteTemplate: (QuickTemplateEntity) -> Unit,
    onUseTemplate: (template: QuickTemplateEntity, finalText: String, insertInWhatsApp: Boolean) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tous") }
    var editingTemplate by remember { mutableStateOf<QuickTemplateEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var activeVariableTemplate by remember { mutableStateOf<QuickTemplateEntity?>(null) }

    val filtered = remember(state.templates, searchQuery, selectedCategory) {
        state.templates.filter { tpl ->
            val matchesCat = selectedCategory == "Tous" || tpl.category.equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQ = q.isEmpty() ||
                tpl.title.contains(q, ignoreCase = true) ||
                tpl.body.contains(q, ignoreCase = true)
            matchesCat && matchesQ
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("add_template_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Nouveau modèle")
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
                            Text("Réponses rapides", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Utilisez {prenom}, {date}, {heure} pour personnaliser en 1 seconde",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        placeholder = { Text("Rechercher un modèle…") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        TemplateCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }

                items(filtered, key = { it.id }) { tpl ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = tpl.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = parseWhatsAppMarkdown(tpl.body, MaterialTheme.colorScheme.primary),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = { activeVariableTemplate = tpl },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Utiliser")
                                }
                                IconButton(onClick = { onCopy(tpl.body) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier")
                                }
                                IconButton(onClick = { onShare(tpl.body) }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Partager")
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { editingTemplate = tpl }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Modifier")
                                }
                                IconButton(onClick = { onDeleteTemplate(tpl) }) {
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

    if (showCreateDialog || editingTemplate != null) {
        TemplateEditorDialog(
            initial = editingTemplate,
            onDismiss = {
                showCreateDialog = false
                editingTemplate = null
            },
            onSave = { entity ->
                onSaveTemplate(entity)
                showCreateDialog = false
                editingTemplate = null
            }
        )
    }

    activeVariableTemplate?.let { tpl ->
        VariableFillerSheet(
            template = tpl,
            onDismiss = { activeVariableTemplate = null },
            onInsert = { finalText ->
                activeVariableTemplate = null
                onUseTemplate(tpl, finalText, true)
            },
            onCopy = { finalText ->
                activeVariableTemplate = null
                onCopy(finalText)
            }
        )
    }
}

@Composable
private fun TemplateEditorDialog(
    initial: QuickTemplateEntity?,
    onDismiss: () -> Unit,
    onSave: (QuickTemplateEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Pro") }
    var body by remember { mutableStateOf(initial?.body ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nouveau modèle" else "Modifier le modèle") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Titre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    TemplateCategories.filter { it != "Tous" }.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Contenu (ex : Bonjour {prenom})") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        (initial ?: QuickTemplateEntity(title = "", category = category, body = "")).copy(
                            title = title.trim().ifBlank { "Modèle" },
                            category = category,
                            body = body.trim()
                        )
                    )
                },
                enabled = body.isNotBlank()
            ) {
                Text("Enregistrer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VariableFillerSheet(
    template: QuickTemplateEntity,
    onDismiss: () -> Unit,
    onInsert: (String) -> Unit,
    onCopy: (String) -> Unit
) {
    val placeholders = remember(template.body) {
        Regex("\\{([a-zA-Z0-9_éèêàùç]+)\\}")
            .findAll(template.body)
            .map { it.groupValues[1] }
            .distinct()
            .toList()
    }
    val values = remember(template.id) { mutableStateMapOf<String, String>() }

    val resolvedText = remember(template.body, values.toMap()) {
        var result = template.body
        placeholders.forEach { key ->
            val replacement = values[key].orEmpty()
            if (replacement.isNotBlank()) {
                result = result.replace("{$key}", replacement)
            }
        }
        result
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(template.title, style = MaterialTheme.typography.headlineSmall)
            if (placeholders.isNotEmpty()) {
                Text(
                    "Personnalisez les variables avant envoi :",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                placeholders.forEach { key ->
                    OutlinedTextField(
                        value = values[key] ?: "",
                        onValueChange = { values[key] = it },
                        label = { Text(key.replaceFirstChar { it.uppercase() }) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = parseWhatsAppMarkdown(resolvedText, MaterialTheme.colorScheme.primary),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onCopy(resolvedText) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copier")
                }
                Button(
                    onClick = { onInsert(resolvedText) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                ) {
                    Text("Insérer dans WhatsApp")
                }
            }
        }
    }
}
