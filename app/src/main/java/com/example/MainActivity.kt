package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.SaathiAiService
import com.example.data.CharacterRole
import com.example.data.MemoryCategory
import com.example.data.SaathiRepository
import com.example.data.SupportedLanguage
import com.example.data.UiState
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CharacterEditorScreen
import com.example.ui.screens.CharacterProfileScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CompanionsScreen
import com.example.ui.screens.MemoriesScreen
import com.example.ui.screens.OnboardingDisclosureScreen
import com.example.ui.screens.SafetySettingsScreen
import com.example.ui.screens.chat.ChatSceneCatalog
import com.example.ui.screens.chat.ScenePreferencesStore
import com.example.ui.theme.SaathiTheme
import com.example.ui.theme.rememberChatPalette
import com.example.viewmodel.CharacterEditorViewModel
import com.example.viewmodel.ChatViewModel
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SaathiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FrndAiAppRoot()
                }
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CHATS("Chats", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_companions"),
    CREATE("Create", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_create"),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_safety")
}

private sealed interface ActiveScreen {
    data object Tabs : ActiveScreen
    data class Chat(val characterId: String) : ActiveScreen
    data class CharacterProfile(val characterId: String) : ActiveScreen
    data object Memories : ActiveScreen
    data class Editor(
        val characterId: String? = null,
        val starterRole: CharacterRole? = null,
        val initialSceneId: String? = null,
        val returnToProfileId: String? = null
    ) : ActiveScreen
}

@Composable
private fun FrndAiAppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ })
    } else {
        key(user.uid) {
            AuthenticatedFrndAiApp(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Friend"
            )
        }
    }
}

@Composable
private fun AuthenticatedFrndAiApp(
    currentUserId: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val repository = remember(currentUserId) {
        val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
        SaathiRepository(db)
    }
    val aiService = remember { SaathiAiService() }
    val sceneStore = remember(appContext) { ScenePreferencesStore(appContext) }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_$currentUserId",
        factory = MainViewModel.provideFactory(repository, currentUserId)
    )

    val profileState by mainViewModel.userProfileState.collectAsStateWithLifecycle()
    val charactersState by mainViewModel.charactersState.collectAsStateWithLifecycle()
    val memoriesState by mainViewModel.memoriesState.collectAsStateWithLifecycle()
    val actionMessage by mainViewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by mainViewModel.isBusy.collectAsStateWithLifecycle()

    var pendingOpenCreateAfterOnboarding by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearActionMessage()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is UiState.Error -> {
            OnboardingDisclosureScreen(
                displayName = userDisplayName,
                isSaving = isBusy,
                errorMessage = pState.message,
                onComplete = { lang, checkIns, startWithCreate ->
                    pendingOpenCreateAfterOnboarding = startWithCreate
                    mainViewModel.completeOnboarding(lang, checkIns)
                }
            )
        }

        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.ageConfirmed || !profile.aiDisclosureAccepted) {
                OnboardingDisclosureScreen(
                    displayName = profile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName,
                    isSaving = isBusy,
                    errorMessage = actionMessage,
                    onComplete = { lang, checkIns, startWithCreate ->
                        pendingOpenCreateAfterOnboarding = startWithCreate
                        mainViewModel.completeOnboarding(lang, checkIns)
                    }
                )
            } else {
                var selectedTab by remember { mutableStateOf(MainTab.CHATS) }
                var activeScreen by remember {
                    mutableStateOf<ActiveScreen>(
                        if (pendingOpenCreateAfterOnboarding) {
                            pendingOpenCreateAfterOnboarding = false
                            ActiveScreen.Editor()
                        } else {
                            ActiveScreen.Tabs
                        }
                    )
                }
                var lastActiveCharacterId by remember { mutableStateOf<String?>(null) }
                var characterScenes by remember { mutableStateOf(sceneStore.getAll()) }
                var favoriteCharacterIds by remember { mutableStateOf<Set<String>>(emptySet()) }

                val characters = (charactersState as? UiState.Success)?.data.orEmpty()
                val allMemories = (memoriesState as? UiState.Success)?.data.orEmpty()
                val memoriesCount = allMemories.size
                val preferredLang = SupportedLanguage.fromRaw(profile.preferredLanguage)

                val updateSceneFor: (String, String) -> Unit = { charId, sceneId ->
                    sceneStore.saveScene(charId, sceneId)
                    characterScenes = characterScenes + (charId to sceneId)
                }

                val openChatFor: (String) -> Unit = { charId ->
                    lastActiveCharacterId = charId
                    activeScreen = ActiveScreen.Chat(charId)
                }

                AnimatedContent(
                    targetState = activeScreen,
                    transitionSpec = {
                        val enteringDetail = initialState is ActiveScreen.Tabs && targetState !is ActiveScreen.Tabs
                        if (enteringDetail) {
                            (slideInHorizontally(tween(230)) { it / 3 } + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(tween(230)) { -it / 6 } + fadeOut(tween(170)))
                        } else {
                            (slideInHorizontally(tween(230)) { -it / 4 } + fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(tween(230)) { it / 3 } + fadeOut(tween(170)))
                        }
                    },
                    label = "root_screen_transition"
                ) { screen ->
                    when (screen) {
                        is ActiveScreen.Chat -> {
                            val chatViewModel: ChatViewModel = viewModel(
                                key = "chat_${currentUserId}_${screen.characterId}",
                                factory = ChatViewModel.provideFactory(
                                    repository = repository,
                                    aiService = aiService,
                                    currentUserId = currentUserId,
                                    characterId = screen.characterId
                                )
                            )
                            ChatScreen(
                                viewModel = chatViewModel,
                                globalCheckInsEnabled = profile.proactiveCheckInsEnabled,
                                allCharacters = characters,
                                initialSceneId = characterScenes[screen.characterId],
                                onSceneChanged = { newSceneId ->
                                    updateSceneFor(screen.characterId, newSceneId)
                                },
                                onOpenCharacterProfile = { charId ->
                                    activeScreen = ActiveScreen.CharacterProfile(charId)
                                },
                                onBack = { activeScreen = ActiveScreen.Tabs },
                                onEditCharacter = { charId ->
                                    activeScreen = ActiveScreen.Editor(
                                        characterId = charId,
                                        initialSceneId = characterScenes[charId]
                                    )
                                },
                                onSwitchCharacter = { targetId ->
                                    openChatFor(targetId)
                                },
                                onSelectPreset = { preset ->
                                    mainViewModel.selectOrCreatePreset(preset) { newId ->
                                        openChatFor(newId)
                                    }
                                },
                                onCreateNewCharacter = {
                                    activeScreen = ActiveScreen.Editor()
                                }
                            )
                        }

                        is ActiveScreen.CharacterProfile -> {
                            val targetChar = characters.firstOrNull { it.id == screen.characterId }
                            if (targetChar == null) {
                                LaunchedEffect(screen.characterId) {
                                    activeScreen = ActiveScreen.Tabs
                                }
                            } else {
                                val activeScene = ChatSceneCatalog.byId(characterScenes[targetChar.id])
                                    ?: ChatSceneCatalog.defaultSceneFor(targetChar.roleEnum())
                                CharacterProfileScreen(
                                    character = targetChar,
                                    activeScene = activeScene,
                                    memories = allMemories,
                                    onBackToChat = { openChatFor(targetChar.id) },
                                    onStartVoiceChat = { openChatFor(targetChar.id) },
                                    onEditCharacter = {
                                        activeScreen = ActiveScreen.Editor(
                                            characterId = targetChar.id,
                                            initialSceneId = activeScene.id,
                                            returnToProfileId = targetChar.id
                                        )
                                    },
                                    onChangeScene = { picked ->
                                        updateSceneFor(targetChar.id, picked.id)
                                    },
                                    onAddMemoryFact = { fact ->
                                        mainViewModel.addManualMemory(
                                            characterId = targetChar.id,
                                            characterName = targetChar.name,
                                            category = MemoryCategory.PREFERENCES,
                                            factText = fact,
                                            sensitive = false
                                        )
                                    },
                                    onDeleteMemory = mainViewModel::deleteMemory,
                                    onReportPortrait = { reason, details ->
                                        mainViewModel.submitReport(
                                            targetType = "IMAGE",
                                            characterId = targetChar.id,
                                            messageId = null,
                                            reason = reason,
                                            details = details,
                                            contentSnippet = "Companion profile portrait for ${targetChar.name}"
                                        )
                                    }
                                )
                            }
                        }

                        is ActiveScreen.Memories -> {
                            BackHandler { activeScreen = ActiveScreen.Tabs }
                            val palette = rememberChatPalette()
                            Column(modifier = Modifier.fillMaxSize()) {
                                Surface(
                                    color = palette.headerSurface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.statusBarsPadding()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { activeScreen = ActiveScreen.Tabs }
                                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                                    .testTag("memories_back_button"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                                    contentDescription = "Back",
                                                    tint = palette.accentTeal,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = "Back",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = palette.accentTeal
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = palette.divider)
                                    }
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    MemoriesScreen(
                                        memoriesState = memoriesState,
                                        onAddMemory = { category, fact, sensitive ->
                                            mainViewModel.addManualMemory(
                                                characterId = "",
                                                characterName = "",
                                                category = category,
                                                factText = fact,
                                                sensitive = sensitive
                                            )
                                        },
                                        onUpdateMemory = mainViewModel::updateMemory,
                                        onDeleteMemory = mainViewModel::deleteMemory,
                                        onDeleteAllMemories = mainViewModel::deleteAllMemories
                                    )
                                }
                            }
                        }

                        is ActiveScreen.Editor -> {
                            val editorKey = "editor_${currentUserId}_${screen.characterId ?: "new_${screen.starterRole?.name}"}"
                            val editorViewModel: CharacterEditorViewModel = viewModel(
                                key = editorKey,
                                factory = CharacterEditorViewModel.provideFactory(repository, aiService)
                            )
                            val existing = screen.characterId?.let { id ->
                                characters.firstOrNull { it.id == id }
                            }
                            CharacterEditorScreen(
                                viewModel = editorViewModel,
                                existingCharacter = existing,
                                initialRole = screen.starterRole,
                                initialSceneId = screen.initialSceneId,
                                defaultLanguage = preferredLang,
                                onBack = {
                                    if (screen.returnToProfileId != null) {
                                        activeScreen = ActiveScreen.CharacterProfile(screen.returnToProfileId)
                                    } else {
                                        activeScreen = ActiveScreen.Tabs
                                    }
                                },
                                onSaved = { savedId, chosenSceneId ->
                                    updateSceneFor(savedId, chosenSceneId)
                                    openChatFor(savedId)
                                },
                                onReportGeneratedImage = { reason, details ->
                                    mainViewModel.submitReport(
                                        targetType = "IMAGE",
                                        characterId = screen.characterId ?: "draft_character",
                                        messageId = null,
                                        reason = reason,
                                        details = details,
                                        contentSnippet = "AI generated companion portrait"
                                    )
                                }
                            )
                        }

                        is ActiveScreen.Tabs -> {
                            val palette = rememberChatPalette()
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val useRail = maxWidth >= 700.dp

                                Scaffold(
                                    containerColor = palette.canvas,
                                    contentWindowInsets = WindowInsets.safeDrawing,
                                    snackbarHost = { SnackbarHost(snackbarHostState) },
                                    bottomBar = {
                                        if (!useRail) {
                                            Column {
                                                HorizontalDivider(color = palette.divider)
                                                NavigationBar(
                                                    containerColor = palette.headerSurface,
                                                    tonalElevation = 0.dp
                                                ) {
                                                    MainTab.entries.forEach { tab ->
                                                        val selected = selectedTab == tab
                                                        NavigationBarItem(
                                                            selected = selected,
                                                            onClick = {
                                                                if (tab == MainTab.CREATE) {
                                                                    activeScreen = ActiveScreen.Editor()
                                                                } else {
                                                                    selectedTab = tab
                                                                }
                                                            },
                                                            icon = {
                                                                Icon(
                                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                    contentDescription = tab.label
                                                                )
                                                            },
                                                            label = { Text(tab.label) },
                                                            colors = NavigationBarItemDefaults.colors(
                                                                selectedIconColor = palette.accentTeal,
                                                                selectedTextColor = palette.accentTeal,
                                                                indicatorColor = palette.memoryPillBg,
                                                                unselectedIconColor = palette.mutedCaption,
                                                                unselectedTextColor = palette.mutedCaption
                                                            ),
                                                            modifier = Modifier.testTag(tab.testTag)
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
                                    ) {
                                        if (useRail) {
                                            NavigationRail(
                                                containerColor = palette.headerSurface,
                                                modifier = Modifier.fillMaxHeight()
                                            ) {
                                                MainTab.entries.forEach { tab ->
                                                    val selected = selectedTab == tab
                                                    NavigationRailItem(
                                                        selected = selected,
                                                        onClick = {
                                                            if (tab == MainTab.CREATE) {
                                                                activeScreen = ActiveScreen.Editor()
                                                            } else {
                                                                selectedTab = tab
                                                            }
                                                        },
                                                        icon = {
                                                            Icon(
                                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                                contentDescription = tab.label
                                                            )
                                                        },
                                                        label = { Text(tab.label) },
                                                        modifier = Modifier.testTag(tab.testTag)
                                                    )
                                                }
                                            }
                                        }

                                        Box(modifier = Modifier.weight(1f)) {
                                            Crossfade(
                                                targetState = selectedTab,
                                                animationSpec = tween(200),
                                                label = "tab_crossfade"
                                            ) { tab ->
                                                when (tab) {
                                                    MainTab.CHATS, MainTab.CREATE -> {
                                                        CompanionsScreen(
                                                            charactersState = charactersState,
                                                            memoriesCount = memoriesCount,
                                                            activeCharacterId = lastActiveCharacterId,
                                                            characterScenes = characterScenes,
                                                            favoriteCharacterIds = favoriteCharacterIds,
                                                            isBusy = isBusy,
                                                            onToggleFavorite = { charId ->
                                                                favoriteCharacterIds = if (charId in favoriteCharacterIds) {
                                                                    favoriteCharacterIds - charId
                                                                } else {
                                                                    favoriteCharacterIds + charId
                                                                }
                                                            },
                                                            onOpenMemories = {
                                                                activeScreen = ActiveScreen.Memories
                                                            },
                                                            onOpenChat = { charId ->
                                                                openChatFor(charId)
                                                            },
                                                            onOpenProfile = { charId ->
                                                                activeScreen = ActiveScreen.CharacterProfile(charId)
                                                            },
                                                            onSelectPlacePreset = { preset, scene ->
                                                                mainViewModel.selectOrCreatePreset(preset) { newId ->
                                                                    updateSceneFor(newId, scene.id)
                                                                    openChatFor(newId)
                                                                }
                                                            },
                                                            onCreateCharacter = { starterRole ->
                                                                activeScreen = ActiveScreen.Editor(
                                                                    characterId = null,
                                                                    starterRole = starterRole
                                                                )
                                                            },
                                                            onEditCharacter = { charId ->
                                                                activeScreen = ActiveScreen.Editor(
                                                                    characterId = charId,
                                                                    initialSceneId = characterScenes[charId]
                                                                )
                                                            },
                                                            onDeleteCharacter = { deletedId ->
                                                                if (lastActiveCharacterId == deletedId) {
                                                                    lastActiveCharacterId = null
                                                                }
                                                                favoriteCharacterIds = favoriteCharacterIds - deletedId
                                                                mainViewModel.deleteCharacter(deletedId)
                                                            },
                                                            onReportPortrait = { charId, reason, details ->
                                                                mainViewModel.submitReport(
                                                                    targetType = "IMAGE",
                                                                    characterId = charId,
                                                                    messageId = null,
                                                                    reason = reason,
                                                                    details = details,
                                                                    contentSnippet = "Companion profile portrait"
                                                                )
                                                            }
                                                        )
                                                    }

                                                    MainTab.SETTINGS -> {
                                                        SafetySettingsScreen(
                                                            userProfile = profile,
                                                            memoriesCount = memoriesCount,
                                                            isBusy = isBusy,
                                                            onOpenMemories = {
                                                                activeScreen = ActiveScreen.Memories
                                                            },
                                                            onUpdatePreferences = mainViewModel::updatePreferences,
                                                            onSignOut = {
                                                                signOutUser(credentialManager, scope)
                                                            },
                                                            onDeleteAccount = {
                                                                mainViewModel.deleteAccount {
                                                                    signOutUser(credentialManager, scope)
                                                                }
                                                            }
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
                }
            }
        }
    }
}
