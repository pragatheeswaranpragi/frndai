package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CompanionCharacter
import com.example.data.MemoryCategory
import com.example.data.UserMemory
import com.example.ui.components.CompanionAvatar
import com.example.ui.components.ReportContentDialog
import com.example.ui.screens.chat.ChatSceneCatalog
import com.example.ui.screens.chat.ChatScenePickerSheetContent
import com.example.ui.screens.chat.ChatScenePreset
import com.example.ui.theme.ChatPalette
import com.example.ui.theme.rememberChatPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterProfileScreen(
    character: CompanionCharacter,
    activeScene: ChatScenePreset,
    memories: List<UserMemory>,
    onBackToChat: () -> Unit,
    onStartVoiceChat: () -> Unit,
    onEditCharacter: () -> Unit,
    onChangeScene: (ChatScenePreset) -> Unit,
    onAddMemoryFact: (factText: String) -> Unit,
    onDeleteMemory: (memoryId: String) -> Unit,
    onReportPortrait: (reason: String, details: String) -> Unit
) {
    BackHandler(onBack = onBackToChat)

    val palette = rememberChatPalette()
    val context = LocalContext.current
    var showScenePicker by remember { mutableStateOf(false) }
    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var newFactText by remember { mutableStateOf("") }

    val relevantMemories = remember(memories, character.id) {
        memories.filter { it.characterId.isBlank() || it.characterId == character.id }
    }

    val vibeHeadline = remember(character.personality) {
        val raw = character.personality.ifBlank { character.roleEnum().defaultPersonality }
        raw.split(",", ".").take(2).joinToString(" & ") { it.trim().replaceFirstChar(Char::uppercase) }
            .take(26)
            .ifBlank { "Warm & Caring" }
    }

    val storyBody = remember(character) {
        buildString {
            val p = character.personality.ifBlank { character.roleEnum().defaultPersonality }
            append(p.trim())
            if (character.relationshipDetails.isNotBlank()) {
                append("\n\n")
                append(character.relationshipDetails.trim())
            }
            if (character.speakingStyle.isNotBlank()) {
                append("\n\n")
                append(character.speakingStyle.trim())
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
        ) {
            // Top Bar: < Chat   |   Edit
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onBackToChat)
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("profile_back_to_chat"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back to chat",
                        tint = palette.accentTeal,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Chat",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accentTeal
                    )
                }

                TextButton(
                    onClick = onEditCharacter,
                    modifier = Modifier.testTag("profile_edit_button")
                ) {
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accentTeal
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 4.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Centered Identity Hero
                item(key = "profile_hero") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            CompanionAvatar(
                                name = character.name,
                                role = character.roleEnum(),
                                avatarBase64 = character.avatarBase64,
                                size = 92.dp
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(palette.outgoingBubble)
                                    .border(2.5.dp, palette.canvas, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = "AI companion",
                                    tint = palette.onOutgoingBubble,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = character.name,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "${character.roleEnum().displayName} · ${character.languageEnum().scriptLabel} · AI Companion",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedCaption,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // 4 Quick Action Buttons (Message, Voice, Scene, Share)
                item(key = "profile_quick_actions") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileQuickActionTile(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            label = "Message",
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_action_message"),
                            onClick = onBackToChat
                        )
                        ProfileQuickActionTile(
                            icon = Icons.Outlined.MicNone,
                            label = "Voice",
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_action_voice"),
                            onClick = onStartVoiceChat
                        )
                        ProfileQuickActionTile(
                            icon = Icons.Outlined.Landscape,
                            label = "Scene",
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_action_scene"),
                            onClick = { showScenePicker = true }
                        )
                        ProfileQuickActionTile(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_action_share"),
                            onClick = {
                                val shareText = "Chatting with ${character.name} (${character.roleEnum().displayName}, ${character.languageEnum().scriptLabel}) in ${activeScene.title} on frndAI!"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share ${character.name}"))
                            }
                        )
                    }
                }

                // WORLD SNAPSHOT (2x2 Grid)
                item(key = "profile_world_snapshot") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionEyebrow(text = "WORLD SNAPSHOT", palette = palette)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WorldSnapshotCard(
                                icon = Icons.Outlined.Mood,
                                category = "Vibe",
                                value = vibeHeadline,
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                            WorldSnapshotCard(
                                icon = Icons.Outlined.GraphicEq,
                                category = "Voice",
                                value = character.slangStyle.ifBlank { character.languageEnum().scriptLabel },
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WorldSnapshotCard(
                                icon = Icons.Outlined.Psychology,
                                category = "Memory",
                                value = "${relevantMemories.size} saved ${if (relevantMemories.size == 1) "fact" else "facts"}",
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                            WorldSnapshotCard(
                                icon = activeScene.icon,
                                category = "Place",
                                value = activeScene.shortTag,
                                palette = palette,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showScenePicker = true }
                            )
                        }
                    }
                }

                // STORY & SETTING
                item(key = "profile_story_setting") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionEyebrow(text = "STORY & SETTING", palette = palette)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = palette.sceneCardBg,
                            border = BorderStroke(1.dp, palette.sceneCardBorder)
                        ) {
                            Text(
                                text = storyBody,
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                // SHARED MEMORIES Header
                item(key = "profile_memories_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionEyebrow(text = "SHARED MEMORIES", palette = palette)
                        Text(
                            text = "${relevantMemories.size} ${if (relevantMemories.size == 1) "fact" else "facts"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedCaption
                        )
                    }
                }

                if (relevantMemories.isEmpty()) {
                    item(key = "profile_memories_empty") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = palette.chipBg,
                            border = BorderStroke(1.dp, palette.chipBorder)
                        ) {
                            Text(
                                text = "No shared facts yet. Add a memory below or chat naturally so ${character.name} remembers your favorite things.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedCaption,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(relevantMemories, key = { it.id }) { memory ->
                        SharedMemoryFactRow(
                            memory = memory,
                            palette = palette,
                            onDelete = { onDeleteMemory(memory.id) }
                        )
                    }
                }

                // + Add memory fact button card
                item(key = "profile_add_memory_fact") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showAddMemoryDialog = true }
                            .testTag("profile_add_memory_button"),
                        shape = RoundedCornerShape(18.dp),
                        color = palette.sceneCardBg,
                        border = BorderStroke(1.dp, palette.sceneCardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddCircleOutline,
                                contentDescription = "Add memory fact",
                                tint = palette.accentTeal,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Add memory fact",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accentTeal
                            )
                        }
                    }
                }

                // Optional Report AI Portrait link when portrait exists
                if (!character.avatarBase64.isNullOrBlank()) {
                    item(key = "profile_report_portrait") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = { showReportDialog = true },
                                modifier = Modifier.testTag("profile_report_portrait_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = null,
                                    tint = palette.mutedCaption,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Report AI Portrait",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.mutedCaption
                                )
                            }
                        }
                    }
                } else {
                    item(key = "profile_nav_spacer") {
                        Spacer(modifier = Modifier.navigationBarsPadding())
                    }
                }
            }
        }
    }

    if (showScenePicker) {
        ModalBottomSheet(
            onDismissRequest = { showScenePicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.headerSurface
        ) {
            ChatScenePickerSheetContent(
                selectedSceneId = activeScene.id,
                palette = palette,
                onSelectScene = { picked ->
                    onChangeScene(picked)
                    showScenePicker = false
                }
            )
        }
    }

    if (showAddMemoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            title = { Text("Add memory for ${character.name}") },
            text = {
                OutlinedTextField(
                    value = newFactText,
                    onValueChange = { newFactText = it.take(280) },
                    label = { Text("Memory fact") },
                    placeholder = { Text("e.g., Loves filter coffee on rainy evenings") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_new_memory_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newFactText.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddMemoryFact(trimmed)
                            newFactText = ""
                            showAddMemoryDialog = false
                        }
                    },
                    enabled = newFactText.isNotBlank(),
                    modifier = Modifier.testTag("profile_save_memory_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showReportDialog) {
        ReportContentDialog(
            targetLabel = "${character.name}'s Portrait",
            snippet = "AI portrait for ${character.name}",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                onReportPortrait(reason, details)
                showReportDialog = false
            }
        )
    }
}

@Composable
private fun SectionEyebrow(
    text: String,
    palette: ChatPalette
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        ),
        color = palette.mutedCaption
    )
}

@Composable
private fun ProfileQuickActionTile(
    icon: ImageVector,
    label: String,
    palette: ChatPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = palette.sceneCardBg,
        border = BorderStroke(1.dp, palette.sceneCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.accentTeal,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WorldSnapshotCard(
    icon: ImageVector,
    category: String,
    value: String,
    palette: ChatPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = palette.sceneCardBg,
        border = BorderStroke(1.dp, palette.sceneCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.memoryPillBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.accentTeal,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = category,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedCaption
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SharedMemoryFactRow(
    memory: UserMemory,
    palette: ChatPalette,
    onDelete: () -> Unit
) {
    val icon = when (memory.categoryEnum()) {
        MemoryCategory.INTERESTS -> Icons.Outlined.LocalCafe
        MemoryCategory.PREFERENCES -> Icons.Outlined.AutoAwesome
        else -> Icons.Outlined.Psychology
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_memory_${memory.id}"),
        shape = RoundedCornerShape(18.dp),
        color = palette.sceneCardBg,
        border = BorderStroke(1.dp, palette.sceneCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.memoryPillBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accentTeal,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = memory.factText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("profile_delete_memory_${memory.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove memory",
                    tint = palette.mutedCaption,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
