package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ScenarioCatalog
import com.example.model.AppLanguage
import com.example.model.ChatMessage
import com.example.model.StarterPrompt
import com.example.model.TalkStyle
import com.example.model.VoiceStatus
import com.example.model.VoiceTarget
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.ListeningWaveBar
import com.example.ui.components.MessageActionRow
import com.example.ui.components.ThinkingDotsIndicator
import com.example.ui.components.VaaniLivingOrb
import com.example.ui.components.copyTextToClipboard
import com.example.ui.components.shareTextExternally
import com.example.viewmodel.TalkState

@Composable
fun TalkScreen(
    state: TalkState,
    language: AppLanguage,
    voiceStatus: VoiceStatus,
    onInputChange: (String) -> Unit,
    onStyleSelect: (TalkStyle) -> Unit,
    onSend: () -> Unit,
    onStarterClick: (StarterPrompt) -> Unit,
    onMicClick: () -> Unit,
    onStopListening: () -> Unit,
    onToggleSpeak: (ChatMessage) -> Unit,
    onCopied: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val isListeningHere = voiceStatus.isListening && voiceStatus.activeTarget == VoiceTarget.TALK
    val starters = remember(language) { ScenarioCatalog.starterPrompts(language) }
    val shareChooserTitle = stringResource(R.string.share_chooser_title)

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.text?.length) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Conversation tone style selector bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TalkStyle.entries) { style ->
                    val selected = state.style == style
                    FilterChip(
                        selected = selected,
                        onClick = { onStyleSelect(style) },
                        label = {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = styleIcon(style),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier.testTag("talk_style_${style.name.lowercase()}")
                    )
                }
            }
            if (state.messages.isNotEmpty()) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(48.dp)
                        .testTag("talk_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.cd_clear_chat),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Main chat or futuristic hero welcome
        if (state.messages.isEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    VaaniLivingOrb(
                        size = 152.dp,
                        isListening = isListeningHere,
                        isActive = voiceStatus.speakingMessageId != null,
                        rmsLevel = voiceStatus.rmsNormalized,
                        onClick = onMicClick,
                        modifier = Modifier.testTag("talk_hero_orb")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = heroTitle(language),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = heroSubtitle(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onMicClick)
                            .testTag("talk_tap_orb_hint")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = when (language) {
                                    AppLanguage.HINGLISH -> "Orb dabao aur seedha bolo"
                                    AppLanguage.HINDI -> "गोले पर टैप करें और बोलें"
                                    AppLanguage.ENGLISH -> "Tap the orb to speak naturally"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.talk_starters_heading),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                items(starters.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { starter ->
                            StarterPromptCard(
                                starter = starter,
                                onClick = { onStarterClick(starter) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(state.messages, key = { it.id }) { msg ->
                    ChatBubbleItem(
                        message = msg,
                        isSpeaking = voiceStatus.speakingMessageId == msg.id,
                        onToggleSpeak = { onToggleSpeak(msg) },
                        onCopy = {
                            copyTextToClipboard(context, "Vaani AI", msg.text)
                            onCopied()
                        },
                        onShare = {
                            shareTextExternally(context, msg.text, shareChooserTitle)
                        }
                    )
                }
            }
        }

        // Error banner (real transparent error visibility)
        state.errorMessage?.let { error ->
            ErrorBannerCard(
                message = error,
                onRetry = if (state.lastFailedPrompt != null) onRetry else null,
                onDismiss = onDismissError,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        // Live listening wave indicator
        ListeningWaveBar(
            visible = isListeningHere,
            partialText = voiceStatus.partialText,
            rmsLevel = voiceStatus.rmsNormalized,
            onStop = onStopListening,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        // Futuristic bottom message composer
        FuturisticComposer(
            value = state.inputText,
            hint = when (language) {
                AppLanguage.HINGLISH -> stringResource(R.string.talk_input_hint)
                AppLanguage.HINDI -> "कुछ भी लिखें या माइक दबाएं…"
                AppLanguage.ENGLISH -> "Ask anything or tap mic to speak…"
            },
            isGenerating = state.isGenerating,
            isListening = isListeningHere,
            onValueChange = onInputChange,
            onMicClick = onMicClick,
            onSend = onSend,
            tagPrefix = "talk",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun StarterPromptCard(
    starter: StarterPrompt,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = when (starter.style) {
        TalkStyle.FRIENDLY -> MaterialTheme.colorScheme.primary
        TalkStyle.CALM -> MaterialTheme.colorScheme.tertiary
        TalkStyle.PROFESSIONAL -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .heightIn(min = 112.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("starter_card_${starter.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = styleIcon(starter.style),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = starter.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = starter.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    if (message.isFromUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 22.dp,
                    topEnd = 6.dp,
                    bottomStart = 22.dp,
                    bottomEnd = 22.dp
                ),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .testTag("user_message_bubble")
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            VaaniLivingOrb(
                size = 34.dp,
                isActive = message.isStreaming || isSpeaking,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 22.dp,
                    bottomStart = 22.dp,
                    bottomEnd = 22.dp
                ),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSpeaking) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_message_bubble")
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
                ) {
                    if (message.isStreaming && message.text.isEmpty()) {
                        ThinkingDotsIndicator(
                            label = stringResource(R.string.talk_thinking),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    } else {
                        Text(
                            text = if (message.isStreaming) "${message.text} ▍" else message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!message.isStreaming && message.text.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            MessageActionRow(
                                isSpeaking = isSpeaking,
                                onToggleSpeak = onToggleSpeak,
                                onCopy = onCopy,
                                onShare = onShare,
                                tagPrefix = "talk_msg"
                            )
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FuturisticComposer(
    value: String,
    hint: String,
    isGenerating: Boolean,
    isListening: Boolean,
    onValueChange: (String) -> Unit,
    onMicClick: () -> Unit,
    onSend: () -> Unit,
    tagPrefix: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val canSend = value.isNotBlank() && !isGenerating

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (isListening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            IconButton(
                onClick = onMicClick,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) {
                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                        } else {
                            Color.Transparent
                        }
                    )
                    .testTag("${tagPrefix}_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) {
                        stringResource(R.string.cd_stop_listening)
                    } else {
                        stringResource(R.string.cd_voice_input)
                    },
                    tint = if (isListening) MaterialTheme.colorScheme.tertiary else accentColor
                )
            }

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = { if (canSend) onSend() }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = accentColor
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${tagPrefix}_input_field")
            )

            Box(
                modifier = Modifier
                    .padding(end = 2.dp, bottom = 2.dp)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        brush = if (canSend) {
                            Brush.linearGradient(
                                listOf(accentColor, MaterialTheme.colorScheme.secondary)
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            )
                        }
                    )
                    .clickable(enabled = canSend, onClick = onSend)
                    .testTag("${tagPrefix}_send_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = stringResource(R.string.cd_send_message),
                    tint = if (canSend) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun styleIcon(style: TalkStyle): ImageVector = when (style) {
    TalkStyle.FRIENDLY -> Icons.Rounded.Handshake
    TalkStyle.RESPECTFUL -> Icons.Rounded.AutoAwesome
    TalkStyle.PROFESSIONAL -> Icons.Rounded.WorkOutline
    TalkStyle.CALM -> Icons.Rounded.SelfImprovement
    TalkStyle.ROMANTIC -> Icons.Rounded.FavoriteBorder
}

private fun heroTitle(language: AppLanguage): String = when (language) {
    AppLanguage.HINGLISH -> "Namaste, main Vaani hoon"
    AppLanguage.HINDI -> "नमस्ते, मैं वाणी हूँ"
    AppLanguage.ENGLISH -> "Hello, I'm Vaani"
}

private fun heroSubtitle(language: AppLanguage): String = when (language) {
    AppLanguage.HINGLISH -> "Kisi se bhi pyar, izzat aur confidence se baat karne ke liye puchho ya bolo."
    AppLanguage.HINDI -> "किसी से भी सम्मान, मधुरता और आत्मविश्वास से बात करने के लिए पूछें या बोलें।"
    AppLanguage.ENGLISH -> "Your calm AI companion for talking warmly, clearly, and confidently with anyone."
}
