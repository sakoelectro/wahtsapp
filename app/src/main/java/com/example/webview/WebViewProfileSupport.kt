package com.example.webview

import android.content.Context
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

data class WebViewDiagnostics(
    val multiProfileSupported: Boolean,
    val algorithmicDarkeningSupported: Boolean,
    val webViewPackageName: String,
    val webViewVersion: String,
    val activeProfileCount: Int
)

object WebViewProfileSupport {

    const val WHATSAPP_WEB_URL = "https://web.whatsapp.com/"

    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    fun isMultiProfileSupported(): Boolean =
        runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) }
            .getOrDefault(false)

    fun isAlgorithmicDarkeningSupported(): Boolean =
        runCatching { WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING) }
            .getOrDefault(false)

    fun diagnostics(context: Context): WebViewDiagnostics {
        val pkgInfo = runCatching { WebViewCompat.getCurrentWebViewPackage(context) }.getOrNull()
        val multi = isMultiProfileSupported()
        val count = if (multi) {
            runCatching { ProfileStore.getInstance().allProfileNames.size }.getOrDefault(0)
        } else {
            1
        }
        return WebViewDiagnostics(
            multiProfileSupported = multi,
            algorithmicDarkeningSupported = isAlgorithmicDarkeningSupported(),
            webViewPackageName = pkgInfo?.packageName ?: "WebView système",
            webViewVersion = pkgInfo?.versionName ?: "Inconnue",
            activeProfileCount = count
        )
    }

    /**
     * Must be invoked before loadUrl() on a fresh WebView instance.
     * Creates and binds an isolated cookie/localStorage/IndexedDB profile per WhatsApp account.
     */
    fun attachIsolatedProfile(webView: WebView, profileKey: String): Boolean {
        if (!isMultiProfileSupported()) return false
        return runCatching {
            val store = ProfileStore.getInstance()
            val profile = store.getOrCreateProfile(profileKey)
            profile.cookieManager.setAcceptCookie(true)
            WebViewCompat.setProfile(webView, profileKey)
            profile.cookieManager.setAcceptThirdPartyCookies(webView, true)
            true
        }.getOrDefault(false)
    }

    fun deleteProfile(profileKey: String): Boolean {
        if (!isMultiProfileSupported()) return false
        return runCatching {
            ProfileStore.getInstance().deleteProfile(profileKey)
        }.getOrDefault(false)
    }

    fun buildDirectChatUrl(countryCode: String, rawPhone: String, message: String): String {
        val digits = sanitizeInternationalDigits(countryCode, rawPhone)
        val encoded = java.net.URLEncoder.encode(message, "UTF-8")
        return if (message.isNotBlank()) {
            "https://web.whatsapp.com/send?phone=$digits&text=$encoded"
        } else {
            "https://web.whatsapp.com/send?phone=$digits"
        }
    }

    fun buildExternalWaMeUrl(countryCode: String, rawPhone: String, message: String): String {
        val digits = sanitizeInternationalDigits(countryCode, rawPhone)
        val encoded = java.net.URLEncoder.encode(message, "UTF-8")
        return if (message.isNotBlank()) {
            "https://wa.me/$digits?text=$encoded"
        } else {
            "https://wa.me/$digits"
        }
    }

    fun sanitizeInternationalDigits(countryCode: String, rawPhone: String): String {
        val cleaned = rawPhone.trim().replace(Regex("[^\\d+]"), "")
        if (cleaned.startsWith("+")) return cleaned.drop(1)
        if (cleaned.startsWith("00")) return cleaned.drop(2)
        val ccDigits = countryCode.replace(Regex("\\D"), "")
        val local = if (cleaned.startsWith("0") && cleaned.length > 6) cleaned.drop(1) else cleaned
        return ccDigits + local
    }
}
