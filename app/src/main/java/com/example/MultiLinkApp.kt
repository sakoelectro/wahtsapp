package com.example

import android.app.Application
import com.example.data.db.AppDatabase
import com.example.data.prefs.AppPreferences
import com.example.data.repository.MultiLinkRepository
import com.example.data.subscription.SubscriptionRepository
import com.example.notifications.ScheduledMessageScheduler
import com.example.webview.WhatsAppSessionPool

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val repository: MultiLinkRepository by lazy { MultiLinkRepository(database) }
    val preferences: AppPreferences by lazy { AppPreferences(application) }
    val sessionPool: WhatsAppSessionPool by lazy { WhatsAppSessionPool() }
    val subscriptionRepository: SubscriptionRepository by lazy { SubscriptionRepository(application) }
}

class MultiLinkApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ScheduledMessageScheduler.ensureChannel(this)
    }
}
