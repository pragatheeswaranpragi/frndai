package com.example.ui.screens.chat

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.CuratedCompanionCatalog
import com.example.ai.CuratedCompanionPreset
import com.example.data.CompanionCharacter
import com.example.data.UserMemory
import com.example.ui.components.AiTransparencyBadge
import com.example.ui.components.CompanionAvatar
import com.example.ui.theme.ChatPalette

/**
 * Opened from the top-right circular book icon button.
 * Keeps the chat header clean and serene while giving 1-tap access to Scene, Memories,
 * Switch Companion, Edit Persona, Check-in, and Crisis Safety Helplines.
 */
@Composable
fun ChatStoryHubSheetContent(
    character: CompanionCharacter,
    currentScene: ChatScenePreset,
    memories: List<UserMemory>,
    canRequestCheckIn: Boolean,
    isSending: Boolean,
    palette: ChatPalette,
    onChangeScene: () -> Unit,
    onSwitchCompanion: () -> Unit,
    onEditCharacter: () -> Unit,
    onRequestCheckIn: () -> Unit,
    onToggleCrisisSupport: () -> Unit
) {
    val relevantMemories = remember(memories, character.id) {
        memories.filter { it.characterId.isBlank() || it.characterId == character.id }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("chat_story_hub_sheet"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompanionAvatar(
                name = character.name,
                role = character.roleEnum(),
                avatarBase64 = character.avatarBase64,
                size = 48.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${character.name}'s Story & Tools",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AiTransparencyBadge(label = "AI")
                }
                Text(
                    text = "${currentScene.title} · ${character.languageEnum().scriptLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedCaption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Memory summary card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = palette.memoryPillBg
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = palette.onMemoryPill,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${relevantMemories.size} active memor${if (relevantMemories.size == 1) "y" else "ies"} guiding this chat",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onMemoryPill
                    )
                }
                relevantMemories.take(3).forEach { mem ->
                    Text(
                        text = "• ${mem.factText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onMemoryPill.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Action rows
        HubActionRow(
            icon = Icons.Outlined.Landscape,
            title = "Change Scene Mood",
            subtitle = "Currently: ${currentScene.title}",
            palette = palette,
            testTag = "hub_change_scene_button",
            onClick = onChangeScene
        )
        HubActionRow(
            icon = Icons.Filled.SwapHoriz,
            title = "Switch Companion",
            subtitle = "Jump to another character in your circle",
            palette = palette,
            testTag = "chat_switch_companion_button",
            onClick = onSwitchCompanion
        )
        HubActionRow(
            icon = Icons.Filled.Edit,
            title = "Edit ${character.name}'s Persona",
            subtitle = "${character.roleEnum().displayName} · ${character.slangStyle}",
            palette = palette,
            testTag = "chat_edit_character_button",
            onClick = onEditCharacter
        )
        if (canRequestCheckIn) {
            HubActionRow(
                icon = Icons.Filled.NotificationsActive,
                title = "Ask ${character.name} to Check In",
                subtitle = if (isSending) "Currently replying…" else "Get a spontaneous warm message",
                palette = palette,
                enabled = !isSending,
                testTag = "chat_checkin_button",
                onClick = onRequestCheckIn
            )
        }
        HubActionRow(
            icon = Icons.Filled.HealthAndSafety,
            title = "Crisis Support & Helplines",
            subtitle = "Immediate real-person helplines anytime",
            palette = palette,
            iconTint = MaterialTheme.colorScheme.error,
            testTag = "chat_safety_help_button",
            onClick = onToggleCrisisSupport
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun ComposerPlusSheetContent(
    characterName: String,
    canRequestCheckIn: Boolean,
    isSending: Boolean,
    palette: ChatPalette,
    onInsertActionTemplate: () -> Unit,
    onChangeScene: () -> Unit,
    onRequestCheckIn: () -> Unit,
    onSwitchCompanion: () -> Unit,
    onToggleCrisisSupport: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("chat_composer_plus_sheet"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Chat Actions",
            style = MaterialTheme.typography.titleLarge
        )
        HubActionRow(
            icon = Icons.Filled.AutoAwesome,
            title = "Add an *action* gesture",
            subtitle = "Wrap an action in asterisks like *sips filter coffee*",
            palette = palette,
            testTag = "plus_insert_action_button",
            onClick = onInsertActionTemplate
        )
        HubActionRow(
            icon = Icons.Outlined.Landscape,
            title = "Switch Scene Atmosphere",
            subtitle = "Pick a café, veranda, study, or evening terrace",
            palette = palette,
            testTag = "plus_change_scene_button",
            onClick = onChangeScene
        )
        if (canRequestCheckIn) {
            HubActionRow(
                icon = Icons.Filled.NotificationsActive,
                title = "Nudge $characterName to Check In",
                subtitle = "Prompt a warm follow-up message",
                palette = palette,
                enabled = !isSending,
                testTag = "plus_checkin_button",
                onClick = onRequestCheckIn
            )
        }
        HubActionRow(
            icon = Icons.Filled.SwapHoriz,
            title = "Switch Companion",
            subtitle = "Open another conversation",
            palette = palette,
            testTag = "plus_switch_companion_button",
            onClick = onSwitchCompanion
        )
        HubActionRow(
            icon = Icons.Filled.HealthAndSafety,
            title = "Crisis Support Helplines",
            subtitle = "Free, confidential human support",
            palette = palette,
            iconTint = MaterialTheme.colorScheme.error,
            testTag = "plus_crisis_button",
            onClick = onToggleCrisisSupport
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun ChatScenePickerSheetContent(
    selectedSceneId: String,
    palette: ChatPalette,
    onSelectScene: (ChatScenePreset) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("chat_scene_picker_sheet"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Choose Chat Scene",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            text = "Set a cozy backdrop for your conversation",
            style = MaterialTheme.typography.bodySmall,
            color = palette.mutedCaption
        )

        ChatSceneCatalog.allScenes.forEach { scene ->
            val isSelected = scene.id == selectedSceneId
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectScene(scene) }
                    .testTag("scene_option_${scene.id}"),
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) palette.memoryPillBg else palette.chipBg,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) palette.accentTeal else palette.chipBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.sceneCardBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = scene.icon,
                            contentDescription = null,
                            tint = palette.accentTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = scene.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = scene.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.mutedCaption
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Selected scene",
                            tint = palette.accentTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun HubActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    palette: ChatPalette,
    testTag: String,
    enabled: Boolean = true,
    iconTint: Color = palette.accentTeal,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = palette.chipBg,
        border = BorderStroke(1.dp, palette.chipBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.sceneCardBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) iconTint else palette.mutedCaption,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else palette.mutedCaption
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedCaption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CompanionPeekSheetContent(
    character: CompanionCharacter,
    activeMemoriesCount: Int,
    palette: ChatPalette,
    onSwitchCompanion: () -> Unit,
    onEdit: () -> Unit,
    onReportPortrait: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CompanionAvatar(
            name = character.name,
            role = character.roleEnum(),
            avatarBase64 = character.avatarBase64,
            size = 90.dp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = character.name,
                style = MaterialTheme.typography.headlineSmall
            )
            AiTransparencyBadge(label = "AI Companion")
        }
        Text(
            text = "${character.roleEnum().displayName} · ${character.languageEnum().scriptLabel} (${character.slangStyle})",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedCaption
        )

        HorizontalDivider(color = palette.divider)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = palette.chipBg,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, palette.chipBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Personality & Tone",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accentTeal
                )
                Text(
                    text = character.personality.ifBlank { character.roleEnum().defaultPersonality },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (character.relationshipDetails.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Relationship",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentTeal
                    )
                    Text(
                        text = character.relationshipDetails,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedCaption
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = palette.memoryPillBg
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Psychology,
                    contentDescription = null,
                    tint = palette.onMemoryPill,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "$activeMemoriesCount active memor${if (activeMemoriesCount == 1) "y" else "ies"} guiding this chat",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onMemoryPill
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onSwitchCompanion,
                modifier = Modifier
                    .weight(1f)
                    .testTag("peek_switch_companion_button"),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Switch")
            }
            Button(
                onClick = onEdit,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.outgoingBubble,
                    contentColor = palette.onOutgoingBubble
                )
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit Persona")
            }
            if (!character.avatarBase64.isNullOrBlank()) {
                OutlinedButton(
                    onClick = onReportPortrait,
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(
                        Icons.Filled.Flag,
                        contentDescription = "Report portrait",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun QuickCompanionSwitcherSheetContent(
    currentCharacterId: String?,
    allCharacters: List<CompanionCharacter>,
    palette: ChatPalette,
    onSelectCharacter: (String) -> Unit,
    onSelectPreset: (CuratedCompanionPreset) -> Unit,
    onCreateNew: () -> Unit
) {
    val unaddedPresets = remember(allCharacters) {
        CuratedCompanionCatalog.featuredPresets.filter { preset ->
            allCharacters.none { char ->
                char.roleEnum() == preset.role &&
                    char.languageEnum() == preset.language &&
                    char.name.equals(preset.name, ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("quick_companion_switcher_sheet"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "switcher_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Switch Companion",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Jump to another character or persona anytime",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedCaption
                    )
                }
                FilledTonalButton(
                    onClick = onCreateNew,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("switcher_create_new_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Custom")
                }
            }
        }

        if (allCharacters.isNotEmpty()) {
            item(key = "switcher_your_circle_label") {
                Text(
                    text = "Your Circle (${allCharacters.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accentTeal,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(allCharacters, key = { "switch_${it.id}" }) { itemChar ->
                val isCurrent = itemChar.id == currentCharacterId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCharacter(itemChar.id) }
                        .testTag("switcher_char_${itemChar.id}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCurrent) palette.memoryPillBg else palette.chipBg
                    ),
                    border = BorderStroke(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = if (isCurrent) palette.accentTeal else palette.chipBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CompanionAvatar(
                            name = itemChar.name,
                            role = itemChar.roleEnum(),
                            avatarBase64 = itemChar.avatarBase64,
                            size = 46.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = itemChar.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${itemChar.roleEnum().displayName} · ${itemChar.languageEnum().scriptLabel} (${itemChar.slangStyle})",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedCaption,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isCurrent) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Currently active",
                                tint = palette.accentTeal,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        if (unaddedPresets.isNotEmpty()) {
            item(key = "switcher_presets_label") {
                Text(
                    text = "Try a Featured Persona",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accentTeal,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(unaddedPresets, key = { "switch_preset_${it.id}" }) { preset ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectPreset(preset) }
                        .testTag("switcher_preset_${preset.id}"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.chipBg),
                    border = BorderStroke(1.dp, palette.chipBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CompanionAvatar(
                            name = preset.name,
                            role = preset.role,
                            avatarBase64 = null,
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${preset.title} (${preset.name})",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = preset.tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedCaption,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.sceneStatusBg
                        ) {
                            Text(
                                text = "Try",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.onSceneStatus,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "switcher_bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
