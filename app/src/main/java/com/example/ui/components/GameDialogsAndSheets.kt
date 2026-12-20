package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.chess.BoardTheme
import com.example.chess.ChessSettings
import com.example.chess.GameStatus
import com.example.chess.MoveRecord
import com.example.chess.PendingPromotion
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.CheckCrimson
import com.example.ui.theme.EspressoSurface
import com.example.ui.theme.EspressoSurfaceHigh
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnGold
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmIvory

@Composable
fun PromotionDialog(
    pending: PendingPromotion,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = EspressoSurface,
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.label_promote_pawn),
                    style = MaterialTheme.typography.headlineMedium,
                    color = WarmIvory,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for (type in PieceType.PROMOTION_OPTIONS) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EspressoSurfaceHigh,
                            border = BorderStroke(1.dp, OutlineSubtle),
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(type) }
                                .testTag("promote_${type.name.lowercase()}"),
                        ) {
                            Box(Modifier.padding(6.dp)) {
                                ChessPieceGraphic(type = type, color = pending.color)
                            }
                        }
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(id = R.string.action_cancel), color = ParchmentMuted)
                }
            }
        }
    }
}

@Composable
fun GameOverDialog(
    status: GameStatus.Finished,
    totalMoves: Int,
    onRematch: () -> Unit,
    onReview: () -> Unit,
    onLobby: () -> Unit,
    onDismiss: () -> Unit,
) {
    val headline = when (status.winner) {
        null -> "Draw"
        PieceColor.WHITE -> "White Wins"
        PieceColor.BLACK -> "Black Wins"
    }
    val accent = when (status.winner) {
        null -> ParchmentMuted
        else -> ChampagneGoldBright
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = EspressoSurface,
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier.testTag("game_over_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (status.winner != null) Icons.Rounded.EmojiEvents else Icons.Rounded.Handshake,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.displaySmall,
                    color = WarmIvory,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "${status.reason.description} · ${(totalMoves + 1) / 2} moves",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentMuted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onRematch,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = OnGold,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("rematch_button"),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.action_rematch),
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onReview,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, OutlineSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("review_board_button"),
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = WarmIvory, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Review", color = WarmIvory)
                    }
                    OutlinedButton(
                        onClick = onLobby,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, OutlineSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("result_lobby_button"),
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = null, tint = WarmIvory, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(id = R.string.action_lobby), color = WarmIvory)
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmActionDialog(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EspressoSurface,
        title = {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = WarmIvory)
        },
        text = {
            Text(body, style = MaterialTheme.typography.bodyLarge, color = ParchmentMuted)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) CheckCrimson else ChampagneGold,
                    contentColor = if (isDestructive) WarmIvory else OnGold,
                ),
            ) {
                Text(confirmLabel, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(dismissLabel, color = ParchmentMuted)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoveHistorySheet(
    moves: List<MoveRecord>,
    reviewMoveIndex: Int?,
    onSelectMove: (Int?) -> Unit,
    onStepBackward: () -> Unit,
    onStepForward: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EspressoSurface,
        contentColor = WarmIvory,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = ChampagneGold)
                    Text("Move History", style = MaterialTheme.typography.headlineMedium, color = WarmIvory)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(id = R.string.cd_close), tint = ParchmentMuted)
                }
            }
            Spacer(Modifier.height(10.dp))

            if (moves.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(id = R.string.label_no_moves),
                        style = MaterialTheme.typography.bodyLarge,
                        color = ParchmentMuted,
                    )
                }
            } else {
                val pairs = moves.chunked(2)
                val listState = rememberLazyListState()
                LaunchedEffect(pairs.size) {
                    if (pairs.isNotEmpty()) listState.scrollToItem(pairs.lastIndex)
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(pairs.withIndex().toList()) { (pairIdx, pair) ->
                        val whiteIdx = pairIdx * 2
                        val blackIdx = pairIdx * 2 + 1
                        val isWhiteActive = reviewMoveIndex == whiteIdx || (reviewMoveIndex == null && whiteIdx == moves.lastIndex)
                        val isBlackActive = reviewMoveIndex == blackIdx || (reviewMoveIndex == null && blackIdx == moves.lastIndex)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (pairIdx % 2 == 0) EspressoSurfaceHigh.copy(alpha = 0.6f) else Color.Transparent)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${pairIdx + 1}.",
                                fontFamily = JetBrainsMonoFontFamily,
                                color = ParchmentMuted,
                                fontSize = 13.sp,
                                modifier = Modifier.width(36.dp),
                            )
                            MoveNotationCell(
                                san = pair[0].san,
                                active = isWhiteActive,
                                onClick = {
                                    onSelectMove(if (whiteIdx == moves.lastIndex) null else whiteIdx)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            if (pair.size > 1) {
                                MoveNotationCell(
                                    san = pair[1].san,
                                    active = isBlackActive,
                                    onClick = {
                                        onSelectMove(if (blackIdx == moves.lastIndex) null else blackIdx)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onSelectMove(-1) }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Start position", tint = WarmIvory)
                    }
                    IconButton(onClick = onStepBackward) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous move", tint = WarmIvory)
                    }
                    IconButton(onClick = onStepForward) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next move", tint = WarmIvory)
                    }
                    IconButton(onClick = { onSelectMove(null) }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Live position", tint = ChampagneGoldBright)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveNotationCell(
    san: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) ChampagneGold.copy(alpha = 0.24f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = san,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) ChampagneGoldBright else WarmIvory,
            fontSize = 14.sp,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: ChessSettings,
    onUpdateSettings: ((ChessSettings) -> ChessSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EspressoSurface,
        contentColor = WarmIvory,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(id = R.string.action_settings),
                style = MaterialTheme.typography.headlineMedium,
                color = WarmIvory,
            )

            Text(
                text = stringResource(id = R.string.label_board_theme).uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = ParchmentMuted,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                for (theme in BoardTheme.entries) {
                    BoardThemeSwatch(
                        theme = theme,
                        isSelected = settings.boardTheme == theme,
                        onClick = { onUpdateSettings { it.copy(boardTheme = theme) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            HorizontalDivider(color = OutlineSubtle)

            SettingToggleRow("Show Legal Moves", "Highlight valid squares & captures", settings.showLegalMoves) { v ->
                onUpdateSettings { it.copy(showLegalMoves = v) }
            }
            SettingToggleRow("Board Coordinates", "Show file (a-h) and rank (1-8) labels", settings.showCoordinates) { v ->
                onUpdateSettings { it.copy(showCoordinates = v) }
            }
            SettingToggleRow("Evaluation Bar", "Show live engine advantage bar", settings.showEvalBar) { v ->
                onUpdateSettings { it.copy(showEvalBar = v) }
            }
            SettingToggleRow("Auto-Flip (Local 2P)", "Rotate board automatically each turn", settings.autoFlipLocal) { v ->
                onUpdateSettings { it.copy(autoFlipLocal = v) }
            }
            SettingToggleRow("Sound Effects", "Crisp wooden piece clicks & check chimes", settings.soundEnabled) { v ->
                onUpdateSettings { it.copy(soundEnabled = v) }
            }
            SettingToggleRow("Haptic Feedback", "Subtle tactile tap on moves & captures", settings.hapticsEnabled) { v ->
                onUpdateSettings { it.copy(hapticsEnabled = v) }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = WarmIvory)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = ParchmentMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnGold,
                checkedTrackColor = ChampagneGold,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchOptionsSheet(
    isFinished: Boolean,
    onFlipBoard: () -> Unit,
    onOfferDraw: () -> Unit,
    onResign: () -> Unit,
    onNewGame: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EspressoSurface,
        contentColor = WarmIvory,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OptionRow(icon = Icons.Rounded.Cached, label = stringResource(id = R.string.action_flip), tint = WarmIvory) {
                onDismiss(); onFlipBoard()
            }
            OptionRow(icon = Icons.Rounded.Replay, label = "New Match / Rematch", tint = ChampagneGoldBright) {
                onDismiss(); onNewGame()
            }
            if (!isFinished) {
                OptionRow(icon = Icons.Rounded.Handshake, label = stringResource(id = R.string.action_draw), tint = WarmIvory) {
                    onDismiss(); onOfferDraw()
                }
                OptionRow(icon = Icons.Rounded.Flag, label = stringResource(id = R.string.action_resign), tint = CheckCrimson) {
                    onDismiss(); onResign()
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EspressoSurfaceHigh,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, color = tint)
        }
    }
}
