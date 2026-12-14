package com.example.ui.screens.chat

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CharacterRole
import com.example.data.CompanionCharacter
import com.example.ui.theme.ChatPalette

enum class SceneThemeStyle {
    CAFE_RAIN,
    SKYSHIP_GOLDEN,
    VERANDA_SUNLIGHT,
    STUDY_QUIET,
    TWILIGHT_TERRACE
}

data class ChatScenePreset(
    val id: String,
    val title: String,
    val shortTag: String,
    val badgeLabel: String,
    val subtitle: String,
    val shortMood: String,
    val ctaLabel: String,
    val narrationTemplate: String,
    val icon: ImageVector,
    val style: SceneThemeStyle
)

object ChatSceneCatalog {
    val allScenes: List<ChatScenePreset> = listOf(
        ChatScenePreset(
            id = "cafe_rain",
            title = "Matcha & Chai Café",
            shortTag = "Matcha Café",
            badgeLabel = "Cozy",
            subtitle = "Corner window · Soft afternoon rain",
            shortMood = "Cozy & rainy",
            ctaLabel = "Step inside",
            narrationTemplate = "The cedar door chimes softly as you settle into a warm chat with %s.",
            icon = Icons.Outlined.LocalCafe,
            style = SceneThemeStyle.CAFE_RAIN
        ),
        ChatScenePreset(
            id = "cloud_skyship",
            title = "Cloud Sea Skyship",
            shortTag = "Skyship",
            badgeLabel = "Sky",
            subtitle = "Golden horizon · Breezy deck",
            shortMood = "Golden hour",
            ctaLabel = "Set sail",
            narrationTemplate = "Golden clouds drift past the timber rail as %s waves you onto the deck.",
            icon = Icons.Outlined.Explore,
            style = SceneThemeStyle.SKYSHIP_GOLDEN
        ),
        ChatScenePreset(
            id = "rooftop_deck",
            title = "Rooftop Deck",
            shortTag = "Rooftop",
            badgeLabel = "Stars",
            subtitle = "String lights · Cool starry breeze",
            shortMood = "Starry night",
            ctaLabel = "Look up",
            narrationTemplate = "Warm terrace lights glow overhead under a clear sky as you unwind with %s.",
            icon = Icons.Outlined.Nightlight,
            style = SceneThemeStyle.TWILIGHT_TERRACE
        ),
        ChatScenePreset(
            id = "lemon_terrace",
            title = "Filter Coffee Veranda",
            shortTag = "Veranda",
            badgeLabel = "Warm",
            subtitle = "Breezy porch · Fresh morning light",
            shortMood = "Warm morning",
            ctaLabel = "Pull up a chair",
            narrationTemplate = "Fresh filter coffee aroma drifts across the veranda while %s catches up with you.",
            icon = Icons.Outlined.Restaurant,
            style = SceneThemeStyle.VERANDA_SUNLIGHT
        ),
        ChatScenePreset(
            id = "study_quiet",
            title = "Sunlit Study Corner",
            shortTag = "Study",
            badgeLabel = "Calm",
            subtitle = "Quiet window desk · Calm focus",
            shortMood = "Quiet focus",
            ctaLabel = "Sit down",
            narrationTemplate = "Warm sunlight falls across the oak desk as %s makes time to talk things through.",
            icon = Icons.Outlined.AutoStories,
            style = SceneThemeStyle.STUDY_QUIET
        )
    )

    fun byId(sceneId: String?): ChatScenePreset? =
        allScenes.firstOrNull { it.id == sceneId }

    fun defaultSceneFor(role: CharacterRole): ChatScenePreset = when (role) {
        CharacterRole.FATHER -> allScenes[3]
        CharacterRole.FRIEND -> allScenes[0]
        CharacterRole.TEACHER -> allScenes[4]
        CharacterRole.BROTHER -> allScenes[1]
        CharacterRole.GIRLFRIEND -> allScenes[0]
        CharacterRole.WIFE -> allScenes[2]
    }
}

/**
 * Lightweight device-local preference store remembering which cozy scene each companion
 * is currently in, without altering Firestore schemas or security rules.
 */
class ScenePreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("frndai_scene_prefs", Context.MODE_PRIVATE)

    fun getAll(): Map<String, String> {
        val result = mutableMapOf<String, String>()
        prefs.all.forEach { (k, v) ->
            if (v is String) result[k] = v
        }
        return result
    }

    fun saveScene(characterId: String, sceneId: String) {
        prefs.edit().putString(characterId, sceneId).apply()
    }
}

@Composable
fun AmbientSceneCard(
    scene: ChatScenePreset,
    character: CompanionCharacter,
    palette: ChatPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("chat_scene_card"),
        shape = RoundedCornerShape(22.dp),
        color = palette.sceneCardBg,
        border = BorderStroke(1.dp, palette.sceneCardBorder),
        shadowElevation = 0.5.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                StorybookSceneCanvas(
                    style = scene.style,
                    isDark = isDark,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = scene.icon,
                    contentDescription = null,
                    tint = palette.accentTeal,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scene.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${scene.subtitle} · ${character.languageEnum().scriptLabel}",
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
                        text = "In scene",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.onSceneStatus,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ChatNarrationBanner(
    text: String,
    palette: ChatPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_narration_banner"),
        shape = RoundedCornerShape(22.dp),
        color = palette.narrationPillBg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
            ),
            color = palette.onNarrationPill,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        )
    }
}

@Composable
fun MemorySavedPill(
    note: String,
    palette: ChatPalette,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onDismiss)
                .testTag("chat_memory_saved_pill"),
            shape = RoundedCornerShape(50),
            color = palette.memoryPillBg
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdded,
                    contentDescription = "Memory saved",
                    tint = palette.onMemoryPill,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Memory saved: $note",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.onMemoryPill,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Warm, storybook-inspired atmospheric scene artwork rendered in Compose Canvas
 * for both the Chat ambient scene card and the Chats Home "Step into a place" cards.
 */
@Composable
fun StorybookSceneCanvas(
    style: SceneThemeStyle,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (style == SceneThemeStyle.SKYSHIP_GOLDEN) {
            drawSkyshipScene(isDark)
        } else {
            drawCozyInteriorScene(style, isDark)
        }
    }
}

private fun DrawScope.drawSkyshipScene(isDark: Boolean) {
    val w = size.width
    val h = size.height

    val skyTop = if (isDark) Color(0xFF1F3448) else Color(0xFF9ACCF0)
    val skyMid = if (isDark) Color(0xFF3E4450) else Color(0xFFF6D7A8)
    val skyBottom = if (isDark) Color(0xFF564438) else Color(0xFFFFEAB8)

    drawRect(
        brush = Brush.verticalGradient(colors = listOf(skyTop, skyMid, skyBottom)),
        size = size
    )

    // Glowing golden sun behind clouds
    val sunCenter = Offset(w * 0.72f, h * 0.38f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xCCFFF4C2), Color(0x44FFD080), Color.Transparent),
            center = sunCenter,
            radius = h * 0.48f
        ),
        radius = h * 0.48f,
        center = sunCenter
    )

    // Billowy cloud sea at bottom
    val cloudLight = if (isDark) Color(0xFF474E5A) else Color(0xFFFFFAF0)
    val cloudWarm = if (isDark) Color(0xFF3A3F4A) else Color(0xFFFCE4C2)
    val cloudPuffs = listOf(
        Triple(0.08f, 0.90f, 0.24f),
        Triple(0.28f, 0.86f, 0.28f),
        Triple(0.52f, 0.92f, 0.26f),
        Triple(0.76f, 0.84f, 0.30f),
        Triple(0.96f, 0.90f, 0.24f)
    )
    cloudPuffs.forEachIndexed { idx, (cx, cy, r) ->
        drawCircle(
            color = if (idx % 2 == 0) cloudLight else cloudWarm,
            radius = h * r,
            center = Offset(w * cx, h * cy)
        )
    }

    // Storybook brass-and-canvas airship in center-left
    val balloonCenter = Offset(w * 0.44f, h * 0.34f)
    val balloonW = w * 0.36f
    val balloonH = h * 0.36f
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(
                if (isDark) Color(0xFF9C7B56) else Color(0xFFE7C798),
                if (isDark) Color(0xFF6B5038) else Color(0xFFC79B68)
            )
        ),
        topLeft = Offset(balloonCenter.x - balloonW / 2f, balloonCenter.y - balloonH / 2f),
        size = Size(balloonW, balloonH)
    )
    // Decorative airship ribs
    drawOval(
        color = Color(0x55754F2D),
        topLeft = Offset(balloonCenter.x - balloonW * 0.22f, balloonCenter.y - balloonH / 2f),
        size = Size(balloonW * 0.44f, balloonH),
        style = Stroke(width = 2.2f)
    )
    // Suspension lines
    val hullTopY = balloonCenter.y + balloonH * 0.62f
    drawLine(
        color = Color(0xFF6D4C32),
        start = Offset(balloonCenter.x - balloonW * 0.25f, balloonCenter.y + balloonH * 0.42f),
        end = Offset(balloonCenter.x - balloonW * 0.16f, hullTopY),
        strokeWidth = 2f
    )
    drawLine(
        color = Color(0xFF6D4C32),
        start = Offset(balloonCenter.x + balloonW * 0.25f, balloonCenter.y + balloonH * 0.42f),
        end = Offset(balloonCenter.x + balloonW * 0.16f, hullTopY),
        strokeWidth = 2f
    )
    // Wooden gondola hull
    val hullPath = Path().apply {
        moveTo(balloonCenter.x - balloonW * 0.28f, hullTopY)
        lineTo(balloonCenter.x + balloonW * 0.30f, hullTopY)
        lineTo(balloonCenter.x + balloonW * 0.18f, hullTopY + h * 0.16f)
        lineTo(balloonCenter.x - balloonW * 0.20f, hullTopY + h * 0.16f)
        close()
    }
    drawPath(path = hullPath, color = if (isDark) Color(0xFF5C3E28) else Color(0xFF8C5B38))
    // Warm lit portholes
    for (i in -1..1) {
        drawCircle(
            color = Color(0xFFFFE59E),
            radius = 3.5f,
            center = Offset(balloonCenter.x + i * (balloonW * 0.12f), hullTopY + h * 0.08f)
        )
    }
}

private fun DrawScope.drawCozyInteriorScene(style: SceneThemeStyle, isDark: Boolean) {
    val w = size.width
    val h = size.height

    val wallTop = when {
        isDark && style == SceneThemeStyle.TWILIGHT_TERRACE -> Color(0xFF1D2433)
        isDark -> Color(0xFF28231D)
        style == SceneThemeStyle.TWILIGHT_TERRACE -> Color(0xFFF3DEC8)
        style == SceneThemeStyle.STUDY_QUIET -> Color(0xFFF4ECDE)
        else -> Color(0xFFF6EAD7)
    }
    val wallBottom = when {
        isDark && style == SceneThemeStyle.TWILIGHT_TERRACE -> Color(0xFF141B24)
        isDark -> Color(0xFF1C1915)
        style == SceneThemeStyle.TWILIGHT_TERRACE -> Color(0xFFE7C7AC)
        style == SceneThemeStyle.STUDY_QUIET -> Color(0xFFE6D8C0)
        else -> Color(0xFFEBD7B9)
    }
    val woodDark = if (isDark) Color(0xFF473728) else Color(0xFFA77E58)
    val woodMid = if (isDark) Color(0xFF5A4532) else Color(0xFFC79F74)
    val woodLight = if (isDark) Color(0xFF6B533D) else Color(0xFFDAB990)
    val windowGlow = when {
        isDark && style == SceneThemeStyle.TWILIGHT_TERRACE -> Color(0xFF2F445E)
        isDark -> Color(0xFF3E3524)
        style == SceneThemeStyle.TWILIGHT_TERRACE -> Color(0xFFFFE5B8)
        else -> Color(0xFFFFF5DF)
    }
    val foliageDark = if (isDark) Color(0xFF385C45) else Color(0xFF6B8F67)
    val foliageLight = if (isDark) Color(0xFF527D5E) else Color(0xFF8FB382)

    drawRect(
        brush = Brush.verticalGradient(colors = listOf(wallTop, wallBottom)),
        size = size
    )

    val winRight = w * 0.34f
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(windowGlow, windowGlow.copy(alpha = 0.65f)),
            start = Offset(0f, 0f),
            end = Offset(winRight, h)
        ),
        topLeft = Offset(0f, 0f),
        size = Size(winRight, h * 0.88f)
    )

    val beamColor = if (isDark) Color(0x22FFD599) else Color(0x45FFF9E8)
    for (i in 0..3) {
        val startX = w * (0.04f + i * 0.08f)
        drawLine(
            color = beamColor,
            start = Offset(startX, 0f),
            end = Offset(startX + w * 0.14f, h),
            strokeWidth = 10f
        )
    }

    val cols = 4
    val rows = 5
    for (c in 0..cols) {
        val x = (winRight / cols) * c
        drawLine(
            color = woodMid,
            start = Offset(x, 0f),
            end = Offset(x, h * 0.9f),
            strokeWidth = if (c == cols) 5f else 2.2f
        )
    }
    for (r in 0..rows) {
        val y = (h * 0.88f / rows) * r
        drawLine(
            color = woodMid,
            start = Offset(0f, y),
            end = Offset(winRight, y),
            strokeWidth = 2.2f
        )
    }

    val counterTopY = h * 0.56f
    drawLine(
        color = woodDark,
        start = Offset(w * 0.36f, 0f),
        end = Offset(w * 0.36f, h),
        strokeWidth = 6f
    )
    drawLine(
        color = woodDark,
        start = Offset(w * 0.78f, 0f),
        end = Offset(w * 0.78f, h),
        strokeWidth = 6f
    )

    val bannerColor = if (isDark) Color(0xFF3E3A33) else Color(0xFFFDF8EE)
    val bannerCount = 4
    val bannerAreaStart = w * 0.40f
    val bannerW = (w * 0.34f) / bannerCount
    for (i in 0 until bannerCount) {
        val bx = bannerAreaStart + i * bannerW + 3f
        drawRoundRect(
            color = bannerColor,
            topLeft = Offset(bx, 0f),
            size = Size(bannerW - 6f, h * 0.22f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        if (i == 1 || i == 2) {
            drawCircle(
                color = foliageLight.copy(alpha = 0.7f),
                radius = 4.5f,
                center = Offset(bx + (bannerW - 6f) / 2f, h * 0.12f)
            )
        }
    }

    val shelfY = h * 0.38f
    drawRoundRect(
        color = woodDark,
        topLeft = Offset(w * 0.42f, shelfY),
        size = Size(w * 0.30f, 5f),
        cornerRadius = CornerRadius(2f, 2f)
    )
    val cupColors = listOf(
        Color(0xFF6F9C84),
        Color(0xFFD4976A),
        Color(0xFFEAE0CE),
        Color(0xFF4F7A67)
    )
    cupColors.forEachIndexed { idx, cupColor ->
        val cx = w * 0.45f + idx * (w * 0.065f)
        drawRoundRect(
            color = cupColor,
            topLeft = Offset(cx, shelfY - 14f),
            size = Size(13f, 14f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }

    drawRoundRect(
        color = woodDark,
        topLeft = Offset(w * 0.82f, h * 0.16f),
        size = Size(w * 0.12f, h * 0.26f),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 3f)
    )
    drawRoundRect(
        color = if (isDark) Color(0xFF2E3834) else Color(0xFFFAF4E8),
        topLeft = Offset(w * 0.82f + 3f, h * 0.16f + 3f),
        size = Size(w * 0.12f - 6f, h * 0.26f - 6f),
        cornerRadius = CornerRadius(2f, 2f)
    )
    drawCircle(
        color = foliageLight.copy(alpha = 0.75f),
        radius = 7f,
        center = Offset(w * 0.88f, h * 0.29f)
    )

    drawRoundRect(
        color = woodLight,
        topLeft = Offset(w * 0.34f, counterTopY),
        size = Size(w * 0.66f, h - counterTopY),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = woodMid,
        topLeft = Offset(w * 0.33f, counterTopY),
        size = Size(w * 0.67f, 10f),
        cornerRadius = CornerRadius(5f, 5f)
    )

    val slats = 10
    for (s in 1 until slats) {
        val sx = w * 0.36f + (w * 0.62f / slats) * s
        drawLine(
            color = woodDark.copy(alpha = 0.25f),
            start = Offset(sx, counterTopY + 12f),
            end = Offset(sx, h),
            strokeWidth = 2f
        )
    }

    val lampCenter = Offset(w * 0.57f, h * 0.24f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0x66FFE4A3),
                Color.Transparent
            ),
            center = lampCenter,
            radius = h * 0.35f
        ),
        radius = h * 0.35f,
        center = lampCenter
    )

    val cupX = w * 0.60f
    val cupY = counterTopY - 14f
    drawRoundRect(
        color = if (isDark) Color(0xFFD5E2DC) else Color(0xFF2B6F5F),
        topLeft = Offset(cupX, cupY),
        size = Size(22f, 16f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawSteamWisp(Offset(cupX + 7f, cupY - 4f), Color(0x88FFFFFF))
    drawSteamWisp(Offset(cupX + 14f, cupY - 6f), Color(0x66FFFFFF))

    drawBotanicalCluster(
        origin = Offset(w * 0.12f, h * 0.94f),
        scale = 1.0f,
        darkLeaf = foliageDark,
        lightLeaf = foliageLight
    )
    drawBotanicalCluster(
        origin = Offset(w * 0.92f, h * 0.96f),
        scale = 0.85f,
        darkLeaf = foliageDark,
        lightLeaf = foliageLight
    )

    if (style == SceneThemeStyle.TWILIGHT_TERRACE) {
        val glowPoints = listOf(
            Offset(w * 0.09f, h * 0.18f),
            Offset(w * 0.19f, h * 0.12f),
            Offset(w * 0.26f, h * 0.24f)
        )
        glowPoints.forEach { pt ->
            drawCircle(
                color = Color(0xCCFFE8A6),
                radius = 3.2f,
                center = pt
            )
        }
    }
}

private fun DrawScope.drawSteamWisp(base: Offset, color: Color) {
    val path = Path().apply {
        moveTo(base.x, base.y)
        cubicTo(
            base.x - 4f, base.y - 7f,
            base.x + 5f, base.y - 12f,
            base.x + 1f, base.y - 20f
        )
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.2f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawBotanicalCluster(
    origin: Offset,
    scale: Float,
    darkLeaf: Color,
    lightLeaf: Color
) {
    val leafOffsets = listOf(
        Triple(-26f, -34f, darkLeaf),
        Triple(-6f, -48f, lightLeaf),
        Triple(22f, -38f, darkLeaf),
        Triple(-34f, -14f, lightLeaf),
        Triple(16f, -16f, lightLeaf)
    )
    leafOffsets.forEach { (dx, dy, color) ->
        val tip = Offset(origin.x + dx * scale, origin.y + dy * scale)
        drawLine(
            color = darkLeaf.copy(alpha = 0.7f),
            start = origin,
            end = tip,
            strokeWidth = 2.5f * scale,
            cap = StrokeCap.Round
        )
        drawOval(
            color = color,
            topLeft = Offset(tip.x - 14f * scale, tip.y - 10f * scale),
            size = Size(28f * scale, 20f * scale)
        )
    }
}
