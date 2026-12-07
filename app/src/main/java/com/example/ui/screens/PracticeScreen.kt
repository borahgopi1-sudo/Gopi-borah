package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ScenarioCatalog
import com.example.model.RoleplayFeedback
import com.example.model.RoleplayMessage
import com.example.model.RoleplayScenario
import com.example.model.VoiceStatus
import com.example.model.VoiceTarget
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.ListeningWaveBar
import com.example.ui.components.MessageActionRow
import com.example.ui.components.ThinkingDotsIndicator
import com.example.ui.components.WarmthMeterBar
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareTextExternally
import com.example.viewmodel.PracticeState

@Composable
fun PracticeScreen(
    state: PracticeState,
    voiceStatus: VoiceStatus,
    onStartScenario: (RoleplayScenario) -> Unit,
    onCustomPersonChange: (String) -> Unit,
    onCustomSituationChange: (String) -> Unit,
    onStartCustomScenario: () -> Unit,
    onExitScenario: () -> Unit,
    onInputChange: (String) -> Unit,
    onSendReply: () -> Unit,
    onMicClick: () -> Unit,
    onStopListening: () -> Unit,
    onToggleSpeak: (String, String) -> Unit,
    onCopied: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.activeScenario
    if (active == null) {
        ScenarioPickerContent(
            customPerson = state.customPerson,
            customSituation = state.customSituation,
            onStartScenario = onStartScenario,
            onCustomPersonChange = onCustomPersonChange,
            onCustomSituationChange = onCustomSituationChange,
            onStartCustomScenario = onStartCustomScenario,
            modifier = modifier
        )
    } else {
        BackHandler(onBack = onExitScenario)
        ActiveRoleplayContent(
            scenario = active,
            state = state,
            voiceStatus = voiceStatus,
            onExitScenario = onExitScenario,
            onInputChange = onInputChange,
            onSendReply = onSendReply,
            onMicClick = onMicClick,
            onStopListening = onStopListening,
            onToggleSpeak = onToggleSpeak,
            onCopied = onCopied,
            onRetry = onRetry,
            onDismissError = onDismissError,
            modifier = modifier
        )
    }
}

@Composable
private fun ScenarioPickerContent(
    customPerson: String,
    customSituation: String,
    onStartScenario: (RoleplayScenario) -> Unit,
    onCustomPersonChange: (String) -> Unit,
    onCustomSituationChange: (String) -> Unit,
    onStartCustomScenario: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.practice_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.practice_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(ScenarioCatalog.roleplayScenarios, key = { it.id }) { scenario ->
            ScenarioCard(
                scenario = scenario,
                onClick = { onStartScenario(scenario) }
            )
        }

        // Custom scenario builder
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = stringResource(R.string.practice_custom_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedTextField(
                        value = customPerson,
                        onValueChange = onCustomPersonChange,
                        placeholder = { Text(stringResource(R.string.practice_custom_person_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("practice_custom_person_field")
                    )

                    OutlinedTextField(
                        value = customSituation,
                        onValueChange = onCustomSituationChange,
                        placeholder = { Text(stringResource(R.string.practice_custom_topic_hint)) },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("practice_custom_topic_field")
                    )

                    Button(
                        onClick = onStartCustomScenario,
                        enabled = customPerson.isNotBlank() && customSituation.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("practice_start_custom_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.practice_start_custom))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ScenarioCard(
    scenario: RoleplayScenario,
    onClick: () -> Unit
) {
    val accent = when (scenario.accentIndex) {
        0 -> MaterialTheme.colorScheme.primary
        1 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.tertiary
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("scenario_card_${scenario.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = scenarioIcon(scenario.id),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = scenario.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = scenario.difficulty,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = scenario.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ActiveRoleplayContent(
    scenario: RoleplayScenario,
    state: PracticeState,
    voiceStatus: VoiceStatus,
    onExitScenario: () -> Unit,
    onInputChange: (String) -> Unit,
    onSendReply: () -> Unit,
    onMicClick: () -> Unit,
    onStopListening: () -> Unit,
    onToggleSpeak: (String, String) -> Unit,
    onCopied: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val shareTitle = stringResource(R.string.share_chooser_title)
    val isListeningHere = voiceStatus.isListening && voiceStatus.activeTarget == VoiceTarget.PRACTICE

    val feedbacks = remember(state.messages) { state.messages.mapNotNull { it.feedback } }
    val latestMood = feedbacks.lastOrNull()?.mood ?: "Ready"
    val avgPoliteness = remember(feedbacks) {
        if (feedbacks.isEmpty()) null else feedbacks.map { it.politenessScore }.average().toInt()
    }

    LaunchedEffect(state.messages.size, state.isResponding) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Active scenario header bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onExitScenario,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("practice_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scenario.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Mood: $latestMood" + (avgPoliteness?.let { " · Politeness $it%" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = "Live",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.messages, key = { it.id }) { msg ->
                RoleplayBubbleItem(
                    message = msg,
                    speakingMessageId = voiceStatus.speakingMessageId,
                    onToggleSpeak = onToggleSpeak,
                    onCopy = { text ->
                        copyTextToClipboard(context, "Vaani Roleplay", text)
                        onCopied()
                    },
                    onShare = { text ->
                        shareTextExternally(context, text, shareTitle)
                    }
                )
            }

            if (state.isResponding) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        ThinkingDotsIndicator(
                            label = "Listening & evaluating tone…",
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }

        state.errorMessage?.let { error ->
            ErrorBannerCard(
                message = error,
                onRetry = if (state.lastFailedReply != null) onRetry else null,
                onDismiss = onDismissError,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        ListeningWaveBar(
            visible = isListeningHere,
            partialText = voiceStatus.partialText,
            rmsLevel = voiceStatus.rmsNormalized,
            onStop = onStopListening,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        FuturisticComposer(
            value = state.inputText,
            hint = stringResource(R.string.practice_input_hint),
            isGenerating = state.isResponding,
            isListening = isListeningHere,
            onValueChange = onInputChange,
            onMicClick = onMicClick,
            onSend = onSendReply,
            tagPrefix = "practice",
            accentColor = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun RoleplayBubbleItem(
    message: RoleplayMessage,
    speakingMessageId: String?,
    onToggleSpeak: (String, String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit
) {
    if (message.isFromUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 6.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(0.84f)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Coach feedback on user's previous line (shown first so flow feels intuitive!)
            message.feedback?.let { fb ->
                CoachFeedbackPanel(
                    feedback = fb,
                    messageId = message.id,
                    speakingMessageId = speakingMessageId,
                    onToggleSpeak = onToggleSpeak,
                    onCopy = onCopy
                )
            }

            // Persona's in-character response
            Surface(
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 20.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(0.92f)
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MessageActionRow(
                        isSpeaking = speakingMessageId == message.id,
                        onToggleSpeak = { onToggleSpeak(message.id, message.text) },
                        onCopy = { onCopy(message.text) },
                        onShare = { onShare(message.text) },
                        tagPrefix = "roleplay_msg"
                    )
                }
            }
        }
    }
}

@Composable
private fun CoachFeedbackPanel(
    feedback: RoleplayFeedback,
    messageId: String,
    speakingMessageId: String?,
    onToggleSpeak: (String, String) -> Unit,
    onCopy: (String) -> Unit
) {
    var expanded by remember(messageId) { mutableStateOf(true) }
    val betterId = "better_$messageId"
    val isSpeakingBetter = speakingMessageId == betterId

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("practice_coach_panel")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${stringResource(R.string.practice_coach_tip)} · ${feedback.politenessScore}% polite",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WarmthMeterBar(
                        score = feedback.politenessScore,
                        label = stringResource(R.string.practice_politeness)
                    )
                    WarmthMeterBar(
                        score = feedback.clarityScore,
                        label = stringResource(R.string.practice_clarity)
                    )
                    if (feedback.instantTip.isNotBlank()) {
                        Text(
                            text = feedback.instantTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    if (feedback.betterWayToSay.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopy(feedback.betterWayToSay) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.practice_better_way),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "“${feedback.betterWayToSay}”",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleSpeak(betterId, feedback.betterWayToSay) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSpeakingBetter) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = stringResource(R.string.cd_speak_aloud),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun scenarioIcon(id: String): ImageVector = when (id) {
    "rp_new_friend" -> Icons.Rounded.Handshake
    "rp_resolve_fight" -> Icons.Rounded.Groups
    "rp_job_interview" -> Icons.Rounded.WorkOutline
    "rp_boss_leave" -> Icons.Rounded.Badge
    "rp_client_call" -> Icons.Rounded.SupportAgent
    else -> Icons.Rounded.RecordVoiceOver
}
