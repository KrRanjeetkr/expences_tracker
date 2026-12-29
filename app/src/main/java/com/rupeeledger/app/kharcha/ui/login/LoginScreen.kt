package com.rupeeledger.app.kharcha.ui.login

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rupeeledger.app.R
import com.rupeeledger.app.kharcha.backup.GoogleAuth
import com.rupeeledger.app.kharcha.ui.KharchaMainViewModel.SignInUi
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * "Continue with Google" also asks for the private Drive folder used for backups. Signing in is
 * optional: "Skip for now" ([onSkip]) lets the user run the app locally; they can sign in later
 * from Profile to turn on Google Drive backup.
 */
@Composable
fun LoginScreen(
    signIn: SignInUi,
    onStarted: () -> Unit,
    onAuthorized: (String?) -> Unit,
    onFailed: (Throwable) -> Unit,
    onCancelled: () -> Unit,
    onRestore: () -> Unit,
    onSkipRestore: () -> Unit,
    onSkip: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        // Google can also come back "cancelled" with an error inside (wrong SHA-1, not a test
        // user, …): read the intent either way, and only treat it as a plain cancel if it's empty.
        val parsed = runCatching { GoogleAuth.resultFromIntent(context, res.data) }
        android.util.Log.w("KharchaAuth", "Google result code=${res.resultCode} ok=${parsed.isSuccess}", parsed.exceptionOrNull())
        when {
            parsed.isSuccess && res.resultCode == Activity.RESULT_OK -> onAuthorized(parsed.getOrNull()?.accessToken)
            parsed.isFailure && res.data != null -> onFailed(parsed.exceptionOrNull()!!)
            else -> onCancelled()
        }
    }
    val working = signIn is SignInUi.Working

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KharchaColors.Primary)
    ) {
        // Brand half
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.splash_icon),
                contentDescription = null,
                modifier = Modifier.size(84.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text("Kharcha", fontFamily = DisplayFont, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = KharchaColors.Surface)
            Spacer(Modifier.height(6.dp))
            Text(
                "Every rupee you spend, noted on your phone.",
                fontSize = 17.sp,
                color = KharchaColors.OnDarkMuted
            )
        }

        // Sign-in sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(KharchaColors.Surface, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 20.dp)
        ) {
            Text("Sign in to start", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = KharchaColors.Ink)
            Spacer(Modifier.height(16.dp))
            PromiseRow(Icons.Rounded.PhoneAndroid, "Saved on this phone first, works offline")
            Spacer(Modifier.height(10.dp))
            PromiseRow(Icons.Rounded.CloudDone, "Backed up to your Google Drive, in a private folder only Kharcha can open")
            Spacer(Modifier.height(24.dp))

            OutlinedButton(
                onClick = {
                    onStarted()
                    scope.launch {
                        runCatching { GoogleAuth.authorize(context, null) }
                            .onSuccess { r ->
                                val pending = r.pendingIntent
                                if (r.hasResolution() && pending != null) {
                                    launcher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                                } else {
                                    onAuthorized(r.accessToken)
                                }
                            }
                            .onFailure(onFailed)
                    }
                },
                enabled = !working,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, KharchaColors.Border),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = KharchaColors.Surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                if (working) {
                    CircularProgressIndicator(color = KharchaColors.Primary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Signing in…", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = KharchaColors.Ink)
                } else {
                    Image(painterResource(R.drawable.ic_google_g), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Continue with Google", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = KharchaColors.Ink)
                }
            }

            if (signIn is SignInUi.Failed) {
                Spacer(Modifier.height(12.dp))
                Text(signIn.message, fontSize = 14.sp, color = KharchaColors.DangerText)
            }

            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onSkip,
                enabled = !working,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    "Skip for now",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KharchaColors.Primary
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                "Kharcha only sees your name and email, and its own backup file. It can't open anything else in your Drive.",
                fontSize = 12.sp,
                color = KharchaColors.TextMuted
            )
        }
    }

    if (signIn is SignInUi.OfferRestore) {
        val whenText = if (signIn.backedUpAt > 0) {
            DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a")
                .format(Instant.ofEpochMilli(signIn.backedUpAt).atZone(ZoneId.systemDefault()))
        } else "earlier"
        AlertDialog(
            onDismissRequest = {},
            containerColor = KharchaColors.Surface,
            title = { Text("Found your backup", fontWeight = FontWeight.Bold, color = KharchaColors.Ink) },
            text = {
                Text(
                    "${signIn.profile.email} has a Kharcha backup from $whenText. Bring your entries, " +
                        "budgets and recurring payments back to this phone?",
                    color = KharchaColors.TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = onRestore) { Text("Restore", color = KharchaColors.Primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = onSkipRestore) { Text("Start fresh", color = KharchaColors.Ink) }
            }
        )
    }
}

@Composable
private fun PromiseRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(KharchaColors.Bg, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = KharchaColors.Primary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = 14.sp, color = KharchaColors.Ink)
    }
}
