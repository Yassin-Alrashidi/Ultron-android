package com.ultron.hud.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.hud.data.BrainStatusResponse
import com.ultron.hud.data.ChatMessage
import com.ultron.hud.data.PrayerResponse
import com.ultron.hud.data.UltronMode
import com.ultron.hud.data.UltronSettings
import com.ultron.hud.data.WeatherState
import com.ultron.hud.ui.theme.UltronColors
import com.ultron.hud.viewmodel.UltronViewModel
import kotlinx.coroutines.launch

@Composable
fun UltronDashboardScreen(
    viewModel: UltronViewModel,
    onRequestMicAndListen: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenGallery: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val pingMs by viewModel.pingMs.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val draft by viewModel.draftInput.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val toast by viewModel.toastMessage.collectAsState()
    val isListening by viewModel.voice.isListening.collectAsState()
    val isSpeaking by viewModel.voice.isSpeaking.collectAsState()
    val partialText by viewModel.voice.partialText.collectAsState()
    val attachedImage by viewModel.attachedImage.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    val clockText by viewModel.clockText.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val prayerTimes by viewModel.prayerTimes.collectAsState()
    val brainStatus by viewModel.brainStatus.collectAsState()
    val isSyncing by viewModel.isSyncingBrain.collectAsState()
    val memoryFacts by viewModel.memoryFacts.collectAsState()
    val radioPlaying by viewModel.radio.isPlaying.collectAsState()
    val radioBuffering by viewModel.radio.isBuffering.collectAsState()
    val pomodoroSec by viewModel.pomodoroSeconds.collectAsState()
    val pomodoroRunning by viewModel.pomodoroRunning.collectAsState()

    val accent = UltronColors.accentFor(settings.mode)
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showSettings by remember { mutableStateOf(false) }
    var confirmClearChat by remember { mutableStateOf(false) }
    var confirmClearMemory by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(310.dp),
                drawerContainerColor = UltronColors.Surface,
                drawerContentColor = UltronColors.TextPrimary
            ) {
                ToolsDrawerContent(
                    settings = settings,
                    accent = accent,
                    brainStatus = brainStatus,
                    isSyncing = isSyncing,
                    memoryFacts = memoryFacts,
                    weather = weather,
                    prayerTimes = prayerTimes,
                    radioPlaying = radioPlaying,
                    radioBuffering = radioBuffering,
                    pomodoroSec = pomodoroSec,
                    pomodoroRunning = pomodoroRunning,
                    onClose = { scope.launch { drawerState.close() } },
                    onSwitchMode = { viewModel.switchMode(it) },
                    onRefreshBrain = { viewModel.refreshBrainStatus(live = true) },
                    onSyncBrain = { viewModel.syncBrain() },
                    onAddFact = { viewModel.addMemoryFact(it) },
                    onRequestClearMemory = { confirmClearMemory = true },
                    onRefreshWeather = { viewModel.refreshWeather() },
                    onRefreshPrayer = { viewModel.refreshPrayerTimes() },
                    onToggleRadio = { viewModel.radio.toggle() },
                    onTogglePomodoro = { viewModel.togglePomodoro() },
                    onResetPomodoro = { viewModel.resetPomodoro(25) },
                    onOpenSettings = {
                        scope.launch { drawerState.close() }
                        showSettings = true
                    }
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(UltronColors.Bg)
                .statusBarsPadding()
                .imePadding()
        ) {
            // Minimal Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UltronColors.Bg)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Tools", tint = UltronColors.TextPrimary)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ULTRON",
                            color = UltronColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        settings.mode == UltronMode.SLEEP -> UltronColors.SleepAccent
                                        isOnline -> UltronColors.Online
                                        else -> UltronColors.Danger
                                    }
                                )
                        )
                    }
                    Text(
                        text = when {
                            settings.mode == UltronMode.SLEEP -> "Sleep · Offline"
                            isOnline -> "${settings.mode.label} · ${pingMs ?: "--"} ms"
                            else -> "Offline · Check connection"
                        },
                        color = UltronColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                if (messages.isNotEmpty()) {
                    IconButton(onClick = { confirmClearChat = true }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear chat",
                            tint = UltronColors.TextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                IconButton(onClick = { showSettings = true }) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = UltronColors.TextSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            HorizontalDivider(color = UltronColors.Border, thickness = 1.dp)

            // Main Chat Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty()) {
                    EmptyWelcomeView(
                        accent = accent,
                        clockText = clockText,
                        weather = weather,
                        batteryPct = telemetry.batteryPct,
                        onQuickPrompt = { viewModel.sendMessage(it) },
                        onOpenCamera = onOpenCamera
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            MinimalMessageBubble(msg = msg, accent = accent)
                        }
                        if (isBusy) {
                            item {
                                Text(
                                    text = "Thinking…",
                                    color = UltronColors.TextSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Subtle Toast Banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = toast != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp, start = 20.dp, end = 20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(UltronColors.SurfaceElevated)
                            .border(1.dp, UltronColors.BorderStrong, RoundedCornerShape(20.dp))
                            .clickable { viewModel.dismissToast() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(toast.orEmpty(), color = UltronColors.TextPrimary, fontSize = 12.sp)
                    }
                }
            }

            // Bottom Composer (Clean Apple / ChatGPT-grade bar with Camera, Gallery, Mic, Send)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(UltronColors.Bg)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Live Voice Partial Text or Stop Speaking Chip
                if (isListening || isSpeaking || partialText.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when {
                                partialText.isNotBlank() -> partialText
                                isListening -> "Listening…"
                                else -> "Speaking…"
                            },
                            color = accent,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { viewModel.stopAllVoice() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Stop", color = UltronColors.Danger, fontSize = 12.sp)
                        }
                    }
                }

                // Attached Image Preview Chip
                AnimatedVisibility(visible = attachedImage != null) {
                    attachedImage?.let { bytes ->
                        val bmp = remember(bytes) {
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        }
                        Row(
                            modifier = Modifier
                                .padding(bottom = 8.dp, start = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(UltronColors.SurfaceElevated)
                                .border(1.dp, UltronColors.BorderStrong, RoundedCornerShape(12.dp))
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Attached photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Photo ready to send",
                                color = UltronColors.TextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = { viewModel.clearAttachedImage() },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove photo", tint = UltronColors.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Rounded Pill Input Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(UltronColors.Surface)
                        .border(1.dp, UltronColors.Border, RoundedCornerShape(26.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onOpenCamera, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = "Take Photo",
                            tint = UltronColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onOpenGallery, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = "Pick Photo",
                            tint = UltronColors.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    androidx.compose.foundation.text.BasicTextField(
                        value = draft,
                        onValueChange = { viewModel.updateDraft(it) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = UltronColors.TextPrimary,
                            fontSize = 15.sp
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { viewModel.sendCurrentDraft() }),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (draft.isEmpty()) {
                                    Text(
                                        text = if (attachedImage != null) "Ask about this photo…" else "Message ULTRON",
                                        color = UltronColors.TextMuted,
                                        fontSize = 15.sp
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    val canSend = draft.isNotBlank() || attachedImage != null
                    if (canSend && !isBusy) {
                        IconButton(
                            onClick = { viewModel.sendCurrentDraft() },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent)
                        ) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "Send",
                                tint = UltronColors.Bg,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onRequestMicAndListen,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isListening) accent else UltronColors.SurfaceElevated)
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = "Voice",
                                tint = if (isListening) UltronColors.Bg else UltronColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettings) {
        MinimalSettingsDialog(
            current = settings,
            accent = accent,
            onDismiss = { showSettings = false },
            onSave = {
                viewModel.saveSettings(it)
                showSettings = false
            }
        )
    }

    if (confirmClearChat) {
        ConfirmDialog(
            title = "Clear conversation?",
            message = "This removes all messages from the current chat view.",
            accent = UltronColors.Danger,
            onConfirm = {
                viewModel.clearConversationConfirmed()
                confirmClearChat = false
            },
            onDismiss = { confirmClearChat = false }
        )
    }

    if (confirmClearMemory) {
        ConfirmDialog(
            title = "Clear saved memory?",
            message = "This permanently deletes all saved facts from your Worker KV memory.",
            accent = UltronColors.Danger,
            onConfirm = {
                viewModel.clearAllMemoryConfirmed()
                confirmClearMemory = false
            },
            onDismiss = { confirmClearMemory = false }
        )
    }
}

@Composable
private fun EmptyWelcomeView(
    accent: Color,
    clockText: String,
    weather: WeatherState,
    batteryPct: Int,
    onQuickPrompt: (String) -> Unit,
    onOpenCamera: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "ULTRON",
            color = UltronColors.TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        val sub = buildString {
            append(clockText)
            weather.tempC?.let { append(" · ${it.toInt()}°C ${weather.city}") }
            append(" · $batteryPct%")
        }
        Text(sub, color = UltronColors.TextSecondary, fontSize = 13.sp)

        Spacer(modifier = Modifier.height(28.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SuggestionPill("Snap a photo", accent, Icons.Rounded.CameraAlt, onOpenCamera)
            SuggestionPill("Who am I?", accent, null) { onQuickPrompt("Who am I?") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SuggestionPill("Status summary", accent, null) { onQuickPrompt("Give me a quick status summary.") }
            SuggestionPill("Weather now", accent, null) { onQuickPrompt("What is the weather right now?") }
        }
    }
}

@Composable
private fun SuggestionPill(
    label: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(UltronColors.Surface)
            .border(1.dp, UltronColors.Border, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(label, color = UltronColors.TextPrimary, fontSize = 13.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MinimalMessageBubble(msg: ChatMessage, accent: Color) {
    val isRtl = remember(msg.text) { msg.text.any { it in '\u0600'..'\u06FF' } }
    val alignment = if (msg.isUser) Alignment.End else Alignment.Start

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    when {
                        msg.isError -> UltronColors.Danger.copy(alpha = 0.14f)
                        msg.isUser -> UltronColors.SurfaceElevated
                        else -> Color.Transparent
                    }
                )
                .padding(horizontal = if (msg.isUser || msg.isError) 14.dp else 4.dp, vertical = if (msg.isUser || msg.isError) 10.dp else 4.dp)
        ) {
            if (msg.imageBytes != null) {
                val bmp = remember(msg.imageBytes) {
                    BitmapFactory.decodeByteArray(msg.imageBytes, 0, msg.imageBytes.size)?.asImageBitmap()
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Sent photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            Text(
                text = msg.text,
                color = if (msg.isError) UltronColors.Danger else UltronColors.TextPrimary,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                style = TextStyle(
                    textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr,
                    textAlign = if (isRtl) TextAlign.End else TextAlign.Start
                )
            )

            if (!msg.isUser && msg.totalMs > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${msg.provider} · ${msg.totalMs} ms",
                    color = UltronColors.TextMuted,
                    fontSize = 11.sp
                )
            }

            if (msg.brainHits.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    msg.brainHits.forEach { hit ->
                        Text(
                            text = hit.substringAfterLast('/'),
                            color = accent,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(UltronColors.Surface)
                                .border(1.dp, UltronColors.Border, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsDrawerContent(
    settings: UltronSettings,
    accent: Color,
    brainStatus: BrainStatusResponse?,
    isSyncing: Boolean,
    memoryFacts: List<String>,
    weather: WeatherState,
    prayerTimes: PrayerResponse?,
    radioPlaying: Boolean,
    radioBuffering: Boolean,
    pomodoroSec: Int,
    pomodoroRunning: Boolean,
    onClose: () -> Unit,
    onSwitchMode: (UltronMode) -> Unit,
    onRefreshBrain: () -> Unit,
    onSyncBrain: () -> Unit,
    onAddFact: (String) -> Unit,
    onRequestClearMemory: () -> Unit,
    onRefreshWeather: () -> Unit,
    onRefreshPrayer: () -> Unit,
    onToggleRadio: () -> Unit,
    onTogglePomodoro: () -> Unit,
    onResetPomodoro: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var newFact by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("ULTRON Tools", color = UltronColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = UltronColors.TextSecondary)
            }
        }

        // Mode Picker
        ToolCard("Mode") {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UltronMode.entries.forEach { m ->
                    val active = settings.mode == m
                    val c = UltronColors.accentFor(m)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) c.copy(alpha = 0.2f) else UltronColors.Bg)
                            .border(1.dp, if (active) c else UltronColors.Border, RoundedCornerShape(8.dp))
                            .clickable { onSwitchMode(m) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(m.label, color = if (active) c else UltronColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Second Brain
        ToolCard("Second Brain") {
            Text(
                text = if (brainStatus != null) "${brainStatus.totalIndexed} indexed · ${brainStatus.skippedCount} skipped"
                else "Add your API key in Settings to sync.",
                color = UltronColors.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onSyncBrain,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = accent.copy(alpha = 0.18f), contentColor = accent),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSyncing) "Syncing…" else "Sync Vault", fontSize = 12.sp)
                }
                IconButton(onClick = onRefreshBrain) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = UltronColors.TextSecondary)
                }
            }
        }

        // Focus Timer
        ToolCard("Focus Timer") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    String.format("%02d:%02d", pomodoroSec / 60, pomodoroSec % 60),
                    color = UltronColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row {
                    IconButton(onClick = onTogglePomodoro) {
                        Icon(if (pomodoroRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Start/Pause", tint = accent)
                    }
                    IconButton(onClick = onResetPomodoro) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Reset", tint = UltronColors.TextSecondary)
                    }
                }
            }
        }

        // Weather & Prayer
        ToolCard("Weather") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        when {
                            weather.isLoading -> "Loading…"
                            weather.error != null -> weather.error
                            weather.tempC != null -> "${weather.city}: ${weather.tempC}°C · ${weather.humidity ?: "--"}%"
                            else -> "Unavailable"
                        },
                        color = UltronColors.TextPrimary,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onRefreshWeather, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = UltronColors.TextSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        ToolCard("Prayer Times · ${settings.city}") {
            if (prayerTimes == null || prayerTimes.timings.isEmpty()) {
                TextButton(onClick = onRefreshPrayer) { Text("Load prayer times", color = accent, fontSize = 12.sp) }
            } else {
                listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { key ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(key, color = UltronColors.TextSecondary, fontSize = 12.sp)
                        Text(prayerTimes.timings[key] ?: "--", color = UltronColors.TextPrimary, fontSize = 12.sp)
                    }
                }
            }
        }

        // Quran Radio
        ToolCard("Quran Radio") {
            Button(
                onClick = onToggleRadio,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (radioPlaying) UltronColors.Danger.copy(alpha = 0.2f) else UltronColors.SurfaceElevated,
                    contentColor = if (radioPlaying) UltronColors.Danger else UltronColors.TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Radio, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (radioBuffering) "Connecting…" else if (radioPlaying) "Stop stream" else "Play live stream", fontSize = 12.sp)
            }
        }

        // Memory
        ToolCard("Memory (${memoryFacts.size})") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = newFact,
                    onValueChange = { newFact = it },
                    placeholder = { Text("Add a fact…", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronColors.TextPrimary,
                        unfocusedTextColor = UltronColors.TextPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = UltronColors.Border
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (newFact.isNotBlank()) { onAddFact(newFact); newFact = "" }
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add", tint = accent)
                }
            }
            if (memoryFacts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                memoryFacts.take(5).forEach { f ->
                    Text("• $f", color = UltronColors.TextSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = onRequestClearMemory) {
                    Text("Clear all memory", color = UltronColors.Danger, fontSize = 11.sp)
                }
            }
        }

        Button(
            onClick = onOpenSettings,
            colors = ButtonDefaults.buttonColors(containerColor = UltronColors.SurfaceElevated, contentColor = UltronColors.TextPrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Settings", fontSize = 13.sp)
        }
    }
}

@Composable
private fun ToolCard(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            title.uppercase(),
            color = UltronColors.TextMuted,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        content()
        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = UltronColors.Border, thickness = 1.dp)
    }
}

@Composable
private fun MinimalSettingsDialog(
    current: UltronSettings,
    accent: Color,
    onDismiss: () -> Unit,
    onSave: (UltronSettings) -> Unit
) {
    var baseUrl by remember { mutableStateOf(current.baseUrl) }
    var apiKey by remember { mutableStateOf(current.apiKey) }
    var city by remember { mutableStateOf(current.city) }
    var ttsEnabled by remember { mutableStateOf(current.ttsEnabled) }
    var sfxEnabled by remember { mutableStateOf(current.sfxEnabled) }
    var voiceSpeed by remember { mutableStateOf(current.voiceSpeed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UltronColors.Surface,
        title = { Text("Settings", color = UltronColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Worker URL") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronColors.TextPrimary,
                        unfocusedTextColor = UltronColors.TextPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = UltronColors.Border
                    )
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("x-ultron-key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronColors.TextPrimary,
                        unfocusedTextColor = UltronColors.TextPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = UltronColors.Border
                    )
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronColors.TextPrimary,
                        unfocusedTextColor = UltronColors.TextPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = UltronColors.Border
                    )
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Voice replies (TTS)", color = UltronColors.TextPrimary, fontSize = 13.sp)
                    Switch(checked = ttsEnabled, onCheckedChange = { ttsEnabled = it }, colors = SwitchDefaults.colors(checkedThumbColor = accent))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Subtle sound cues", color = UltronColors.TextPrimary, fontSize = 13.sp)
                    Switch(checked = sfxEnabled, onCheckedChange = { sfxEnabled = it }, colors = SwitchDefaults.colors(checkedThumbColor = accent))
                }
                Text("Voice speed: ${String.format("%.1fx", voiceSpeed)}", color = UltronColors.TextSecondary, fontSize = 12.sp)
                Slider(
                    value = voiceSpeed,
                    onValueChange = { voiceSpeed = it },
                    valueRange = 0.7f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        current.copy(
                            baseUrl = baseUrl,
                            apiKey = apiKey,
                            city = city,
                            ttsEnabled = ttsEnabled,
                            sfxEnabled = sfxEnabled,
                            voiceSpeed = voiceSpeed
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = UltronColors.Bg)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = UltronColors.TextSecondary) }
        }
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    accent: Color,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = UltronColors.Surface,
        title = { Text(title, color = UltronColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
        text = { Text(message, color = UltronColors.TextSecondary, fontSize = 13.sp) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = UltronColors.TextSecondary) }
        }
    )
}
