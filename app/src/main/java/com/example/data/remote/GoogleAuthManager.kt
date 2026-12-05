package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.example.R
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

sealed class AuthFlowOutcome {
    data class Authorized(val accessToken: String, val email: String?) : AuthFlowOutcome()
    data class NeedsResolution(val intentSenderRequest: IntentSenderRequest, val email: String?) : AuthFlowOutcome()
    data class Error(val message: String) : AuthFlowOutcome()
}

class GoogleAuthManager(private val context: Context) {

    companion object {
        val WORKSPACE_SCOPES = listOf(
            Scope("https://www.googleapis.com/auth/spreadsheets"),
            Scope("https://www.googleapis.com/auth/drive.file"),
            Scope("https://www.googleapis.com/auth/drive.metadata.readonly")
        )
    }

    private var cachedAccessToken: String? = null
    private var cachedEmail: String? = null

    fun currentAccessToken(): String? = cachedAccessToken
    fun currentEmail(): String? = cachedEmail

    suspend fun signInAndAuthorize(activity: Activity): AuthFlowOutcome {
        val clientId = context.getString(R.string.google_oauth_client_id)
        var email: String? = cachedEmail

        // Step 1: Try Credential Manager Sign-In with Google to identify account cleanly
        if (email.isNullOrBlank()) {
            try {
                val credentialManager = CredentialManager.create(activity)
                val option = GetSignInWithGoogleOption.Builder(clientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build()
                val result = credentialManager.getCredential(activity, request)
                val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                email = googleCred.id
                cachedEmail = email
            } catch (_: Exception) {
                // Proceed directly to AuthorizationClient if Credential Manager was cancelled or unavailable
            }
        }

        // Step 2: Request Google Sheets & Drive OAuth access token via AuthorizationClient
        return authorizeWorkspaceScopes(activity, email)
    }

    suspend fun authorizeWorkspaceScopes(activity: Activity, emailHint: String? = cachedEmail): AuthFlowOutcome =
        suspendCancellableCoroutine { cont ->
            val authRequest = AuthorizationRequest.builder()
                .setRequestedScopes(WORKSPACE_SCOPES)
                .build()

            Identity.getAuthorizationClient(activity)
                .authorize(authRequest)
                .addOnSuccessListener { result: AuthorizationResult ->
                    if (result.hasResolution()) {
                        val pendingIntent = result.pendingIntent
                        if (pendingIntent != null) {
                            cont.resume(
                                AuthFlowOutcome.NeedsResolution(
                                    IntentSenderRequest.Builder(pendingIntent.intentSender).build(),
                                    emailHint
                                )
                            )
                        } else {
                            cont.resume(AuthFlowOutcome.Error("Izin OAuth membutuhkan konfirmasi, namun intent tidak tersedia."))
                        }
                    } else {
                        val token = result.accessToken
                        if (!token.isNullOrBlank()) {
                            cachedAccessToken = token
                            cont.resume(AuthFlowOutcome.Authorized(token, emailHint))
                        } else {
                            cont.resume(AuthFlowOutcome.Error("Token akses Google tidak diterima."))
                        }
                    }
                }
                .addOnFailureListener { e ->
                    cont.resume(
                        AuthFlowOutcome.Error(
                            e.localizedMessage ?: "Gagal mengotorisasi Google Sheets & Drive. Pastikan akun Google aktif di perangkat."
                        )
                    )
                }
        }

    fun handleAuthorizationIntentResult(data: Intent?): AuthFlowOutcome {
        return try {
            val result = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                cachedAccessToken = token
                AuthFlowOutcome.Authorized(token, cachedEmail)
            } else {
                AuthFlowOutcome.Error("Otorisasi dibatalkan atau token kosong.")
            }
        } catch (e: Exception) {
            AuthFlowOutcome.Error(e.localizedMessage ?: "Gagal memproses hasil otorisasi Google.")
        }
    }

    suspend fun signOut() {
        cachedAccessToken = null
        cachedEmail = null
        withContext(Dispatchers.IO) {
            runCatching {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }
}
