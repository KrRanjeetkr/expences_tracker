package com.rupeeledger.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rupeeledger.app.kharcha.ui.KharchaAppHost
import com.rupeeledger.app.kharcha.ui.KharchaMainViewModel
import com.rupeeledger.app.kharcha.ui.components.BiometricLockHelper
import com.rupeeledger.app.kharcha.ui.components.KharchaPrimaryButton
import com.rupeeledger.app.ui.theme.DisplayFont
import com.rupeeledger.app.ui.theme.KharchaColors
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: KharchaMainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash stays up until saved data (settings, sign-in state) has loaded, so the app never
        // flashes the login page or an empty Home before deciding where to go.
        installSplashScreen().setKeepOnScreenCondition { !viewModel.state.value.isReady }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleSharedText(intent)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            // Held by the ViewModel (in memory): kept across rotation, lost on process death, and
            // reset after a minute in the background, so App lock can't be skipped via recents.
            var unlocked by viewModel::appUnlocked
            // If the session started without App lock, the user is already "in": turning the lock on
            // from Profile must not immediately lock them out — it takes effect on the next launch.
            LaunchedEffect(state.isReady, state.settings.appLock) {
                if (state.isReady && !state.settings.appLock) unlocked = true
            }
            // Signed out: the login page comes first; App lock only guards a signed-in app.
            val needsLock = state.isReady && state.settings.appLock && !unlocked &&
                (state.settings.googleEmail.isNotBlank() || state.settings.skippedSignIn) &&
                BiometricLockHelper.canAuthenticate(this)

            LaunchedEffect(needsLock) {
                if (needsLock) {
                    BiometricLockHelper.prompt(
                        activity = this@MainActivity,
                        onSuccess = { unlocked = true },
                        onError = {}
                    )
                }
            }

            if (needsLock) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(KharchaColors.Primary)
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Kharcha is locked",
                        fontFamily = DisplayFont,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = KharchaColors.Surface
                    )
                    Spacer(Modifier.height(20.dp))
                    KharchaPrimaryButton(
                        text = "Unlock",
                        containerColor = KharchaColors.Accent,
                        contentColor = KharchaColors.Ink,
                        modifier = Modifier.width(180.dp),
                        onClick = {
                            BiometricLockHelper.prompt(
                                activity = this@MainActivity,
                                onSuccess = { unlocked = true },
                                onError = {}
                            )
                        }
                    )
                }
            } else {
                KharchaAppHost(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onActivityStarted()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onActivityStopped()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSharedText(intent)
    }

    private fun handleSharedText(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.importSmsText(sharedText, senderHint = "SHARED_SMS")
            }
            intent.removeExtra(Intent.EXTRA_TEXT)
        }
    }
}
