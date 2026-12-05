package com.example.data

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Failure(val message: String) : GoogleSignInOutcome
}

object GoogleAuthHelper {

    private const val TAG = "GoogleAuthHelper"

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        val auth = Firebase.auth
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * Silent auto sign-in for returning users. Does NOT show an error banner if no authorized account exists.
     */
    suspend fun attemptAutoSignIn(activity: Activity): FirebaseUser? {
        val existing = Firebase.auth.currentUser
        if (existing != null) return existing
        return try {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .setServerClientId(activity.getString(R.string.default_web_client_id))
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(activity, request)
            signInFirebaseWithCredential(result.credential)
        } catch (_: NoCredentialException) {
            null
        } catch (_: GetCredentialCancellationException) {
            null
        } catch (e: Exception) {
            Log.d(TAG, "Auto sign-in skipped: ${e.message}")
            null
        }
    }

    /**
     * Explicit interactive Google Sign-In triggered when the user clicks "ورود با گوگل".
     * Uses GetSignInWithGoogleOption first, with automatic fallback to GetGoogleIdOption
     * for devices whose Play Services Credential Manager rejects the button flow.
     */
    suspend fun signInWithGoogle(activity: Activity): GoogleSignInOutcome {
        val webClientId = activity.getString(R.string.default_web_client_id)
        val credentialManager = CredentialManager.create(activity)

        return try {
            val credential = try {
                val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                credentialManager.getCredential(activity, request).credential
            } catch (cancel: GetCredentialCancellationException) {
                throw cancel
            } catch (primaryErr: GetCredentialException) {
                Log.w(TAG, "Primary SignInWithGoogle failed (${primaryErr.type}): ${primaryErr.errorMessage}")
                // Fallback to One-Tap / Google ID picker for OEM Play Services compatibility
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .setServerClientId(webClientId)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                try {
                    credentialManager.getCredential(activity, fallbackRequest).credential
                } catch (_: Exception) {
                    throw primaryErr
                }
            }

            val user = signInFirebaseWithCredential(credential)
            if (user != null) {
                GoogleSignInOutcome.Success(user)
            } else {
                GoogleSignInOutcome.Failure("ورود با حساب گوگل کامل نشد. دوباره تلاش کن.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            GoogleSignInOutcome.Cancelled
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credential available: ${e.message}", e)
            GoogleSignInOutcome.Failure("حساب گوگل فعالی روی دستگاه پیدا نشد. لطفاً ابتدا حساب گوگل را در تنظیمات گوشی اضافه کن.")
        } catch (e: FirebaseNetworkException) {
            Log.e("Auth", "Firebase Auth network failure: ${e.message}", e)
            GoogleSignInOutcome.Failure("اتصال به سرور گوگل/فایربیس برقرار نشد. اینترنت یا فیلترشکن خود را بررسی کن و دوباره تلاش کن.")
        } catch (e: Exception) {
            Log.e("Auth", "Google sign-in failed: ${e.message}", e)
            val rawMsg = (e as? GetCredentialException)?.errorMessage?.toString()
                ?: e.localizedMessage
                ?: e.message
                ?: ""
            val lower = rawMsg.lowercase()
            val isNetwork = lower.contains("network") || lower.contains("timeout") || lower.contains("unreachable")
            val apkSha1 = getInstalledApkSha1(activity)

            val friendly = when {
                isNetwork ->
                    "اتصال به سرور ورود گوگل برقرار نشد. اینترنت یا فیلترشکن را بررسی کن و دوباره تلاش کن."
                else -> buildString {
                    append("ورود با گوگل ناموفق بود")
                    if (rawMsg.isNotBlank()) {
                        append(" (${rawMsg.take(120)})")
                    }
                    if (!apkSha1.isNullOrBlank()) {
                        append("\nSHA-1 فعلی این APK:\n$apkSha1")
                    }
                }
            }
            GoogleSignInOutcome.Failure(friendly)
        }
    }

    private suspend fun signInFirebaseWithCredential(credential: androidx.credentials.Credential): FirebaseUser? {
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            val authResult = Firebase.auth
                .signInWithCredential(GoogleAuthProvider.getCredential(googleIdToken, null))
                .await()
            return authResult.user
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun getInstalledApkSha1(context: Context): String? = runCatching {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return@runCatching null
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
            else signingInfo.signingCertificateHistory
        } else {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            info.signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return@runCatching null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { b -> "%02X".format(b) }
    }.getOrNull()

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed clearing credential state", e)
            }
            Firebase.auth.signOut()
        }
    }
}
