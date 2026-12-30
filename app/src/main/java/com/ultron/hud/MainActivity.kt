package com.ultron.hud

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ultron.hud.ui.screens.UltronDashboardScreen
import com.ultron.hud.ui.theme.UltronTheme
import com.ultron.hud.viewmodel.UltronViewModel
import com.ultron.hud.widget.UltronWidgetProvider

class MainActivity : ComponentActivity() {

    private val viewModel: UltronViewModel by viewModels()

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.voice.startListening()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        handleLaunchIntent(intent)

        setContent {
            UltronTheme {
                UltronDashboardScreen(
                    viewModel = viewModel,
                    onRequestMicAndListen = { ensureMicPermissionThen { viewModel.onCoreTapped() } }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.action == UltronWidgetProvider.ACTION_START_LISTENING) {
            ensureMicPermissionThen { viewModel.voice.startListening() }
        }
    }

    private fun ensureMicPermissionThen(onGranted: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onGranted()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}
