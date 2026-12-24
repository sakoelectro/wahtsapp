package com.example.webview

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebSettingsCompat
import com.example.data.model.AccountSyncStatus
import org.json.JSONObject

class WhatsAppSessionPool {

    private val webViews = mutableMapOf<Long, WebView>()
    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
    private var onFileChooserRequested: ((Intent) -> Unit)? = null

    fun setFileChooserHandler(handler: ((Intent) -> Unit)?) {
        onFileChooserRequested = handler
    }

    fun deliverFileChooserResult(uris: Array<Uri>?) {
        fileChooserCallback?.onReceiveValue(uris)
        fileChooserCallback = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreate(
        context: Context,
        accountId: Long,
        profileKey: String,
        darkMode: Boolean,
        zoomPercent: Int,
        onStatusChanged: (AccountSyncStatus) -> Unit
    ): WebView {
        val existing = webViews[accountId]
        if (existing != null) {
            applyDynamicSettings(existing, darkMode, zoomPercent)
            return existing
        }

        val appContext = context.applicationContext
        val webView = WebView(appContext)

        // Attach isolated AndroidX WebKit profile BEFORE any navigation
        val isolated = WebViewProfileSupport.attachIsolatedProfile(webView, profileKey)
        if (!isolated) {
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(webView, true)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            @Suppress("DEPRECATION")
            databaseEnabled = true
            userAgentString = WebViewProfileSupport.DESKTOP_USER_AGENT
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            allowFileAccess = false
            allowContentAccess = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            textZoom = zoomPercent.coerceIn(60, 140)
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
        }

        if (WebViewProfileSupport.isAlgorithmicDarkeningSupported()) {
            runCatching {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, darkMode)
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url ?: return false
                val host = url.host.orEmpty().lowercase()
                return if (host.endsWith("whatsapp.com") || host.endsWith("whatsapp.net") || host.endsWith("wa.me")) {
                    false
                } else {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, url).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                    true
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                onStatusChanged(AccountSyncStatus.LOADING)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                view?.let { probeWhatsAppState(it, onStatusChanged) }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    onStatusChanged(AccountSyncStatus.ERROR)
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                fileChooserCallback?.onReceiveValue(null)
                fileChooserCallback = callback
                val handler = onFileChooserRequested
                if (handler == null) {
                    fileChooserCallback?.onReceiveValue(null)
                    fileChooserCallback = null
                    return false
                }
                val intent = runCatching {
                    fileChooserParams?.createIntent()
                }.getOrNull() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                }
                handler(intent)
                return true
            }
        }

        webViews[accountId] = webView
        onStatusChanged(AccountSyncStatus.LOADING)
        webView.loadUrl(WebViewProfileSupport.WHATSAPP_WEB_URL)
        return webView
    }

    fun applyDynamicSettings(webView: WebView, darkMode: Boolean, zoomPercent: Int) {
        webView.settings.textZoom = zoomPercent.coerceIn(60, 140)
        if (WebViewProfileSupport.isAlgorithmicDarkeningSupported()) {
            runCatching {
                WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, darkMode)
            }
        }
    }

    fun probeWhatsAppState(webView: WebView, onStatusChanged: (AccountSyncStatus) -> Unit) {
        val script = """
            (function() {
              try {
                if (document.querySelector('#pane-side') ||
                    document.querySelector('[data-testid="chat-list"]') ||
                    document.querySelector('div[aria-label*="discussions" i]') ||
                    document.querySelector('div[aria-label*="chat list" i]')) {
                  return 'CONNECTED';
                }
                var bodyText = (document.body && document.body.innerText || '').toLowerCase();
                if (document.querySelector('progress') ||
                    bodyText.indexOf('chargement de vos discussions') !== -1 ||
                    bodyText.indexOf('téléchargement des messages') !== -1 ||
                    bodyText.indexOf('loading your chats') !== -1 ||
                    bodyText.indexOf('organizing messages') !== -1) {
                  return 'SYNCING';
                }
                if (document.querySelector('[data-ref]') ||
                    document.querySelector('canvas[aria-label*="QR" i]') ||
                    document.querySelector('canvas[aria-label*="code" i]') ||
                    bodyText.indexOf('appareils connectés') !== -1 ||
                    bodyText.indexOf('linked devices') !== -1 ||
                    bodyText.indexOf('numéro de téléphone') !== -1 ||
                    bodyText.indexOf('link with phone number') !== -1) {
                  return 'AWAITING_QR';
                }
                return 'LOADING';
              } catch (e) {
                return 'LOADING';
              }
            })();
        """.trimIndent()

        runCatching {
            webView.evaluateJavascript(script) { raw ->
                val clean = raw?.trim('"', ' ', '\n', '\r') ?: "LOADING"
                val status = when (clean) {
                    "CONNECTED" -> AccountSyncStatus.CONNECTED
                    "SYNCING" -> AccountSyncStatus.SYNCING
                    "AWAITING_QR" -> AccountSyncStatus.AWAITING_QR
                    else -> AccountSyncStatus.LOADING
                }
                onStatusChanged(status)
            }
        }
    }

    fun reload(accountId: Long) {
        webViews[accountId]?.reload()
    }

    fun loadDirectChat(accountId: Long, url: String) {
        webViews[accountId]?.loadUrl(url)
    }

    fun insertTextIntoActiveChat(
        context: Context,
        accountId: Long,
        text: String,
        onResult: (insertedDirectly: Boolean) -> Unit
    ) {
        val webView = webViews[accountId]
        if (webView == null) {
            copyToClipboard(context, text)
            onResult(false)
            return
        }
        val quoted = JSONObject.quote(text)
        val js = """
            (function() {
              try {
                var box = document.querySelector('footer div[contenteditable="true"]')
                  || document.querySelector('div[contenteditable="true"][data-tab="10"]')
                  || document.querySelector('div[role="textbox"][contenteditable="true"]');
                if (!box) return false;
                box.focus();
                var ok = document.execCommand('insertText', false, $quoted);
                if (!ok) {
                  box.innerText = (box.innerText || '') + $quoted;
                  box.dispatchEvent(new InputEvent('input', { bubbles: true, data: $quoted }));
                }
                return true;
              } catch (e) {
                return false;
              }
            })();
        """.trimIndent()

        webView.evaluateJavascript(js) { raw ->
            val ok = raw?.trim() == "true"
            if (!ok) {
                copyToClipboard(context, text)
            }
            onResult(ok)
        }
    }

    fun clearSessionAndDestroy(accountId: Long, profileKey: String) {
        webViews.remove(accountId)?.let { wv ->
            (wv.parent as? android.view.ViewGroup)?.removeView(wv)
            runCatching {
                wv.stopLoading()
                wv.loadUrl("about:blank")
                wv.destroy()
            }
        }
        WebViewProfileSupport.deleteProfile(profileKey)
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("MultiLink", text))
    }
}
