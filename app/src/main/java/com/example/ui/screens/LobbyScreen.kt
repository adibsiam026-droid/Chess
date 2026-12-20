package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.AiDifficulty
import com.example.chess.BoardTheme
import com.example.chess.ChessUiState
import com.example.chess.ColorPreference
import com.example.chess.GameMode
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.SavedMatch
import com.example.chess.TimeControl
import com.example.ui.components.BoardThemeSwatch
import com.example.ui.components.ChessPieceGraphic
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.EspressoSurface
import com.example.ui.theme.EspressoSurfaceHigh
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGold
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmIvory

@Composable
fun LobbyScreen(
    uiState: ChessUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectColorPreference: (ColorPreference) -> Unit,
    onSelectTimeControl: (TimeControl) -> Unit,
    onSelectBoardTheme: (BoardTheme) -> Unit,
    onToggleAutoFlipLocal: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onStartGame: () -> Unit,
    onResumeGame: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Cinematic Hero Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_chess_hero),
                    contentDescription = stringResource(id = R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    EspressoBg.copy(alpha = 0.45f),
                                    EspressoBg.copy(alpha = 0.2f),
                                    EspressoBg.copy(alpha = 0.92f),
                                    EspressoBg,
                                )
                            )
                        ),
                )

                // Top Settings Action
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(end = 8.dp, top = 4.dp)
                        .testTag("lobby_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(id = R.string.cd_settings),
                        tint = WarmIvory,
                    )
                }

                // Title Overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.displayLarge,
                        color = WarmIvory,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ChampagneGold),
                        )
                        Text(
                            text = stringResource(id = R.string.hero_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentMuted,
                        )
                    }
                }
            }

            // Constrained main content column for tablets & phones
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Resume Saved Match Banner
                val saved = uiState.savedMatch
                if (saved != null) {
                    ResumeMatchCard(
                        saved = saved,
                        onResume = onResumeGame,
                    )
                }

                // Mode Selection Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ModeCard(
                        title = stringResource(id = R.string.mode_ai_title),
                        subtitle = stringResource(id = R.string.mode_ai_subtitle),
                        icon = Icons.Rounded.Psychology,
                        selected = uiState.selectedMode == GameMode.VS_AI,
                        onClick = { onSelectMode(GameMode.VS_AI) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_ai_card"),
                    )
                    ModeCard(
                        title = stringResource(id = R.string.mode_local_title),
                        subtitle = stringResource(id = R.string.mode_local_subtitle),
                        icon = Icons.Rounded.Groups,
                        selected = uiState.selectedMode == GameMode.LOCAL_MULTIPLAYER,
                        onClick = { onSelectMode(GameMode.LOCAL_MULTIPLAYER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_local_card"),
                    )
                }

                // Contextual Setup Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EspressoSurface,
                    border = BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AnimatedContent(
                            targetState = uiState.selectedMode,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "lobby_mode_options",
                        ) { mode ->
                            if (mode == GameMode.VS_AI) {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    // AI Difficulty Picker
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SectionHeader(label = stringResource(id = R.string.label_difficulty))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            for (diff in AiDifficulty.entries) {
                                                DifficultyChip(
                                                    difficulty = diff,
                                                    selected = uiState.selectedDifficulty == diff,
                                                    onClick = { onSelectDifficulty(diff) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("diff_${diff.name.lowercase()}"),
                                                )
                                            }
                                        }
                                    }

                                    // Play As Color Selector
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SectionHeader(label = stringResource(id = R.string.label_play_as))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            for (pref in ColorPreference.entries) {
                                                ColorPrefChip(
                                                    pref = pref,
                                                    selected = uiState.colorPreference == pref,
                                                    onClick = { onSelectColorPreference(pref) },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("color_${pref.name.lowercase()}"),
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Local 2-Player pass-and-play option
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(EspressoSurfaceHigh),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ScreenRotation,
                                                contentDescription = null,
                                                tint = ChampagneGold,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "Auto-Flip Board",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = WarmIvory,
                                            )
                                            Text(
                                                text = "Face the board toward the active player",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = ParchmentMuted,
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = uiState.settings.autoFlipLocal,
                                        onCheckedChange = onToggleAutoFlipLocal,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = OnGold,
                                            checkedTrackColor = ChampagneGold,
                                        ),
                                        modifier = Modifier.testTag("auto_flip_switch"),
                                    )
                                }
                            }
                        }

                        // Time Control Selector
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                SectionHeader(label = stringResource(id = R.string.label_time_control))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for (tc in TimeControl.entries) {
                                    TimeControlChip(
                                        timeControl = tc,
                                        selected = uiState.selectedTimeControl == tc,
                                        onClick = { onSelectTimeControl(tc) },
                                    )
                                }
                            }
                        }

                        // Board Theme Quick Swatches
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionHeader(label = stringResource(id = R.string.label_board_theme))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                for (theme in BoardTheme.entries) {
                                    BoardThemeSwatch(
                                        theme = theme,
                                        isSelected = uiState.settings.boardTheme == theme,
                                        onClick = { onSelectBoardTheme(theme) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Primary Start Match Bar
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, EspressoBg.copy(alpha = 0.96f), EspressoBg)
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Button(
                onClick = onStartGame,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ChampagneGold,
                    contentColor = OnGold,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .height(56.dp)
                    .testTag("start_match_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.action_play),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun ResumeMatchCard(
    saved: SavedMatch,
    onResume: () -> Unit,
) {
    val modeDesc = if (saved.mode == GameMode.VS_AI) {
        "vs AI · ${saved.difficulty.label}"
    } else {
        "Local 2-Player"
    }
    val moveCount = (saved.moveUcis.size + 1) / 2
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EspressoSurfaceHigh,
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onResume)
            .testTag("resume_match_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ChampagneGold.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        tint = ChampagneGoldBright,
                    )
                }
                Column {
                    Text(
                        text = stringResource(id = R.string.action_resume),
                        style = MaterialTheme.typography.titleMedium,
                        color = WarmIvory,
                    )
                    Text(
                        text = "$modeDesc · Move $moveCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentMuted,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = ChampagneGoldBright,
            )
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) EspressoSurfaceHigh else EspressoSurface,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) ChampagneGold else OutlineSubtle,
        ),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) ChampagneGold.copy(alpha = 0.2f) else EspressoSurfaceHigh
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) ChampagneGoldBright else ParchmentMuted,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) WarmIvory else ParchmentMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = ParchmentMuted.copy(alpha = 0.85f),
                maxLines = 2,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun SectionHeader(label: String) {
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            letterSpacing = 1.2.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        color = ParchmentMuted,
    )
}

@Composable
private fun DifficultyChip(
    difficulty: AiDifficulty,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ChampagneGold.copy(alpha = 0.16f) else EspressoSurfaceHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ChampagneGold else OutlineSubtle,
        ),
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = difficulty.label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = if (selected) ChampagneGoldBright else WarmIvory,
                maxLines = 1,
            )
            Text(
                text = difficulty.ratingLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = if (selected) ChampagneGold.copy(alpha = 0.9f) else ParchmentMuted,
            )
        }
    }
}

@Composable
private fun ColorPrefChip(
    pref: ColorPreference,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ChampagneGold.copy(alpha = 0.16f) else EspressoSurfaceHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ChampagneGold else OutlineSubtle,
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            when (pref) {
                ColorPreference.WHITE -> Box(Modifier.size(20.dp)) {
                    ChessPieceGraphic(PieceType.KING, PieceColor.WHITE, showShadow = false)
                }
                ColorPreference.BLACK -> Box(Modifier.size(20.dp)) {
                    ChessPieceGraphic(PieceType.KING, PieceColor.BLACK, showShadow = false)
                }
                ColorPreference.RANDOM -> Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .border(1.dp, ParchmentMuted, CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFF4EFE6), Color(0xFFF4EFE6), Color(0xFF1F1A14), Color(0xFF1F1A14))
                            )
                        ),
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = pref.label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = if (selected) ChampagneGoldBright else WarmIvory,
            )
        }
    }
}

@Composable
private fun TimeControlChip(
    timeControl: TimeControl,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ChampagneGold.copy(alpha = 0.16f) else EspressoSurfaceHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ChampagneGold else OutlineSubtle,
        ),
        modifier = Modifier
            .height(50.dp)
            .widthIn(min = 78.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("time_${timeControl.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = timeControl.label,
                fontFamily = if (timeControl == TimeControl.UNTIMED) null else JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (selected) ChampagneGoldBright else WarmIvory,
            )
            Text(
                text = timeControl.subtitle,
                fontSize = 10.sp,
                color = ParchmentMuted,
            )
        }
    }
}
