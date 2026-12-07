package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.BridgeLanguage
import com.example.model.BridgeSpeaker
import com.example.model.BridgeTurn
import com.example.model.VoiceStatus
import com.example.model.VoiceTarget
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.ListeningWaveBar
import com.example.ui.components.MessageActionRow
import com.example.ui.components.ThinkingDotsIndicator
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareTextExternally
import com.example.viewmodel.BridgeState

@Composable
fun BridgeScreen(
    state: BridgeState,
    voiceStatus: VoiceStatus,
    onLanguageAChange: (BridgeLanguage) -> Unit,
    onLanguageBChange: (BridgeLanguage) -> Unit,
    onSwapLanguages: () -> Unit,
    onPoliteToggleChange: (Boolean) -> Unit,
    onActiveSpeakerChange: (BridgeSpeaker) -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClickA: () -> Unit,
    onMicClickB: () -> Unit,
    onStopListening: () -> Unit,
    onToggleSpeakTurn: (BridgeTurn) -> Unit,
    onExpandTurn: (BridgeTurn?) -> Unit,
    onCopied: () -> Unit,
    onDismissError: () -> Unit,
    onClearTurns: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val shareTitle = stringResource(R.string.share_chooser_title)
    val isListeningA = voiceStatus.isListening && voiceStatus.activeTarget == VoiceTarget.BRIDGE_A
    val isListeningB = voiceStatus.isListening && voiceStatus.activeTarget == VoiceTarget.BRIDGE_B

    LaunchedEffect(state.turns.size, state.translatingSpeaker) {
        if (state.turns.isNotEmpty()) {
            listState.animateScrollToItem(state.turns.lastIndex)
        }
    }

    state.expandedTurn?.let { turn ->
        ExpandedBridgeCardDialog(
            turn = turn,
            isSpeaking = voiceStatus.speakingMessageId == turn.id,
            onToggleSpeak = { onToggleSpeakTurn(turn) },
            onDismiss = { onExpandTurn(null) }
        )
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Language bridge selector header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.bridge_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (state.turns.isNotEmpty()) {
                    IconButton(
                        onClick = onClearTurns,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bridge_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.cd_clear_chat),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Dual language picker bar
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LanguageDropdownButton(
                        roleLabel = stringResource(R.string.bridge_person_a),
                        selected = state.languageA,
                        accent = MaterialTheme.colorScheme.primary,
                        onSelect = onLanguageAChange,
                        testTag = "bridge_lang_a_selector",
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = onSwapLanguages,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .testTag("bridge_swap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = stringResource(R.string.cd_swap_languages),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    LanguageDropdownButton(
                        roleLabel = stringResource(R.string.bridge_person_b),
                        selected = state.languageB,
                        accent = MaterialTheme.colorScheme.tertiary,
                        onSelect = onLanguageBChange,
                        testTag = "bridge_lang_b_selector",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Polite softening toggle
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPoliteToggleChange(!state.softenAndMakePolite) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.bridge_polite_toggle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.softenAndMakePolite,
                        onCheckedChange = onPoliteToggleChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("bridge_polite_switch")
                    )
                }
            }
        }

        // Conversation turns or hero artwork empty state
        if (state.turns.isEmpty() && state.translatingSpeaker == null) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_future_bridge_1796618416413),
                                    contentDescription = stringResource(R.string.cd_bridge_banner),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
                                                ),
                                                startY = 120f
                                            )
                                        )
                                )
                            }
                            Column(
                                modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Two voices, one warm flow",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.bridge_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.turns, key = { it.id }) { turn ->
                    BridgeTurnCard(
                        turn = turn,
                        isSpeaking = voiceStatus.speakingMessageId == turn.id,
                        onToggleSpeak = { onToggleSpeakTurn(turn) },
                        onExpand = { onExpandTurn(turn) },
                        onCopy = {
                            copyTextToClipboard(context, "Translation", turn.translatedText)
                            onCopied()
                        },
                        onShare = {
                            shareTextExternally(context, turn.translatedText, shareTitle)
                        }
                    )
                }

                if (state.translatingSpeaker != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ThinkingDotsIndicator(
                                label = "Translating with warm tone…",
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }

        state.errorMessage?.let { error ->
            ErrorBannerCard(
                message = error,
                onDismiss = onDismissError,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        ListeningWaveBar(
            visible = isListeningA || isListeningB,
            partialText = voiceStatus.partialText,
            rmsLevel = voiceStatus.rmsNormalized,
            onStop = onStopListening,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        // Bottom dual-speaker dock
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Two big voice mic buttons side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DualVoiceButton(
                        title = stringResource(R.string.bridge_speak_a),
                        langCode = state.languageA.shortCode,
                        isSelected = state.activeInputSpeaker == BridgeSpeaker.PERSON_A,
                        isListening = isListeningA,
                        accent = MaterialTheme.colorScheme.primary,
                        onSelect = { onActiveSpeakerChange(BridgeSpeaker.PERSON_A) },
                        onMicClick = onMicClickA,
                        testTag = "bridge_mic_a_button",
                        modifier = Modifier.weight(1f)
                    )
                    DualVoiceButton(
                        title = stringResource(R.string.bridge_speak_b),
                        langCode = state.languageB.shortCode,
                        isSelected = state.activeInputSpeaker == BridgeSpeaker.PERSON_B,
                        isListening = isListeningB,
                        accent = MaterialTheme.colorScheme.tertiary,
                        onSelect = { onActiveSpeakerChange(BridgeSpeaker.PERSON_B) },
                        onMicClick = onMicClickB,
                        testTag = "bridge_mic_b_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                val isPersonA = state.activeInputSpeaker == BridgeSpeaker.PERSON_A
                FuturisticComposer(
                    value = state.inputText,
                    hint = if (isPersonA) {
                        stringResource(R.string.bridge_input_a_hint)
                    } else {
                        stringResource(R.string.bridge_input_b_hint)
                    },
                    isGenerating = state.translatingSpeaker != null,
                    isListening = if (isPersonA) isListeningA else isListeningB,
                    onValueChange = onInputChange,
                    onMicClick = if (isPersonA) onMicClickA else onMicClickB,
                    onSend = onSend,
                    tagPrefix = "bridge",
                    accentColor = if (isPersonA) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    }
                )
            }
        }
    }
}

@Composable
private fun LanguageDropdownButton(
    roleLabel: String,
    selected: BridgeLanguage,
    accent: Color,
    onSelect: (BridgeLanguage) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = accent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(
                        text = selected.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            BridgeLanguage.entries.forEach { lang ->
                DropdownMenuItem(
                    text = { Text(lang.label) },
                    onClick = {
                        onSelect(lang)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun DualVoiceButton(
    title: String,
    langCode: String,
    isSelected: Boolean,
    isListening: Boolean,
    accent: Color,
    onSelect: () -> Unit,
    onMicClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            isListening -> accent.copy(alpha = 0.28f)
            isSelected -> accent.copy(alpha = 0.16f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isSelected || isListening) 1.5.dp else 1.dp,
            color = if (isSelected || isListening) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                onSelect()
                onMicClick()
            }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$title · $langCode",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BridgeTurnCard(
    turn: BridgeTurn,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onExpand: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val isPersonA = turn.speaker == BridgeSpeaker.PERSON_A
    val accent = if (isPersonA) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isSpeaking) 0.8f else 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bridge_turn_card")
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (isPersonA) stringResource(R.string.bridge_person_a) else stringResource(R.string.bridge_person_b),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = turn.sourceLanguage.shortCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = turn.targetLanguage.shortCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.weight(1f))
                if (turn.softened) {
                    Text(
                        text = "Polite",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Text(
                text = turn.originalText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = turn.translatedText,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (turn.pronunciation.isNotBlank() && turn.pronunciation != turn.translatedText) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "${stringResource(R.string.bridge_pronunciation)} ${turn.pronunciation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (turn.backMeaning.isNotBlank()) {
                Text(
                    text = "${stringResource(R.string.bridge_meaning)} ${turn.backMeaning}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            MessageActionRow(
                isSpeaking = isSpeaking,
                onToggleSpeak = onToggleSpeak,
                onCopy = onCopy,
                onShare = onShare,
                tagPrefix = "bridge_turn",
                extraAction = {
                    IconButton(
                        onClick = onExpand,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bridge_expand_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = stringResource(R.string.cd_expand_card),
                            tint = accent
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun ExpandedBridgeCardDialog(
    turn: BridgeTurn,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onDismiss: () -> Unit
) {
    var flipped by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { flipped = !flipped },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bridge_flip_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = "Flip text 180 degrees",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = turn.targetLanguage.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bridge_close_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .rotate(if (flipped) 180f else 0f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = turn.translatedText,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    if (turn.pronunciation.isNotBlank() && turn.pronunciation != turn.translatedText) {
                        Text(
                            text = turn.pronunciation,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = stringResource(R.string.bridge_show_card_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleSpeak)
                        .testTag("bridge_expanded_speak_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.cd_speak_aloud),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}
