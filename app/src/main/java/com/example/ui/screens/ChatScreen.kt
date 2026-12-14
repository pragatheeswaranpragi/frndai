package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.CuratedCompanionPreset
import com.example.data.CharacterRole
import com.example.data.ChatMessage
import com.example.data.CompanionCharacter
import com.example.data.MessageSender
import com.example.data.SupportedLanguage
import com.example.data.UiState
import com.example.ui.components.CompanionAvatar
import com.example.ui.components.CrisisSupportCard
import com.example.ui.components.ReportContentDialog
import com.example.ui.screens.chat.AmbientSceneCard
import com.example.ui.screens.chat.ChatBubbleRow
import com.example.ui.screens.chat.ChatNarrationBanner
import com.example.ui.screens.chat.ChatSceneCatalog
import com.example.ui.screens.chat.ChatScenePickerSheetContent
import com.example.ui.screens.chat.ChatStoryHubSheetContent
import com.example.ui.screens.chat.CompanionPeekSheetContent
import com.example.ui.screens.chat.ComposerPlusSheetContent
import com.example.ui.screens.chat.MemorySavedPill
import com.example.ui.screens.chat.QuickCompanionSwitcherSheetContent
import com.example.ui.screens.chat.SensitiveMemoryPermissionCard
import com.example.ui.screens.chat.StreamingReplyBubble
import com.example.ui.screens.chat.TypingDotsBubble
import com.example.ui.theme.ChatPalette
import com.example.ui.theme.rememberChatPalette
import com.example.viewmodel.ChatViewModel
import java.util.Locale
import kotlinx.coroutines.launch

private data class QuickPromptChip(
    val icon: ImageVector,
    val label: String,
    val messageToSend: String
)

private fun quickPromptChipsFor(character: CompanionCharacter): List<QuickPromptChip> {
    val language = character.languageEnum()
    val role = character.roleEnum()
    if (role == CharacterRole.FATHER && language == SupportedLanguage.TAMIL) {
        return listOf(
            QuickPromptChip(Icons.Outlined.LocalCafe, "Saaptiya Appa?", "Appa, saaptiya? Office mudichittu ippo dhaan vandhen"),
            QuickPromptChip(Icons.Outlined.Mood, "Konjam tired pa", "Innaiku konjam tired ah irukku pa, enna panra?"),
            QuickPromptChip(Icons.Outlined.AutoAwesome, "Good news!", "Oru nalla news sollanum Appa!")
        )
    }
    if (role == CharacterRole.FRIEND && language == SupportedLanguage.TELUGU) {
        return listOf(
            QuickPromptChip(Icons.Outlined.LocalCafe, "Coffee break ra!", "Enti mama, full busy aipoyava? Coffee break teesko!"),
            QuickPromptChip(Icons.Outlined.ChatBubbleOutline, "Office scene cheppana?", "Eeroju office lo full scene aindi ra, cheppana?"),
            QuickPromptChip(Icons.Outlined.AutoAwesome, "Weekend plan?", "Weekend ki manchi movie or biryani plan cheddama?")
        )
    }
    if (role == CharacterRole.TEACHER && language == SupportedLanguage.HINDI) {
        return listOf(
            QuickPromptChip(Icons.Outlined.AutoAwesome, "Need clarity Sir", "Sir, career decision ko lekar thoda clarity chahiye thi"),
            QuickPromptChip(Icons.Outlined.Mood, "Productive day", "Aaj ka kaafi productive din raha, aapko update dena tha"),
            QuickPromptChip(Icons.Outlined.ChatBubbleOutline, "Help prioritize", "Thoda overwhelmed feel ho raha hai, kaise prioritize karoon?")
        )
    }
    return when (language) {
        SupportedLanguage.TAMIL -> listOf(
            QuickPromptChip(Icons.Outlined.LocalCafe, "Saaptiya?", "Hey enna panra? Saaptiya?"),
            QuickPromptChip(Icons.Outlined.Mood, "Konjam pesalama?", "Innaiku full tired da, konjam pesalama?"),
            QuickPromptChip(Icons.Outlined.AutoAwesome, "Weekend plan", "Weekend ku enna plan pannalam sollu")
        )
        SupportedLanguage.TELUGU -> listOf(
            QuickPromptChip(Icons.Outlined.LocalCafe, "Dinner ayinda?", "Enti sangathi? Dinner ayinda?"),
            QuickPromptChip(Icons.Outlined.Mood, "Konchem matladama?", "Eeroju full busy aipoyanu, konchem matladama?"),
            QuickPromptChip(Icons.Outlined.AutoAwesome, "Movie suggest chey", "Weekend ki manchi movie suggest chey")
        )
        SupportedLanguage.KANNADA -> listOf(
            QuickPromptChip(Icons.Outlined.LocalCafe, "Coffee aaytha?", "Yen samachara? Coffee aaytha?"),
            QuickPromptChip(Icons.Outlined.Mood, "Swalpa mathadona?", "Ivattu full hectic aithu, swalpa mathadona?"),
            QuickPromptChip(Icons.Outlined.AutoAwesome, "Weekend plan", "Weekend ge yenu plan madona helu")
        )
        SupportedLanguage.HINDI -> listOf(
            QuickPromptChip(Icons.Outlined.LocalCafe, "Khana khaya?", "Kya scene hai aaj? Khana khaya?"),
            QuickPromptChip(Icons.Outlined.Mood, "Thodi baat karein?", "Aaj ka din kaafi tiring tha, thodi baat karein?"),
            QuickPromptChip(Icons.Outlined.AutoAwesome, "Weekend plan", "Weekend ke liye koi accha plan bata")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    globalCheckInsEnabled: Boolean,
    allCharacters: List<CompanionCharacter>,
    initialSceneId: String? = null,
    onSceneChanged: (String) -> Unit = {},
    onOpenCharacterProfile: (String) -> Unit = {},
    onBack: () -> Unit,
    onEditCharacter: (String) -> Unit,
    onSwitchCharacter: (String) -> Unit,
    onSelectPreset: (CuratedCompanionPreset) -> Unit,
    onCreateNewCharacter: () -> Unit
) {
    BackHandler(onBack = onBack)

    val palette = rememberChatPalette()
    val characterState by viewModel.characterState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val memories by viewModel.memoriesState.collectAsStateWithLifecycle()
    val transient by viewModel.transient.collectAsStateWithLifecycle()

    val character = (characterState as? UiState.Success)?.data
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    var inputText by remember { mutableStateOf("") }
    var showManualCrisisCard by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showStoryHubSheet by remember { mutableStateOf(false) }
    var showScenePickerSheet by remember { mutableStateOf(false) }
    var showPlusToolsSheet by remember { mutableStateOf(false) }
    var showSwitcherSheet by remember { mutableStateOf(false) }
    var messageToReport by remember { mutableStateOf<ChatMessage?>(null) }
    var reportPortraitOpen by remember { mutableStateOf(false) }

    var selectedSceneId by remember(character?.id, initialSceneId) {
        mutableStateOf(
            initialSceneId
                ?: character?.let { ChatSceneCatalog.defaultSceneFor(it.roleEnum()).id }
                ?: ChatSceneCatalog.allScenes.first().id
        )
    }
    val activeScene = remember(selectedSceneId, character?.role) {
        ChatSceneCatalog.allScenes.firstOrNull { it.id == selectedSceneId }
            ?: character?.let { ChatSceneCatalog.defaultSceneFor(it.roleEnum()) }
            ?: ChatSceneCatalog.allScenes.first()
    }

    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                inputText = if (inputText.isBlank()) {
                    spoken.take(2000)
                } else {
                    "${inputText.trimEnd()} $spoken".take(2000)
                }
            }
        }
    }

    LaunchedEffect(transient.snackbarMessage) {
        transient.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(character?.id, messagesState) {
        if (character != null && messagesState is UiState.Success) {
            viewModel.triggerFirstGreetingIfEnabled(globalCheckInsEnabled)
        }
    }

    LaunchedEffect(
        messages.size,
        transient.streamingReply,
        transient.isSending,
        transient.recentlySavedMemoryNote
    ) {
        val totalItems = listState.layoutInfo.totalItemsCount
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val lastUserMessageId = remember(messages) {
        messages.lastOrNull { it.senderEnum() == MessageSender.USER }?.id
    }

    Scaffold(
        containerColor = palette.canvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ChatEditorialTopBar(
                character = character,
                palette = palette,
                onBack = onBack,
                onOpenProfile = {
                    if (character != null) {
                        onOpenCharacterProfile(character.id)
                    }
                },
                onOpenStoryHub = { if (character != null) showStoryHubSheet = true }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                // Pinned Crisis Support Card whenever crisis detected or requested
                AnimatedVisibility(visible = transient.showCrisisBanner || showManualCrisisCard) {
                    CrisisSupportCard(
                        compact = true,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        onDismiss = if (!transient.showCrisisBanner) {
                            { showManualCrisisCard = false }
                        } else null
                    )
                }

                // Sensitive Memory Permission Prompt Card
                AnimatedVisibility(visible = transient.pendingSensitiveMemory != null) {
                    transient.pendingSensitiveMemory?.let { proposal ->
                        SensitiveMemoryPermissionCard(
                            characterName = character?.name ?: "frndAI",
                            proposal = proposal,
                            palette = palette,
                            onApprove = viewModel::approveSensitiveMemory,
                            onDecline = viewModel::declineSensitiveMemory
                        )
                    }
                }

                // Message stream
                Box(modifier = Modifier.weight(1f)) {
                    when (messagesState) {
                        is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = palette.accentTeal)
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (messagesState as UiState.Error).message,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        is UiState.Success -> {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    horizontal = 16.dp,
                                    vertical = 14.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (character != null) {
                                    item(key = "ambient_scene_card") {
                                        AmbientSceneCard(
                                            scene = activeScene,
                                            character = character,
                                            palette = palette,
                                            onClick = { showScenePickerSheet = true }
                                        )
                                    }

                                    item(key = "narration_banner") {
                                        val narration = String.format(
                                            Locale.getDefault(),
                                            activeScene.narrationTemplate,
                                            character.name
                                        )
                                        ChatNarrationBanner(
                                            text = "$narration (AI Companion)",
                                            palette = palette
                                        )
                                    }
                                }

                                items(messages, key = { it.id }) { msg ->
                                    ChatBubbleRow(
                                        message = msg,
                                        palette = palette,
                                        isLatestUserMessage = msg.id == lastUserMessageId,
                                        onRetry = { viewModel.retryFailedMessage(msg) },
                                        onReport = { messageToReport = msg },
                                        onSaveMoment = { viewModel.saveMomentToTimeline(msg) }
                                    )
                                }

                                // Centered inline Memory Saved mint pill
                                transient.recentlySavedMemoryNote?.let { savedNote ->
                                    item(key = "inline_memory_saved_pill") {
                                        MemorySavedPill(
                                            note = savedNote,
                                            palette = palette,
                                            onDismiss = viewModel::dismissRecentlySavedNote
                                        )
                                    }
                                }

                                // Live streaming reply or typing dots
                                if (transient.streamingReply != null) {
                                    item(key = "streaming_reply") {
                                        StreamingReplyBubble(
                                            text = transient.streamingReply ?: "",
                                            palette = palette
                                        )
                                    }
                                } else if (transient.isSending) {
                                    item(key = "typing_indicator") {
                                        TypingDotsBubble(
                                            companionName = character?.name ?: "Companion",
                                            palette = palette
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline error bar
                AnimatedVisibility(visible = transient.errorMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = transient.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Docked Quick Chips + Composer Bar
                ChatBottomDock(
                    character = character,
                    inputText = inputText,
                    isSending = transient.isSending,
                    palette = palette,
                    onInputChange = { inputText = it.take(2000) },
                    onQuickPromptClick = { prompt ->
                        if (!transient.isSending) {
                            viewModel.sendMessage(prompt)
                        }
                    },
                    onOpenPlusTools = { showPlusToolsSheet = true },
                    onVoiceClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                            )
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                            putExtra(
                                RecognizerIntent.EXTRA_PROMPT,
                                "Speak to ${character?.name ?: "your companion"}"
                            )
                        }
                        try {
                            voiceInputLauncher.launch(intent)
                        } catch (_: ActivityNotFoundException) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Voice input isn't available on this device.")
                            }
                        }
                    },
                    onSendClick = {
                        val toSend = inputText.trim()
                        if (toSend.isNotEmpty()) {
                            inputText = ""
                            viewModel.sendMessage(toSend)
                        }
                    }
                )
            }
        }
    }

    // Companion Info Peek Sheet (from tapping centered avatar/name)
    if (showProfileSheet && character != null) {
        val charMemoriesCount = memories.count { it.characterId.isBlank() || it.characterId == character.id }
        ModalBottomSheet(
            onDismissRequest = { showProfileSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.headerSurface
        ) {
            CompanionPeekSheetContent(
                character = character,
                activeMemoriesCount = charMemoriesCount,
                palette = palette,
                onSwitchCompanion = {
                    showProfileSheet = false
                    showSwitcherSheet = true
                },
                onEdit = {
                    showProfileSheet = false
                    onEditCharacter(character.id)
                },
                onReportPortrait = {
                    showProfileSheet = false
                    reportPortraitOpen = true
                }
            )
        }
    }

    // Story & Tools Hub Sheet (from tapping top-right book circle icon)
    if (showStoryHubSheet && character != null) {
        ModalBottomSheet(
            onDismissRequest = { showStoryHubSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.headerSurface
        ) {
            ChatStoryHubSheetContent(
                character = character,
                currentScene = activeScene,
                memories = memories,
                canRequestCheckIn = character.checkInsEnabled && globalCheckInsEnabled,
                isSending = transient.isSending,
                palette = palette,
                onChangeScene = {
                    showStoryHubSheet = false
                    showScenePickerSheet = true
                },
                onSwitchCompanion = {
                    showStoryHubSheet = false
                    showSwitcherSheet = true
                },
                onEditCharacter = {
                    showStoryHubSheet = false
                    onEditCharacter(character.id)
                },
                onRequestCheckIn = {
                    showStoryHubSheet = false
                    viewModel.requestCheckIn(isFirstGreeting = false)
                },
                onToggleCrisisSupport = {
                    showStoryHubSheet = false
                    showManualCrisisCard = !showManualCrisisCard
                }
            )
        }
    }

    // Composer '+' Quick Actions Sheet
    if (showPlusToolsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlusToolsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.headerSurface
        ) {
            ComposerPlusSheetContent(
                characterName = character?.name ?: "Companion",
                canRequestCheckIn = character != null && character.checkInsEnabled && globalCheckInsEnabled,
                isSending = transient.isSending,
                palette = palette,
                onInsertActionTemplate = {
                    showPlusToolsSheet = false
                    val trimmed = inputText.trim()
                    inputText = if (trimmed.isEmpty()) {
                        "*smiles warmly* "
                    } else {
                        "*$trimmed*"
                    }
                },
                onChangeScene = {
                    showPlusToolsSheet = false
                    showScenePickerSheet = true
                },
                onRequestCheckIn = {
                    showPlusToolsSheet = false
                    viewModel.requestCheckIn(isFirstGreeting = false)
                },
                onSwitchCompanion = {
                    showPlusToolsSheet = false
                    showSwitcherSheet = true
                },
                onToggleCrisisSupport = {
                    showPlusToolsSheet = false
                    showManualCrisisCard = !showManualCrisisCard
                }
            )
        }
    }

    // Scene Picker Sheet
    if (showScenePickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showScenePickerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.headerSurface
        ) {
            ChatScenePickerSheetContent(
                selectedSceneId = activeScene.id,
                palette = palette,
                onSelectScene = { picked ->
                    selectedSceneId = picked.id
                    onSceneChanged(picked.id)
                    showScenePickerSheet = false
                }
            )
        }
    }

    // Quick Companion Switcher Sheet
    if (showSwitcherSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSwitcherSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.headerSurface
        ) {
            QuickCompanionSwitcherSheetContent(
                currentCharacterId = character?.id,
                allCharacters = allCharacters,
                palette = palette,
                onSelectCharacter = { targetId ->
                    showSwitcherSheet = false
                    if (targetId != character?.id) {
                        onSwitchCharacter(targetId)
                    }
                },
                onSelectPreset = { preset ->
                    showSwitcherSheet = false
                    onSelectPreset(preset)
                },
                onCreateNew = {
                    showSwitcherSheet = false
                    onCreateNewCharacter()
                }
            )
        }
    }

    messageToReport?.let { msg ->
        ReportContentDialog(
            targetLabel = "Message",
            snippet = msg.text,
            onDismiss = { messageToReport = null },
            onSubmit = { reason, details ->
                viewModel.submitReport(
                    targetType = "MESSAGE",
                    messageId = msg.id,
                    reason = reason,
                    details = details,
                    contentSnippet = msg.text
                )
                messageToReport = null
            }
        )
    }

    if (reportPortraitOpen && character != null) {
        ReportContentDialog(
            targetLabel = "${character.name}'s Portrait",
            snippet = "AI portrait for ${character.name}",
            onDismiss = { reportPortraitOpen = false },
            onSubmit = { reason, details ->
                viewModel.submitReport(
                    targetType = "IMAGE",
                    messageId = null,
                    reason = reason,
                    details = details,
                    contentSnippet = "Companion portrait for ${character.name}"
                )
                reportPortraitOpen = false
            }
        )
    }
}

@Composable
private fun ChatEditorialTopBar(
    character: CompanionCharacter?,
    palette: ChatPalette,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenStoryHub: () -> Unit
) {
    Surface(
        color = palette.headerSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                // Left back chevron
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(48.dp)
                        .testTag("chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back to companions",
                        tint = palette.accentTeal,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Centered avatar + live dot + companion name ›
                if (character != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenProfile)
                            .padding(horizontal = 14.dp, vertical = 2.dp)
                            .testTag("chat_companion_header")
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            CompanionAvatar(
                                name = character.name,
                                role = character.roleEnum(),
                                avatarBase64 = character.avatarBase64,
                                size = 46.dp
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(palette.onlineDot)
                                    .border(2.dp, palette.headerSurface, CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = character.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open companion profile",
                                tint = palette.mutedCaption,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Chat",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Right circular book / story hub icon button
                IconButton(
                    onClick = onOpenStoryHub,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .testTag("chat_story_hub_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(palette.iconCircleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = "Open story, memories, and chat tools",
                            tint = palette.onIconCircle,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.divider, thickness = 1.dp)
        }
    }
}

@Composable
private fun ChatBottomDock(
    character: CompanionCharacter?,
    inputText: String,
    isSending: Boolean,
    palette: ChatPalette,
    onInputChange: (String) -> Unit,
    onQuickPromptClick: (String) -> Unit,
    onOpenPlusTools: () -> Unit,
    onVoiceClick: () -> Unit,
    onSendClick: () -> Unit
) {
    val quickChips = remember(character?.id, character?.role, character?.language) {
        character?.let { quickPromptChipsFor(it) }.orEmpty()
    }
    var isFocused by remember { mutableStateOf(false) }
    val canSend = inputText.isNotBlank() && !isSending

    Surface(
        color = palette.composerSurface,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = palette.divider, thickness = 1.dp)

            // Quick action & starter chips row
            if (quickChips.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(quickChips) { idx, chip ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !isSending) {
                                    onQuickPromptClick(chip.messageToSend)
                                }
                                .testTag("chat_starter_$idx"),
                            shape = RoundedCornerShape(50),
                            color = palette.chipBg,
                            border = BorderStroke(1.dp, palette.chipBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = chip.icon,
                                    contentDescription = null,
                                    tint = palette.accentTeal,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = chip.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.onChip,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Composer bar: (+)  [ Say or *do* something...  (mic) ]  (↑)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp, top = if (quickChips.isEmpty()) 10.dp else 2.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onOpenPlusTools,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_plus_tools_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(palette.iconCircleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Open chat actions",
                            tint = palette.onIconCircle,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = palette.composerFieldBg,
                    border = BorderStroke(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = if (isFocused) palette.composerFieldFocusedBorder else palette.composerFieldBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "Say or *do* something…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.composerPlaceholder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = onInputChange,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(palette.accentTeal),
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isFocused = it.isFocused }
                                    .testTag("chat_message_input")
                            )
                        }

                        IconButton(
                            onClick = onVoiceClick,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("chat_voice_input_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Voice input",
                                tint = palette.mutedCaption,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSendClick,
                    enabled = canSend,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (canSend) palette.sendActiveBg else palette.sendDisabledBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Send message",
                            tint = palette.onSend,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
