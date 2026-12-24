package com.example.data.subscription

import androidx.annotation.Keep
import com.example.BuildConfig
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

object SubscriptionPlan {
    const val PAYMENT_LINK_URL: String = BuildConfig.SASPAY_PAYMENT_LINK
    const val PRICE_AMOUNT: String = "12000.00"
    const val CURRENCY: String = "XOF"
    const val DURATION_DAYS: Int = 30
    val PRICE_LABEL: String = formatFcfaPrice(PRICE_AMOUNT, CURRENCY)
}

enum class SubscriptionStatus {
    INACTIVE,
    PENDING,
    ACTIVE,
    EXPIRED;

    companion object {
        fun fromRaw(raw: String?): SubscriptionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class SubscriptionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val status: String = "INACTIVE",
    val planId: String = "none",
    val expiresAt: Timestamp? = null,
    val lastPaymentId: String = "",
    val currency: String = "XOF",
    val network: String = "",
    val updatedAt: Timestamp? = null
)

data class SubscriptionState(
    val status: SubscriptionStatus = SubscriptionStatus.INACTIVE,
    val planId: String = "none",
    val expiresAtMillis: Long = 0L,
    val currency: String = "XOF",
    val errorMessage: String? = null
) {
    val active: Boolean
        get() = status == SubscriptionStatus.ACTIVE && expiresAtMillis > System.currentTimeMillis()

    val daysRemaining: Int
        get() {
            if (!active) return 0
            val diff = expiresAtMillis - System.currentTimeMillis()
            return maxOf(1, kotlin.math.ceil(diff / 86_400_000.0).toInt())
        }
}

fun formatFcfaPrice(amount: String, currency: String): String {
    val intPart = amount.substringBefore(".").replace(Regex("\\D"), "")
    val formattedNumber = if (intPart.isNotEmpty()) {
        intPart.reversed().chunked(3).joinToString(" ").reversed()
    } else {
        amount
    }
    val unit = if (currency.equals("XOF", ignoreCase = true) || currency.equals("XAF", ignoreCase = true)) {
        "FCFA"
    } else {
        currency
    }
    return "$formattedNumber $unit"
}
