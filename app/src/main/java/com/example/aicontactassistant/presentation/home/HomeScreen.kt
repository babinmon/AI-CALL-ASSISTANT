package com.example.aicontactassistant.presentation.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.aicontactassistant.domain.services.ChatMessage
import com.example.aicontactassistant.domain.services.ConversationState
import com.example.aicontactassistant.domain.services.ConversationStateType
import com.example.aicontactassistant.domain.services.VoiceState
import com.example.aicontactassistant.theme.CyanAccent
import com.example.aicontactassistant.theme.CyanGlow
import com.example.aicontactassistant.theme.GlassBorder
import com.example.aicontactassistant.theme.NavyCard
import com.example.aicontactassistant.theme.NavyDeep
import com.example.aicontactassistant.theme.NavyElevated
import com.example.aicontactassistant.theme.PurpleGlow
import com.example.aicontactassistant.theme.PurpleLight
import com.example.aicontactassistant.theme.PurplePrimary
import com.example.aicontactassistant.theme.TextMuted
import com.example.aicontactassistant.theme.TextPrimary
import com.example.aicontactassistant.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    conversationState: ConversationState,
    voiceState: VoiceState,
    onTextInput: (String) -> Unit,
    onMicClick: () -> Unit,
    onMicRelease: () -> Unit,
    onNavigateToContacts: () -> Unit,
    onRefreshContacts: () -> Unit
) {
    val listState = rememberLazyListState()
    val messages = conversationState.messages

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
            .statusBarsPadding()
    ) {
        // ── Top Bar ─────────────────────────────────────────────────────────
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(
                                brush = Brush.radialGradient(listOf(PurplePrimary, PurpleLight)),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null,
                            tint = TextPrimary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("AI Contact Assistant",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary)
                        Text(stateLabel(conversationState.type),
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent)
                    }
                }
            },
            actions = {
                IconButton(onClick = onRefreshContacts) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh contacts", tint = TextSecondary)
                }
                IconButton(onClick = onNavigateToContacts) {
                    Icon(Icons.Default.Contacts, contentDescription = "Contacts", tint = TextSecondary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyDeep),
            windowInsets = WindowInsets(0)
        )

        // ── Chat Area ───────────────────────────────────────────────────────
        Box(modifier = Modifier.weight(1f)) {
            if (messages.isEmpty()) {
                EmptyStateHint()
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        ChatBubble(message = message)
                    }
                }
            }

            // Listening pulse indicator
            if (voiceState is VoiceState.Listening) {
                ListeningIndicator(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
            }
        }

        // ── Input Bar ───────────────────────────────────────────────────────
        InputBar(
            voiceState    = voiceState,
            onTextInput   = onTextInput,
            onMicClick    = onMicClick,
            onMicRelease  = onMicRelease
        )

        // ── Watermark ────────────────────────────────────────────────────────
        DeveloperWatermark()
    }
}

// ── Developer Watermark ──────────────────────────────────────────────────────

@Composable
private fun DeveloperWatermark() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavyDeep)
            .padding(bottom = 6.dp, top = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "✦ Developed by Babin ✦",
            style = MaterialTheme.typography.labelSmall.copy(
                brush = Brush.linearGradient(
                    listOf(PurpleLight, CyanAccent, PurplePrimary)
                )
            ),
            modifier = Modifier.alpha(0.65f)
        )
    }
}

// ── Chat Bubble ──────────────────────────────────────────────────────────────

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.isUser
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            // AI avatar
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        brush = Brush.radialGradient(listOf(PurplePrimary, PurpleLight)),
                        shape = CircleShape
                    )
                    .align(Alignment.Bottom),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null,
                    tint = TextPrimary, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
        }

        Card(
            modifier = Modifier.widthIn(max = 280.dp),
            shape = RoundedCornerShape(
                topStart    = if (isUser) 18.dp else 4.dp,
                topEnd      = if (isUser) 4.dp  else 18.dp,
                bottomStart = 18.dp,
                bottomEnd   = 18.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) PurplePrimary.copy(alpha = 0.8f) else NavyCard.copy(alpha = 0.4f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.08f),
                                Color.White.copy(alpha = 0.02f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = if (isUser) Brush.horizontalGradient(listOf(PurpleLight.copy(alpha = 0.5f), PurplePrimary.copy(alpha = 0.5f)))
                                else Brush.horizontalGradient(listOf(GlassBorder, Color.Transparent)),
                        shape = RoundedCornerShape(
                            topStart    = if (isUser) 18.dp else 4.dp,
                            topEnd      = if (isUser) 4.dp  else 18.dp,
                            bottomStart = 18.dp,
                            bottomEnd   = 18.dp
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text  = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

// ── Input Bar ────────────────────────────────────────────────────────────────

@Composable
private fun InputBar(
    voiceState: VoiceState,
    onTextInput: (String) -> Unit,
    onMicClick: () -> Unit,
    onMicRelease: () -> Unit
) {
    var text by remember { mutableStateOf("") }
    val isListening = voiceState is VoiceState.Listening

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavyElevated)
            .border(width = 1.dp, color = GlassBorder, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .navigationBarsPadding()
            .imePadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value         = text,
            onValueChange = { text = it },
            modifier      = Modifier.weight(1f),
            placeholder   = {
                Text("Type a command…", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = PurplePrimary,
                unfocusedBorderColor = GlassBorder,
                focusedContainerColor   = NavyCard,
                unfocusedContainerColor = NavyCard,
                focusedTextColor  = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = CyanAccent
            ),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = {
                if (text.isNotBlank()) {
                    onTextInput(text.trim())
                    text = ""
                }
            })
        )

        // Send button
        IconButton(
            onClick = {
                if (text.isNotBlank()) {
                    onTextInput(text.trim())
                    text = ""
                }
            },
            modifier = Modifier
                .size(46.dp)
                .background(
                    brush = Brush.linearGradient(listOf(PurplePrimary, PurpleLight)),
                    shape = CircleShape
                )
        ) {
            Icon(Icons.Default.Send, contentDescription = "Send", tint = TextPrimary,
                modifier = Modifier.size(20.dp))
        }

        // Mic button
        MicButton(isListening = isListening, onMicClick = onMicClick)
    }
}

@Composable
private fun MicButton(isListening: Boolean, onMicClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "mic_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue  = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )

    Box(
        modifier = Modifier
            .size(46.dp)
            .scale(if (isListening) scale else 1f)
            .background(
                brush = if (isListening)
                    Brush.radialGradient(listOf(CyanAccent, CyanAccent.copy(alpha = 0.7f)))
                else
                    Brush.radialGradient(listOf(NavyCard, NavyCard)),
                shape = CircleShape
            )
            .border(
                width = 1.5.dp,
                brush = if (isListening)
                    Brush.linearGradient(listOf(CyanAccent, CyanGlow))
                else
                    Brush.linearGradient(listOf(GlassBorder, GlassBorder)),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = onMicClick, modifier = Modifier.size(46.dp)) {
            Icon(
                imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                contentDescription = if (isListening) "Stop listening" else "Start listening",
                tint = if (isListening) NavyDeep else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

// ── Empty State ──────────────────────────────────────────────────────────────

@Composable
private fun EmptyStateHint() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(
                    brush = Brush.radialGradient(listOf(PurpleGlow, Color.Transparent)),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null,
                tint = PurplePrimary, modifier = Modifier.size(50.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text("Hi! I'm your AI Contact Assistant",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary, textAlign = TextAlign.Center)
        Text("Developed by Babin",
            style = MaterialTheme.typography.labelMedium,
            color = CyanAccent, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(32.dp))
        Text("Try saying:\n\"Call <name>\"\n\"Message bro I'm outside\"\n\"Call machan\"",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary, textAlign = TextAlign.Center,
            lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified)
    }
}

// ── Listening Indicator ───────────────────────────────────────────────────────

@Composable
private fun ListeningIndicator(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "listening")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "alpha"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(NavyCard.copy(alpha = 0.9f))
            .border(1.dp, CyanAccent.copy(alpha = alpha), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.Mic, contentDescription = null, tint = CyanAccent.copy(alpha = alpha),
            modifier = Modifier.size(16.dp))
        Text("Listening…", style = MaterialTheme.typography.labelMedium, color = CyanAccent.copy(alpha = alpha))
    }
}

private fun stateLabel(state: ConversationStateType): String = when (state) {
    ConversationStateType.IDLE                        -> "Ready"
    ConversationStateType.WAITING_FOR_COMMAND         -> "Waiting for command…"
    ConversationStateType.WAITING_FOR_CONTACT_SELECTION -> "Select a contact"
    ConversationStateType.WAITING_FOR_CONFIRMATION    -> "Awaiting confirmation"
    ConversationStateType.EXECUTING_ACTION            -> "Executing…"
}
