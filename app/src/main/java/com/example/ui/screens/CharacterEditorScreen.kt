package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.FatherChildTarget
import com.example.data.CharacterRole
import com.example.data.CompanionCharacter
import com.example.data.SupportedLanguage
import com.example.ui.components.CompanionAvatar
import com.example.ui.components.ReportContentDialog
import com.example.ui.screens.chat.ChatSceneCatalog
import com.example.ui.theme.ChatPalette
import com.example.ui.theme.rememberChatPalette
import com.example.viewmodel.CharacterEditorViewModel
import com.example.viewmodel.MAX_PORTRAIT_GENERATIONS
import com.example.viewmodel.PortraitGenUiState

private val VIBE_PILLS = listOf(
    "Warm & Playful",
    "Curious",
    "Calm & Gentle",
    "Adventurous",
    "Witty Banter",
    "Protective"
)

private data class QuickArchetypePreset(
    val label: String,
    val suggestedName: String,
    val role: CharacterRole
)

private val QUICK_ARCHETYPES = listOf(
    QuickArchetypePreset("Friend", "Momo", CharacterRole.FRIEND),
    QuickArchetypePreset("Father", "Appa", CharacterRole.FATHER),
    QuickArchetypePreset("Brother", "Karthik", CharacterRole.BROTHER),
    QuickArchetypePreset("Mentor", "Kabir Sir", CharacterRole.TEACHER)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CharacterEditorScreen(
    viewModel: CharacterEditorViewModel,
    existingCharacter: CompanionCharacter?,
    initialRole: CharacterRole?,
    initialSceneId: String?,
    defaultLanguage: SupportedLanguage,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onSaved: (savedCharacterId: String, selectedSceneId: String) -> Unit,
    onReportGeneratedImage: (reason: String, details: String) -> Unit
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    LaunchedEffect(existingCharacter?.id, initialRole, defaultLanguage) {
        viewModel.initialize(existingCharacter, defaultLanguage)
        if (existingCharacter == null && initialRole != null) {
            viewModel.updateRole(initialRole)
        }
    }

    val palette = rememberChatPalette()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val portraitState by viewModel.portraitState.collectAsStateWithLifecycle()

    var selectedSceneId by remember(existingCharacter?.id, initialSceneId) {
        mutableStateOf(
            initialSceneId ?: ChatSceneCatalog.defaultSceneFor(
                existingCharacter?.roleEnum() ?: initialRole ?: CharacterRole.FRIEND
            ).id
        )
    }
    var selectedVibe by remember(existingCharacter?.id) { mutableStateOf(VIBE_PILLS.first()) }
    var showSlangSheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val remainingPortraits = (MAX_PORTRAIT_GENERATIONS - form.portraitGenCount).coerceAtLeast(0)
    val previewBase64 = (portraitState as? PortraitGenUiState.Success)?.base64 ?: form.existingAvatarBase64
    val canSave = form.name.isNotBlank() && !form.isSaving && portraitState !is PortraitGenUiState.Loading

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .imePadding()
        ) {
            // Top Bar: < Chats  |  New Friend  |  FrndAI
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                if (showBackButton) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onBack)
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("editor_back_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back to chats",
                            tint = palette.accentTeal,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Chats",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accentTeal
                        )
                    }
                }

                Text(
                    text = if (form.editingCharacterId == null) "New Friend" else "Edit Friend",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.align(Alignment.Center)
                )

                Surface(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    shape = RoundedCornerShape(50),
                    color = palette.memoryPillBg
                ) {
                    Text(
                        text = "FrndAI",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.onMemoryPill,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Single-scroll form body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Centered Avatar + Quick Archetype Circles
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = remainingPortraits > 0 && portraitState !is PortraitGenUiState.Loading) {
                                viewModel.generatePortrait()
                            }
                            .testTag("generate_portrait_button"),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, palette.accentTeal, CircleShape)
                                .background(palette.memoryPillBg),
                            contentAlignment = Alignment.Center
                        ) {
                            when (portraitState) {
                                is PortraitGenUiState.Loading -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = palette.accentTeal,
                                        strokeWidth = 2.5.dp
                                    )
                                }

                                is PortraitGenUiState.Success -> {
                                    Image(
                                        bitmap = (portraitState as PortraitGenUiState.Success).bitmap.asImageBitmap(),
                                        contentDescription = "AI companion portrait",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                else -> {
                                    CompanionAvatar(
                                        name = form.name.ifBlank { form.role.displayName },
                                        role = form.role,
                                        avatarBase64 = previewBase64,
                                        size = 92.dp
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.outgoingBubble)
                                .border(2.5.dp, palette.canvas, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Generate AI portrait",
                                tint = palette.onOutgoingBubble,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // 4 Quick Archetype Starter Circles (matching the 4 avatar circles in screenshot)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QUICK_ARCHETYPES.forEach { preset ->
                            val isSelected = form.role == preset.role
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        viewModel.updateRole(preset.role)
                                        if (form.name.isBlank() || QUICK_ARCHETYPES.any { it.suggestedName == form.name }) {
                                            viewModel.updateName(preset.suggestedName)
                                        }
                                        selectedSceneId = ChatSceneCatalog.defaultSceneFor(preset.role).id
                                    }
                                    .padding(2.dp)
                                    .testTag("editor_role_${preset.role.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) palette.accentTeal else palette.chipBorder,
                                            shape = CircleShape
                                        )
                                        .background(if (isSelected) palette.memoryPillBg else palette.sceneCardBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CompanionAvatar(
                                        name = preset.suggestedName,
                                        role = preset.role,
                                        avatarBase64 = null,
                                        size = 40.dp
                                    )
                                }
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) palette.accentTeal else palette.mutedCaption
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = remainingPortraits > 0 && portraitState !is PortraitGenUiState.Loading) {
                                    viewModel.generatePortrait()
                                },
                            shape = RoundedCornerShape(50),
                            color = palette.chipBg,
                            border = BorderStroke(1.dp, palette.chipBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accentTeal,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = when {
                                        portraitState is PortraitGenUiState.Loading -> "Painting AI portrait…"
                                        remainingPortraits == 0 -> "Portrait limit reached (3/3)"
                                        else -> "Generate AI portrait ($remainingPortraits left)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onChip
                                )
                            }
                        }

                        if (portraitState is PortraitGenUiState.Success) {
                            TextButton(
                                onClick = { showReportDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.testTag("report_portrait_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Flag,
                                    contentDescription = "Report portrait",
                                    tint = palette.mutedCaption,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Report", style = MaterialTheme.typography.labelSmall, color = palette.mutedCaption)
                            }
                        }
                    }

                    if (portraitState is PortraitGenUiState.Error) {
                        Text(
                            text = (portraitState as PortraitGenUiState.Error).message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // IDENTITY Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorSectionEyebrow(text = "IDENTITY", palette = palette)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.sceneCardBg,
                        border = BorderStroke(1.dp, palette.sceneCardBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Inline Name Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Name",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.width(84.dp)
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    if (form.name.isEmpty()) {
                                        Text(
                                            text = "e.g., Momo, Appa, Kiran",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.composerPlaceholder
                                        )
                                    }
                                    BasicTextField(
                                        value = form.name,
                                        onValueChange = viewModel::updateName,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(palette.accentTeal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("editor_name_input")
                                    )
                                }
                            }

                            HorizontalDivider(color = palette.divider)

                            // Role Chips Row
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Role",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    CharacterRole.entries.forEach { role ->
                                        val selected = form.role == role
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { viewModel.updateRole(role) },
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) palette.outgoingBubble else palette.chipBg,
                                            border = if (selected) null else BorderStroke(1.dp, palette.chipBorder)
                                        ) {
                                            Text(
                                                text = role.displayName,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (selected) palette.onOutgoingBubble else palette.onChip,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Father Son/Daughter quick target selector
                            if (form.role == CharacterRole.FATHER) {
                                HorizontalDivider(color = palette.divider)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Addresses you as",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.mutedCaption
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FatherChildTarget.entries.forEach { target ->
                                            val sel = form.fatherChildTarget == target
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { viewModel.updateFatherChildTarget(target) }
                                                    .testTag("father_target_${target.id}"),
                                                shape = RoundedCornerShape(50),
                                                color = if (sel) palette.memoryPillBg else palette.chipBg,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (sel) palette.accentTeal else palette.chipBorder
                                                )
                                            ) {
                                                Text(
                                                    text = target.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (sel) palette.onMemoryPill else palette.onChip,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = palette.divider)

                            // Language selector row
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Language",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    SupportedLanguage.entries.forEach { lang ->
                                        val selected = form.language == lang
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { viewModel.updateLanguage(lang) }
                                                .testTag("editor_lang_${lang.name.lowercase()}"),
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) palette.memoryPillBg else palette.chipBg,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) palette.accentTeal else palette.chipBorder
                                            )
                                        ) {
                                            Text(
                                                text = lang.scriptLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (selected) palette.onMemoryPill else palette.onChip,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // PLACE & SETTING 2x2 Grid (matching screenshot!)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorSectionEyebrow(text = "PLACE & SETTING", palette = palette)
                    val placeOptions = remember { ChatSceneCatalog.allScenes.take(4) }
                    placeOptions.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { scene ->
                                val selected = selectedSceneId == scene.id
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { selectedSceneId = scene.id }
                                        .testTag("editor_place_${scene.id}"),
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (selected) palette.memoryPillBg else palette.sceneCardBg,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) palette.accentTeal else palette.sceneCardBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = scene.icon,
                                            contentDescription = null,
                                            tint = if (selected) palette.accentTeal else palette.mutedCaption,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = scene.shortTag,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = scene.shortMood,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedCaption,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // PERSONALITY & GREETING Section
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorSectionEyebrow(text = "PERSONALITY & GREETING", palette = palette)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VIBE_PILLS.forEach { vibe ->
                            val selected = selectedVibe == vibe || form.personality.contains(vibe, ignoreCase = true)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        selectedVibe = vibe
                                        if (!form.personality.contains(vibe, ignoreCase = true)) {
                                            val next = if (form.personality.isBlank()) {
                                                vibe
                                            } else {
                                                "${form.personality.trimEnd('.', ' ')}, ${vibe.lowercase()}."
                                            }
                                            viewModel.updatePersonality(next)
                                        }
                                    },
                                shape = RoundedCornerShape(50),
                                color = if (selected) palette.outgoingBubble else palette.sceneCardBg,
                                border = if (selected) null else BorderStroke(1.dp, palette.sceneCardBorder)
                            ) {
                                Text(
                                    text = vibe,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) palette.onOutgoingBubble else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Personality & Story multi-line box
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.sceneCardBg,
                        border = BorderStroke(1.dp, palette.sceneCardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Personality & opening vibe",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedCaption
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (form.personality.isEmpty()) {
                                    Text(
                                        text = "Warm, expressive, saves your favorite window seat…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.composerPlaceholder
                                    )
                                }
                                BasicTextField(
                                    value = form.personality,
                                    onValueChange = viewModel::updatePersonality,
                                    minLines = 3,
                                    maxLines = 5,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(palette.accentTeal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("editor_personality_input")
                                )
                            }
                        }
                    }

                    // Optional backstory box
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.sceneCardBg,
                        border = BorderStroke(1.dp, palette.sceneCardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Backstory & relationship (optional)",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedCaption
                            )
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (form.relationshipDetails.isEmpty()) {
                                    Text(
                                        text = "e.g., Cozy tea-house friend or close college buddy…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.composerPlaceholder
                                    )
                                }
                                BasicTextField(
                                    value = form.relationshipDetails,
                                    onValueChange = viewModel::updateRelationshipDetails,
                                    minLines = 2,
                                    maxLines = 4,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(palette.accentTeal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("editor_relationship_input")
                                )
                            }
                        }
                    }
                }

                // Preferences Card (Remember shared stories + Voice style)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = palette.sceneCardBg,
                    border = BorderStroke(1.dp, palette.sceneCardBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Remember shared stories",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Save favorite moments & allow warm check-ins",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedCaption
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Switch(
                                checked = form.checkInsEnabled,
                                onCheckedChange = viewModel::updateCheckInsEnabled,
                                modifier = Modifier.testTag("editor_checkins_switch")
                            )
                        }

                        HorizontalDivider(color = palette.divider)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSlangSheet = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("editor_voice_style_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Voice style",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = form.slangStyle,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.accentTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (form.errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = form.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Sticky Bottom Primary CTA: Create & start chatting ->
            Surface(
                color = palette.composerSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(color = palette.divider)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveCharacter { savedId ->
                                    onSaved(savedId, selectedSceneId)
                                }
                            },
                            enabled = canSave,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_companion_button"),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.outgoingBubble,
                                contentColor = palette.onOutgoingBubble
                            )
                        ) {
                            if (form.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(19.dp),
                                    color = palette.onOutgoingBubble,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Creating…")
                            } else {
                                Text(
                                    text = if (form.editingCharacterId == null) {
                                        "Create & start chatting"
                                    } else {
                                        "Save & return to chat"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Voice / Slang Style Picker Sheet
    if (showSlangSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSlangSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.headerSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${form.language.scriptLabel} Voice Styles",
                    style = MaterialTheme.typography.titleLarge
                )
                form.language.slangStyles.forEach { option ->
                    val selected = form.slangStyle == option.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                viewModel.updateSlangStyle(option.id)
                                showSlangSheet = false
                            },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) palette.memoryPillBg else palette.chipBg,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) palette.accentTeal else palette.chipBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = palette.accentTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "\"${option.sample}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedCaption
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showReportDialog) {
        ReportContentDialog(
            targetLabel = "Generated Portrait",
            snippet = "AI portrait generated for ${form.name.ifBlank { form.role.displayName }}",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                showReportDialog = false
                onReportGeneratedImage(reason, details)
            }
        )
    }
}

@Composable
private fun EditorSectionEyebrow(
    text: String,
    palette: ChatPalette
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp
        ),
        color = palette.mutedCaption
    )
}
