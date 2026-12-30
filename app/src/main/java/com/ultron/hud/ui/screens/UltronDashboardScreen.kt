package com.ultron.hud.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultron.hud.data.ChatMessage
import com.ultron.hud.data.CoreState
import com.ultron.hud.data.UltronMode
import com.ultron.hud.data.UltronSettings
import com.ultron.hud.ui.components.AudioVisualizerBar
import com.ultron.hud.ui.components.CinematicBootOverlay
import com.ultron.hud.ui.components.ScanlineOverlay
import com.ultron.hud.ui.components.StarkPanel
import com.ultron.hud.ui.gl.UltronHoloView
import com.ultron.hud.ui.theme.UltronColors
import com.ultron.hud.viewmodel.UltronViewModel
import kotlinx.coroutines.launch

@Composable
fun UltronDashboardScreen(
    viewModel: UltronViewModel,
    onRequestMicAndListen: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val bootComplete by viewModel.bootComplete.collectAsState()
    val bootStatus by viewModel.bootStatus.collectAsState()
    val bootProgress by viewModel.bootProgress.collectAsState()
    val isOnline by viewModel.isOnline.collectAsState()
    val pingMs by viewModel.pingMs.collectAsState()
    val workerVersion by viewModel.workerVersion.collectAsState()
    val coreState by viewModel.coreState.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val draft by viewModel.draftInput.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val toast by viewModel.toastMessage.collectAsState()
    val shockwave by viewModel.shockwaveTrigger.collectAsState()
    val amplitude by viewModel.voice.amplitude.collectAsState()
    val isListening by viewModel.voice.isListening.collectAsState()
    val isSpeaking by viewModel.voice.isSpeaking.collectAsState()
    val partialText by viewModel.voice.partialText.collectAsState()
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

    val primary = UltronColors.primaryFor(settings.mode)
    val accent = UltronColors.accentFor(settings.mode)

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showConfirmClearChat by remember { mutableStateOf(false) }
    var showConfirmClearMemory by remember { mutableStateOf(false) }
    var chatExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
            chatExpanded = true
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(320.dp),
                drawerContainerColor = Color(0xF5040B14),
                drawerContentColor = UltronColors.TextPrimary
            ) {
                ControlDeckContent(
                    settings = settings,
                    primary = primary,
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
                    onRequestClearMemory = { showConfirmClearMemory = true },
                    onRefreshWeather = { viewModel.refreshWeather() },
                    onRefreshPrayer = { viewModel.refreshPrayerTimes() },
                    onToggleRadio = { viewModel.radio.toggle() },
                    onTogglePomodoro = { viewModel.togglePomodoro() },
                    onResetPomodoro = { viewModel.resetPomodoro(25) },
                    onOpenSettings = {
                        scope.launch { drawerState.close() }
                        showSettingsDialog = true
                    }
                )
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(UltronColors.Void)
                .statusBarsPadding()
                .imePadding()
        ) {
            // 1. Real OpenGL ES 3.0 3D Holographic Core (Full Background Stage)
            UltronHoloView(
                mode = settings.mode,
                coreState = coreState,
                amplitude = amplitude,
                powerSaveMode = settings.powerSaveMode,
                shockwaveTrigger = shockwave,
                onTapCore = onRequestMicAndListen,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(if (chatExpanded) 0.46f else 0.72f)
                    .align(Alignment.TopCenter)
            )

            // 2. Subtle HUD scanlines
            ScanlineOverlay()

            // 3. Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { scope.launch { drawerState.open() } },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Open Control Deck", tint = primary)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ULTRON",
                            color = UltronColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = 3.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        settings.mode == UltronMode.SLEEP -> UltronColors.SleepPrimary
                                        isOnline -> UltronColors.Online
                                        else -> UltronColors.Offline
                                    }
                                )
                        )
                    }
                    val statusLabel = when {
                        settings.mode == UltronMode.SLEEP -> "SLEEP // OFFLINE"
                        isOnline -> "ONLINE // ${pingMs ?: "--"}ms // $workerVersion"
                        else -> "OFFLINE // CHECK NETWORK"
                    }
                    Text(
                        text = statusLabel,
                        color = UltronColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp
                    )
                }

                // Mode badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(primary.copy(alpha = 0.14f))
                        .border(1.dp, primary.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        .clickable {
                            val next = when (settings.mode) {
                                UltronMode.ULTRON -> UltronMode.JARVIS
                                UltronMode.JARVIS -> UltronMode.SLEEP
                                UltronMode.SLEEP -> UltronMode.ULTRON
                            }
                            viewModel.switchMode(next)
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = settings.mode.label,
                        color = primary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                IconButton(
                    onClick = { showSettingsDialog = true },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = UltronColors.TextSecondary)
                }
            }

            // 4. Floating Telemetry Row beneath header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 66.dp, start = 16.dp, end = 16.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = clockText,
                    color = primary.copy(alpha = 0.9f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    weather.tempC?.let { t ->
                        Text(
                            text = "${t.toInt()}°C ${weather.city}",
                            color = UltronColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }
                    Text(
                        text = "RAM ${telemetry.ramUsedPct}%",
                        color = UltronColors.TextSecondary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = "Battery",
                            tint = if (telemetry.batteryPct < 20) UltronColors.Offline else primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${telemetry.batteryPct}%",
                            color = UltronColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // 5. Core State Pill & 3-Layer Audio Visualizer + Bottom Neural Link Sheet
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                UltronColors.Void.copy(alpha = 0.88f),
                                UltronColors.Void
                            )
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                // Live State + Partial Transcript
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STATE // ${coreState.label}",
                        color = if (coreState == CoreState.THINKING) accent else primary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    if (messages.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (chatExpanded) "COLLAPSE" else "EXPAND",
                                color = UltronColors.TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .clickable { chatExpanded = !chatExpanded }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                            IconButton(
                                onClick = { showConfirmClearChat = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear chat",
                                    tint = UltronColors.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (partialText.isNotBlank()) {
                    Text(
                        text = "\"$partialText\"",
                        color = primary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }

                AudioVisualizerBar(
                    amplitude = amplitude,
                    active = isListening || isSpeaking || isBusy,
                    primary = primary,
                    accent = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                )

                // Neural Link Message Feed
                if (messages.isNotEmpty()) {
                    StarkPanel(
                        accent = primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (chatExpanded) 290.dp else 110.dp)
                            .padding(vertical = 4.dp)
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                MessageBubble(msg = msg, primary = primary, accent = accent)
                            }
                        }
                    }
                }

                // Quick Command Row (below core, above input)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickChip("STATUS", primary, Modifier.weight(1f)) {
                        viewModel.sendMessage("Give me a concise status summary.")
                    }
                    QuickChip("WEATHER", primary, Modifier.weight(1f)) {
                        viewModel.refreshWeather()
                        viewModel.sendMessage("What is the current weather in ${settings.city}?")
                    }
                    QuickChip("PRAYER", primary, Modifier.weight(1f)) {
                        viewModel.refreshPrayerTimes()
                        scope.launch { drawerState.open() }
                    }
                    if (isSpeaking || isListening) {
                        QuickChip("STOP", UltronColors.UltronAccent, Modifier.weight(1f)) {
                            viewModel.stopAllVoice()
                        }
                    }
                }

                // Input Dock
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onRequestMicAndListen,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isListening) accent.copy(alpha = 0.28f) else primary.copy(alpha = 0.14f))
                            .border(1.dp, if (isListening) accent else primary.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                            contentDescription = "Voice Input",
                            tint = if (isListening) accent else primary
                        )
                    }

                    OutlinedTextField(
                        value = draft,
                        onValueChange = { viewModel.updateDraft(it) },
                        placeholder = {
                            Text(
                                "Transmit command to ULTRON...",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = UltronColors.TextSecondary
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { viewModel.sendCurrentDraft() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = UltronColors.TextPrimary,
                            unfocusedTextColor = UltronColors.TextPrimary,
                            focusedBorderColor = primary,
                            unfocusedBorderColor = primary.copy(alpha = 0.35f),
                            focusedContainerColor = Color(0xCC06111D),
                            unfocusedContainerColor = Color(0xCC06111D),
                            cursorColor = primary
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { viewModel.sendCurrentDraft() },
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(primary.copy(alpha = if (isBusy) 0.08f else 0.22f))
                            .border(1.dp, primary.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Send",
                            tint = primary
                        )
                    }
                }
            }

            // Toast notification pill
            AnimatedVisibility(
                visible = toast != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 94.dp, start = 20.dp, end = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xEE081726))
                        .border(1.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                        .clickable { viewModel.dismissToast() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = toast.orEmpty(),
                        color = UltronColors.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }

            // Cinematic Boot Overlay
            AnimatedVisibility(
                visible = !bootComplete,
                exit = fadeOut()
            ) {
                CinematicBootOverlay(
                    statusText = bootStatus,
                    accent = primary,
                    progress = bootProgress
                )
            }
        }
    }

    if (showSettingsDialog) {
        SettingsDialog(
            current = settings,
            primary = primary,
            onDismiss = { showSettingsDialog = false },
            onSave = {
                viewModel.saveSettings(it)
                showSettingsDialog = false
            }
        )
    }

    if (showConfirmClearChat) {
        ConfirmDialog(
            title = "Clear Conversation?",
            message = "This removes all chat messages from the current screen.",
            accent = accent,
            onConfirm = {
                viewModel.clearConversationConfirmed()
                showConfirmClearChat = false
            },
            onDismiss = { showConfirmClearChat = false }
        )
    }

    if (showConfirmClearMemory) {
        ConfirmDialog(
            title = "Wipe KV Memory?",
            message = "This permanently deletes all saved facts from ULTRON's Cloudflare KV memory.",
            accent = UltronColors.UltronAccent,
            onConfirm = {
                viewModel.clearAllMemoryConfirmed()
                showConfirmClearMemory = false
            },
            onDismiss = { showConfirmClearMemory = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageBubble(msg: ChatMessage, primary: Color, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                when {
                    msg.isError -> UltronColors.UltronAccent.copy(alpha = 0.14f)
                    msg.isUser -> primary.copy(alpha = 0.12f)
                    else -> Color(0x99030A12)
                },
                RoundedCornerShape(4.dp)
            )
            .border(
                1.dp,
                when {
                    msg.isError -> UltronColors.UltronAccent.copy(alpha = 0.6f)
                    msg.isUser -> primary.copy(alpha = 0.45f)
                    else -> accent.copy(alpha = 0.35f)
                },
                RoundedCornerShape(4.dp)
            )
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (msg.isUser) "OPERATOR" else "ULTRON",
                color = if (msg.isUser) primary else accent,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            val meta = if (!msg.isUser && msg.totalMs > 0) "${msg.provider} // ${msg.totalMs}ms" else msg.timestamp
            Text(
                text = meta,
                color = UltronColors.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = msg.text,
            color = UltronColors.TextPrimary,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
        // Permanent Second Brain source chips attached directly to the reply
        if (msg.brainHits.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                msg.brainHits.forEach { src ->
                    Box(
                        modifier = Modifier
                            .background(primary.copy(alpha = 0.10f), RoundedCornerShape(3.dp))
                            .border(0.8.dp, primary.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = src.substringAfterLast('/'),
                            color = primary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickChip(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun ControlDeckContent(
    settings: UltronSettings,
    primary: Color,
    accent: Color,
    brainStatus: com.ultron.hud.data.BrainStatusResponse?,
    isSyncing: Boolean,
    memoryFacts: List<String>,
    weather: com.ultron.hud.data.WeatherState,
    prayerTimes: com.ultron.hud.data.PrayerResponse?,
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "CONTROL DECK",
                color = primary,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 2.sp
            )
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = UltronColors.TextSecondary)
            }
        }

        // Mode Switcher
        DeckSection("AI MODE", primary) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UltronMode.entries.forEach { m ->
                    val active = settings.mode == m
                    val c = UltronColors.primaryFor(m)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (active) c.copy(alpha = 0.25f) else Color.Transparent)
                            .border(1.dp, c.copy(alpha = if (active) 0.9f else 0.35f), RoundedCornerShape(4.dp))
                            .clickable { onSwitchMode(m) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = m.label,
                            color = if (active) c else UltronColors.TextSecondary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Second Brain
        DeckSection("SECOND BRAIN", primary) {
            Text(
                text = if (brainStatus != null) {
                    "Indexed: ${brainStatus.totalIndexed}  |  Skipped: ${brainStatus.skippedCount}"
                } else {
                    "Set API key to inspect Second Brain index."
                },
                color = UltronColors.TextSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onSyncBrain,
                    enabled = !isSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = primary.copy(alpha = 0.2f), contentColor = primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isSyncing) "SYNCING..." else "SYNC", fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
                IconButton(onClick = onRefreshBrain) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = primary)
                }
            }
        }

        // Desk Tools: Pomodoro
        val mins = pomodoroSec / 60
        val secs = pomodoroSec % 60
        DeckSection("FOCUS TIMER", accent) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format("%02d:%02d", mins, secs),
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp
                )
                Row {
                    IconButton(onClick = onTogglePomodoro) {
                        Icon(
                            if (pomodoroRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Start or Pause",
                            tint = accent
                        )
                    }
                    IconButton(onClick = onResetPomodoro) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Reset", tint = UltronColors.TextSecondary)
                    }
                }
            }
        }

        // Weather
        DeckSection("WEATHER", primary) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val text = when {
                        weather.isLoading -> "Loading..."
                        weather.error != null -> weather.error
                        weather.tempC != null -> "${weather.city}: ${weather.tempC}°C (${weather.humidity ?: "--"}%)"
                        else -> "No data"
                    }
                    Text(text, color = UltronColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                IconButton(onClick = onRefreshWeather, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Weather", tint = primary, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Prayer Times
        DeckSection("PRAYER TIMES (${settings.city.uppercase()})", primary) {
            if (prayerTimes == null || prayerTimes.timings.isEmpty()) {
                TextButton(onClick = onRefreshPrayer) {
                    Text("LOAD PRAYER TIMES", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = primary)
                }
            } else {
                listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { key ->
                    val valStr = prayerTimes.timings[key] ?: "--"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(key, color = UltronColors.TextSecondary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                        Text(valStr, color = UltronColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                }
            }
        }

        // Quran Radio
        DeckSection("QURAN RADIO", primary) {
            Button(
                onClick = onToggleRadio,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (radioPlaying) accent.copy(alpha = 0.25f) else primary.copy(alpha = 0.18f),
                    contentColor = if (radioPlaying) accent else primary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Radio, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    when {
                        radioBuffering -> "BUFFERING..."
                        radioPlaying -> "STOP STREAM"
                        else -> "PLAY LIVE STREAM"
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
        }

        // Memory Manager
        DeckSection("KV MEMORY (${memoryFacts.size})", primary) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = newFact,
                    onValueChange = { newFact = it },
                    placeholder = { Text("Add fact...", fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronColors.TextPrimary,
                        unfocusedTextColor = UltronColors.TextPrimary,
                        focusedBorderColor = primary,
                        unfocusedBorderColor = primary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (newFact.isNotBlank()) {
                        onAddFact(newFact)
                        newFact = ""
                    }
                }) {
                    Icon(Icons.Rounded.Memory, contentDescription = "Save Fact", tint = primary)
                }
            }
            if (memoryFacts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                memoryFacts.take(6).forEach { f ->
                    Text("• $f", color = UltronColors.TextSecondary, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = onRequestClearMemory) {
                    Text("WIPE ALL MEMORY", color = UltronColors.UltronAccent, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            }
        }

        Button(
            onClick = onOpenSettings,
            colors = ButtonDefaults.buttonColors(containerColor = primary.copy(alpha = 0.16f), contentColor = primary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("OPEN SETTINGS", fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
    }
}

@Composable
private fun DeckSection(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    StarkPanel(accent = accent, bracketLength = 10.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                color = accent,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.4.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SettingsDialog(
    current: UltronSettings,
    primary: Color,
    onDismiss: () -> Unit,
    onSave: (UltronSettings) -> Unit
) {
    var baseUrl by remember { mutableStateOf(current.baseUrl) }
    var apiKey by remember { mutableStateOf(current.apiKey) }
    var city by remember { mutableStateOf(current.city) }
    var ttsEnabled by remember { mutableStateOf(current.ttsEnabled) }
    var sfxEnabled by remember { mutableStateOf(current.sfxEnabled) }
    var powerSave by remember { mutableStateOf(current.powerSaveMode) }
    var voiceSpeed by remember { mutableStateOf(current.voiceSpeed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF06111D),
        title = {
            Text("SYSTEM CONFIGURATION", color = primary, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = { Text("Worker Base URL", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronColors.TextPrimary,
                        unfocusedTextColor = UltronColors.TextPrimary,
                        focusedBorderColor = primary
                    )
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("x-ultron-key", fontSize = 11.sp) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronColors.TextPrimary,
                        unfocusedTextColor = UltronColors.TextPrimary,
                        focusedBorderColor = primary
                    )
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City (Weather & Prayer)", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = UltronColors.TextPrimary,
                        unfocusedTextColor = UltronColors.TextPrimary,
                        focusedBorderColor = primary
                    )
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Voice Reply (TTS)", color = UltronColors.TextPrimary, fontSize = 12.sp)
                    Switch(checked = ttsEnabled, onCheckedChange = { ttsEnabled = it }, colors = SwitchDefaults.colors(checkedThumbColor = primary))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("HUD Sound Effects", color = UltronColors.TextPrimary, fontSize = 12.sp)
                    Switch(checked = sfxEnabled, onCheckedChange = { sfxEnabled = it }, colors = SwitchDefaults.colors(checkedThumbColor = primary))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Power Save (15fps)", color = UltronColors.TextPrimary, fontSize = 12.sp)
                    Switch(checked = powerSave, onCheckedChange = { powerSave = it }, colors = SwitchDefaults.colors(checkedThumbColor = primary))
                }
                Text("Voice Speed: ${String.format("%.1fx", voiceSpeed)}", color = UltronColors.TextSecondary, fontSize = 11.sp)
                Slider(
                    value = voiceSpeed,
                    onValueChange = { voiceSpeed = it },
                    valueRange = 0.7f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = primary, activeTrackColor = primary)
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
                            powerSaveMode = powerSave,
                            voiceSpeed = voiceSpeed
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = UltronColors.Void)
            ) {
                Text("SAVE", fontFamily = FontFamily.Monospace)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = UltronColors.TextSecondary, fontFamily = FontFamily.Monospace)
            }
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
        containerColor = Color(0xFF06111D),
        title = { Text(title, color = accent, fontFamily = FontFamily.Monospace, fontSize = 14.sp) },
        text = { Text(message, color = UltronColors.TextPrimary, fontSize = 12.sp) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White)) {
                Text("CONFIRM", fontFamily = FontFamily.Monospace)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = UltronColors.TextSecondary, fontFamily = FontFamily.Monospace)
            }
        }
    )
}
