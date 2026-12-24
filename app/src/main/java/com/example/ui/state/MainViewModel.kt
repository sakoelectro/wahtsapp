package com.example.ui.state

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MultiLinkApp
import com.example.data.model.AccountSyncStatus
import com.example.data.model.ContactNoteEntity
import com.example.data.model.DirectSendLogEntity
import com.example.data.model.DraftMessageEntity
import com.example.data.model.QuickTemplateEntity
import com.example.data.model.ScheduledMessageEntity
import com.example.data.model.ThemeMode
import com.example.data.model.WhatsAppAccountEntity
import com.example.data.prefs.UserPrefs
import com.example.data.subscription.SubscriptionState
import com.example.notifications.ScheduledMessageScheduler
import com.example.webview.WebViewDiagnostics
import com.example.webview.WebViewProfileSupport
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AppTab(val route: String) {
    ACCOUNTS("accounts"),
    MESSENGER("messenger"),
    TOOLS("tools"),
    SETTINGS("settings")
}

enum class ToolDestination {
    HUB,
    DIRECT_CHAT,
    QUICK_REPLIES,
    SCHEDULED,
    FORMATTER,
    CONTACT_NOTES
}

data class PendingDirectNavigation(
    val accountId: Long,
    val url: String
)

data class MainUiState(
    val accounts: List<WhatsAppAccountEntity> = emptyList(),
    val templates: List<QuickTemplateEntity> = emptyList(),
    val scheduledMessages: List<ScheduledMessageEntity> = emptyList(),
    val drafts: List<DraftMessageEntity> = emptyList(),
    val contactNotes: List<ContactNoteEntity> = emptyList(),
    val recentDirectLogs: List<DirectSendLogEntity> = emptyList(),
    val prefs: UserPrefs = UserPrefs(),
    val diagnostics: WebViewDiagnostics? = null,
    val selectedAccountId: Long? = null,
    val currentTab: AppTab = AppTab.ACCOUNTS,
    val currentTool: ToolDestination = ToolDestination.HUB,
    val isWizardOpen: Boolean = false,
    val wizardExistingAccountId: Long? = null,
    val wizardSessionNonce: Int = 0,
    val isAppLocked: Boolean = false,
    val pinError: String? = null,
    val pendingDirectNav: PendingDirectNavigation? = null,
    val directPrefillPhone: String = "",
    val directPrefillMessage: String = "",
    val snackbarMessage: String? = null,
    val focusRevealedInSession: Boolean = false,
    val isSubscriptionOpen: Boolean = false,
    val currentUser: FirebaseUser? = null,
    val subscription: SubscriptionState = SubscriptionState(),
    val isRefreshingSubscription: Boolean = false
)

private data class SubscriptionUiSlice(
    val isOpen: Boolean = false,
    val currentUser: FirebaseUser? = null,
    val subscription: SubscriptionState = SubscriptionState(),
    val isRefreshing: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MultiLinkApp
    private val repository = app.container.repository
    private val preferences = app.container.preferences
    private val subscriptionRepository = app.container.subscriptionRepository
    val sessionPool = app.container.sessionPool
    private val firebaseAuth: FirebaseAuth = Firebase.auth

    private val _selectedAccountId = MutableStateFlow<Long?>(null)
    private val _currentTab = MutableStateFlow(AppTab.ACCOUNTS)
    private val _currentTool = MutableStateFlow(ToolDestination.HUB)
    private val _isWizardOpen = MutableStateFlow(false)
    private val _wizardExistingAccountId = MutableStateFlow<Long?>(null)
    private val _wizardSessionNonce = MutableStateFlow(0)
    private val _isAppLocked = MutableStateFlow(false)
    private val _pinError = MutableStateFlow<String?>(null)
    private val _pendingDirectNav = MutableStateFlow<PendingDirectNavigation?>(null)
    private val _directPrefillPhone = MutableStateFlow("")
    private val _directPrefillMessage = MutableStateFlow("")
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    private val _focusRevealedInSession = MutableStateFlow(false)
    private val _isSubscriptionOpen = MutableStateFlow(false)
    private val _currentUser = MutableStateFlow<FirebaseUser?>(firebaseAuth.currentUser)
    private val _subscription = MutableStateFlow(SubscriptionState())
    private val _isRefreshingSubscription = MutableStateFlow(false)
    private var hasCheckedInitialLock = false
    private var subscriptionJob: Job? = null

    private val _diagnostics = MutableStateFlow<WebViewDiagnostics?>(null)

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _currentUser.value = user
        if (user != null) {
            startSubscriptionObserver(user.uid)
        } else {
            stopSubscriptionObserver()
            _subscription.value = SubscriptionState()
        }
    }

    init {
        firebaseAuth.addAuthStateListener(authStateListener)
        firebaseAuth.currentUser?.let { startSubscriptionObserver(it.uid) }
    }

    override fun onCleared() {
        firebaseAuth.removeAuthStateListener(authStateListener)
        stopSubscriptionObserver()
        super.onCleared()
    }

    private fun startSubscriptionObserver(uid: String) {
        subscriptionJob?.cancel()
        subscriptionJob = viewModelScope.launch {
            subscriptionRepository.observeSubscription(uid).collect { state ->
                _subscription.value = state
                if (state.active && _diagnostics.value == null) {
                    refreshDiagnostics()
                }
            }
        }
    }

    private fun stopSubscriptionObserver() {
        subscriptionJob?.cancel()
        subscriptionJob = null
    }

    private data class NavigationState(
        val selectedAccountId: Long?,
        val currentTab: AppTab,
        val currentTool: ToolDestination,
        val isWizardOpen: Boolean,
        val wizardExistingAccountId: Long?,
        val wizardSessionNonce: Int,
        val isAppLocked: Boolean,
        val pinError: String?,
        val pendingDirectNav: PendingDirectNavigation?,
        val directPrefillPhone: String,
        val directPrefillMessage: String,
        val snackbarMessage: String?,
        val focusRevealedInSession: Boolean
    )

    private val navFlow = combine(
        _selectedAccountId,
        _currentTab,
        _currentTool,
        _isWizardOpen,
        _wizardExistingAccountId
    ) { sel, tab, tool, wiz, wizId ->
        arrayOf<Any?>(sel, tab, tool, wiz, wizId)
    }.combine(
        combine(
            _isAppLocked,
            _pinError,
            _pendingDirectNav,
            _snackbarMessage,
            _focusRevealedInSession
        ) { locked, pinErr, directNav, snack, revealed ->
            arrayOf<Any?>(locked, pinErr, directNav, snack, revealed)
        }
    ) { first, second ->
        @Suppress("UNCHECKED_CAST")
        NavigationState(
            selectedAccountId = first[0] as Long?,
            currentTab = first[1] as AppTab,
            currentTool = first[2] as ToolDestination,
            isWizardOpen = first[3] as Boolean,
            wizardExistingAccountId = first[4] as Long?,
            wizardSessionNonce = _wizardSessionNonce.value,
            isAppLocked = second[0] as Boolean,
            pinError = second[1] as String?,
            pendingDirectNav = second[2] as PendingDirectNavigation?,
            directPrefillPhone = _directPrefillPhone.value,
            directPrefillMessage = _directPrefillMessage.value,
            snackbarMessage = second[3] as String?,
            focusRevealedInSession = second[4] as Boolean
        )
    }

    private data class DataSnapshot(
        val accounts: List<WhatsAppAccountEntity>,
        val templates: List<QuickTemplateEntity>,
        val scheduled: List<ScheduledMessageEntity>,
        val drafts: List<DraftMessageEntity>,
        val notes: List<ContactNoteEntity>,
        val logs: List<DirectSendLogEntity>,
        val prefs: UserPrefs
    )

    private val dataFlow = combine(
        repository.accounts,
        repository.templates,
        repository.scheduledMessages,
        repository.drafts
    ) { acc, tpl, sch, drf ->
        arrayOf<Any>(acc, tpl, sch, drf)
    }.combine(
        combine(
            repository.contactNotes,
            repository.recentDirectLogs,
            preferences.prefsFlow
        ) { notes, logs, prefs ->
            Triple(notes, logs, prefs)
        }
    ) { first, second ->
        @Suppress("UNCHECKED_CAST")
        DataSnapshot(
            accounts = first[0] as List<WhatsAppAccountEntity>,
            templates = first[1] as List<QuickTemplateEntity>,
            scheduled = first[2] as List<ScheduledMessageEntity>,
            drafts = first[3] as List<DraftMessageEntity>,
            notes = second.first,
            logs = second.second,
            prefs = second.third
        )
    }

    private val subscriptionSliceFlow = combine(
        _isSubscriptionOpen,
        _currentUser,
        _subscription,
        _isRefreshingSubscription
    ) { isOpen, user, sub, isRefreshing ->
        SubscriptionUiSlice(
            isOpen = isOpen,
            currentUser = user,
            subscription = sub,
            isRefreshing = isRefreshing
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        dataFlow,
        navFlow,
        _diagnostics,
        subscriptionSliceFlow
    ) { data, nav, diag, subSlice ->
        if (!hasCheckedInitialLock && data.prefs.hasPinLock) {
            hasCheckedInitialLock = true
            _isAppLocked.value = true
        } else if (!hasCheckedInitialLock) {
            hasCheckedInitialLock = true
        }
        val effectiveSelected = nav.selectedAccountId
            ?.takeIf { id -> data.accounts.any { it.id == id } }
            ?: data.accounts.firstOrNull()?.id

        MainUiState(
            accounts = data.accounts,
            templates = data.templates,
            scheduledMessages = data.scheduled,
            drafts = data.drafts,
            contactNotes = data.notes,
            recentDirectLogs = data.logs,
            prefs = data.prefs,
            diagnostics = diag,
            selectedAccountId = effectiveSelected,
            currentTab = nav.currentTab,
            currentTool = nav.currentTool,
            isWizardOpen = nav.isWizardOpen,
            wizardExistingAccountId = nav.wizardExistingAccountId,
            wizardSessionNonce = nav.wizardSessionNonce,
            isAppLocked = nav.isAppLocked,
            pinError = nav.pinError,
            pendingDirectNav = nav.pendingDirectNav,
            directPrefillPhone = nav.directPrefillPhone,
            directPrefillMessage = nav.directPrefillMessage,
            snackbarMessage = nav.snackbarMessage,
            focusRevealedInSession = nav.focusRevealedInSession,
            isSubscriptionOpen = subSlice.isOpen,
            currentUser = subSlice.currentUser,
            subscription = subSlice.subscription,
            isRefreshingSubscription = subSlice.isRefreshing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            diagnostics = _diagnostics.value,
            currentUser = firebaseAuth.currentUser
        )
    )

    fun refreshDiagnostics() {
        _diagnostics.value = WebViewProfileSupport.diagnostics(app)
    }

    fun openSubscription() {
        _isWizardOpen.value = false
        _isSubscriptionOpen.value = true
    }

    fun closeSubscription() {
        _isSubscriptionOpen.value = false
    }

    fun requestAddAccount() {
        if (!uiState.value.subscription.active) {
            _isWizardOpen.value = false
            _isSubscriptionOpen.value = true
            showMessage("Un abonnement mensuel actif est requis pour utiliser MultiLink.")
            return
        }
        openPairingWizard(existingAccountId = null)
    }

    fun onGoogleSignedIn() {
        val user = firebaseAuth.currentUser ?: return
        _currentUser.value = user
        startSubscriptionObserver(user.uid)
        viewModelScope.launch {
            subscriptionRepository.syncUserProfile()
                .onSuccess {
                    showMessage("Compte Google connecté.")
                }
                .onFailure {
                    showMessage("Connecté à Google (profil cloud en attente).")
                }
        }
    }

    fun onGoogleSignedOut() {
        stopSubscriptionObserver()
        _currentUser.value = null
        _subscription.value = SubscriptionState()
        showMessage("Déconnecté du compte Google.")
    }

    fun refreshSubscriptionStatus() {
        val user = firebaseAuth.currentUser ?: run {
            showMessage("Connectez-vous d'abord avec Google.")
            return
        }
        if (_isRefreshingSubscription.value) return
        viewModelScope.launch {
            _isRefreshingSubscription.value = true
            subscriptionRepository.refreshSubscription(user.uid)
                .onSuccess { subState ->
                    _subscription.value = subState
                    if (subState.active) {
                        if (_diagnostics.value == null) refreshDiagnostics()
                        showMessage("Abonnement actif ! (${subState.daysRemaining} jour(s) restant(s))")
                    } else if (subState.status == com.example.data.subscription.SubscriptionStatus.EXPIRED) {
                        showMessage("Votre abonnement de 30 jours a expiré. Renouvelez via SasPay.")
                    } else {
                        showMessage("Aucun abonnement actif détecté pour le moment.")
                    }
                }
                .onFailure {
                    showMessage("Impossible de vérifier l'abonnement pour le moment.")
                }
            _isRefreshingSubscription.value = false
        }
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
        if (tab != AppTab.TOOLS) {
            _currentTool.value = ToolDestination.HUB
        }
    }

    fun openTool(destination: ToolDestination) {
        _currentTab.value = AppTab.TOOLS
        _currentTool.value = destination
    }

    fun selectAccount(accountId: Long, openMessenger: Boolean = false) {
        _selectedAccountId.value = accountId
        if (openMessenger) {
            _currentTab.value = AppTab.MESSENGER
        }
    }

    fun openPairingWizard(existingAccountId: Long? = null) {
        _wizardExistingAccountId.value = existingAccountId
        _wizardSessionNonce.value += 1
        _isWizardOpen.value = true
    }

    fun closePairingWizard(openAccountId: Long? = null) {
        _isWizardOpen.value = false
        _wizardExistingAccountId.value = null
        refreshDiagnostics()
        if (openAccountId != null) {
            _selectedAccountId.value = openAccountId
            _currentTab.value = AppTab.MESSENGER
        }
    }

    suspend fun createAccountDraft(
        displayName: String,
        roleLabel: String,
        phoneHint: String,
        colorArgb: Int,
        signature: String,
        autoSignatureEnabled: Boolean
    ): WhatsAppAccountEntity {
        val currentCount = uiState.value.accounts.size
        val profileKey = "wa_acc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val entity = WhatsAppAccountEntity(
            displayName = displayName.trim().ifBlank { "Compte ${currentCount + 1}" },
            roleLabel = roleLabel.trim().ifBlank { "Personnel" },
            phoneHint = phoneHint.trim(),
            colorArgb = colorArgb,
            profileKey = profileKey,
            signature = signature.trim(),
            autoSignatureEnabled = autoSignatureEnabled,
            isDefault = currentCount == 0
        )
        val newId = repository.addAccount(entity)
        _selectedAccountId.value = newId
        refreshDiagnostics()
        return entity.copy(id = newId)
    }

    fun updateAccountDetails(account: WhatsAppAccountEntity) {
        viewModelScope.launch {
            repository.updateAccount(account)
            showMessage("Compte « ${account.displayName} » mis à jour.")
        }
    }

    fun setDefaultAccount(accountId: Long) {
        viewModelScope.launch {
            repository.setDefaultAccount(accountId)
            showMessage("Compte défini par défaut.")
        }
    }

    fun updateAccountSyncStatus(accountId: Long, status: AccountSyncStatus) {
        val current = uiState.value.accounts.firstOrNull { it.id == accountId } ?: return
        if (current.syncStatus == status.code) return
        viewModelScope.launch {
            repository.updateAccountSyncStatus(accountId, status.code)
        }
    }

    fun deleteAccount(account: WhatsAppAccountEntity) {
        viewModelScope.launch {
            sessionPool.clearSessionAndDestroy(account.id, account.profileKey)
            repository.deleteAccount(account)
            if (_selectedAccountId.value == account.id) {
                _selectedAccountId.value = null
            }
            refreshDiagnostics()
            showMessage("Compte « ${account.displayName} » déconnecté et supprimé.")
        }
    }

    fun openDirectChatInAccount(
        accountId: Long?,
        countryCode: String,
        rawPhone: String,
        message: String,
        appendSignature: Boolean
    ) {
        val account = accountId?.let { id -> uiState.value.accounts.firstOrNull { it.id == id } }
            ?: uiState.value.accounts.firstOrNull()
        val finalText = applySignatureIfNeeded(message, account, appendSignature)

        if (account == null) {
            val waUrl = WebViewProfileSupport.buildExternalWaMeUrl(countryCode, rawPhone, finalText)
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(waUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                app.startActivity(intent)
            }.onFailure {
                showMessage("Impossible d'ouvrir le lien WhatsApp externe.")
            }
            return
        }

        val url = WebViewProfileSupport.buildDirectChatUrl(countryCode, rawPhone, finalText)
        viewModelScope.launch {
            repository.logDirectSend(
                DirectSendLogEntity(
                    accountId = account.id,
                    countryCode = countryCode,
                    phoneNumber = rawPhone.trim(),
                    messagePreview = finalText.take(80)
                )
            )
        }
        _selectedAccountId.value = account.id
        _pendingDirectNav.value = PendingDirectNavigation(account.id, url)
        _currentTab.value = AppTab.MESSENGER
        showMessage("Ouverture dans « ${account.displayName} »…")
    }

    fun consumePendingDirectNav() {
        _pendingDirectNav.value = null
    }

    fun insertTextIntoSelectedAccount(
        text: String,
        accountId: Long? = uiState.value.selectedAccountId,
        appendSignature: Boolean = false,
        switchToMessenger: Boolean = true
    ) {
        val account = accountId?.let { id -> uiState.value.accounts.firstOrNull { it.id == id } }
            ?: uiState.value.accounts.firstOrNull()
        val finalText = applySignatureIfNeeded(text, account, appendSignature)

        if (account == null) {
            sessionPool.copyToClipboard(app, finalText)
            showMessage("Texte copié dans le presse-papiers.")
            return
        }

        sessionPool.insertTextIntoActiveChat(app, account.id, finalText) { inserted ->
            if (inserted) {
                showMessage("Inséré dans « ${account.displayName} ».")
            } else {
                showMessage("Texte copié : ouvrez une discussion puis collez.")
            }
        }
        if (switchToMessenger) {
            _selectedAccountId.value = account.id
            _currentTab.value = AppTab.MESSENGER
        }
    }

    fun applySignatureIfNeeded(
        text: String,
        account: WhatsAppAccountEntity?,
        explicitToggle: Boolean
    ): String {
        val trimmed = text.trim()
        val shouldAppend = explicitToggle &&
            uiState.value.prefs.globalAutoSignature &&
            account != null &&
            account.autoSignatureEnabled &&
            account.signature.isNotBlank()
        return if (shouldAppend) "$trimmed\n\n— ${account!!.signature}" else trimmed
    }

    fun copyText(text: String, label: String = "Copié dans le presse-papiers.") {
        sessionPool.copyToClipboard(app, text)
        showMessage(label)
    }

    fun shareText(text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, "Partager le message").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { app.startActivity(chooser) }
    }

    // Templates
    fun saveTemplate(template: QuickTemplateEntity) {
        viewModelScope.launch {
            repository.saveTemplate(template)
            showMessage("Modèle enregistré.")
        }
    }

    fun deleteTemplate(template: QuickTemplateEntity) {
        viewModelScope.launch {
            repository.deleteTemplate(template)
            showMessage("Modèle supprimé.")
        }
    }

    fun markTemplateUsed(id: Long) {
        viewModelScope.launch { repository.markTemplateUsed(id) }
    }

    // Scheduled Messages
    fun scheduleReminder(
        accountId: Long,
        recipientName: String,
        phoneNumber: String,
        body: String,
        triggerAtMillis: Long
    ) {
        viewModelScope.launch {
            val entity = ScheduledMessageEntity(
                accountId = accountId,
                recipientName = recipientName.trim(),
                phoneNumber = phoneNumber.trim(),
                body = body.trim(),
                triggerAtMillis = triggerAtMillis,
                status = "PENDING"
            )
            val id = repository.saveScheduledMessage(entity)
            ScheduledMessageScheduler.schedule(app, entity.copy(id = id))
            showMessage("Rappel d'envoi programmé.")
        }
    }

    fun cancelAndDeleteReminder(message: ScheduledMessageEntity) {
        viewModelScope.launch {
            ScheduledMessageScheduler.cancel(app, message.id)
            repository.deleteScheduledMessage(message)
            showMessage("Rappel supprimé.")
        }
    }

    fun triggerReminderNow(message: ScheduledMessageEntity) {
        val cc = uiState.value.prefs.defaultCountryCode
        viewModelScope.launch {
            repository.updateScheduledStatus(message.id, "SENT")
        }
        if (message.phoneNumber.isNotBlank()) {
            openDirectChatInAccount(
                accountId = message.accountId.takeIf { it > 0 },
                countryCode = cc,
                rawPhone = message.phoneNumber,
                message = message.body,
                appendSignature = false
            )
        } else {
            insertTextIntoSelectedAccount(
                text = message.body,
                accountId = message.accountId.takeIf { it > 0 },
                appendSignature = false,
                switchToMessenger = true
            )
        }
    }

    // Drafts
    fun saveDraft(draft: DraftMessageEntity) {
        viewModelScope.launch {
            repository.saveDraft(draft)
            showMessage("Brouillon sauvegardé.")
        }
    }

    fun deleteDraft(draft: DraftMessageEntity) {
        viewModelScope.launch {
            repository.deleteDraft(draft)
            showMessage("Brouillon supprimé.")
        }
    }

    // Contact Notes
    fun saveContactNote(note: ContactNoteEntity) {
        viewModelScope.launch {
            repository.saveContactNote(note)
            showMessage("Note contact enregistrée.")
        }
    }

    fun deleteContactNote(note: ContactNoteEntity) {
        viewModelScope.launch {
            repository.deleteContactNote(note)
            showMessage("Note supprimée.")
        }
    }

    fun clearDirectLogs() {
        viewModelScope.launch {
            repository.clearDirectSendLogs()
            showMessage("Historique effacé.")
        }
    }

    // Preferences
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun togglePrivacyMode() {
        val target = !uiState.value.prefs.privacyModeEnabled
        _focusRevealedInSession.value = false
        viewModelScope.launch { preferences.setPrivacyMode(target) }
    }

    fun revealFocusSession() {
        _focusRevealedInSession.value = true
    }

    fun setDefaultCountryCode(code: String) {
        viewModelScope.launch { preferences.setDefaultCountryCode(code) }
    }

    fun setGlobalAutoSignature(enabled: Boolean) {
        viewModelScope.launch { preferences.setGlobalAutoSignature(enabled) }
    }

    fun setWebZoomPercent(percent: Int) {
        viewModelScope.launch { preferences.setWebZoomPercent(percent) }
    }

    fun setPinCode(pin: String) {
        viewModelScope.launch {
            preferences.setPin(pin)
            if (pin.isBlank()) {
                _isAppLocked.value = false
                showMessage("Verrouillage PIN désactivé.")
            } else {
                showMessage("Code PIN activé.")
            }
        }
    }

    fun unlockWithPin(rawPin: String) {
        val stored = uiState.value.prefs.pinHash
        if (preferences.verifyPin(rawPin, stored)) {
            _isAppLocked.value = false
            _pinError.value = null
        } else {
            _pinError.value = "Code PIN incorrect"
        }
    }

    fun lockNow() {
        if (uiState.value.prefs.hasPinLock) {
            _isAppLocked.value = true
            _pinError.value = null
        }
    }

    fun exportTemplatesJson() {
        viewModelScope.launch {
            val list = repository.getAllTemplatesOnce()
            val arr = JSONArray()
            list.forEach { t ->
                arr.put(
                    JSONObject().apply {
                        put("title", t.title)
                        put("category", t.category)
                        put("body", t.body)
                    }
                )
            }
            sessionPool.copyToClipboard(app, arr.toString(2))
            showMessage("${list.size} modèles copiés au format JSON.")
        }
    }

    fun handleIncomingNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val reminderId = intent.getLongExtra(ScheduledMessageScheduler.EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return
        val accountId = intent.getLongExtra(ScheduledMessageScheduler.EXTRA_ACCOUNT_ID, -1L)
        val phone = intent.getStringExtra(ScheduledMessageScheduler.EXTRA_PHONE_NUMBER).orEmpty()
        val body = intent.getStringExtra(ScheduledMessageScheduler.EXTRA_MESSAGE_BODY).orEmpty()
        intent.removeExtra(ScheduledMessageScheduler.EXTRA_REMINDER_ID)

        if (phone.isNotBlank()) {
            openDirectChatInAccount(
                accountId = accountId.takeIf { it > 0L },
                countryCode = uiState.value.prefs.defaultCountryCode,
                rawPhone = phone,
                message = body,
                appendSignature = false
            )
        } else if (body.isNotBlank()) {
            _directPrefillMessage.value = body
            openTool(ToolDestination.DIRECT_CHAT)
        }
    }

    fun clearDirectPrefill() {
        _directPrefillPhone.value = ""
        _directPrefillMessage.value = ""
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }
}
