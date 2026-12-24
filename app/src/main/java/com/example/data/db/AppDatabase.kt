package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ContactNoteEntity
import com.example.data.model.DirectSendLogEntity
import com.example.data.model.DraftMessageEntity
import com.example.data.model.QuickTemplateEntity
import com.example.data.model.ScheduledMessageEntity
import com.example.data.model.WhatsAppAccountEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        WhatsAppAccountEntity::class,
        QuickTemplateEntity::class,
        ScheduledMessageEntity::class,
        DraftMessageEntity::class,
        ContactNoteEntity::class,
        DirectSendLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun templateDao(): TemplateDao
    abstract fun scheduledMessageDao(): ScheduledMessageDao
    abstract fun draftDao(): DraftDao
    abstract fun contactNoteDao(): ContactNoteDao
    abstract fun directSendLogDao(): DirectSendLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "multilink_local.db"
                )
                    .addCallback(StarterTemplatesCallback())
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private class StarterTemplatesCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Seed practical French quick-reply templates (no fake accounts or chats)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        database.templateDao().insertAll(starterFrenchTemplates())
                    }
                }
            }
        }

        private fun starterFrenchTemplates(): List<QuickTemplateEntity> = listOf(
            QuickTemplateEntity(
                title = "Accueil professionnel",
                category = "Accueil",
                body = "Bonjour {prenom},\nMerci pour votre message ! Je reviens vers vous rapidement avec les détails demandés."
            ),
            QuickTemplateEntity(
                title = "Confirmation de rendez-vous",
                category = "Pro",
                body = "Bonjour {prenom},\nJe vous confirme notre échange prévu le *{date}* à *{heure}*. Dites-moi si vous avez besoin d'ajuster l'horaire."
            ),
            QuickTemplateEntity(
                title = "Suivi de devis",
                category = "Suivi",
                body = "Bonjour {prenom},\nJe me permets de faire un petit suivi concernant la proposition envoyée. Avez-vous eu l'occasion de la consulter ?"
            ),
            QuickTemplateEntity(
                title = "Commande prête / Livraison",
                category = "Livraison",
                body = "Bonjour {prenom},\nBonne nouvelle : votre commande *{reference}* est prête ! Vous pouvez suivre les détails ici : {lien}"
            ),
            QuickTemplateEntity(
                title = "Réponse d'absence",
                category = "Absence",
                body = "Bonjour,\nJe suis actuellement indisponible mais j'ai bien reçu votre message. Je vous répondrai dès mon retour le *{date}*."
            ),
            QuickTemplateEntity(
                title = "Message rapide perso",
                category = "Perso",
                body = "Salut {prenom}, j'espère que tu vas bien ! Tu es disponible vers *{heure}* pour qu'on s'appelle ?"
            )
        )
    }
}
