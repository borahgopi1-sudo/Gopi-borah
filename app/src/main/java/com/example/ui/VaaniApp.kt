package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppLanguage
import com.example.model.NavDestination
import com.example.model.VoiceTarget
import com.example.ui.components.AmbientFutureBackground
import com.example.ui.screens.BridgeScreen
import com.example.ui.screens.PolishScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.TalkScreen
import com.example.viewmodel.VaaniViewModel

private data class NavItemSpec(
    val destination: NavDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavItemSpec(
        destination = NavDestination.TALK,
        labelRes = R.string.nav_talk,
        selectedIcon = Icons.Filled.Forum,
        unselectedIcon = Icons.Outlined.Forum,
        testTag = "nav_tab_talk"
    ),
    NavItemSpec(
        destination = NavDestination.POLISH,
        labelRes = R.string.nav_polish,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_polish"
    ),
    NavItemSpec(
        destination = NavDestination.BRIDGE,
        labelRes = R.string.nav_bridge,
        selectedIcon = Icons.Filled.Translate,
        unselectedIcon = Icons.Outlined.Translate,
        testTag = "nav_tab_bridge"
    ),
    NavItemSpec(
        destination = NavDestination.PRACTICE,
        labelRes = R.string.nav_practice,
        selectedIcon = Icons.Filled.RecordVoiceOver,
        unselectedIcon = Icons.Outlined.RecordVoiceOver,
        testTag = "nav_tab_practice"
    )
)

@Composable
fun VaaniApp(
    viewModel: VaaniViewModel,
    isDarkTheme: Boolean
) {
    val context = LocalContext.current
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val talkState by viewModel.talkState.collectAsStateWithLifecycle()
    val polishState by viewModel.polishState.collectAsStateWithLifecycle()
    val bridgeState by viewModel.bridgeState.collectAsStateWithLifecycle()
    val practiceState by viewModel.practiceState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val copiedToast = stringResource(R.string.action_copied)
    val micPermissionDeniedMsg = stringResource(R.string.error_mic_permission)

    var pendingVoiceTarget by remember { mutableStateOf<VoiceTarget?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingVoiceTarget
        pendingVoiceTarget = null
        if (granted && target != null) {
            viewModel.startVoiceCapture(target)
        } else if (!granted) {
            viewModel.showToastMessage(micPermissionDeniedMsg)
        }
    }

    fun requestVoiceInput(target: VoiceTarget) {
        if (voiceStatus.isListening && voiceStatus.activeTarget == target) {
            viewModel.stopVoiceCapture()
            return
        }
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            viewModel.startVoiceCapture(target)
        } else {
            pendingVoiceTarget = target
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Return to primary Talk tab on system back from secondary tabs
    BackHandler(enabled = selectedTab != NavDestination.TALK && practiceState.activeScenario == null) {
        viewModel.selectTab(NavDestination.TALK)
    }

    if (showSettings) {
        SettingsSheet(
            preferences = preferences,
            onLanguageChange = viewModel::setLanguage,
            onThemeModeChange = viewModel::setThemeMode,
            onAutoSpeakChange = viewModel::setAutoSpeak,
            onVoiceSpeedChange = viewModel::setVoiceSpeed,
            onClearSession = viewModel::clearAllSessionHistory,
            onDismiss = { viewModel.setSettingsVisible(false) }
        )
    }

    AmbientFutureBackground(isDark = isDarkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                },
                topBar = {
                    VaaniTopBar(
                        language = preferences.language,
                        autoSpeak = preferences.autoSpeak,
                        onCycleLanguage = {
                            val entries = AppLanguage.entries
                            val next = entries[(entries.indexOf(preferences.language) + 1) % entries.size]
                            viewModel.setLanguage(next)
                            viewModel.showToastMessage("Language: ${next.displayLabel}")
                        },
                        onToggleAutoSpeak = {
                            viewModel.setAutoSpeak(!preferences.autoSpeak)
                        },
                        onOpenSettings = { viewModel.setSettingsVisible(true) }
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        Column {
                            HorizontalDivider(
                                thickness = 0.75.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                navItems.forEach { item ->
                                    val selected = selectedTab == item.destination
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(item.destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(item.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.weight(0.2f))
                            navItems.forEach { item ->
                                val selected = selectedTab == item.destination
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        VerticalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Crossfade(
                            targetState = selectedTab,
                            animationSpec = tween(210),
                            label = "tab_crossfade",
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 780.dp)
                        ) { destination ->
                            when (destination) {
                                NavDestination.TALK -> TalkScreen(
                                    state = talkState,
                                    language = preferences.language,
                                    voiceStatus = voiceStatus,
                                    onInputChange = viewModel::updateTalkInput,
                                    onStyleSelect = viewModel::selectTalkStyle,
                                    onSend = { viewModel.sendTalkMessage() },
                                    onStarterClick = { starter ->
                                        viewModel.sendTalkMessage(
                                            overrideText = starter.prompt,
                                            overrideStyle = starter.style
                                        )
                                    },
                                    onMicClick = { requestVoiceInput(VoiceTarget.TALK) },
                                    onStopListening = viewModel::stopVoiceCapture,
                                    onToggleSpeak = { msg ->
                                        viewModel.toggleSpeakMessage(msg.id, msg.text)
                                    },
                                    onCopied = { viewModel.showToastMessage(copiedToast) },
                                    onRetry = viewModel::retryLastTalkMessage,
                                    onDismissError = viewModel::dismissTalkError,
                                    onClearChat = viewModel::clearTalkChat
                                )

                                NavDestination.POLISH -> PolishScreen(
                                    state = polishState,
                                    voiceStatus = voiceStatus,
                                    onModeChange = viewModel::setPolishMode,
                                    onInputChange = viewModel::updatePolishInput,
                                    onAudienceSelect = viewModel::selectPolishAudience,
                                    onToneSelect = viewModel::selectPolishTone,
                                    onMicClick = { requestVoiceInput(VoiceTarget.POLISH) },
                                    onStopListening = viewModel::stopVoiceCapture,
                                    onGenerate = viewModel::generatePolishedReplies,
                                    onToggleSpeak = { id, text ->
                                        viewModel.toggleSpeakMessage(id, text)
                                    },
                                    onCopied = { viewModel.showToastMessage(copiedToast) }
                                )

                                NavDestination.BRIDGE -> BridgeScreen(
                                    state = bridgeState,
                                    voiceStatus = voiceStatus,
                                    onLanguageAChange = viewModel::setBridgeLanguageA,
                                    onLanguageBChange = viewModel::setBridgeLanguageB,
                                    onSwapLanguages = viewModel::swapBridgeLanguages,
                                    onPoliteToggleChange = viewModel::setBridgePoliteToggle,
                                    onActiveSpeakerChange = viewModel::setBridgeActiveSpeaker,
                                    onInputChange = viewModel::updateBridgeInput,
                                    onSend = { viewModel.sendBridgeUtterance() },
                                    onMicClickA = { requestVoiceInput(VoiceTarget.BRIDGE_A) },
                                    onMicClickB = { requestVoiceInput(VoiceTarget.BRIDGE_B) },
                                    onStopListening = viewModel::stopVoiceCapture,
                                    onToggleSpeakTurn = { turn ->
                                        viewModel.toggleSpeakMessage(
                                            messageId = turn.id,
                                            text = turn.translatedText,
                                            localeTag = turn.targetLanguage.localeTag
                                        )
                                    },
                                    onExpandTurn = viewModel::setExpandedBridgeTurn,
                                    onCopied = { viewModel.showToastMessage(copiedToast) },
                                    onDismissError = viewModel::dismissBridgeError,
                                    onClearTurns = viewModel::clearBridgeTurns
                                )

                                NavDestination.PRACTICE -> PracticeScreen(
                                    state = practiceState,
                                    voiceStatus = voiceStatus,
                                    onStartScenario = viewModel::startScenario,
                                    onCustomPersonChange = viewModel::updateCustomPerson,
                                    onCustomSituationChange = viewModel::updateCustomSituation,
                                    onStartCustomScenario = viewModel::startCustomScenario,
                                    onExitScenario = viewModel::exitScenario,
                                    onInputChange = viewModel::updatePracticeInput,
                                    onSendReply = { viewModel.sendRoleplayReply() },
                                    onMicClick = { requestVoiceInput(VoiceTarget.PRACTICE) },
                                    onStopListening = viewModel::stopVoiceCapture,
                                    onToggleSpeak = { id, text ->
                                        viewModel.toggleSpeakMessage(id, text)
                                    },
                                    onCopied = { viewModel.showToastMessage(copiedToast) },
                                    onRetry = viewModel::retryRoleplayReply,
                                    onDismissError = viewModel::dismissPracticeError
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaaniTopBar(
    language: AppLanguage,
    autoSpeak: Boolean,
    onCycleLanguage: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_vaani_logo_1796618413548),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Quick language cycle pill (min 48dp height hit target)
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 48.dp)
                        .clickable(onClick = onCycleLanguage)
                        .testTag("topbar_language_chip"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = language.nativeBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleAutoSpeak,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("topbar_autospeak_button")
                ) {
                    Icon(
                        imageVector = if (autoSpeak) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.AutoMirrored.Outlined.VolumeOff
                        },
                        contentDescription = stringResource(R.string.cd_toggle_autospeak),
                        tint = if (autoSpeak) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("topbar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
        }
    }
}
