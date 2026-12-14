package com.example.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.data.MessageSender
import com.example.data.PendingMemoryProposal
import com.example.ui.theme.ChatPalette
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private val IncomingBubbleShape = RoundedCornerShape(
    topStart = 4.dp,
    topEnd = 22.dp,
    bottomStart = 22.dp,
    bottomEnd = 22.dp
)

private val OutgoingBubbleShape = RoundedCornerShape(
    topStart = 22.dp,
    topEnd = 4.dp,
    bottomStart = 22.dp,
    bottomEnd = 22.dp
)

private val ActionSpanRegex = Regex("\\*[^*\\n]+\\*")

private fun formatRichChatText(text: String, actionColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var lastIndex = 0
        for (match in ActionSpanRegex.findAll(text)) {
            val start = match.range.first
            val end = match.range.last + 1
            if (start > lastIndex) {
                append(text.substring(lastIndex, start))
            }
            pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = actionColor))
            append(match.value)
            pop()
            lastIndex = end
        }
        if (lastIndex < text.length) {
            append(text.substring(lastIndex))
        }
    }
}

@Composable
fun ChatBubbleRow(
    message: ChatMessage,
    palette: ChatPalette,
    isLatestUserMessage: Boolean,
    onRetry: () -> Unit,
    onReport: () -> Unit,
    onSaveMoment: () -> Unit
) {
    val sender = message.senderEnum()
    val timeText = remember(message.createdAt) { formatChatTime(message.createdAt) }
    var showMetaActions by remember(message.id) { mutableStateOf(false) }

    when (sender) {
        MessageSender.SYSTEM -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.narrationPillBg
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onNarrationPill,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }

        MessageSender.USER -> {
            val styledUserText = remember(message.text, palette.onOutgoingBubble) {
                formatRichChatText(message.text, palette.onOutgoingBubble.copy(alpha = 0.88f))
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                Surface(
                    shape = OutgoingBubbleShape,
                    color = palette.outgoingBubble,
                    contentColor = palette.onOutgoingBubble,
                    modifier = Modifier
                        .widthIn(max = 310.dp)
                        .clip(OutgoingBubbleShape)
                        .clickable { showMetaActions = !showMetaActions }
                ) {
                    Text(
                        text = styledUserText,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }

                if (message.failed) {
                    TextButton(
                        onClick = onRetry,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("retry_message_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Retry sending",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reply failed · Tap to Retry",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else if (isLatestUserMessage || showMetaActions) {
                    val caption = buildString {
                        append("Delivered")
                        if (showMetaActions && timeText.isNotBlank()) {
                            append(" · ")
                            append(timeText)
                        }
                    }
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedCaption,
                        modifier = Modifier.padding(top = 4.dp, end = 4.dp)
                    )
                }
            }
        }

        MessageSender.CHARACTER -> {
            val bubbleBg = if (message.crisisTriggered) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                palette.incomingBubble
            }
            val bubbleFg = if (message.crisisTriggered) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                palette.onIncomingBubble
            }
            val styledReply = remember(message.text, palette.actionItalicTint) {
                formatRichChatText(message.text, palette.actionItalicTint)
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    shape = IncomingBubbleShape,
                    color = bubbleBg,
                    contentColor = bubbleFg,
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .clip(IncomingBubbleShape)
                        .clickable { showMetaActions = !showMetaActions }
                ) {
                    Text(
                        text = styledReply,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)
                    )
                }

                AnimatedVisibility(
                    visible = showMetaActions,
                    enter = fadeIn(tween(150)) + expandVertically(),
                    exit = fadeOut(tween(120)) + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (timeText.isNotBlank()) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedCaption
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.chipBg,
                            border = BorderStroke(1.dp, palette.chipBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onSaveMoment()
                                    showMetaActions = false
                                }
                                .testTag("save_moment_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BookmarkAdd,
                                    contentDescription = "Save to Shared Memories Timeline",
                                    tint = palette.accentTeal,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Save memory",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentTeal
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.chipBg,
                            border = BorderStroke(1.dp, palette.chipBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onReport()
                                    showMetaActions = false
                                }
                                .testTag("report_message_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "Report message",
                                    tint = palette.mutedCaption,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Report",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedCaption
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
fun StreamingReplyBubble(
    text: String,
    palette: ChatPalette
) {
    val styled = remember(text, palette.actionItalicTint) {
        formatRichChatText(text, palette.actionItalicTint)
    }
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Surface(
            shape = IncomingBubbleShape,
            color = palette.incomingBubble,
            contentColor = palette.onIncomingBubble,
            border = BorderStroke(1.dp, palette.accentTeal.copy(alpha = 0.25f)),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = styled,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)
            )
        }
    }
}

@Composable
fun TypingDotsBubble(
    companionName: String,
    palette: ChatPalette
) {
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val dot1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(480),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(480),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(150)
        ),
        label = "dot2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(480),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(300)
        ),
        label = "dot3"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = IncomingBubbleShape,
            color = palette.incomingBubble
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(dot1, dot2, dot3).forEach { alphaVal ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(alphaVal)
                            .clip(CircleShape)
                            .background(palette.accentTeal)
                    )
                }
            }
        }
        Text(
            text = "$companionName is typing…",
            style = MaterialTheme.typography.labelSmall,
            color = palette.mutedCaption
        )
    }
}

@Composable
fun SensitiveMemoryPermissionCard(
    characterName: String,
    proposal: PendingMemoryProposal,
    palette: ChatPalette,
    onApprove: () -> Unit,
    onDecline: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("sensitive_memory_prompt_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = palette.memoryPillBg),
        border = BorderStroke(1.dp, palette.accentTeal.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = palette.onMemoryPill,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Permission to remember sensitive note",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.onMemoryPill
                )
            }
            Text(
                text = "Save this so $characterName can support you gently? Editable or deletable anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onMemoryPill.copy(alpha = 0.85f)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.sceneCardBg
            ) {
                Text(
                    text = "\"${proposal.factText}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDecline,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("decline_sensitive_memory_button")
                ) {
                    Text("Don't Save")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onApprove,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.outgoingBubble,
                        contentColor = palette.onOutgoingBubble
                    ),
                    modifier = Modifier.testTag("approve_sensitive_memory_button")
                ) {
                    Text("Allow & Save")
                }
            }
        }
    }
}

private fun formatChatTime(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(timestamp.toDate())
}
