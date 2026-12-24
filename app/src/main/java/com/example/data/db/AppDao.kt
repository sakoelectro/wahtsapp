package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ContactNoteEntity
import com.example.data.model.DirectSendLogEntity
import com.example.data.model.DraftMessageEntity
import com.example.data.model.QuickTemplateEntity
import com.example.data.model.ScheduledMessageEntity
import com.example.data.model.WhatsAppAccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM whatsapp_accounts ORDER BY isDefault DESC, createdAt ASC")
    fun observeAll(): Flow<List<WhatsAppAccountEntity>>

    @Query("SELECT * FROM whatsapp_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WhatsAppAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: WhatsAppAccountEntity): Long

    @Update
    suspend fun update(account: WhatsAppAccountEntity)

    @Delete
    suspend fun delete(account: WhatsAppAccountEntity)

    @Query("UPDATE whatsapp_accounts SET syncStatus = :status, lastSyncedAt = CASE WHEN :status = 'CONNECTED' THEN :now ELSE lastSyncedAt END WHERE id = :id")
    suspend fun updateSyncStatus(id: Long, status: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE whatsapp_accounts SET isDefault = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setDefault(id: Long)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM quick_templates ORDER BY usageCount DESC, updatedAt DESC")
    fun observeAll(): Flow<List<QuickTemplateEntity>>

    @Query("SELECT * FROM quick_templates ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<QuickTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(template: QuickTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<QuickTemplateEntity>)

    @Update
    suspend fun update(template: QuickTemplateEntity)

    @Delete
    suspend fun delete(template: QuickTemplateEntity)

    @Query("UPDATE quick_templates SET usageCount = usageCount + 1, updatedAt = :now WHERE id = :id")
    suspend fun incrementUsage(id: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface ScheduledMessageDao {
    @Query("SELECT * FROM scheduled_messages ORDER BY CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END, triggerAtMillis ASC")
    fun observeAll(): Flow<List<ScheduledMessageEntity>>

    @Query("SELECT * FROM scheduled_messages WHERE status = 'PENDING'")
    suspend fun getPendingOnce(): List<ScheduledMessageEntity>

    @Query("SELECT * FROM scheduled_messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ScheduledMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ScheduledMessageEntity): Long

    @Update
    suspend fun update(message: ScheduledMessageEntity)

    @Delete
    suspend fun delete(message: ScheduledMessageEntity)

    @Query("UPDATE scheduled_messages SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)
}

@Dao
interface DraftDao {
    @Query("SELECT * FROM draft_messages ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DraftMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(draft: DraftMessageEntity): Long

    @Update
    suspend fun update(draft: DraftMessageEntity)

    @Delete
    suspend fun delete(draft: DraftMessageEntity)
}

@Dao
interface ContactNoteDao {
    @Query("SELECT * FROM contact_notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ContactNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: ContactNoteEntity): Long

    @Update
    suspend fun update(note: ContactNoteEntity)

    @Delete
    suspend fun delete(note: ContactNoteEntity)
}

@Dao
interface DirectSendLogDao {
    @Query("SELECT * FROM direct_send_logs ORDER BY sentAt DESC LIMIT 15")
    fun observeRecent(): Flow<List<DirectSendLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: DirectSendLogEntity): Long

    @Query("DELETE FROM direct_send_logs")
    suspend fun clearAll()
}
