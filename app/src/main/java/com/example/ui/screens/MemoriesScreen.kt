package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.MemoryCategory
import com.example.data.MemoryConfidence
import com.example.data.UiState
import com.example.data.UserMemory
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

private enum class VaultViewMode(val label: String) {
    TIMELINE("Shared Timeline"),
    DIMENSIONS("8 Dimensions")
}

private val EVOLUTION_CATEGORIES = setOf(
    MemoryCategory.PERSONALITY,
    MemoryCategory.COMMUNICATION,
    MemoryCategory.PREFERENCES,
    MemoryCategory.EMOTIONAL,
    MemoryCategory.BEHAVIOUR
)

private val TIMELINE_CATEGORIES = setOf(
    MemoryCategory.MILESTONE,
    MemoryCategory.EVENT,
    MemoryCategory.RELATIONSHIPS,
    MemoryCategory.INTERESTS
)

@Composable
fun MemoriesScreen(
    memoriesState: UiState<List<UserMemory>>,
    onAddMemory: (category: MemoryCategory, factText: String, sensitive: Boolean) -> Unit,
    onUpdateMemory: (memoryId: String, category: MemoryCategory, factText: String, sensitive: Boolean) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onDeleteAllMemories: () -> Unit
) {
    var viewMode by remember { mutableStateOf(VaultViewMode.TIMELINE) }
    var selectedFilter by remember { mutableStateOf<MemoryCategory?>(null) }
    var editingMemory by remember { mutableStateOf<UserMemory?>(null) }
    var createDefaultCategory by remember { mutableStateOf<MemoryCategory?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (memoriesState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = memoriesState.message,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is UiState.Success -> {
                val allMemories = memoriesState.data
                val coveredDimensions = remember(allMemories) {
                    allMemories.map { it.categoryEnum() }.filter { it.isCoreDimension }.distinct().size
                }
                val evolutionMemories = remember(allMemories) {
                    allMemories.filter { it.categoryEnum() in EVOLUTION_CATEGORIES }
                }
                val timelineMemories = remember(allMemories) {
                    val primary = allMemories.filter { it.categoryEnum() in TIMELINE_CATEGORIES }
                    val source = primary.ifEmpty { allMemories }
                    source.sortedByDescending {
                        it.createdAt ?: it.updatedAt ?: Timestamp(0, 0)
                    }
                }
                val filteredDimensions = remember(allMemories, selectedFilter) {
                    if (selectedFilter == null) allMemories
                    else allMemories.filter { it.categoryEnum() == selectedFilter }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 12.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "memory_hero_banner") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.extraLarge)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.secondary
                                        )
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Evolution & Shared Timeline",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                    )
                                    if (allMemories.isNotEmpty()) {
                                        TextButton(
                                            onClick = { showClearAllDialog = true },
                                            modifier = Modifier.testTag("clear_all_memories_button")
                                        ) {
                                            Text(
                                                text = "Clear all",
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Memory Vault",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "Preserves shared achievements, family events, and cherished conversations on a timeline while smoothly evolving with your style.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Timeline,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "${timelineMemories.size} moment${if (timelineMemories.size == 1) "" else "s"}",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Psychology,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "$coveredDimensions / 8 dimensions",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Segmented View Switcher: Shared Timeline vs 8 Dimensions
                    item(key = "vault_mode_switcher") {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VaultViewMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = viewMode == mode,
                                    onClick = { viewMode = mode },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = VaultViewMode.entries.size
                                    ),
                                    modifier = Modifier.testTag("vault_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(mode.label)
                                }
                            }
                        }
                    }

                    if (viewMode == VaultViewMode.TIMELINE) {
                        // Personality Evolution Card
                        item(key = "personality_evolution_card") {
                            PersonalityEvolutionCard(
                                evolutionMemories = evolutionMemories,
                                onViewAllDimensions = { viewMode = VaultViewMode.DIMENSIONS }
                            )
                        }

                        // Timeline Section Header
                        item(key = "timeline_section_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Shared Memories Timeline",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Achievements, family events & meaningful conversations",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (timelineMemories.isEmpty()) {
                            item(key = "timeline_empty") {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Text(
                                            text = "Your shared timeline starts here",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "When you share achievements, family celebrations, or meaningful moments in chat — or tap Save on any reply — frndAI preserves them chronologically here.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = timelineMemories,
                                key = { _, mem -> "timeline_${mem.id}" }
                            ) { index, memory ->
                                TimelineMilestoneItem(
                                    memory = memory,
                                    isFirst = index == 0,
                                    isLast = index == timelineMemories.lastIndex,
                                    onEdit = { editingMemory = memory },
                                    onDelete = { onDeleteMemory(memory.id) }
                                )
                            }
                        }
                    } else {
                        // 8 Dimensions Filterable View
                        item(key = "memory_filters") {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = selectedFilter == null,
                                        onClick = { selectedFilter = null },
                                        label = { Text("All (${allMemories.size})") },
                                        modifier = Modifier.testTag("memory_filter_all")
                                    )
                                }
                                items(MemoryCategory.entries) { category ->
                                    val count = allMemories.count { it.categoryEnum() == category }
                                    FilterChip(
                                        selected = selectedFilter == category,
                                        onClick = {
                                            selectedFilter = if (selectedFilter == category) null else category
                                        },
                                        label = {
                                            Text(if (count > 0) "${category.label} ($count)" else category.label)
                                        },
                                        modifier = Modifier.testTag("memory_filter_${category.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        if (filteredDimensions.isEmpty()) {
                            item(key = "memory_empty_state") {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Text(
                                            text = if (allMemories.isEmpty()) {
                                                "Your AI learns naturally as you chat"
                                            } else {
                                                "Nothing yet in ${selectedFilter?.label ?: "this dimension"}"
                                            },
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = selectedFilter?.helperText
                                                ?: "Over time, frndAI gently adapts to your personality, communication style, emotional patterns, daily routines, relationships, interests, and support preferences — and always asks permission before saving sensitive notes.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredDimensions, key = { it.id }) { memory ->
                                MemoryCard(
                                    memory = memory,
                                    onEdit = { editingMemory = memory },
                                    onDelete = { onDeleteMemory(memory.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                createDefaultCategory = if (viewMode == VaultViewMode.TIMELINE) {
                    MemoryCategory.MILESTONE
                } else {
                    selectedFilter ?: MemoryCategory.PREFERENCES
                }
            },
            icon = { Icon(Icons.Filled.Add, contentDescription = "Add shared moment or note") },
            text = {
                Crossfade(
                    targetState = viewMode == VaultViewMode.TIMELINE,
                    animationSpec = tween(160),
                    label = "fab_label"
                ) { isTimeline ->
                    Text(if (isTimeline) "Add Moment" else "Add Note")
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_memory_fab")
        )
    }

    createDefaultCategory?.let { defaultCat ->
        MemoryEditorDialog(
            initialMemory = null,
            defaultCategory = defaultCat,
            onDismiss = { createDefaultCategory = null },
            onSave = { category, fact, sensitive ->
                onAddMemory(category, fact, sensitive)
                createDefaultCategory = null
            }
        )
    }

    editingMemory?.let { mem ->
        MemoryEditorDialog(
            initialMemory = mem,
            defaultCategory = mem.categoryEnum(),
            onDismiss = { editingMemory = null },
            onSave = { category, fact, sensitive ->
                onUpdateMemory(mem.id, category, fact, sensitive)
                editingMemory = null
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            title = { Text("Clear all learned memories?") },
            text = {
                Text("This permanently deletes every saved insight, shared timeline moment, and boundary across all your companions.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllMemories()
                        showClearAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_memories_button")
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PersonalityEvolutionCard(
    evolutionMemories: List<UserMemory>,
    onViewAllDimensions: () -> Unit
) {
    val totalAdaptations = remember(evolutionMemories) {
        evolutionMemories.sumOf { it.evidenceCount.coerceAtLeast(1L) }
    }
    val topTraits = remember(evolutionMemories) {
        evolutionMemories
            .sortedByDescending { it.evidenceCount }
            .take(3)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("personality_evolution_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Personality Evolution",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (totalAdaptations == 0L) {
                                "Adapts naturally as your style changes"
                            } else {
                                "$totalAdaptations style & preference signal${if (totalAdaptations == 1L) "" else "s"} adapted"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                TextButton(onClick = onViewAllDimensions) {
                    Text("Inspect")
                }
            }

            if (topTraits.isEmpty()) {
                Text(
                    text = "As your texting style, humour, reply length, or support preferences shift over time, frndAI evolves alongside you instead of repeating outdated habits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    topTraits.forEach { trait ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = trait.categoryEnum().label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = trait.factText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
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
private fun TimelineMilestoneItem(
    memory: UserMemory,
    isFirst: Boolean,
    isLast: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = memory.categoryEnum()
    val dateLabel = remember(memory.createdAt, memory.updatedAt) {
        formatTimelineDate(memory.createdAt ?: memory.updatedAt)
    }
    val milestoneIcon: ImageVector = when (category) {
        MemoryCategory.MILESTONE -> Icons.Filled.EmojiEvents
        MemoryCategory.EVENT -> Icons.Filled.CalendarMonth
        MemoryCategory.RELATIONSHIPS -> Icons.Filled.Favorite
        else -> Icons.Filled.AutoAwesome
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("timeline_item_${memory.id}"),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Vertical timeline rail + node dot
        Column(
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(14.dp)
                    .background(
                        if (isFirst) MaterialTheme.colorScheme.background
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                    )
            )
            Surface(
                shape = CircleShape,
                color = if (category == MemoryCategory.MILESTONE) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondary
                },
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = milestoneIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .weight(1f)
                    .background(
                        if (isLast) MaterialTheme.colorScheme.background
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    )
            )
        }

        // Milestone card
        Card(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 6.dp),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (category == MemoryCategory.MILESTONE) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (category == MemoryCategory.MILESTONE) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (dateLabel.isNotBlank()) {
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit milestone",
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete milestone",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Text(
                    text = memory.factText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = if (memory.characterName.isNotBlank()) "Shared with ${memory.characterName}" else "Personal timeline moment",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryCard(
    memory: UserMemory,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = memory.categoryEnum()
    val confidence = memory.confidenceEnum()
    val confidenceBadgeText = when (confidence) {
        MemoryConfidence.CONFIRMED -> if (memory.evidenceCount > 1) "Confirmed · ${memory.evidenceCount}×" else "Confirmed"
        MemoryConfidence.EMERGING -> "Emerging"
        MemoryConfidence.OBSERVED -> "Direct fact"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_card_${memory.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (memory.sensitive) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (memory.sensitive) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (memory.sensitive) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Sensitive memory",
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (memory.sensitive) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = confidenceBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_memory_${memory.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit memory",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_memory_${memory.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete memory",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Text(
                text = memory.factText,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = if (memory.characterName.isNotBlank()) "Learned with ${memory.characterName}" else "Applies to all companions",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryEditorDialog(
    initialMemory: UserMemory?,
    defaultCategory: MemoryCategory,
    onDismiss: () -> Unit,
    onSave: (MemoryCategory, String, Boolean) -> Unit
) {
    var category by remember { mutableStateOf(initialMemory?.categoryEnum() ?: defaultCategory) }
    var factText by remember { mutableStateOf(initialMemory?.factText ?: "") }
    var sensitive by remember { mutableStateOf(initialMemory?.sensitive ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    initialMemory != null -> "Edit Memory"
                    category == MemoryCategory.MILESTONE -> "Add Shared Moment"
                    else -> "Add Personal Insight or Boundary"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemoryCategory.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = {
                                category = option
                                if (option == MemoryCategory.VULNERABILITY || option == MemoryCategory.AVOID) {
                                    sensitive = true
                                }
                            },
                            label = { Text(option.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = factText,
                    onValueChange = { factText = it.take(400) },
                    label = {
                        Text(
                            if (category == MemoryCategory.MILESTONE) "What moment should we remember?"
                            else "What should companions understand?"
                        )
                    },
                    placeholder = { Text(category.helperText) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_text_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mark as sensitive", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Handled gently and never exploited or over-questioned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(checked = sensitive, onCheckedChange = { sensitive = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(category, factText.trim(), sensitive) },
                enabled = factText.isNotBlank(),
                modifier = Modifier.testTag("save_memory_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatTimelineDate(timestamp: Timestamp?): String {
    if (timestamp == null) return "Today"
    return SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(timestamp.toDate())
}
