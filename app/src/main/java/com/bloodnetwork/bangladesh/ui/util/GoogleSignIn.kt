package com.bloodnetwork.bangladesh.ui.util

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.bloodnetwork.bangladesh.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** Outcome of the system "Sign in with Google" sheet. */
sealed interface GoogleSignInResult {
    data class Token(val idToken: String) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Failed(val message: String) : GoogleSignInResult
}

object GoogleSignIn {
    /** The Google button is only shown once a Web client ID has been configured. */
    fun webClientId(context: Context): String = context.getString(R.string.google_web_client_id).trim()

    fun isAvailable(context: Context): Boolean = webClientId(context).isNotEmpty()

    /**
     * Shows Google's account picker and returns an ID token for the backend to verify.
     * [activityContext] must be an Activity context (Credential Manager shows UI over it).
     */
    suspend fun requestIdToken(activityContext: Context, bangla: Boolean): GoogleSignInResult {
        val clientId = webClientId(activityContext)
        if (clientId.isEmpty()) return GoogleSignInResult.Failed(
            if (bangla) "গুগল সাইন-ইন এখনো চালু হয়নি।" else "Google sign-in isn't set up yet.",
        )
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(clientId).build())
            .build()
        return try {
            val credential = CredentialManager.create(activityContext).getCredential(activityContext, request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleSignInResult.Token(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                GoogleSignInResult.Failed(if (bangla) "গুগল সাইন-ইন ব্যর্থ হয়েছে।" else "Google sign-in failed.")
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (_: NoCredentialException) {
            GoogleSignInResult.Failed(
                if (bangla) "এই ফোনে কোনো গুগল অ্যাকাউন্ট পাওয়া যায়নি। সেটিংসে একটি অ্যাকাউন্ট যোগ করুন।"
                else "No Google account found on this phone. Add one in Settings and try again.",
            )
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Failed(
                (if (bangla) "গুগল সাইন-ইন ব্যর্থ হয়েছে। " else "Google sign-in failed. ") + (e.message ?: ""),
            )
        }
    }
}
