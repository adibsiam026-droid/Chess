package com.example.chess

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class AppScreen {
    LOBBY,
    GAME,
}

enum class HapticCue {
    MOVE,
    CAPTURE,
    CHECK,
    GAME_OVER,
}

data class PendingPromotion(
    val from: Square,
    val to: Square,
    val color: PieceColor,
    val capturedPiece: Piece?,
)

data class ChessUiState(
    val screen: AppScreen = AppScreen.LOBBY,
    // Lobby selections
    val selectedMode: GameMode = GameMode.VS_AI,
    val selectedDifficulty: AiDifficulty = AiDifficulty.CLUB,
    val colorPreference: ColorPreference = ColorPreference.WHITE,
    val selectedTimeControl: TimeControl = TimeControl.RAPID_10_0,
    val savedMatch: SavedMatch? = null,
    // Active match metadata
    val gameMode: GameMode = GameMode.VS_AI,
    val difficulty: AiDifficulty = AiDifficulty.CLUB,
    val playerColor: PieceColor = PieceColor.WHITE,
    val timeControl: TimeControl = TimeControl.RAPID_10_0,
    // Live match state
    val boardState: BoardState = BoardState.startingPosition(),
    val moveHistory: List<MoveRecord> = emptyList(),
    val selectedSquare: Square? = null,
    val legalMovesForSelected: List<Move> = emptyList(),
    val pendingPromotion: PendingPromotion? = null,
    val status: GameStatus = GameStatus.Active,
    val isAiThinking: Boolean = false,
    val isHintLoading: Boolean = false,
    val hintMove: Move? = null,
    val isBoardFlipped: Boolean = false,
    val whiteTimeMs: Long = 0L,
    val blackTimeMs: Long = 0L,
    val evalCentipawns: Int = 0,
    val materialSummary: MaterialSummary = MaterialSummary(emptyList(), emptyList(), 0),
    // Review mode: null = live board, -1 = starting position, 0..n-1 = after move index
    val reviewMoveIndex: Int? = null,
    val resultDismissed: Boolean = false,
    // Preferences
    val settings: ChessSettings = ChessSettings(),
) {
    val displayBoardState: BoardState
        get() {
            val idx = reviewMoveIndex ?: return boardState
            if (idx < 0) return BoardState.startingPosition()
            val record = moveHistory.getOrNull(idx) ?: return boardState
            return BoardState.fromFen(record.fenAfter)
        }

    val lastMove: Move?
        get() {
            val idx = reviewMoveIndex
            return when {
                idx == null -> moveHistory.lastOrNull()?.move
                idx < 0 -> null
                else -> moveHistory.getOrNull(idx)?.move
            }
        }

    val isReviewing: Boolean get() = reviewMoveIndex != null

    val isHumanTurn: Boolean
        get() = status !is GameStatus.Finished &&
            !isReviewing &&
            (gameMode == GameMode.LOCAL_MULTIPLAYER || boardState.turn == playerColor)

    val canUndo: Boolean
        get() = moveHistory.isNotEmpty() && !isReviewing &&
            !(gameMode == GameMode.VS_AI && playerColor == PieceColor.BLACK && moveHistory.size == 1 && !isAiThinking)

    val statusText: String
        get() = when (val s = status) {
            is GameStatus.Finished -> when (s.winner) {
                null -> "Draw · ${s.reason.description}"
                else -> "${s.winner.shortName} wins · ${s.reason.description}"
            }
            is GameStatus.InCheck -> "${s.color.shortName} in check"
            GameStatus.Active -> when {
                isAiThinking -> "AI thinking…"
                else -> "${boardState.turn.shortName} to move"
            }
        }
}

class ChessViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = ChessPrefs(application)
    private val _uiState = MutableStateFlow(
        ChessUiState(
            settings = prefs.loadSettings(),
            savedMatch = prefs.loadMatch(),
        )
    )
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private val _haptics = MutableSharedFlow<HapticCue>(extraBufferCapacity = 4)
    val haptics: SharedFlow<HapticCue> = _haptics.asSharedFlow()

    private var stateHistory = mutableListOf(BoardState.startingPosition())
    private var positionCounts = mutableMapOf<String, Int>()
    private var aiJob: Job? = null
    private var hintJob: Job? = null
    private var clockJob: Job? = null
    private var lastClockTickMs: Long = 0L

    init {
        resetPositionCounts(stateHistory)
    }

    // --- Lobby Configuration ---
    fun setLobbyMode(mode: GameMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun setLobbyDifficulty(difficulty: AiDifficulty) {
        _uiState.update { it.copy(selectedDifficulty = difficulty) }
    }

    fun setColorPreference(pref: ColorPreference) {
        _uiState.update { it.copy(colorPreference = pref) }
    }

    fun setLobbyTimeControl(tc: TimeControl) {
        _uiState.update { it.copy(selectedTimeControl = tc) }
    }

    // --- Settings ---
    fun updateSettings(transform: (ChessSettings) -> ChessSettings) {
        val next = transform(_uiState.value.settings)
        prefs.saveSettings(next)
        _uiState.update { state ->
            val flipped = if (state.gameMode == GameMode.LOCAL_MULTIPLAYER && next.autoFlipLocal && !state.isReviewing) {
                state.boardState.turn == PieceColor.BLACK
            } else {
                state.isBoardFlipped
            }
            state.copy(settings = next, isBoardFlipped = flipped)
        }
    }

    // --- Game Lifecycle ---
    fun startNewGame() {
        val s = _uiState.value
        val resolvedColor = when (s.selectedMode) {
            GameMode.LOCAL_MULTIPLAYER -> PieceColor.WHITE
            GameMode.VS_AI -> when (s.colorPreference) {
                ColorPreference.WHITE -> PieceColor.WHITE
                ColorPreference.BLACK -> PieceColor.BLACK
                ColorPreference.RANDOM -> if (Random.nextBoolean()) PieceColor.WHITE else PieceColor.BLACK
            }
        }
        launchMatch(
            mode = s.selectedMode,
            difficulty = s.selectedDifficulty,
            playerColor = resolvedColor,
            timeControl = s.selectedTimeControl,
        )
    }

    fun rematch(swapColors: Boolean = true) {
        val s = _uiState.value
        val nextColor = if (s.gameMode == GameMode.VS_AI && swapColors) {
            s.playerColor.opposite
        } else {
            s.playerColor
        }
        launchMatch(
            mode = s.gameMode,
            difficulty = s.difficulty,
            playerColor = nextColor,
            timeControl = s.timeControl,
        )
    }

    private fun launchMatch(
        mode: GameMode,
        difficulty: AiDifficulty,
        playerColor: PieceColor,
        timeControl: TimeControl,
    ) {
        cancelBackgroundJobs()
        val startBoard = BoardState.startingPosition()
        stateHistory = mutableListOf(startBoard)
        resetPositionCounts(stateHistory)

        val initMs = timeControl.initialMillis ?: 0L
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameMode = mode,
                difficulty = difficulty,
                playerColor = playerColor,
                timeControl = timeControl,
                boardState = startBoard,
                moveHistory = emptyList(),
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                status = GameStatus.Active,
                isAiThinking = false,
                isHintLoading = false,
                hintMove = null,
                isBoardFlipped = (mode == GameMode.VS_AI && playerColor == PieceColor.BLACK),
                whiteTimeMs = initMs,
                blackTimeMs = initMs,
                evalCentipawns = 0,
                materialSummary = MaterialSummary(emptyList(), emptyList(), 0),
                reviewMoveIndex = null,
                resultDismissed = false,
            )
        }
        persistCurrentMatch()
        startClockLoop()

        if (mode == GameMode.VS_AI && playerColor == PieceColor.BLACK) {
            triggerAiTurn()
        }
    }

    fun resumeSavedGame() {
        val saved = _uiState.value.savedMatch ?: prefs.loadMatch() ?: return
        cancelBackgroundJobs()

        var board = BoardState.startingPosition()
        val boards = mutableListOf(board)
        val records = mutableListOf<MoveRecord>()
        resetPositionCounts(boards)

        for (uci in saved.moveUcis) {
            val legal = ChessEngine.generateLegalMoves(board, board.turn)
            val matched = legal.firstOrNull { it.uci == uci } ?: break
            val next = ChessEngine.applyMoveUnchecked(board, matched)
            val key = next.positionKey()
            positionCounts[key] = (positionCounts[key] ?: 0) + 1
            val san = ChessEngine.formatSan(board, matched, next, positionCounts)
            records.add(
                MoveRecord(
                    move = matched,
                    san = san,
                    color = board.turn,
                    fullMoveNumber = board.fullMoveNumber,
                    fenAfter = next.toFen(),
                )
            )
            board = next
            boards.add(board)
        }

        stateHistory = boards
        val status = ChessEngine.evaluateStatus(board, positionCounts)
        val eval = ChessAiEngine.evaluateCentipawns(board)
        val flipped = when {
            saved.mode == GameMode.VS_AI -> saved.playerColor == PieceColor.BLACK
            _uiState.value.settings.autoFlipLocal -> board.turn == PieceColor.BLACK
            else -> false
        }

        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameMode = saved.mode,
                difficulty = saved.difficulty,
                playerColor = saved.playerColor,
                timeControl = saved.timeControl,
                boardState = board,
                moveHistory = records,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                status = status,
                isAiThinking = false,
                isHintLoading = false,
                hintMove = null,
                isBoardFlipped = flipped,
                whiteTimeMs = saved.whiteTimeMs,
                blackTimeMs = saved.blackTimeMs,
                evalCentipawns = eval,
                materialSummary = ChessEngine.computeMaterialSummary(board),
                reviewMoveIndex = null,
                resultDismissed = false,
            )
        }

        if (status !is GameStatus.Finished) {
            startClockLoop()
            if (saved.mode == GameMode.VS_AI && board.turn != saved.playerColor) {
                triggerAiTurn()
            }
        }
    }

    fun returnToLobby() {
        cancelBackgroundJobs()
        val s = _uiState.value
        if (s.status !is GameStatus.Finished && s.moveHistory.isNotEmpty()) {
            persistCurrentMatch()
        } else if (s.status is GameStatus.Finished) {
            clearSavedMatch()
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.LOBBY,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                isAiThinking = false,
                isHintLoading = false,
                hintMove = null,
                reviewMoveIndex = null,
                savedMatch = prefs.loadMatch(),
            )
        }
    }

    // --- Board Interaction ---
    fun onSquareTapped(square: Square) {
        val s = _uiState.value
        if (!s.isHumanTurn || s.pendingPromotion != null) return

        val tappedPiece = s.boardState.pieceAt(square)
        val currentSelected = s.selectedSquare

        // If a legal destination for the selected piece is tapped, play it
        if (currentSelected != null) {
            val matchingMoves = s.legalMovesForSelected.filter { it.to == square }
            if (matchingMoves.isNotEmpty()) {
                handleMoveCandidates(matchingMoves)
                return
            }
        }

        // Selecting or switching to another friendly piece
        if (tappedPiece != null && tappedPiece.color == s.boardState.turn) {
            if (currentSelected == square) {
                _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
            } else {
                val legal = ChessEngine.generateLegalMovesFrom(s.boardState, square)
                _uiState.update { it.copy(selectedSquare = square, legalMovesForSelected = legal) }
            }
        } else {
            _uiState.update { it.copy(selectedSquare = null, legalMovesForSelected = emptyList()) }
        }
    }

    fun onPieceDragged(from: Square, to: Square) {
        val s = _uiState.value
        if (!s.isHumanTurn || s.pendingPromotion != null || from == to) return
        val legal = ChessEngine.generateLegalMovesFrom(s.boardState, from)
        val matching = legal.filter { it.to == to }
        if (matching.isNotEmpty()) {
            handleMoveCandidates(matching)
        }
    }

    private fun handleMoveCandidates(candidates: List<Move>) {
        if (candidates.size > 1 && candidates.all { it.promotion != null }) {
            val first = candidates.first()
            val color = _uiState.value.boardState.turn
            _uiState.update {
                it.copy(
                    pendingPromotion = PendingPromotion(
                        from = first.from,
                        to = first.to,
                        color = color,
                        capturedPiece = first.capturedPiece,
                    )
                )
            }
        } else {
            commitMove(candidates.first())
        }
    }

    fun completePromotion(pieceType: PieceType) {
        val s = _uiState.value
        val pending = s.pendingPromotion ?: return
        val legal = ChessEngine.generateLegalMovesFrom(s.boardState, pending.from)
        val chosen = legal.firstOrNull { it.to == pending.to && it.promotion == pieceType }
        _uiState.update { it.copy(pendingPromotion = null) }
        if (chosen != null) commitMove(chosen)
    }

    fun cancelPromotion() {
        _uiState.update { it.copy(pendingPromotion = null) }
    }

    private fun commitMove(move: Move) {
        val s = _uiState.value
        val before = s.boardState
        val after = ChessEngine.applyMoveUnchecked(before, move)
        val key = after.positionKey()
        positionCounts[key] = (positionCounts[key] ?: 0) + 1
        stateHistory.add(after)

        val san = ChessEngine.formatSan(before, move, after, positionCounts)
        val record = MoveRecord(
            move = move,
            san = san,
            color = before.turn,
            fullMoveNumber = before.fullMoveNumber,
            fenAfter = after.toFen(),
        )
        val newHistory = s.moveHistory + record
        val newStatus = ChessEngine.evaluateStatus(after, positionCounts)
        val eval = ChessAiEngine.evaluateCentipawns(after)

        // Add increment to the player who just moved
        val inc = s.timeControl.incrementMillis
        val hasClock = s.timeControl.initialMillis != null && newHistory.size >= 2
        val newWhiteMs = if (hasClock && before.turn == PieceColor.WHITE) s.whiteTimeMs + inc else s.whiteTimeMs
        val newBlackMs = if (hasClock && before.turn == PieceColor.BLACK) s.blackTimeMs + inc else s.blackTimeMs

        val nextFlipped = if (
            s.gameMode == GameMode.LOCAL_MULTIPLAYER &&
            s.settings.autoFlipLocal &&
            newStatus !is GameStatus.Finished
        ) {
            after.turn == PieceColor.BLACK
        } else {
            s.isBoardFlipped
        }

        hintJob?.cancel()
        _uiState.update {
            it.copy(
                boardState = after,
                moveHistory = newHistory,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                status = newStatus,
                hintMove = null,
                isHintLoading = false,
                isBoardFlipped = nextFlipped,
                whiteTimeMs = newWhiteMs,
                blackTimeMs = newBlackMs,
                evalCentipawns = eval,
                materialSummary = ChessEngine.computeMaterialSummary(after),
                reviewMoveIndex = null,
                resultDismissed = false,
            )
        }

        // Haptics + sound
        val isCapture = move.capturedPiece != null || move.isEnPassant
        val isCastle = move.isCastleKingSide || move.isCastleQueenSide
        val isCheck = newStatus is GameStatus.InCheck
        val isGameOver = newStatus is GameStatus.Finished

        if (s.settings.hapticsEnabled) {
            val cue = when {
                isGameOver -> HapticCue.GAME_OVER
                isCheck -> HapticCue.CHECK
                isCapture -> HapticCue.CAPTURE
                else -> HapticCue.MOVE
            }
            _haptics.tryEmit(cue)
        }

        viewModelScope.launch {
            ChessSoundManager.playMoveSound(
                enabled = s.settings.soundEnabled,
                isCapture = isCapture,
                isCastle = isCastle,
                isCheck = isCheck,
                isGameOver = isGameOver,
            )
        }

        if (isGameOver) {
            clockJob?.cancel()
            clearSavedMatch()
        } else {
            persistCurrentMatch()
            if (s.gameMode == GameMode.VS_AI && after.turn != s.playerColor) {
                triggerAiTurn()
            }
        }
    }

    private fun triggerAiTurn() {
        aiJob?.cancel()
        val s = _uiState.value
        val snapshotBoard = s.boardState
        val difficulty = s.difficulty
        val uciHistory = s.moveHistory.map { it.move.uci }

        _uiState.update { it.copy(isAiThinking = true, hintMove = null) }

        aiJob = viewModelScope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            val bestMove = withContext(Dispatchers.Default) {
                ChessAiEngine.chooseMove(snapshotBoard, difficulty, uciHistory)
            }
            // Brief natural cadence so AI moves feel calm and legible
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            val minDelay = 340L
            if (elapsed < minDelay) delay(minDelay - elapsed)

            val current = _uiState.value
            if (current.screen != AppScreen.GAME || current.status is GameStatus.Finished) {
                _uiState.update { it.copy(isAiThinking = false) }
                return@launch
            }
            _uiState.update { it.copy(isAiThinking = false) }
            if (bestMove != null && current.boardState == snapshotBoard) {
                commitMove(bestMove)
            }
        }
    }

    // --- Actions ---
    fun undoMove() {
        val s = _uiState.value
        if (s.moveHistory.isEmpty() || s.isReviewing) return

        aiJob?.cancel()
        hintJob?.cancel()

        val pliesToUndo = when {
            s.gameMode == GameMode.LOCAL_MULTIPLAYER -> 1
            s.isAiThinking -> 1
            s.boardState.turn == s.playerColor && s.moveHistory.size >= 2 -> 2
            else -> 1
        }.coerceAtMost(s.moveHistory.size)

        repeat(pliesToUndo) {
            if (stateHistory.size > 1) {
                stateHistory.removeAt(stateHistory.lastIndex)
            }
        }
        resetPositionCounts(stateHistory)

        val restoredBoard = stateHistory.last()
        val newHistory = s.moveHistory.dropLast(pliesToUndo)
        val status = ChessEngine.evaluateStatus(restoredBoard, positionCounts)
        val eval = ChessAiEngine.evaluateCentipawns(restoredBoard)
        val nextFlipped = if (s.gameMode == GameMode.LOCAL_MULTIPLAYER && s.settings.autoFlipLocal) {
            restoredBoard.turn == PieceColor.BLACK
        } else {
            s.isBoardFlipped
        }

        _uiState.update {
            it.copy(
                boardState = restoredBoard,
                moveHistory = newHistory,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                pendingPromotion = null,
                status = status,
                isAiThinking = false,
                isHintLoading = false,
                hintMove = null,
                isBoardFlipped = nextFlipped,
                evalCentipawns = eval,
                materialSummary = ChessEngine.computeMaterialSummary(restoredBoard),
                reviewMoveIndex = null,
                resultDismissed = false,
            )
        }
        persistCurrentMatch()
        if (clockJob?.isActive != true && status !is GameStatus.Finished) {
            startClockLoop()
        }
    }

    fun requestHint() {
        val s = _uiState.value
        if (!s.isHumanTurn || s.isHintLoading || s.hintMove != null) return
        val board = s.boardState
        _uiState.update { it.copy(isHintLoading = true) }
        hintJob?.cancel()
        hintJob = viewModelScope.launch {
            val move = withContext(Dispatchers.Default) {
                ChessAiEngine.findHintMove(board)
            }
            _uiState.update { current ->
                if (current.boardState == board && !current.isReviewing) {
                    current.copy(isHintLoading = false, hintMove = move)
                } else {
                    current.copy(isHintLoading = false)
                }
            }
        }
    }

    fun flipBoard() {
        _uiState.update { it.copy(isBoardFlipped = !it.isBoardFlipped) }
    }

    fun resign() {
        val s = _uiState.value
        if (s.status is GameStatus.Finished) return
        cancelBackgroundJobs()
        val resigningColor = if (s.gameMode == GameMode.VS_AI) s.playerColor else s.boardState.turn
        val finished = GameStatus.Finished(winner = resigningColor.opposite, reason = EndReason.RESIGNATION)
        clearSavedMatch()
        _uiState.update {
            it.copy(
                status = finished,
                isAiThinking = false,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                hintMove = null,
                resultDismissed = false,
            )
        }
        if (s.settings.hapticsEnabled) _haptics.tryEmit(HapticCue.GAME_OVER)
        viewModelScope.launch { ChessSoundManager.playMoveSound(s.settings.soundEnabled, isGameOver = true) }
    }

    fun agreeDraw() {
        val s = _uiState.value
        if (s.status is GameStatus.Finished) return
        cancelBackgroundJobs()
        clearSavedMatch()
        _uiState.update {
            it.copy(
                status = GameStatus.Finished(winner = null, reason = EndReason.AGREED_DRAW),
                isAiThinking = false,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                hintMove = null,
                resultDismissed = false,
            )
        }
        if (s.settings.hapticsEnabled) _haptics.tryEmit(HapticCue.GAME_OVER)
        viewModelScope.launch { ChessSoundManager.playMoveSound(s.settings.soundEnabled, isGameOver = true) }
    }

    fun dismissResultDialog() {
        _uiState.update { it.copy(resultDismissed = true) }
    }

    fun selectReviewMove(index: Int?) {
        val s = _uiState.value
        val clamped = when {
            index == null -> null
            index >= s.moveHistory.lastIndex -> null
            index < -1 -> -1
            else -> index
        }
        _uiState.update {
            it.copy(
                reviewMoveIndex = clamped,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                hintMove = null,
            )
        }
    }

    fun stepReviewBackward() {
        val s = _uiState.value
        if (s.moveHistory.isEmpty()) return
        val next = when (val cur = s.reviewMoveIndex) {
            null -> s.moveHistory.lastIndex - 1
            else -> (cur - 1).coerceAtLeast(-1)
        }
        selectReviewMove(next)
    }

    fun stepReviewForward() {
        val s = _uiState.value
        val cur = s.reviewMoveIndex ?: return
        if (cur + 1 >= s.moveHistory.lastIndex) {
            selectReviewMove(null)
        } else {
            selectReviewMove(cur + 1)
        }
    }

    // --- Clock & Persistence ---
    private fun startClockLoop() {
        clockJob?.cancel()
        if (_uiState.value.timeControl.initialMillis == null) return
        lastClockTickMs = SystemClock.elapsedRealtime()
        clockJob = viewModelScope.launch {
            while (true) {
                delay(100L)
                val now = SystemClock.elapsedRealtime()
                val delta = (now - lastClockTickMs).coerceAtLeast(0L)
                lastClockTickMs = now

                val s = _uiState.value
                if (s.screen != AppScreen.GAME || s.status is GameStatus.Finished || s.moveHistory.isEmpty() || s.isReviewing) {
                    continue
                }

                if (s.boardState.turn == PieceColor.WHITE) {
                    val nextMs = (s.whiteTimeMs - delta).coerceAtLeast(0L)
                    if (nextMs == 0L) {
                        handleTimeout(PieceColor.WHITE)
                        break
                    } else {
                        _uiState.update { it.copy(whiteTimeMs = nextMs) }
                    }
                } else {
                    val nextMs = (s.blackTimeMs - delta).coerceAtLeast(0L)
                    if (nextMs == 0L) {
                        handleTimeout(PieceColor.BLACK)
                        break
                    } else {
                        _uiState.update { it.copy(blackTimeMs = nextMs) }
                    }
                }
            }
        }
    }

    private fun handleTimeout(flaggedColor: PieceColor) {
        cancelBackgroundJobs()
        clearSavedMatch()
        _uiState.update {
            it.copy(
                whiteTimeMs = if (flaggedColor == PieceColor.WHITE) 0L else it.whiteTimeMs,
                blackTimeMs = if (flaggedColor == PieceColor.BLACK) 0L else it.blackTimeMs,
                status = GameStatus.Finished(winner = flaggedColor.opposite, reason = EndReason.TIMEOUT),
                isAiThinking = false,
                selectedSquare = null,
                legalMovesForSelected = emptyList(),
                hintMove = null,
                resultDismissed = false,
            )
        }
        if (_uiState.value.settings.hapticsEnabled) _haptics.tryEmit(HapticCue.GAME_OVER)
        viewModelScope.launch { ChessSoundManager.playMoveSound(_uiState.value.settings.soundEnabled, isGameOver = true) }
    }

    private fun persistCurrentMatch() {
        val s = _uiState.value
        if (s.moveHistory.isEmpty() || s.status is GameStatus.Finished) return
        val saved = SavedMatch(
            mode = s.gameMode,
            difficulty = s.difficulty,
            playerColor = s.playerColor,
            timeControl = s.timeControl,
            whiteTimeMs = s.whiteTimeMs,
            blackTimeMs = s.blackTimeMs,
            moveUcis = s.moveHistory.map { it.move.uci },
        )
        prefs.saveMatch(saved)
        _uiState.update { it.copy(savedMatch = saved) }
    }

    private fun clearSavedMatch() {
        prefs.saveMatch(null)
        _uiState.update { it.copy(savedMatch = null) }
    }

    private fun resetPositionCounts(states: List<BoardState>) {
        positionCounts.clear()
        for (st in states) {
            val key = st.positionKey()
            positionCounts[key] = (positionCounts[key] ?: 0) + 1
        }
    }

    private fun cancelBackgroundJobs() {
        aiJob?.cancel()
        hintJob?.cancel()
        clockJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        cancelBackgroundJobs()
    }
}
