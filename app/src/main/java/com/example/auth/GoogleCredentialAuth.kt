package com.example.auth

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import java.security.MessageDigest
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "GoogleCredentialAuth"

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
    trySend(firebaseAuth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

@SuppressLint("DiscouragedApi")
private fun resolveDefaultWebClientId(context: Context): String? {
  return try {
    val resId = context.resources.getIdentifier(
      "default_web_client_id",
      "string",
      context.packageName
    )
    if (resId == 0) null else context.getString(resId).takeIf { it.isNotBlank() }
  } catch (_: Exception) {
    null
  }
}

@Suppress("DEPRECATION")
internal fun readAppSigningSha1(context: Context): String? {
  return runCatching {
    val pm = context.packageManager
    val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val pkg = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
      pkg.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
    } else {
      val pkg = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
      pkg.signatures?.firstOrNull()?.toByteArray()
    } ?: return null
    val digest = MessageDigest.getInstance("SHA-1").digest(sigBytes)
    digest.joinToString(":") { b -> String.format(Locale.US, "%02X", b) }
  }.getOrNull()
}

internal fun isUserInitiatedCancellation(message: String?): Boolean {
  val msg = message?.trim()?.lowercase(Locale.US).orEmpty()
  if (msg.isEmpty()) return false
  val looksLikeError = msg.contains("developer") ||
    msg.contains("28444") ||
    msg.contains("10:") ||
    msg.contains("16:") ||
    msg.contains("sha-1") ||
    msg.contains("sha1") ||
    msg.contains("reauth") ||
    msg.contains("blocked") ||
    msg.contains("mismatch") ||
    msg.contains("network") ||
    msg.contains("oauth") ||
    msg.contains("failed") ||
    msg.contains("error")
  if (looksLikeError) return false
  return msg.contains("cancelled by the user") ||
    msg.contains("canceled by the user") ||
    msg.contains("user cancel") ||
    msg.contains("activity is cancelled")
}

internal fun formatGoogleSignInError(
  rawMessage: String?,
  errorType: String? = null,
  apkSha1: String? = null
): String {
  val raw = rawMessage?.trim().orEmpty()
  val combined = listOfNotNull(errorType, raw.ifBlank { null }).joinToString(" — ")
  val shaHint = if (!apkSha1.isNullOrBlank()) "\nAPK SHA-1: $apkSha1" else ""
  return when {
    raw.contains("28444", ignoreCase = true) ||
      raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
      raw.contains("Developer console", ignoreCase = true) ||
      raw.contains("SHA-1", ignoreCase = true) ||
      raw.contains("10:", ignoreCase = true) ||
      raw.contains("reauth", ignoreCase = true) ->
      "Google Sign-In configuration mismatch (OAuth/SHA-1). Make sure this APK is signed with the SHA-1 registered in Firebase Console.$shaHint"
    raw.contains("16:", ignoreCase = true) ||
      raw.contains("temporarily blocked", ignoreCase = true) ->
      "Google Play Services temporarily blocked sign-in (error 16). Check your SHA-1 / OAuth config and wait a moment before retrying.$shaHint"
    raw.contains("network", ignoreCase = true) ||
      raw.contains("7:", ignoreCase = true) ->
      "Network error while contacting Google Sign-In. Check your internet connection and try again."
    combined.isNotBlank() ->
      "Google Sign-In failed: $combined$shaHint"
    else ->
      "Google Sign-In failed or was interrupted. Please verify internet and Firebase SHA-1 setup.$shaHint"
  }
}

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope
) {
  if (runCatching { Firebase.auth.currentUser }.getOrNull() != null) {
    onAuthSuccess()
    return
  }
  val activity = context.findActivity() ?: run {
    onUnauthenticated()
    return
  }
  val clientId = resolveDefaultWebClientId(context) ?: run {
    onUnauthenticated()
    return
  }

  val googleIdOption = GetGoogleIdOption.Builder()
    .setFilterByAuthorizedAccounts(true)
    .setServerClientId(clientId)
    .setAutoSelectEnabled(true)
    .build()
  val request = GetCredentialRequest.Builder()
    .addCredentialOption(googleIdOption)
    .build()

  scope.launch {
    try {
      val response = kotlinx.coroutines.withTimeoutOrNull(2_000L) {
        credentialManager.getCredential(activity, request)
      }
      val credential = response?.credential
      if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: NoCredentialException) {
      onUnauthenticated()
    } catch (e: Throwable) {
      Log.w(TAG, "Auto sign-in skipped: ${e.message}")
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {}
) {
  val activity = context.findActivity() ?: run {
    onAuthError("Unable to launch Google Sign-In without an Activity context.")
    return
  }
  val clientId = resolveDefaultWebClientId(context) ?: run {
    onAuthError(
      "Google Sign-In configuration missing: add google-services.json with Google Sign-In enabled and SHA-1 registered."
    )
    return
  }

  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val primaryRequest = GetCredentialRequest.Builder()
    .addCredentialOption(signInOption)
    .build()

  scope.launch {
    val apkSha1 = readAppSigningSha1(context)
    try {
      val credential = try {
        credentialManager.getCredential(activity, primaryRequest).credential
      } catch (primaryErr: GetCredentialCancellationException) {
        if (isUserInitiatedCancellation(primaryErr.message)) {
          Log.i(TAG, "Google Sign-In cancelled by user: ${primaryErr.message}")
          onAuthCancelled()
          return@launch
        }
        Log.w(TAG, "GetSignInWithGoogleOption failed/cancelled without user dismiss: ${primaryErr.message}", primaryErr)
        // Fallback once to GetGoogleIdOption (fixes Android 11 / Play Services loop on some OEM builds)
        val fallbackOption = GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(false)
          .setServerClientId(clientId)
          .setAutoSelectEnabled(false)
          .build()
        val fallbackRequest = GetCredentialRequest.Builder()
          .addCredentialOption(fallbackOption)
          .build()
        try {
          credentialManager.getCredential(activity, fallbackRequest).credential
        } catch (fallbackErr: GetCredentialCancellationException) {
          if (isUserInitiatedCancellation(fallbackErr.message)) {
            onAuthCancelled()
            return@launch
          }
          val msg = primaryErr.message?.takeIf { it.isNotBlank() } ?: fallbackErr.message
          onAuthError(formatGoogleSignInError(msg, primaryErr.type, apkSha1))
          return@launch
        }
      }

      if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onAuthError("Unexpected credential type returned from Google Sign-In (${credential.type}).")
      }
    } catch (e: GetCredentialCancellationException) {
      if (isUserInitiatedCancellation(e.message)) {
        onAuthCancelled()
      } else {
        onAuthError(formatGoogleSignInError(e.message, e.type, apkSha1))
      }
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google account available for Credential Manager", e)
      onAuthError("No Google account found on this device. Add a Google account in Settings and try again.")
    } catch (e: FirebaseAuthException) {
      Log.e(TAG, "FirebaseAuthException during Google Sign-In: ${e.errorCode}", e)
      onAuthError("Firebase login failed (${e.errorCode}): ${e.localizedMessage ?: "Check Firebase Authentication settings."}")
    } catch (e: GetCredentialException) {
      Log.e(TAG, "GetCredentialException: ${e.type} / ${e.errorMessage}", e)
      onAuthError(formatGoogleSignInError(e.errorMessage?.toString() ?: e.message, e.type, apkSha1))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Throwable) {
      Log.e(TAG, "Google Sign-In failed", e)
      onAuthError(formatGoogleSignInError(e.localizedMessage ?: e.message, e::class.java.simpleName, apkSha1))
    }
  }
}

fun signOutFromFirebaseAndCredentials(
  credentialManager: CredentialManager?,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {}
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager?.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Failed to clear credential state: ${e.message}")
      } finally {
        runCatching { Firebase.auth.signOut() }
        onSignOutComplete()
      }
    }
  }
}
