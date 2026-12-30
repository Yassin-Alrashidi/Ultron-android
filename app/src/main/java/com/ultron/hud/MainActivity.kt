package com.ultron.hud

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ultron.hud.ui.screens.UltronDashboardScreen
import com.ultron.hud.ui.theme.UltronTheme
import com.ultron.hud.viewmodel.UltronViewModel
import com.ultron.hud.widget.UltronWidgetProvider
import java.io.ByteArrayOutputStream
import kotlin.math.max

class MainActivity : ComponentActivity() {

    private val viewModel: UltronViewModel by viewModels()

    private val micPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.voice.startListening()
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraCaptureLauncher.launch(null)
    }

    private val cameraCaptureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            viewModel.attachImage(compressBitmapToJpeg(bitmap))
        }
    }

    private val galleryPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            readAndCompressUri(uri)?.let { bytes ->
                viewModel.attachImage(bytes)
            }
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
                    onRequestMicAndListen = { ensureMicPermissionThen { viewModel.onCoreTapped() } },
                    onOpenCamera = { ensureCameraAndCapture() },
                    onOpenGallery = {
                        galleryPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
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
        if (granted) onGranted() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun ensureCameraAndCapture() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraCaptureLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun readAndCompressUri(uri: Uri): ByteArray? = runCatching {
        contentResolver.openInputStream(uri)?.use { stream ->
            val bitmap = BitmapFactory.decodeStream(stream) ?: return@use null
            compressBitmapToJpeg(bitmap)
        }
    }.getOrNull()

    private fun compressBitmapToJpeg(source: Bitmap, maxDim: Int = 1024, quality: Int = 80): ByteArray {
        val scale = max(source.width, source.height).toFloat() / maxDim.toFloat()
        val resized = if (scale > 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width / scale).toInt().coerceAtLeast(1),
                (source.height / scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }
        return ByteArrayOutputStream().use { out ->
            resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            out.toByteArray()
        }
    }
}
