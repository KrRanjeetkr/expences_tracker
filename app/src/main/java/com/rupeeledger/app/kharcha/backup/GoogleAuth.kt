package com.rupeeledger.app.kharcha.backup

import android.accounts.Account
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Google sign-in and the Drive permission in one step (Google's Authorization API): the user picks
 * an account and allows "see your email" and "store Kharcha's own data in your Drive". The Drive
 * scope is drive.appdata — a hidden folder only this app can read; it can't see any other file.
 */
object GoogleAuth {

    const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
    private val SCOPES = listOf(
        Scope("https://www.googleapis.com/auth/userinfo.email"),
        Scope("https://www.googleapis.com/auth/userinfo.profile"),
        Scope(SCOPE_DRIVE_APPDATA)
    )

    data class Profile(val email: String, val name: String)

    private fun request(email: String?): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(SCOPES)
            .apply { if (!email.isNullOrBlank()) setAccount(Account(email, "com.google")) }
            .build()

    /**
     * Asks Google for access. If the user still has to choose an account or agree, the result
     * [AuthorizationResult.hasResolution] and its pendingIntent must be launched from the UI.
     * Pass [email] to stay on the signed-in account (background backups).
     */
    suspend fun authorize(context: Context, email: String?): AuthorizationResult =
        Identity.getAuthorizationClient(context).authorize(request(email)).await()

    fun resultFromIntent(context: Context, data: Intent?): AuthorizationResult =
        Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data)

    /** Who signed in, from Google's userinfo endpoint. */
    suspend fun fetchProfile(accessToken: String): Profile = withContext(Dispatchers.IO) {
        val conn = URL("https://www.googleapis.com/oauth2/v3/userinfo").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("Authorization", "Bearer $accessToken")
            if (conn.responseCode !in 200..299) throw IOException("Google profile request failed (${conn.responseCode})")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val email = json.optString("email")
            if (email.isBlank()) throw IOException("Google didn't share the account's email")
            Profile(email = email, name = json.optString("name").ifBlank { email.substringBefore("@") })
        } finally {
            conn.disconnect()
        }
    }

    /** A sentence for the login page / Profile, never a raw stack trace. */
    fun describe(error: Throwable): String = when {
        error is ApiException && error.statusCode == CommonStatusCodes.DEVELOPER_ERROR ->
            "Google sign-in isn't set up for this app yet (code 10). The app's package and " +
                "SHA-1 must be added in Google Cloud Console."
        error is ApiException && error.statusCode == CommonStatusCodes.NETWORK_ERROR ->
            "No internet connection. Connect and try again."
        error is ApiException && error.statusCode == CommonStatusCodes.CANCELED ->
            "Sign-in was cancelled."
        error is ApiException -> "Google sign-in failed (code ${error.statusCode}). Try again."
        error is IOException -> "Couldn't reach Google. Check your internet and try again."
        else -> "Something went wrong signing in. Try again."
    }
}
