package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.SupportedLanguage
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.onGoogleSignInClicked
import com.example.ui.theme.ChatPalette
import com.example.ui.theme.rememberChatPalette

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val palette = rememberChatPalette()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingSilentAuth by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingSilentAuth = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingSilentAuth = false
            },
            scope = scope
        )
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
                .widthIn(max = 580.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            WelcomeBrandTopRow(
                palette = palette,
                trailingPillText = "18+ AI",
                onTrailingClick = null
            )

            WelcomeHeroArtworkCard(palette = palette)

            WelcomeHeadlineBlock(palette = palette)

            WelcomeDualFeatureRow(palette = palette)

            AnimatedVisibility(visible = errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading && !isCheckingSilentAuth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button"),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.outgoingBubble,
                    contentColor = palette.onOutgoingBubble
                )
            ) {
                if (isLoading || isCheckingSilentAuth) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = palette.onOutgoingBubble,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isCheckingSilentAuth) "Checking session…" else "Signing in…",
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Text(
                        text = "Continue with Google",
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

            Text(
                text = "Private by design · Transparent AI companions · Tanglish, Tenglish, Kanglish & Hinglish.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedCaption,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingDisclosureScreen(
    displayName: String,
    isSaving: Boolean,
    errorMessage: String?,
    onComplete: (preferredLanguage: SupportedLanguage, checkInsEnabled: Boolean, startWithCreate: Boolean) -> Unit
) {
    val palette = rememberChatPalette()
    var ageConfirmed by remember { mutableStateOf(false) }
    var aiDisclosureAccepted by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf(SupportedLanguage.TAMIL) }
    var checkInsEnabled by remember { mutableStateOf(true) }

    val canProceed = ageConfirmed && aiDisclosureAccepted && !isSaving

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WelcomeBrandTopRow(
                palette = palette,
                trailingPillText = if (canProceed) "Skip" else "Welcome, ${displayName.substringBefore(" ")}",
                onTrailingClick = if (canProceed) {
                    { onComplete(selectedLanguage, checkInsEnabled, false) }
                } else null
            )

            WelcomeHeroArtworkCard(palette = palette)

            WelcomeHeadlineBlock(palette = palette)

            WelcomeDualFeatureRow(palette = palette)

            // Preferred regional language pills
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.sceneCardBg,
                border = BorderStroke(1.dp, palette.sceneCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Chat language style",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SupportedLanguage.entries.forEach { lang ->
                            val selected = selectedLanguage == lang
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedLanguage = lang }
                                    .testTag("onboarding_lang_${lang.name.lowercase()}"),
                                shape = RoundedCornerShape(50),
                                color = if (selected) palette.outgoingBubble else palette.chipBg,
                                border = if (selected) null else BorderStroke(1.dp, palette.chipBorder)
                            ) {
                                Text(
                                    text = lang.scriptLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.onOutgoingBubble else palette.onChip,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Remember shared stories & check-ins",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Allow warm first greetings and event follow-ups.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedCaption
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = checkInsEnabled,
                            onCheckedChange = { checkInsEnabled = it },
                            modifier = Modifier.testTag("onboarding_checkins_switch")
                        )
                    }
                }
            }

            // Explicit 18+ and AI transparency checkboxes
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = palette.sceneCardBg,
                border = BorderStroke(
                    width = if (ageConfirmed && aiDisclosureAccepted) 1.5.dp else 1.dp,
                    color = if (ageConfirmed && aiDisclosureAccepted) palette.accentTeal else palette.sceneCardBorder
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { ageConfirmed = !ageConfirmed }
                            .padding(vertical = 4.dp)
                            .testTag("onboarding_age_checkbox_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = ageConfirmed,
                            onCheckedChange = { ageConfirmed = it },
                            modifier = Modifier.testTag("onboarding_age_checkbox")
                        )
                        Text(
                            text = "I confirm that I am 18 years or older.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { aiDisclosureAccepted = !aiDisclosureAccepted }
                            .padding(vertical = 4.dp)
                            .testTag("onboarding_disclosure_checkbox_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = aiDisclosureAccepted,
                            onCheckedChange = { aiDisclosureAccepted = it },
                            modifier = Modifier.testTag("onboarding_disclosure_checkbox")
                        )
                        Text(
                            text = "I understand characters are AI, not real people, and I control what they remember.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Primary & Secondary CTAs matching Onboarding Welcome screenshot
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onComplete(selectedLanguage, checkInsEnabled, true) },
                    enabled = canProceed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_create_first_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.outgoingBubble,
                        contentColor = palette.onOutgoingBubble
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = palette.onOutgoingBubble,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Setting up FrndAI…")
                    } else {
                        Text(
                            text = "Create your first friend",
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

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = canProceed) {
                            onComplete(selectedLanguage, checkInsEnabled, false)
                        }
                        .testTag("onboarding_enter_button"),
                    shape = RoundedCornerShape(50),
                    color = if (canProceed) palette.narrationPillBg else palette.chipBg.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, palette.chipBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Explore live places",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (canProceed) palette.onChip else palette.mutedCaption
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun WelcomeBrandTopRow(
    palette: ChatPalette,
    trailingPillText: String,
    onTrailingClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.outgoingBubble),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ChatBubble,
                    contentDescription = "FrndAI logo",
                    tint = palette.onOutgoingBubble,
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = "FrndAI",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .then(
                    if (onTrailingClick != null) Modifier.clickable(onClick = onTrailingClick)
                    else Modifier
                ),
            shape = RoundedCornerShape(50),
            color = palette.chipBg,
            border = BorderStroke(1.dp, palette.chipBorder)
        ) {
            Text(
                text = trailingPillText,
                style = MaterialTheme.typography.labelMedium,
                color = palette.onChip,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun WelcomeHeroArtworkCard(palette: ChatPalette) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.narrationPillBg,
        border = BorderStroke(1.dp, palette.sceneCardBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_saathi_welcome_1797002516723),
                contentDescription = "Cozy sunlit cafe and balcony gathering",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp),
                contentScale = ContentScale.Crop
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.memoryPillBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WbSunny,
                        contentDescription = null,
                        tint = palette.accentTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Your cozy corner of AI friends",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Cafés, skyships, rooftops & custom worlds",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedCaption
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeHeadlineBlock(palette: ChatPalette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Step into places with friends you create",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.Bold,
                lineHeight = 33.sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Design AI characters with their own personalities, shared memories, and peaceful places to hang out — styled like native mobile messaging.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.mutedCaption,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WelcomeDualFeatureRow(palette: ChatPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WelcomeFeatureTile(
            icon = Icons.Outlined.MenuBook,
            iconBg = palette.memoryPillBg,
            iconTint = palette.accentTeal,
            title = "In-place roleplay",
            body = "Chat inside cozy scenes with quick action chips.",
            palette = palette,
            modifier = Modifier.weight(1f)
        )
        WelcomeFeatureTile(
            icon = Icons.Outlined.Lightbulb,
            iconBg = palette.sceneStatusBg,
            iconTint = palette.onSceneStatus,
            title = "Shared memory",
            body = "Friends remember your favorite orders and stories.",
            palette = palette,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun WelcomeFeatureTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    body: String,
    palette: ChatPalette,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = palette.sceneCardBg,
        border = BorderStroke(1.dp, palette.sceneCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedCaption
            )
        }
    }
}
