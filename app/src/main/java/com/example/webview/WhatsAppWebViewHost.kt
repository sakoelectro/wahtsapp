package com.example.webview

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.AccountSyncStatus
import com.example.data.model.WhatsAppAccountEntity
import kotlinx.coroutines.delay

@Composable
fun WhatsAppWebViewHost(
    account: WhatsAppAccountEntity,
    sessionPool: WhatsAppSessionPool,
    darkMode: Boolean,
    zoomPercent: Int,
    pendingDirectUrl: String? = null,
    onDirectUrlConsumed: () -> Unit = {},
    reloadToken: Int = 0,
    onStatusChanged: (AccountSyncStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val webView = remember(account.id, account.profileKey) {
        sessionPool.getOrCreate(
            context = context,
            accountId = account.id,
            profileKey = account.profileKey,
            darkMode = darkMode,
            zoomPercent = zoomPercent,
            onStatusChanged = onStatusChanged
        )
    }

    // Apply theme and zoom updates cleanly
    LaunchedEffect(webView, darkMode, zoomPercent) {
        sessionPool.applyDynamicSettings(webView, darkMode, zoomPercent)
    }

    // Periodic lightweight DOM probe while this account WebView is visible
    LaunchedEffect(webView, account.id) {
        while (true) {
            sessionPool.probeWhatsAppState(webView, onStatusChanged)
            delay(2500L)
        }
    }

    // Trigger reload if user tapped refresh
    LaunchedEffect(reloadToken) {
        if (reloadToken > 0) {
            sessionPool.reload(account.id)
        }
    }

    // Open direct chat URL inside this exact account's isolated session
    LaunchedEffect(pendingDirectUrl) {
        if (!pendingDirectUrl.isNullOrBlank()) {
            sessionPool.loadDirectChat(account.id, pendingDirectUrl)
            onDirectUrlConsumed()
        }
    }

    AndroidView(
        factory = {
            FrameLayout(it).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                (webView.parent as? ViewGroup)?.removeView(webView)
                addView(
                    webView,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
            }
        },
        update = { container ->
            if (webView.parent !== container) {
                (webView.parent as? ViewGroup)?.removeView(webView)
                container.removeAllViews()
                container.addView(
                    webView,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
