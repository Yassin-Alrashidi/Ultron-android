package com.ultron.hud.ui.gl

import android.annotation.SuppressLint
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.ultron.hud.data.CoreState
import com.ultron.hud.data.UltronMode
import kotlin.math.abs

@SuppressLint("ClickableViewAccessibility")
@Composable
fun UltronHoloView(
    mode: UltronMode,
    coreState: CoreState,
    amplitude: Float,
    powerSaveMode: Boolean,
    shockwaveTrigger: Int,
    onTapCore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember { UltronHoloRenderer() }
    val glView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            preserveEGLContextOnPause = true
        }
    }

    // Push live state into renderer
    renderer.mode = mode
    renderer.coreState = coreState
    renderer.audioAmplitude = amplitude
    renderer.powerSaveMode = powerSaveMode

    remember(shockwaveTrigger) {
        if (shockwaveTrigger > 0) renderer.triggerShockwave()
        shockwaveTrigger
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        modifier = modifier,
        factory = {
            var lastX = 0f
            var lastY = 0f
            var downX = 0f
            var downY = 0f
            var moved = false

            glView.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.x
                        downY = event.y
                        lastX = event.x
                        lastY = event.y
                        moved = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.x - lastX
                        val dy = event.y - lastY
                        lastX = event.x
                        lastY = event.y
                        if (abs(event.x - downX) > 14f || abs(event.y - downY) > 14f) {
                            moved = true
                        }
                        renderer.addOrbitDelta(dx, dy)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) {
                            renderer.triggerShockwave()
                            onTapCore()
                        }
                        true
                    }
                    else -> false
                }
            }
            glView
        }
    )
}
