package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.CuratedCompanionCatalog
import com.example.ai.CuratedCompanionPreset
import com.example.data.CharacterRole
import com.example.data.CompanionCharacter
import com.example.data.UiState
import com.example.ui.components.CompanionAvatar
import com.example.ui.components.ReportContentDialog
import com.example.ui.screens.chat.ChatSceneCatalog
import com.example.ui.screens.chat.ChatScenePreset
import com.example.ui.screens.chat.StorybookSceneCanvas
import com.example.ui.theme.ChatPalette
import com.example.ui.theme.rememberChatPalette
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class HomeFilterTab(val label: String, val icon: ImageVector) {
    ALL("All", Icons.Outlined.ChatBubbleOutline),
    ROLEPLAY("Roleplay", Icons.Outlined.Explore),
    FAVORITES("Favorites", Icons.Outlined.FavoriteBorder)
}

private data class LivePlaceCardModel(
    val scene: ChatScenePreset,
    val preset: CuratedCompanionPreset,
    val hostLine: String
)

@Composable
fun CompanionsScreen(
    charactersState: UiState<List<CompanionCharacter>>,
    memoriesCount: Int,
    activeCharacterId: String?,
    characterScenes: Map<String, String>,
    favoriteCharacterIds: Set<String>,
    isBusy: Boolean,
    onToggleFavorite: (String) -> Unit,
    onOpenMemories: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onSelectPlacePreset: (CuratedCompanionPreset, ChatScenePreset) -> Unit,
    onCreateCharacter: (CharacterRole?) -> Unit,
    onEditCharacter: (String) -> Unit,
    onDeleteCharacter: (String) -> Unit,
    onReportPortrait: (characterId: String, reason: String, details: String) -> Unit
) {
    val palette = rememberChatPalette()
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(HomeFilterTab.ALL) }
    var characterToDelete by remember { mutableStateOf<CompanionCharacter?>(null) }
    var characterPortraitToReport by remember { mutableStateOf<CompanionCharacter?>(null) }

    val livePlaces = remember {
        val presets = CuratedCompanionCatalog.featuredPresets
        val scenes = ChatSceneCatalog.allScenes
        listOf(
            LivePlaceCardModel(
                scene = scenes[0], // Matcha & Chai Café
                preset = presets[1], // Kiran (Friend)
                hostLine = "With ${presets[1].name} · Rainy"
            ),
            LivePlaceCardModel(
                scene = scenes[1], // Cloud Sea Skyship
                preset = presets[3], // Karthik Anna (Brother)
                hostLine = "With ${presets[3].name} · Golden"
            ),
            LivePlaceCardModel(
                scene = scenes[2], // Rooftop Deck
                preset = presets[4], // Ananya (Friend)
                hostLine = "${presets[4].name} · Stars"
            ),
            LivePlaceCardModel(
                scene = scenes[3], // Filter Coffee Veranda
                preset = presets[0], // Appa (Father)
                hostLine = "${presets[0].name} · Morning"
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentAlignment = Alignment.TopCenter
    ) {
        when (charactersState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accentTeal)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Could not load your chats",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = charactersState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                val allCharacters = charactersState.data
                val query = searchQuery.trim()

                val filteredPlaces = remember(livePlaces, query) {
                    if (query.isEmpty()) livePlaces
                    else livePlaces.filter {
                        it.scene.title.contains(query, ignoreCase = true) ||
                            it.scene.subtitle.contains(query, ignoreCase = true) ||
                            it.preset.name.contains(query, ignoreCase = true) ||
                            it.preset.tagline.contains(query, ignoreCase = true)
                    }
                }

                val filteredCharacters = remember(allCharacters, query, activeFilter, favoriteCharacterIds, characterScenes) {
                    allCharacters.filter { char ->
                        val favMatch = activeFilter != HomeFilterTab.FAVORITES || char.id in favoriteCharacterIds
                        val scene = ChatSceneCatalog.byId(characterScenes[char.id])
                            ?: ChatSceneCatalog.defaultSceneFor(char.roleEnum())
                        val queryMatch = query.isEmpty() ||
                            char.name.contains(query, ignoreCase = true) ||
                            char.roleEnum().displayName.contains(query, ignoreCase = true) ||
                            char.languageEnum().scriptLabel.contains(query, ignoreCase = true) ||
                            scene.title.contains(query, ignoreCase = true) ||
                            (char.lastMessagePreview?.contains(query, ignoreCase = true) == true)
                        favMatch && queryMatch
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 12.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Top Brand Row: FrndAI  [4 places]     (memories) (new chat)
                    item(key = "chats_home_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "FrndAI",
                                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.memoryPillBg
                                ) {
                                    Text(
                                        text = "${livePlaces.size} places",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.onMemoryPill,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onOpenMemories,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("companions_memories_pill")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(palette.iconCircleBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Psychology,
                                            contentDescription = "Open Memory Vault ($memoriesCount memories)",
                                            tint = palette.onIconCircle,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onCreateCharacter(null) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("create_companion_fab")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(palette.iconCircleBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.EditNote,
                                            contentDescription = "Create new friend",
                                            tint = palette.onIconCircle,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Search Pill Bar
                    item(key = "chats_home_search") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(50),
                            color = palette.chipBg,
                            border = BorderStroke(1.dp, palette.chipBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = palette.mutedCaption,
                                    modifier = Modifier.size(19.dp)
                                )
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search characters, places, or stories",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.composerPlaceholder,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it.take(80) },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(palette.accentTeal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("chats_search_input")
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear search",
                                            tint = palette.mutedCaption,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Filter Pills Row: All | Roleplay | Favorites
                    item(key = "chats_home_filters") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HomeFilterTab.entries.forEach { tab ->
                                val selected = activeFilter == tab
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { activeFilter = tab }
                                        .testTag("home_filter_${tab.name.lowercase()}"),
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) palette.outgoingBubble else palette.chipBg,
                                    border = if (selected) null else BorderStroke(1.dp, palette.chipBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = null,
                                            tint = if (selected) palette.onOutgoingBubble else palette.onChip,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (selected) palette.onOutgoingBubble else palette.onChip,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // STEP INTO A PLACE Section (shown on All & Roleplay)
                    if (activeFilter != HomeFilterTab.FAVORITES && filteredPlaces.isNotEmpty()) {
                        item(key = "places_section_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Explore,
                                        contentDescription = null,
                                        tint = palette.accentTeal,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "STEP INTO A PLACE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = palette.mutedCaption
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = palette.memoryPillBg
                                ) {
                                    Text(
                                        text = "${filteredPlaces.size} live scenes",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.onMemoryPill,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Featured 2-column visual place cards (top 2)
                        val featuredTwo = filteredPlaces.take(2)
                        item(key = "places_featured_row") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                featuredTwo.forEach { place ->
                                    val matchingChar = allCharacters.firstOrNull { char ->
                                        char.roleEnum() == place.preset.role &&
                                            char.languageEnum() == place.preset.language &&
                                            char.name.equals(place.preset.name, ignoreCase = true)
                                    }
                                    FeaturedPlaceCard(
                                        place = place,
                                        avatarBase64 = matchingChar?.avatarBase64,
                                        palette = palette,
                                        enabled = !isBusy,
                                        onClick = { onSelectPlacePreset(place.preset, place.scene) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (featuredTwo.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                        // Compact 2-column place pills (remaining 2)
                        val compactRest = filteredPlaces.drop(2)
                        if (compactRest.isNotEmpty()) {
                            item(key = "places_compact_row") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    compactRest.take(2).forEach { place ->
                                        CompactPlacePillCard(
                                            place = place,
                                            palette = palette,
                                            enabled = !isBusy,
                                            onClick = { onSelectPlacePreset(place.preset, place.scene) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (compactRest.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // CHARACTER CHATS Section Header
                    item(key = "character_chats_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CHARACTER CHATS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = palette.mutedCaption
                            )
                            Text(
                                text = "${filteredCharacters.size} ${if (filteredCharacters.size == 1) "friend" else "friends"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedCaption
                            )
                        }
                    }

                    if (filteredCharacters.isEmpty()) {
                        item(key = "empty_character_chats") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = palette.sceneCardBg,
                                border = BorderStroke(1.dp, palette.sceneCardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = when {
                                            activeFilter == HomeFilterTab.FAVORITES -> "No favorites yet"
                                            query.isNotEmpty() -> "No matching characters"
                                            else -> "Start your first conversation"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            activeFilter == HomeFilterTab.FAVORITES -> "Tap the menu on any character chat to mark them as a favorite."
                                            query.isNotEmpty() -> "Try another search word or create a new friend."
                                            else -> "Step into any live place above or design your own AI friend."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.mutedCaption
                                    )
                                    Button(
                                        onClick = { onCreateCharacter(null) },
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.outgoingBubble,
                                            contentColor = palette.onOutgoingBubble
                                        ),
                                        modifier = Modifier.testTag("empty_create_friend_button")
                                    ) {
                                        Text("Create new friend")
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredCharacters, key = { it.id }) { character ->
                            val scene = ChatSceneCatalog.byId(characterScenes[character.id])
                                ?: ChatSceneCatalog.defaultSceneFor(character.roleEnum())
                            val isFavorite = character.id in favoriteCharacterIds
                            CharacterChatListRow(
                                character = character,
                                scene = scene,
                                isActive = character.id == activeCharacterId,
                                isFavorite = isFavorite,
                                palette = palette,
                                onOpenChat = { onOpenChat(character.id) },
                                onOpenProfile = { onOpenProfile(character.id) },
                                onToggleFavorite = { onToggleFavorite(character.id) },
                                onEdit = { onEditCharacter(character.id) },
                                onDelete = { characterToDelete = character },
                                onReportPortrait = { characterPortraitToReport = character }
                            )
                        }
                    }
                }
            }
        }
    }

    characterToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { characterToDelete = null },
            title = { Text("Delete ${target.name}?") },
            text = {
                Text("This permanently deletes ${target.name} and their chat history. Shared memories remain manageable in your Memory Vault.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCharacter(target.id)
                        characterToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_companion_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { characterToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    characterPortraitToReport?.let { target ->
        ReportContentDialog(
            targetLabel = "${target.name}'s Portrait",
            snippet = "AI portrait for ${target.name}",
            onDismiss = { characterPortraitToReport = null },
            onSubmit = { reason, details ->
                onReportPortrait(target.id, reason, details)
                characterPortraitToReport = null
            }
        )
    }
}

@Composable
private fun FeaturedPlaceCard(
    place: LivePlaceCardModel,
    avatarBase64: String?,
    palette: ChatPalette,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val isSky = place.scene.id == "cloud_skyship"

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("preset_card_${place.preset.id}"),
        shape = RoundedCornerShape(20.dp),
        color = palette.sceneCardBg,
        border = BorderStroke(1.dp, palette.sceneCardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                StorybookSceneCanvas(
                    style = place.scene.style,
                    isDark = isDark,
                    modifier = Modifier.fillMaxSize()
                )
                // Floating top-right mood badge ("Cozy" / "Sky")
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(50),
                    color = if (isSky) palette.sceneStatusBg.copy(alpha = 0.94f) else palette.sceneCardBg.copy(alpha = 0.92f)
                ) {
                    Text(
                        text = place.scene.badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isSky) palette.onSceneStatus else palette.accentTeal,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                // Mini circular companion avatar bottom-left
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                ) {
                    CompanionAvatar(
                        name = place.preset.name,
                        role = place.preset.role,
                        avatarBase64 = avatarBase64,
                        size = 30.dp
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = place.scene.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = place.hostLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedCaption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = place.scene.ctaLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.accentTeal
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = palette.accentTeal,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPlacePillCard(
    place: LivePlaceCardModel,
    palette: ChatPalette,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("preset_card_${place.preset.id}"),
        shape = RoundedCornerShape(18.dp),
        color = palette.sceneCardBg,
        border = BorderStroke(1.dp, palette.sceneCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.sceneStatusBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = place.scene.icon,
                    contentDescription = null,
                    tint = palette.onSceneStatus,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.scene.title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = place.hostLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedCaption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CharacterChatListRow(
    character: CompanionCharacter,
    scene: ChatScenePreset,
    isActive: Boolean,
    isFavorite: Boolean,
    palette: ChatPalette,
    onOpenChat: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReportPortrait: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val timeLabel = remember(character.lastMessageAt, character.updatedAt) {
        formatHomeTime(character.lastMessageAt ?: character.updatedAt)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenChat)
            .testTag("companion_card_${character.id}"),
        shape = RoundedCornerShape(20.dp),
        color = palette.sceneCardBg,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) palette.accentTeal else palette.sceneCardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar with live green presence dot (tapping opens Character Profile)
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
                    .testTag("companion_avatar_profile_${character.id}"),
                contentAlignment = Alignment.BottomEnd
            ) {
                CompanionAvatar(
                    name = character.name,
                    role = character.roleEnum(),
                    avatarBase64 = character.avatarBase64,
                    size = 52.dp
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(palette.onlineDot)
                        .border(2.dp, palette.sceneCardBg, CircleShape)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.memoryPillBg
                    ) {
                        Text(
                            text = scene.shortTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.onMemoryPill,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (isFavorite) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Favorite",
                            tint = palette.accentTeal,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Text(
                    text = character.lastMessagePreview?.takeIf { it.isNotBlank() }
                        ?: "Step into ${scene.title} · ${character.languageEnum().scriptLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedCaption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (timeLabel.isNotBlank()) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mutedCaption
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(palette.outgoingBubble),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onOutgoingBubble
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = palette.mutedCaption,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("companion_menu_${character.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options for ${character.name}",
                                tint = palette.mutedCaption,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("View Profile") },
                                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenProfile()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isFavorite) "Remove Favorite" else "Mark Favorite") },
                                leadingIcon = {
                                    Icon(
                                        if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleFavorite()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit Character") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            if (!character.avatarBase64.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text("Report Portrait") },
                                    leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onReportPortrait()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatHomeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    val date = timestamp.toDate()
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { time = date }
    return if (now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    ) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
    } else if (now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1
    ) {
        "Yesterday"
    } else {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
    }
}
