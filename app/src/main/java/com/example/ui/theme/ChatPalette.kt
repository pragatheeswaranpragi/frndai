package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Cohesive botanical sage & deep forest emerald palette for the redesigned chat experience,
 * supporting both light paper-mist and deep forest-slate dark themes.
 */
@Immutable
data class ChatPalette(
    val canvas: Color,
    val headerSurface: Color,
    val divider: Color,
    val incomingBubble: Color,
    val onIncomingBubble: Color,
    val outgoingBubble: Color,
    val onOutgoingBubble: Color,
    val narrationPillBg: Color,
    val onNarrationPill: Color,
    val memoryPillBg: Color,
    val onMemoryPill: Color,
    val sceneCardBg: Color,
    val sceneCardBorder: Color,
    val sceneStatusBg: Color,
    val onSceneStatus: Color,
    val iconCircleBg: Color,
    val onIconCircle: Color,
    val chipBg: Color,
    val chipBorder: Color,
    val onChip: Color,
    val composerSurface: Color,
    val composerFieldBg: Color,
    val composerFieldBorder: Color,
    val composerFieldFocusedBorder: Color,
    val composerPlaceholder: Color,
    val sendActiveBg: Color,
    val sendDisabledBg: Color,
    val onSend: Color,
    val onlineDot: Color,
    val mutedCaption: Color,
    val actionItalicTint: Color,
    val accentTeal: Color
)

private val LightChatPalette = ChatPalette(
    canvas = Color(0xFFF8FBF9),
    headerSurface = Color(0xFFFCFEFD),
    divider = Color(0xFFE4ECE8),
    incomingBubble = Color(0xFFE8F0EC),
    onIncomingBubble = Color(0xFF1A2B24),
    outgoingBubble = Color(0xFF1F6B5B),
    onOutgoingBubble = Color(0xFFFFFFFF),
    narrationPillBg = Color(0xFFE9F1ED),
    onNarrationPill = Color(0xFF4C6058),
    memoryPillBg = Color(0xFFDDF3EB),
    onMemoryPill = Color(0xFF1A5E4E),
    sceneCardBg = Color(0xFFFFFFFF),
    sceneCardBorder = Color(0xFFE1EAE5),
    sceneStatusBg = Color(0xFFDDF1FC),
    onSceneStatus = Color(0xFF1D6E9E),
    iconCircleBg = Color(0xFFECF2EF),
    onIconCircle = Color(0xFF28463D),
    chipBg = Color(0xFFF1F5F3),
    chipBorder = Color(0xFFDEE7E2),
    onChip = Color(0xFF2D4139),
    composerSurface = Color(0xFFFCFEFD),
    composerFieldBg = Color(0xFFFFFFFF),
    composerFieldBorder = Color(0xFFD8E3DD),
    composerFieldFocusedBorder = Color(0xFF1F6B5B),
    composerPlaceholder = Color(0xFF7B8E86),
    sendActiveBg = Color(0xFF1F6B5B),
    sendDisabledBg = Color(0xFFAEC7BF),
    onSend = Color(0xFFFFFFFF),
    onlineDot = Color(0xFF2E8B67),
    mutedCaption = Color(0xFF6B7F77),
    actionItalicTint = Color(0xFF2C5B4D),
    accentTeal = Color(0xFF1F6B5B)
)

private val DarkChatPalette = ChatPalette(
    canvas = Color(0xFF0E1614),
    headerSurface = Color(0xFF131E1B),
    divider = Color(0xFF21312C),
    incomingBubble = Color(0xFF1B2A26),
    onIncomingBubble = Color(0xFFE6F0EC),
    outgoingBubble = Color(0xFF247A68),
    onOutgoingBubble = Color(0xFFFFFFFF),
    narrationPillBg = Color(0xFF172420),
    onNarrationPill = Color(0xFFA6BCB3),
    memoryPillBg = Color(0xFF15382F),
    onMemoryPill = Color(0xFF8BE2C8),
    sceneCardBg = Color(0xFF16221F),
    sceneCardBorder = Color(0xFF243630),
    sceneStatusBg = Color(0xFF163242),
    onSceneStatus = Color(0xFF8FD3F4),
    iconCircleBg = Color(0xFF1E2F2A),
    onIconCircle = Color(0xFFD0E3DC),
    chipBg = Color(0xFF182521),
    chipBorder = Color(0xFF273A34),
    onChip = Color(0xFFD4E4DD),
    composerSurface = Color(0xFF131E1B),
    composerFieldBg = Color(0xFF182521),
    composerFieldBorder = Color(0xFF2A3E38),
    composerFieldFocusedBorder = Color(0xFF3DA68F),
    composerPlaceholder = Color(0xFF7D958C),
    sendActiveBg = Color(0xFF247A68),
    sendDisabledBg = Color(0xFF28423B),
    onSend = Color(0xFFFFFFFF),
    onlineDot = Color(0xFF42BC8F),
    mutedCaption = Color(0xFF8AA198),
    actionItalicTint = Color(0xFF8FD4BF),
    accentTeal = Color(0xFF3DA68F)
)

@Composable
fun rememberChatPalette(darkTheme: Boolean = isSystemInDarkTheme()): ChatPalette =
    if (darkTheme) DarkChatPalette else LightChatPalette
