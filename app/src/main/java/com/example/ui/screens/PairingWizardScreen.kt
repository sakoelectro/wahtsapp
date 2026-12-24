package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountRoleSuggestions
import com.example.data.model.AccountSyncStatus
import com.example.data.model.WhatsAppAccountEntity
import com.example.ui.components.AccountAvatarBadge
import com.example.ui.components.BundledIllustration
import com.example.ui.components.SyncStatusPill
import com.example.ui.theme.AccountColorPresets
import com.example.ui.theme.StatusGreen
import com.example.webview.WhatsAppSessionPool
import com.example.webview.WhatsAppWebViewHost
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairingWizardScreen(
    existingAccount: WhatsAppAccountEntity?,
    sessionPool: WhatsAppSessionPool,
    darkMode: Boolean,
    zoomPercent: Int,
    multiProfileSupported: Boolean,
    onCreateAccount: suspend (
        displayName: String,
        roleLabel: String,
        phoneHint: String,
        colorArgb: Int,
        signature: String,
        autoSignatureEnabled: Boolean
    ) -> WhatsAppAccountEntity,
    onStatusChanged: (Long, AccountSyncStatus) -> Unit,
    onChangeZoom: (Int) -> Unit,
    onClose: (openAccountId: Long?) -> Unit,
    onAddAnotherAccount: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var step by remember(existingAccount?.id) {
        mutableIntStateOf(if (existingAccount != null) 2 else 1)
    }

    // Step 1 fields
    var displayName by remember { mutableStateOf(existingAccount?.displayName ?: "") }
    var roleLabel by remember { mutableStateOf(existingAccount?.roleLabel ?: "Personnel") }
    var phoneHint by remember { mutableStateOf(existingAccount?.phoneHint ?: "") }
    var signature by remember { mutableStateOf(existingAccount?.signature ?: "") }
    var autoSig by remember { mutableStateOf(existingAccount?.autoSignatureEnabled ?: false) }
    var selectedColor by remember {
        mutableIntStateOf(existingAccount?.colorArgb ?: AccountColorPresets.first())
    }

    var activeAccount by remember(existingAccount?.id) { mutableStateOf(existingAccount) }
    var liveStatus by remember { mutableStateOf(AccountSyncStatus.LOADING) }
    var reloadToken by remember { mutableIntStateOf(0) }
    var showHelpSheet by remember { mutableStateOf(false) }

    // Step 2 checklist state
    var isIphone by remember { mutableStateOf(false) }
    var usePhoneCodeMode by remember { mutableStateOf(false) }
    var checkOpenedWa by remember { mutableStateOf(false) }
    var checkLinkedDevices by remember { mutableStateOf(false) }

    // Auto-advance Step 3 -> Step 4 when WhatsApp Web DOM reports CONNECTED
    LaunchedEffect(liveStatus, step) {
        if (step == 3 && liveStatus == AccountSyncStatus.CONNECTED) {
            step = 4
        }
    }

    BackHandler {
        if (step > 1 && !(existingAccount != null && step == 2)) {
            step -= 1
        } else {
            onClose(null)
        }
    }

    val progress by animateFloatAsState(targetValue = step / 4f, label = "wizard_progress")

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Wizard Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = {
                        if (step > 1 && !(existingAccount != null && step == 2)) {
                            step -= 1
                        } else {
                            onClose(null)
                        }
                    },
                    modifier = Modifier.testTag("wizard_back_button")
                ) {
                    Icon(
                        imageVector = if (step == 1) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Retour"
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    val stepTitle = when (step) {
                        1 -> "Étape 1/4 · Identité du compte"
                        2 -> "Étape 2/4 · Préparer WhatsApp"
                        3 -> "Étape 3/4 · Scanner & Connecter"
                        else -> "Étape 4/4 · Compte synchronisé !"
                    }
                    Text(
                        text = stepTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = activeAccount?.displayName ?: displayName.ifBlank { "Nouveau compte WhatsApp" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (step == 3) {
                    IconButton(onClick = { showHelpSheet = true }) {
                        Icon(Icons.Rounded.HelpOutline, contentDescription = "Aide au scan QR")
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )

            AnimatedContent(
                targetState = step,
                label = "wizard_step",
                modifier = Modifier.weight(1f)
            ) { currentStep ->
                when (currentStep) {
                    1 -> WizardStepIdentity(
                        displayName = displayName,
                        onNameChange = { displayName = it },
                        roleLabel = roleLabel,
                        onRoleChange = { roleLabel = it },
                        phoneHint = phoneHint,
                        onPhoneHintChange = { phoneHint = it },
                        signature = signature,
                        onSignatureChange = { signature = it },
                        autoSig = autoSig,
                        onAutoSigChange = { autoSig = it },
                        selectedColor = selectedColor,
                        onColorChange = { selectedColor = it },
                        onContinue = {
                            scope.launch {
                                val created = activeAccount ?: onCreateAccount(
                                    displayName.ifBlank { roleLabel },
                                    roleLabel,
                                    phoneHint,
                                    selectedColor,
                                    signature,
                                    autoSig
                                )
                                activeAccount = created
                                step = 2
                            }
                        }
                    )

                    2 -> WizardStepPreparePhone(
                        isIphone = isIphone,
                        onSelectIphone = { isIphone = it },
                        usePhoneCodeMode = usePhoneCodeMode,
                        onSelectPhoneCodeMode = { usePhoneCodeMode = it },
                        checkOpenedWa = checkOpenedWa,
                        onToggleOpenedWa = { checkOpenedWa = it },
                        checkLinkedDevices = checkLinkedDevices,
                        onToggleLinkedDevices = { checkLinkedDevices = it },
                        multiProfileSupported = multiProfileSupported,
                        onContinue = { step = 3 }
                    )

                    3 -> {
                        val acc = activeAccount
                        if (acc != null) {
                            WizardStepLiveQr(
                                account = acc,
                                liveStatus = liveStatus,
                                usePhoneCodeMode = usePhoneCodeMode,
                                sessionPool = sessionPool,
                                darkMode = darkMode,
                                zoomPercent = zoomPercent,
                                reloadToken = reloadToken,
                                onReload = { reloadToken += 1 },
                                onChangeZoom = onChangeZoom,
                                onOpenHelp = { showHelpSheet = true },
                                onStatusChanged = { newStatus ->
                                    liveStatus = newStatus
                                    onStatusChanged(acc.id, newStatus)
                                },
                                onConfirmManual = {
                                    onStatusChanged(acc.id, AccountSyncStatus.CONNECTED)
                                    liveStatus = AccountSyncStatus.CONNECTED
                                    step = 4
                                }
                            )
                        }
                    }

                    else -> WizardStepSuccess(
                        account = activeAccount,
                        multiProfileSupported = multiProfileSupported,
                        onOpenMessages = { onClose(activeAccount?.id) },
                        onAddAnother = onAddAnotherAccount
                    )
                }
            }
        }
    }

    if (showHelpSheet) {
        ModalBottomSheet(onDismissRequest = { showHelpSheet = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Text(
                    text = "Aide à la synchronisation",
                    style = MaterialTheme.typography.headlineSmall
                )
                HelpTipRow(
                    title = "Le QR code est trop petit ou coupé ?",
                    body = "Utilisez les boutons Zoom (− / +) en haut de la page ou pincez l'écran avec deux doigts pour agrandir le QR code."
                )
                HelpTipRow(
                    title = "Vous n'avez qu'un seul téléphone ?",
                    body = "Dans la page WhatsApp Web affichée, appuyez sur « Se connecter avec le numéro de téléphone » pour recevoir un code à 8 caractères à saisir dans Appareils connectés."
                )
                HelpTipRow(
                    title = "Le QR code ne charge pas ?",
                    body = "Vérifiez votre connexion Internet et appuyez sur le bouton Actualiser. Le QR code expire automatiquement toutes les 20 secondes."
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { showHelpSheet = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Compris")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun WizardStepIdentity(
    displayName: String,
    onNameChange: (String) -> Unit,
    roleLabel: String,
    onRoleChange: (String) -> Unit,
    phoneHint: String,
    onPhoneHintChange: (String) -> Unit,
    signature: String,
    onSignatureChange: (String) -> Unit,
    autoSig: Boolean,
    onAutoSigChange: (Boolean) -> Unit,
    selectedColor: Int,
    onColorChange: (Int) -> Unit,
    onContinue: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AccountAvatarBadge(
                    name = displayName.ifBlank { roleLabel },
                    colorArgb = selectedColor,
                    syncStatus = AccountSyncStatus.NOT_LINKED,
                    size = 64.dp
                )
                Column {
                    Text(
                        text = "Identifiez ce compte",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Pratique pour distinguer instantanément vos comptes Perso, Pro ou Boutique.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = onNameChange,
                label = { Text("Nom affiché (ex : Pro Boutique, Perso)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wizard_account_name_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Usage principal", style = MaterialTheme.typography.titleSmall)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    AccountRoleSuggestions.forEach { preset ->
                        FilterChip(
                            selected = roleLabel == preset,
                            onClick = { onRoleChange(preset) },
                            label = { Text(preset) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Couleur du badge", style = MaterialTheme.typography.titleSmall)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    AccountColorPresets.forEach { preset ->
                        val active = preset == selectedColor
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onColorChange(preset) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset))
                                    .then(
                                        if (active) Modifier.border(
                                            3.dp,
                                            MaterialTheme.colorScheme.onBackground,
                                            CircleShape
                                        ) else Modifier
                                    )
                            ) {
                                if (active) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Sélectionné",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = phoneHint,
                onValueChange = onPhoneHintChange,
                label = { Text("Mémo numéro (optionnel, ex : +33 6…)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = "Signature intelligente (optionnelle)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = signature,
                        onValueChange = onSignatureChange,
                        label = { Text("Ex : Équipe Support · Studio Lumière") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Ajouter automatiquement via les outils",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = autoSig, onCheckedChange = onAutoSigChange)
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("wizard_step1_continue")
            ) {
                Text("Continuer vers la préparation")
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WizardStepPreparePhone(
    isIphone: Boolean,
    onSelectIphone: (Boolean) -> Unit,
    usePhoneCodeMode: Boolean,
    onSelectPhoneCodeMode: (Boolean) -> Unit,
    checkOpenedWa: Boolean,
    onToggleOpenedWa: (Boolean) -> Unit,
    checkLinkedDevices: Boolean,
    onToggleLinkedDevices: (Boolean) -> Unit,
    multiProfileSupported: Boolean,
    onContinue: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            BundledIllustration(
                resId = R.drawable.img_pairing_hero_1798105313500,
                contentDescription = "Guide de liaison officiel Appareils connectés",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(22.dp))
            )

            Text(
                text = "Ouvrez le mode Appareils connectés",
                style = MaterialTheme.typography.headlineSmall
            )

            // Connection method choice
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !usePhoneCodeMode,
                    onClick = { onSelectPhoneCodeMode(false) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) {
                    Text("QR Code (2 écrans)")
                }
                SegmentedButton(
                    selected = usePhoneCodeMode,
                    onClick = { onSelectPhoneCodeMode(true) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) {
                    Text("Code par numéro")
                }
            }

            // Platform choice
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = !isIphone,
                    onClick = { onSelectIphone(false) },
                    leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("Android") }
                )
                FilterChip(
                    selected = isIphone,
                    onClick = { onSelectIphone(true) },
                    leadingIcon = { Icon(Icons.Rounded.PhoneIphone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text("iPhone") }
                )
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    ChecklistStepRow(
                        number = "1",
                        title = "Ouvrez WhatsApp sur votre téléphone principal",
                        subtitle = if (isIphone) "Puis allez dans l'onglet Réglages en bas à droite."
                        else "Puis appuyez sur le menu ⋮ en haut à droite.",
                        checked = checkOpenedWa,
                        onToggle = { onToggleOpenedWa(!checkOpenedWa) }
                    )
                    ChecklistStepRow(
                        number = "2",
                        title = "Appuyez sur « Appareils connectés »",
                        subtitle = "Puis sélectionnez « Connecter un appareil » et déverrouillez si demandé.",
                        checked = checkLinkedDevices,
                        onToggle = { onToggleLinkedDevices(!checkLinkedDevices) }
                    )
                    ChecklistStepRow(
                        number = "3",
                        title = if (usePhoneCodeMode) {
                            "Touchez « Lier plutôt avec le numéro »"
                        } else {
                            "Pointez la caméra vers l'écran suivant"
                        },
                        subtitle = if (usePhoneCodeMode) {
                            "Sur la page suivante, choisissez « Se connecter avec le numéro de téléphone » pour obtenir le code à 8 caractères."
                        } else {
                            "Le QR code officiel de web.whatsapp.com va s'afficher dans un profil isolé."
                        },
                        checked = false,
                        onToggle = {}
                    )
                }
            }

            if (!multiProfileSupported) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = "Info : cet appareil utilise un WebView ancien sans isolation multi-profils. Mettez à jour Android System WebView pour lier plusieurs sessions simultanément.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("wizard_step2_open_qr")
            ) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (usePhoneCodeMode) "Afficher le portail officiel" else "Afficher le QR code officiel")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ChecklistStepRow(
    number: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (checked) StatusGreen else MaterialTheme.colorScheme.primaryContainer)
        ) {
            if (checked) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            } else {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WizardStepLiveQr(
    account: WhatsAppAccountEntity,
    liveStatus: AccountSyncStatus,
    usePhoneCodeMode: Boolean,
    sessionPool: WhatsAppSessionPool,
    darkMode: Boolean,
    zoomPercent: Int,
    reloadToken: Int,
    onReload: () -> Unit,
    onChangeZoom: (Int) -> Unit,
    onOpenHelp: () -> Unit,
    onStatusChanged: (AccountSyncStatus) -> Unit,
    onConfirmManual: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Live Status & Zoom Controls
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                SyncStatusPill(status = liveStatus)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { onChangeZoom(zoomPercent - 10) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Réduire le zoom")
                }
                Text(
                    text = "$zoomPercent%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(onClick = { onChangeZoom(zoomPercent + 10) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Agrandir le zoom")
                }
                IconButton(onClick = onReload) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Recharger le QR code")
                }
            }
        }

        if (usePhoneCodeMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Astuce : touchez « Se connecter avec le numéro de téléphone » dans la page ci-dessous pour générer votre code à 8 caractères.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Embedded Official WhatsApp Web Portal
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            WhatsAppWebViewHost(
                account = account,
                sessionPool = sessionPool,
                darkMode = darkMode,
                zoomPercent = zoomPercent,
                reloadToken = reloadToken,
                onStatusChanged = onStatusChanged
            )
        }

        // Bottom Confirmation Strip
        Surface(
            tonalElevation = 3.dp,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenHelp,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Aide")
                }
                Button(
                    onClick = onConfirmManual,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("wizard_confirm_synced_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("J'ai scanné le code")
                }
            }
        }
    }
}

@Composable
private fun WizardStepSuccess(
    account: WhatsAppAccountEntity?,
    multiProfileSupported: Boolean,
    onOpenMessages: () -> Unit,
    onAddAnother: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(28.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(StatusGreen.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Compte synchronisé",
                        tint = StatusGreen,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Compte synchronisé !",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (multiProfileSupported) {
                        "« ${account?.displayName ?: "Votre compte"} » tourne dans son propre profil isolé. Vous pouvez maintenant ajouter un autre compte sans déconnecter celui-ci."
                    } else {
                        "« ${account?.displayName ?: "Votre compte"} » est prêt dans MultiLink."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onOpenMessages,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("wizard_open_messages_button")
                ) {
                    Text("Ouvrir mes discussions")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onAddAnother,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("wizard_add_another_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Lier un autre compte")
                }
            }
        }
    }
}

@Composable
private fun HelpTipRow(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
