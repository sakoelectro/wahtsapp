package com.example.data.repository

import com.example.data.db.AppDatabase
import com.example.data.model.ContactNoteEntity
import com.example.data.model.DirectSendLogEntity
import com.example.data.model.DraftMessageEntity
import com.example.data.model.QuickTemplateEntity
import com.example.data.model.ScheduledMessageEntity
import com.example.data.model.WhatsAppAccountEntity
import kotlinx.coroutines.flow.Flow

class MultiLinkRepository(private val db: AppDatabase) {

    val accounts: Flow<List<WhatsAppAccountEntity>> = db.accountDao().observeAll()
    val templates: Flow<List<QuickTemplateEntity>> = db.templateDao().observeAll()
    val scheduledMessages: Flow<List<ScheduledMessageEntity>> = db.scheduledMessageDao().observeAll()
    val drafts: Flow<List<DraftMessageEntity>> = db.draftDao().observeAll()
    val contactNotes: Flow<List<ContactNoteEntity>> = db.contactNoteDao().observeAll()
    val recentDirectLogs: Flow<List<DirectSendLogEntity>> = db.directSendLogDao().observeRecent()

    suspend fun getAccountById(id: Long): WhatsAppAccountEntity? = db.accountDao().getById(id)

    suspend fun addAccount(account: WhatsAppAccountEntity): Long {
        val id = db.accountDao().insert(account)
        if (account.isDefault) db.accountDao().setDefault(id)
        return id
    }

    suspend fun updateAccount(account: WhatsAppAccountEntity) = db.accountDao().update(account)

    suspend fun deleteAccount(account: WhatsAppAccountEntity) = db.accountDao().delete(account)

    suspend fun updateAccountSyncStatus(id: Long, status: String) =
        db.accountDao().updateSyncStatus(id, status)

    suspend fun setDefaultAccount(id: Long) = db.accountDao().setDefault(id)

    suspend fun saveTemplate(template: QuickTemplateEntity): Long =
        db.templateDao().insert(template.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteTemplate(template: QuickTemplateEntity) = db.templateDao().delete(template)

    suspend fun markTemplateUsed(id: Long) = db.templateDao().incrementUsage(id)

    suspend fun getAllTemplatesOnce(): List<QuickTemplateEntity> = db.templateDao().getAllOnce()

    suspend fun saveScheduledMessage(message: ScheduledMessageEntity): Long =
        db.scheduledMessageDao().insert(message)

    suspend fun updateScheduledStatus(id: Long, status: String) =
        db.scheduledMessageDao().updateStatus(id, status)

    suspend fun deleteScheduledMessage(message: ScheduledMessageEntity) =
        db.scheduledMessageDao().delete(message)

    suspend fun getPendingScheduledOnce(): List<ScheduledMessageEntity> =
        db.scheduledMessageDao().getPendingOnce()

    suspend fun getScheduledById(id: Long): ScheduledMessageEntity? =
        db.scheduledMessageDao().getById(id)

    suspend fun saveDraft(draft: DraftMessageEntity): Long =
        db.draftDao().insert(draft.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteDraft(draft: DraftMessageEntity) = db.draftDao().delete(draft)

    suspend fun saveContactNote(note: ContactNoteEntity): Long =
        db.contactNoteDao().insert(note.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteContactNote(note: ContactNoteEntity) = db.contactNoteDao().delete(note)

    suspend fun logDirectSend(log: DirectSendLogEntity) = db.directSendLogDao().insert(log)

    suspend fun clearDirectSendLogs() = db.directSendLogDao().clearAll()
}
