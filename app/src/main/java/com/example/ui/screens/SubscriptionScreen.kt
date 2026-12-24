package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.auth.GoogleAuthHelper
import com.example.data.subscription.SubscriptionPlan
import com.example.data.subscription.SubscriptionState
import com.example.data.subscription.SubscriptionStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SubscriptionScreen(
    currentUser: FirebaseUser?,
    subscription: SubscriptionState,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onSignedIn: () -> Unit,
    onSignedOut: () -> Unit,
    onRefreshStatus: () -> Unit,
    onCopyUid: (String) -> Unit,
    onAuthError: (String) -> Unit,
    isGateMode: Boolean = false
) {
    if (!isGateMode) {
        BackHandler(onBack = onBack)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var authLoading by remember { mutableStateOf(false) }

    val expiresLabel = remember(subscription.expiresAtMillis) {
        if (subscription.expiresAtMillis > 0L) {
            SimpleDateFormat("dd MMMM yyyy · HH:mm", Locale.FRENCH).format(Date(subscription.expiresAtMillis))
        } else {
            ""
        }
    }

    val openSasPayLink: () -> Unit = {
        val raw = SubscriptionPlan.PAYMENT_LINK_URL.trim()
        if (raw.startsWith("https://")) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(raw)))
            }.onFailure {
                onAuthError("Impossible d'ouvrir le lien de paiement SasPay.")
            }
        } else {
            onAuthError("Lien de paiement SasPay invalide.")
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isGateMode) 16.dp else 8.dp, vertical = 6.dp)
            ) {
                if (!isGateMode) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("MultiLink", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = if (isGateMode) "Abonnement mensuel requis · SasPay"
                        else "Gestion de votre abonnement SasPay",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (currentUser != null) {
                    IconButton(
                        onClick = {
                            GoogleAuthHelper.signOut(credentialManager, scope, onSignedOut)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Se déconnecter")
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                ) {
                    // Hero Plan Banner
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF0A4735), Color(0xFF0A6C4F), Color(0xFF14B881))
                                    )
                                )
                                .padding(22.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.18f))
                                    ) {
                                        Icon(
                                            Icons.Rounded.WorkspacePremium,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (subscription.active) "ABONNEMENT ACTIF" else "ACCÈS PAYANT · SANS OFFRE GRATUITE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = Color(0xFF9DF7D6),
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "${SubscriptionPlan.PRICE_LABEL} / ${SubscriptionPlan.DURATION_DAYS} jours",
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }

                                if (subscription.active) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White.copy(alpha = 0.16f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = "Valable encore ${subscription.daysRemaining} jour(s) · Expire le $expiresLabel",
                                                style = MaterialTheme.typography.bodySmall.copy(color = Color.White)
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Payez simplement via le lien sécurisé SasPay. Votre accès est activé pour 30 jours et se verrouille automatiquement à expiration.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.9f))
                                    )
                                }
                            }
                        }
                    }

                    // Included Perks
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text("Inclus dans l'abonnement", style = MaterialTheme.typography.titleMedium)
                                ProPerkRow("Comptes WhatsApp liés illimités (Perso, Pro, Boutique…)")
                                ProPerkRow("Modèles & réponses rapides à variables illimités")
                                ProPerkRow("Rappels d'envoi programmés par notification")
                                ProPerkRow("Notes CRM de suivi contacts & export JSON")
                                ProPerkRow("Même compte Google valable sur Android et PWA Web")
                            }
                        }
                    }

                    // Step 1: Google Sign-In
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text("1. Compte abonné (Google)", style = MaterialTheme.typography.titleMedium)
                                if (currentUser == null) {
                                    Text(
                                        text = "Connectez votre compte Google pour associer votre abonnement de 30 jours à votre identité.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            authLoading = true
                                            GoogleAuthHelper.onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onAuthSuccess = {
                                                    authLoading = false
                                                    onSignedIn()
                                                },
                                                onAuthError = { msg ->
                                                    authLoading = false
                                                    onAuthError(msg)
                                                },
                                                onAuthCancelled = { authLoading = false }
                                            )
                                        },
                                        enabled = !authLoading,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("subscription_google_signin_button")
                                    ) {
                                        if (authLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Continuer avec Google")
                                        }
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusGreen)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = currentUser.displayName ?: "Utilisateur Google",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = currentUser.email ?: currentUser.uid,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "ID à communiquer après paiement :",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = currentUser.uid,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = { onCopyUid(currentUser.uid) },
                                                modifier = Modifier.testTag("copy_uid_button")
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copier mon identifiant")
                                            }
                                        }
                                    }
                                    if (!subscription.active) {
                                        Text(
                                            text = if (subscription.status == SubscriptionStatus.EXPIRED) {
                                                "Votre abonnement de 30 jours a expiré. Payez ci-dessous pour réactiver votre accès."
                                            } else {
                                                "Aucun abonnement actif sur ce compte. Réglez ci-dessous pour débloquer MultiLink."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusAmber
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Step 2: Direct SasPay Payment Link
                    if (currentUser != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Text(
                                        text = if (subscription.active) "2. Prolonger (+${SubscriptionPlan.DURATION_DAYS} jours)"
                                        else "2. Régler l'abonnement via SasPay",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Appuyez sur le bouton ci-dessous pour régler ${SubscriptionPlan.PRICE_LABEL} sur la page officielle SasPay. Dès réception du paiement, votre accès est activé/prolongé pour 30 jours.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = openSasPayLink,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("saspay_pay_link_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Payer ${SubscriptionPlan.PRICE_LABEL} (SasPay)")
                                    }
                                    OutlinedButton(
                                        onClick = onRefreshStatus,
                                        enabled = !isRefreshing,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("refresh_subscription_button")
                                    ) {
                                        if (isRefreshing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Vérification…")
                                        } else {
                                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Actualiser mon accès")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Security note
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Aucune clé API ni serveur externe requis. Les droits d'accès sont protégés en lecture seule dans Firebase Firestore et expirent automatiquement après 30 jours.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProPerkRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(StatusGreen.copy(alpha = 0.16f))
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(15.dp))
        }
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}
