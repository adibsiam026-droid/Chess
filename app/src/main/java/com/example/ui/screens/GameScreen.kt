package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.chess.ChessSettings
import com.example.chess.ChessUiState
import com.example.chess.GameMode
import com.example.chess.GameStatus
import com.example.chess.HapticCue
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.components.ChessPieceGraphic
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EvaluationBar
import com.example.ui.components.GameOverDialog
import com.example.ui.components.InteractiveChessBoard
import com.example.ui.components.MatchOptionsSheet
import com.example.ui.components.MoveHistorySheet
import com.example.ui.components.PromotionDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.CheckCrimson
import com.example.ui.theme.EspressoBg
import com.example.ui.theme.EspressoSurface
import com.example.ui.theme.EspressoSurfaceHigh
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LowTimeAmber
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

@Composable
fun GameScreen(
    uiState: ChessUiState,
    haptics: SharedFlow<HapticCue>,
    onSquareTapped: (Square) -> Unit,
    onPieceDragged: (Square, Square) -> Unit,
    onPromote: (PieceType) -> Unit,
    onCancelPromotion: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onFlipBoard: () -> Unit,
    onResign: () -> Unit,
    onAgreeDraw: () -> Unit,
    onRematch: () -> Unit,
    onDismissResult: () -> Unit,
    onSelectReviewMove: (Int?) -> Unit,
    onStepReviewBackward: () -> Unit,
    onStepReviewForward: () -> Unit,
    onUpdateSettings: ((ChessSettings) -> ChessSettings) -> Unit,
    onBackToLobby: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        haptics.collect { cue ->
            val type = when (cue) {
                HapticCue.CAPTURE, HapticCue.CHECK, HapticCue.GAME_OVER -> HapticFeedbackType.LongPress
                HapticCue.MOVE -> HapticFeedbackType.TextHandleMove
            }
            hapticFeedback.performHapticFeedback(type)
        }
    }

    var showMovesSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }
    var showResignDialog by remember { mutableStateOf(false) }
    var showDrawDialog by remember { mutableStateOf(false) }

    val handleBack = {
        if (uiState.status !is GameStatus.Finished && uiState.moveHistory.isNotEmpty()) {
            showLeaveDialog = true
        } else {
            onBackToLobby()
        }
    }
    BackHandler { handleBack() }

    val topColor = if (uiState.isBoardFlipped) PieceColor.WHITE else PieceColor.BLACK
    val bottomColor = topColor.opposite

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding(),
    ) {
        // Top App Bar
        GameTopBar(
            uiState = uiState,
            onBack = handleBack,
            onFlip = onFlipBoard,
            onOpenSettings = { showSettingsSheet = true },
        )

        // Adaptive Body: Side-by-side on wide/landscape screens, vertical stack on phones
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            val isWide = maxWidth >= 680.dp && maxWidth > maxHeight

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (uiState.settings.showEvalBar) {
                            EvaluationBar(
                                centipawnsForWhite = uiState.evalCentipawns,
                                isFlipped = uiState.isBoardFlipped,
                                modifier = Modifier
                                    .width(10.dp)
                                    .fillMaxHeight(0.92f)
                                    .padding(end = 0.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        InteractiveChessBoard(
                            boardState = uiState.displayBoardState,
                            theme = uiState.settings.boardTheme,
                            isFlipped = uiState.isBoardFlipped,
                            selectedSquare = uiState.selectedSquare,
                            legalMoves = uiState.legalMovesForSelected,
                            lastMove = uiState.lastMove,
                            hintMove = uiState.hintMove,
                            status = if (uiState.isReviewing) GameStatus.Active else uiState.status,
                            showLegalMoves = uiState.settings.showLegalMoves,
                            showCoordinates = uiState.settings.showCoordinates,
                            interactive = uiState.isHumanTurn,
                            onSquareTapped = onSquareTapped,
                            onPieceDragged = onPieceDragged,
                            modifier = Modifier.fillMaxHeight(0.95f),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PlayerStrip(
                            color = topColor,
                            uiState = uiState,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MoveTickerStrip(
                            uiState = uiState,
                            onOpenHistory = { showMovesSheet = true },
                            onReturnLive = { onSelectReviewMove(null) },
                        )
                        PlayerStrip(
                            color = bottomColor,
                            uiState = uiState,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GameBottomBar(
                            uiState = uiState,
                            onUndo = onUndo,
                            onHint = onHint,
                            onShowMoves = { showMovesSheet = true },
                            onShowOptions = { showOptionsSheet = true },
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(4.dp))

                    PlayerStrip(
                        color = topColor,
                        uiState = uiState,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Center Chessboard + optional Eval Bar sized pixel-perfectly to match
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val evalSpace = if (uiState.settings.showEvalBar) 14.dp else 0.dp
                        val boardSize = minOf(maxWidth - evalSpace, maxHeight.takeIf { it > 0.dp } ?: (maxWidth - evalSpace))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (uiState.settings.showEvalBar) {
                                EvaluationBar(
                                    centipawnsForWhite = uiState.evalCentipawns,
                                    isFlipped = uiState.isBoardFlipped,
                                    modifier = Modifier
                                        .width(8.dp)
                                        .height(boardSize),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            InteractiveChessBoard(
                                boardState = uiState.displayBoardState,
                                theme = uiState.settings.boardTheme,
                                isFlipped = uiState.isBoardFlipped,
                                selectedSquare = uiState.selectedSquare,
                                legalMoves = uiState.legalMovesForSelected,
                                lastMove = uiState.lastMove,
                                hintMove = uiState.hintMove,
                                status = if (uiState.isReviewing) GameStatus.Active else uiState.status,
                                showLegalMoves = uiState.settings.showLegalMoves,
                                showCoordinates = uiState.settings.showCoordinates,
                                interactive = uiState.isHumanTurn,
                                onSquareTapped = onSquareTapped,
                                onPieceDragged = onPieceDragged,
                                modifier = Modifier.size(boardSize),
                            )
                        }
                    }

                    PlayerStrip(
                        color = bottomColor,
                        uiState = uiState,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    MoveTickerStrip(
                        uiState = uiState,
                        onOpenHistory = { showMovesSheet = true },
                        onReturnLive = { onSelectReviewMove(null) },
                    )

                    GameBottomBar(
                        uiState = uiState,
                        onUndo = onUndo,
                        onHint = onHint,
                        onShowMoves = { showMovesSheet = true },
                        onShowOptions = { showOptionsSheet = true },
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }

    // Dialogs & Sheets
    uiState.pendingPromotion?.let { pending ->
        PromotionDialog(
            pending = pending,
            onSelect = onPromote,
            onDismiss = onCancelPromotion,
        )
    }

    val finishedStatus = uiState.status as? GameStatus.Finished
    if (finishedStatus != null && !uiState.resultDismissed) {
        GameOverDialog(
            status = finishedStatus,
            totalMoves = uiState.moveHistory.size,
            onRematch = onRematch,
            onReview = {
                onDismissResult()
                showMovesSheet = true
            },
            onLobby = onBackToLobby,
            onDismiss = onDismissResult,
        )
    }

    if (showLeaveDialog) {
        ConfirmActionDialog(
            title = stringResource(id = R.string.leave_dialog_title),
            body = stringResource(id = R.string.leave_dialog_body),
            confirmLabel = stringResource(id = R.string.action_leave),
            dismissLabel = stringResource(id = R.string.action_stay),
            onConfirm = {
                showLeaveDialog = false
                onBackToLobby()
            },
            onDismiss = { showLeaveDialog = false },
        )
    }

    if (showResignDialog) {
        ConfirmActionDialog(
            title = stringResource(id = R.string.resign_dialog_title),
            body = stringResource(id = R.string.resign_dialog_body),
            confirmLabel = stringResource(id = R.string.action_resign),
            dismissLabel = stringResource(id = R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                showResignDialog = false
                onResign()
            },
            onDismiss = { showResignDialog = false },
        )
    }

    if (showDrawDialog) {
        ConfirmActionDialog(
            title = stringResource(id = R.string.draw_dialog_title),
            body = stringResource(id = R.string.draw_dialog_body),
            confirmLabel = stringResource(id = R.string.action_confirm),
            dismissLabel = stringResource(id = R.string.action_cancel),
            onConfirm = {
                showDrawDialog = false
                onAgreeDraw()
            },
            onDismiss = { showDrawDialog = false },
        )
    }

    if (showMovesSheet) {
        MoveHistorySheet(
            moves = uiState.moveHistory,
            reviewMoveIndex = uiState.reviewMoveIndex,
            onSelectMove = onSelectReviewMove,
            onStepBackward = onStepReviewBackward,
            onStepForward = onStepReviewForward,
            onDismiss = { showMovesSheet = false },
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = uiState.settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showOptionsSheet) {
        MatchOptionsSheet(
            isFinished = uiState.status is GameStatus.Finished,
            onFlipBoard = onFlipBoard,
            onOfferDraw = { showDrawDialog = true },
            onResign = { showResignDialog = true },
            onNewGame = onRematch,
            onDismiss = { showOptionsSheet = false },
        )
    }
}

@Composable
private fun GameTopBar(
    uiState: ChessUiState,
    onBack: () -> Unit,
    onFlip: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("game_back_button")) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(id = R.string.cd_back),
                tint = WarmIvory,
            )
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
            Text(
                text = if (uiState.gameMode == GameMode.VS_AI) {
                    "vs AI · ${uiState.difficulty.label}"
                } else {
                    "Local 2-Player"
                },
                style = MaterialTheme.typography.titleMedium,
                color = WarmIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val statusColor = when (uiState.status) {
                is GameStatus.InCheck -> CheckCrimson
                is GameStatus.Finished -> ChampagneGoldBright
                GameStatus.Active -> if (uiState.isAiThinking) ChampagneGold else ParchmentMuted
            }
            Text(
                text = if (uiState.isReviewing) "Reviewing move history" else uiState.statusText,
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
                maxLines = 1,
            )
        }
        IconButton(onClick = onFlip, modifier = Modifier.testTag("flip_board_button")) {
            Icon(
                imageVector = Icons.Rounded.Cached,
                contentDescription = stringResource(id = R.string.cd_flip_board),
                tint = WarmIvory,
            )
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("game_settings_button")) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = stringResource(id = R.string.cd_settings),
                tint = WarmIvory,
            )
        }
    }
}

@Composable
private fun PlayerStrip(
    color: PieceColor,
    uiState: ChessUiState,
    modifier: Modifier = Modifier,
) {
    val isAi = uiState.gameMode == GameMode.VS_AI && color != uiState.playerColor
    val isActiveTurn = uiState.boardState.turn == color && uiState.status !is GameStatus.Finished && !uiState.isReviewing
    val isInCheck = (uiState.status as? GameStatus.InCheck)?.color == color
    val captured = if (color == PieceColor.WHITE) uiState.materialSummary.whiteCaptured else uiState.materialSummary.blackCaptured
    val advantage = if (color == PieceColor.WHITE) uiState.materialSummary.advantageForWhite else -uiState.materialSummary.advantageForWhite
    val timeMs = if (color == PieceColor.WHITE) uiState.whiteTimeMs else uiState.blackTimeMs
    val showClock = uiState.timeControl.initialMillis != null

    val name = when {
        isAi -> "Gambit AI · ${uiState.difficulty.ratingLabel}"
        uiState.gameMode == GameMode.VS_AI -> "You (${color.shortName})"
        else -> color.shortName
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActiveTurn) EspressoSurfaceHigh else EspressoSurface,
        border = BorderStroke(
            width = if (isInCheck || isActiveTurn) 1.3.dp else 1.dp,
            color = when {
                isInCheck -> CheckCrimson
                isActiveTurn -> ChampagneGold.copy(alpha = 0.72f)
                else -> OutlineSubtle
            },
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (color == PieceColor.WHITE) Color(0xFFECE2D0) else Color(0xFF1F1A15))
                        .border(1.dp, OutlineSubtle, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isAi) Icons.Rounded.Psychology else Icons.Rounded.Person,
                        contentDescription = null,
                        tint = if (color == PieceColor.WHITE) Color(0xFF2B2219) else WarmIvory,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        AnimatedVisibility(visible = isAi && uiState.isAiThinking, enter = fadeIn(), exit = fadeOut()) {
                            CircularProgressIndicator(
                                color = ChampagneGoldBright,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }

                    // Captured pieces & material advantage
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                        modifier = Modifier.height(18.dp),
                    ) {
                        val displayCaptured = captured.take(10)
                        for (pt in displayCaptured) {
                            Box(Modifier.size(15.dp)) {
                                ChessPieceGraphic(type = pt, color = color.opposite, showShadow = false)
                            }
                        }
                        if (captured.size > 10) {
                            Text(
                                text = "…",
                                fontSize = 11.sp,
                                color = ParchmentMuted,
                            )
                        }
                        if (advantage > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "+$advantage",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ChampagneGoldBright,
                            )
                        }
                    }
                }
            }

            if (showClock) {
                val isLowTime = timeMs < 15_000L
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        isActiveTurn && isLowTime -> CheckCrimson.copy(alpha = 0.25f)
                        isActiveTurn -> ChampagneGold.copy(alpha = 0.16f)
                        else -> EspressoBg.copy(alpha = 0.7f)
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isActiveTurn && isLowTime -> CheckCrimson
                            isActiveTurn -> ChampagneGold.copy(alpha = 0.6f)
                            else -> OutlineSubtle
                        },
                    ),
                ) {
                    Text(
                        text = formatClock(timeMs),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = when {
                            isActiveTurn && isLowTime -> LowTimeAmber
                            isActiveTurn -> WarmIvory
                            else -> ParchmentMuted
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            } else if (isActiveTurn) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isInCheck) CheckCrimson else ChampagneGoldBright),
                )
            }
        }
    }
}

@Composable
private fun MoveTickerStrip(
    uiState: ChessUiState,
    onOpenHistory: () -> Unit,
    onReturnLive: () -> Unit,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(uiState.moveHistory.size) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = EspressoSurface,
        border = BorderStroke(1.dp, OutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenHistory),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (uiState.moveHistory.isEmpty()) {
                Text(
                    text = if (uiState.isAiThinking) stringResource(id = R.string.label_thinking) else "Tap or drag a piece to start",
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentMuted,
                )
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val pairs = uiState.moveHistory.chunked(2)
                    for ((i, pair) in pairs.withIndex()) {
                        Text(
                            text = "${i + 1}.",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = ParchmentMuted,
                        )
                        val wIdx = i * 2
                        val bIdx = i * 2 + 1
                        val wActive = uiState.reviewMoveIndex == wIdx || (uiState.reviewMoveIndex == null && wIdx == uiState.moveHistory.lastIndex)
                        Text(
                            text = pair[0].san,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (wActive) FontWeight.Bold else FontWeight.Normal,
                            color = if (wActive) ChampagneGoldBright else WarmIvory,
                        )
                        if (pair.size > 1) {
                            val bActive = uiState.reviewMoveIndex == bIdx || (uiState.reviewMoveIndex == null && bIdx == uiState.moveHistory.lastIndex)
                            Text(
                                text = pair[1].san,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (bActive) FontWeight.Bold else FontWeight.Normal,
                                color = if (bActive) ChampagneGoldBright else WarmIvory,
                            )
                        }
                    }
                }
            }

            if (uiState.isReviewing) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "LIVE",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = ChampagneGoldBright,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ChampagneGold.copy(alpha = 0.2f))
                        .clickable(onClick = onReturnLive)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun GameBottomBar(
    uiState: ChessUiState,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onShowMoves: () -> Unit,
    onShowOptions: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EspressoSurface,
        border = BorderStroke(1.dp, OutlineSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ControlActionButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                label = stringResource(id = R.string.action_undo),
                enabled = uiState.canUndo,
                onClick = onUndo,
                modifier = Modifier
                    .weight(1f)
                    .testTag("action_undo_button"),
            )
            ControlActionButton(
                icon = Icons.Rounded.Lightbulb,
                label = stringResource(id = R.string.action_hint),
                enabled = uiState.isHumanTurn && !uiState.isHintLoading,
                highlighted = uiState.hintMove != null,
                loading = uiState.isHintLoading,
                onClick = onHint,
                modifier = Modifier
                    .weight(1f)
                    .testTag("action_hint_button"),
            )
            ControlActionButton(
                icon = Icons.Rounded.History,
                label = stringResource(id = R.string.action_moves),
                enabled = true,
                onClick = onShowMoves,
                modifier = Modifier
                    .weight(1f)
                    .testTag("action_moves_button"),
            )
            ControlActionButton(
                icon = Icons.Rounded.MoreHoriz,
                label = stringResource(id = R.string.action_options),
                enabled = true,
                onClick = onShowOptions,
                modifier = Modifier
                    .weight(1f)
                    .testTag("action_options_button"),
            )
        }
    }
}

@Composable
private fun ControlActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    highlighted: Boolean = false,
    loading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = when {
        highlighted -> ChampagneGoldBright
        enabled -> WarmIvory
        else -> ParchmentMuted.copy(alpha = 0.35f)
    }
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = ChampagneGoldBright,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
        )
    }
}

private fun formatClock(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    if (millis < 10_000L) {
        val tenths = (millis % 1000L) / 100L
        return String.format(Locale.US, "0:%02d.%d", totalSeconds, tenths)
    }
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
