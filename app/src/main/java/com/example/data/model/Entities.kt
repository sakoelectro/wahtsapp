package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AccountSyncStatus(val code: String) {
    NOT_LINKED("NOT_LINKED"),
    LOADING("LOADING"),
    AWAITING_QR("AWAITING_QR"),
    SYNCING("SYNCING"),
    CONNECTED("CONNECTED"),
    ERROR("ERROR");

    companion object {
        fun fromCode(code: String): AccountSyncStatus =
            entries.firstOrNull { it.code == code } ?: NOT_LINKED
    }
}

@Entity(tableName = "whatsapp_accounts")
data class WhatsAppAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val roleLabel: String,
    val phoneHint: String = "",
    val colorArgb: Int,
    val profileKey: String,
    val signature: String = "",
    val autoSignatureEnabled: Boolean = false,
    val syncStatus: String = AccountSyncStatus.NOT_LINKED.code,
    val lastSyncedAt: Long = 0L,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quick_templates")
data class QuickTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val body: String,
    val usageCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "scheduled_messages")
data class ScheduledMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val recipientName: String,
    val phoneNumber: String,
    val body: String,
    val triggerAtMillis: Long,
    val status: String = "PENDING", // PENDING, NOTIFIED, SENT, CANCELLED
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "draft_messages")
data class DraftMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contact_notes")
data class ContactNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val name: String,
    val phoneNumber: String,
    val tag: String, // VIP, Urgent, Client, Suivi, Perso
    val note: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "direct_send_logs")
data class DirectSendLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val countryCode: String,
    val phoneNumber: String,
    val messagePreview: String,
    val sentAt: Long = System.currentTimeMillis()
)

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Système"),
    LIGHT("light", "Clair"),
    DARK("dark", "Sombre");

    companion object {
        fun fromKey(key: String): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class CountryCodeOption(
    val iso: String,
    val name: String,
    val dialCode: String,
    val flag: String
)

val PopularCountryCodes = listOf(
    CountryCodeOption("FR", "France", "+33", "FR"),
    CountryCodeOption("BE", "Belgique", "+32", "BE"),
    CountryCodeOption("CH", "Suisse", "+41", "CH"),
    CountryCodeOption("LU", "Luxembourg", "+352", "LU"),
    CountryCodeOption("CA", "Canada", "+1", "CA"),
    CountryCodeOption("MA", "Maroc", "+212", "MA"),
    CountryCodeOption("DZ", "Algérie", "+213", "DZ"),
    CountryCodeOption("TN", "Tunisie", "+216", "TN"),
    CountryCodeOption("SN", "Sénégal", "+221", "SN"),
    CountryCodeOption("CI", "Côte d'Ivoire", "+225", "CI"),
    CountryCodeOption("CM", "Cameroun", "+237", "CM"),
    CountryCodeOption("CD", "RD Congo", "+243", "CD"),
    CountryCodeOption("GA", "Gabon", "+241", "GA"),
    CountryCodeOption("GB", "Royaume-Uni", "+44", "GB"),
    CountryCodeOption("DE", "Allemagne", "+49", "DE"),
    CountryCodeOption("ES", "Espagne", "+34", "ES"),
    CountryCodeOption("IT", "Italie", "+39", "IT"),
    CountryCodeOption("US", "États-Unis", "+1", "US")
)

val AccountRoleSuggestions = listOf(
    "Personnel",
    "Professionnel",
    "Support Client",
    "Boutique / Ventes",
    "Équipe",
    "Famille"
)

val TemplateCategories = listOf(
    "Tous",
    "Accueil",
    "Pro",
    "Suivi",
    "Livraison",
    "Absence",
    "Perso"
)

val ContactNoteTags = listOf(
    "Client",
    "VIP",
    "Urgent",
    "Suivi",
    "Devis",
    "Perso"
)
