package com.example.chess

import kotlin.math.abs
import kotlin.random.Random

/**
 * Self-contained algorithmic chess AI using Negamax, Alpha-Beta pruning,
 * quiescence search, MVV-LVA move ordering, and piece-square tables.
 * Operates on a fast mutable IntArray representation to stay snappy on mobile.
 */
object ChessAiEngine {

    // Piece encoding: 0 empty; White: +1..+6; Black: -1..-6
    private const val EMPTY = 0
    private const val PAWN = 1
    private const val KNIGHT = 2
    private const val BISHOP = 3
    private const val ROOK = 4
    private const val QUEEN = 5
    private const val KING = 6

    private const val INF = 1_000_000
    private const val MATE_SCORE = 900_000

    private val pieceValues = intArrayOf(0, 100, 320, 330, 500, 900, 20000)

    // Piece-square tables from White's perspective (row 0 = rank 8, row 7 = rank 1)
    private val pawnPst = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5,  5, 10, 27, 27, 10,  5,  5,
        0,  0,  0, 24, 24,  0,  0,  0,
        5, -5,-10,  0,  0,-10, -5,  5,
        5, 10, 10,-20,-20, 10, 10,  5,
        0,  0,  0,  0,  0,  0,  0,  0,
    )

    private val knightPst = intArrayOf(
        -50,-40,-30,-30,-30,-30,-40,-50,
        -40,-20,  0,  0,  0,  0,-20,-40,
        -30,  0, 12, 16, 16, 12,  0,-30,
        -30,  5, 16, 22, 22, 16,  5,-30,
        -30,  0, 16, 22, 22, 16,  0,-30,
        -30,  5, 12, 16, 16, 12,  5,-30,
        -40,-20,  0,  5,  5,  0,-20,-40,
        -50,-40,-30,-30,-30,-30,-40,-50,
    )

    private val bishopPst = intArrayOf(
        -20,-10,-10,-10,-10,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  8, 12, 12,  8,  0,-10,
        -10,  5,  8, 12, 12,  8,  5,-10,
        -10,  0, 12, 12, 12, 12,  0,-10,
        -10, 10, 10, 10, 10, 10, 10,-10,
        -10,  6,  0,  0,  0,  0,  6,-10,
        -20,-10,-10,-10,-10,-10,-10,-20,
    )

    private val rookPst = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        5, 12, 12, 12, 12, 12, 12,  5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        0,  0,  4,  8,  8,  4,  0,  0,
    )

    private val queenPst = intArrayOf(
        -20,-10,-10, -5, -5,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  5,  5,  5,  5,  0,-10,
        -5,  0,  5,  5,  5,  5,  0, -5,
        0,  0,  5,  5,  5,  5,  0, -5,
        -10,  5,  5,  5,  5,  5,  0,-10,
        -10,  0,  5,  0,  0,  0,  0,-10,
        -20,-10,-10, -5, -5,-10,-10,-20,
    )

    private val kingMiddlePst = intArrayOf(
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -20,-30,-30,-40,-40,-30,-30,-20,
        -10,-20,-20,-20,-20,-20,-20,-10,
        20, 20,  0,  0,  0,  0, 20, 20,
        20, 32, 10,  0,  0, 10, 32, 20,
    )

    private val kingEndPst = intArrayOf(
        -50,-40,-30,-20,-20,-30,-40,-50,
        -30,-20,-10,  0,  0,-10,-20,-30,
        -30,-10, 20, 30, 30, 20,-10,-30,
        -30,-10, 30, 40, 40, 30,-10,-30,
        -30,-10, 30, 40, 40, 30,-10,-30,
        -30,-10, 20, 30, 30, 20,-10,-30,
        -30,-30,  0,  0,  0,  0,-30,-30,
        -50,-30,-30,-30,-30,-30,-30,-50,
    )

    // Small curated opening book (keyed by UCI sequence) for lively, varied openings
    private val openingBook: Map<String, List<String>> = mapOf(
        "" to listOf("e2e4", "d2d4", "c2c4", "g1f3"),
        "e2e4" to listOf("e7e5", "c7c5", "e7e6", "c7c6"),
        "d2d4" to listOf("d7d5", "g8f6", "e7e6"),
        "c2c4" to listOf("e7e5", "g8f6", "c7c5"),
        "g1f3" to listOf("d7d5", "g8f6", "c7c5"),
        "e2e4 e7e5" to listOf("g1f3", "f1c4", "b1c3"),
        "e2e4 e7e5 g1f3" to listOf("b8c6", "g8f6"),
        "e2e4 e7e5 g1f3 b8c6" to listOf("f1b5", "f1c4", "d2d4"),
        "e2e4 c7c5" to listOf("g1f3", "b1c3"),
        "d2d4 d7d5" to listOf("c2c4", "g1f3"),
        "d2d4 g8f6" to listOf("c2c4", "g1f3"),
    )

    fun chooseMove(
        state: BoardState,
        difficulty: AiDifficulty,
        moveHistoryUci: List<String> = emptyList(),
        allowOpeningBook: Boolean = true,
        rng: Random = Random.Default,
    ): Move? {
        val legalMoves = ChessEngine.generateLegalMoves(state, state.turn)
        if (legalMoves.isEmpty()) return null
        if (legalMoves.size == 1) return legalMoves.first()

        // Only consult opening book on true opening positions (not midgame hints/tests)
        val isRealOpening = allowOpeningBook &&
            difficulty != AiDifficulty.NOVICE &&
            state.fullMoveNumber <= 3 &&
            (moveHistoryUci.isNotEmpty() || state.positionKey() == BoardState.startingPosition().positionKey())
        if (isRealOpening) {
            val useBook = difficulty != AiDifficulty.CASUAL || rng.nextFloat() < 0.65f
            if (useBook) {
                val key = moveHistoryUci.joinToString(" ")
                val options = openingBook[key]
                if (!options.isNullOrEmpty()) {
                    val chosenUci = options[rng.nextInt(options.size)]
                    val bookMove = legalMoves.firstOrNull { it.uci == chosenUci }
                    if (bookMove != null) return bookMove
                }
            }
        }

        val sb = SearchBoard.fromBoardState(state)
        val deadline = System.currentTimeMillis() + difficulty.maxTimeMs

        // Score all root moves with iterative deepening up to target depth
        var scoredMoves = emptyList<Pair<Move, Int>>()
        for (depth in 1..difficulty.searchDepth) {
            if (depth > 1 && System.currentTimeMillis() >= deadline) break
            val ctx = SearchContext(deadline = deadline)
            val current = ArrayList<Pair<Move, Int>>(legalMoves.size)
            val ordered = if (scoredMoves.isEmpty()) {
                orderMoves(legalMoves, sb)
            } else {
                scoredMoves.sortedByDescending { it.second }.map { it.first }
            }

            var aborted = false
            for (move in ordered) {
                val undo = sb.makeMove(move)
                val score = -negamax(sb, depth - 1, -INF, INF, 1, ctx)
                sb.unmakeMove(move, undo)
                if (ctx.timedOut && depth > 1) {
                    aborted = true
                    break
                }
                current.add(move to score)
            }

            if (!aborted && current.isNotEmpty()) {
                scoredMoves = current.sortedByDescending { it.second }
            }
        }

        if (scoredMoves.isEmpty()) return legalMoves[rng.nextInt(legalMoves.size)]

        // Apply slight human-like imperfection on lower levels
        val bestScore = scoredMoves.first().second
        if (difficulty.blunderChance > 0f && rng.nextFloat() < difficulty.blunderChance) {
            val poolSize = minOf(scoredMoves.size, if (difficulty == AiDifficulty.NOVICE) 5 else 3)
            val pick = scoredMoves.take(poolSize).filter { it.second > bestScore - 350 }
            if (pick.isNotEmpty()) return pick[rng.nextInt(pick.size)].first
        }

        // Tie-break among nearly equal best moves for variety
        val tolerance = when (difficulty) {
            AiDifficulty.NOVICE -> 40
            AiDifficulty.CASUAL -> 18
            AiDifficulty.CLUB -> 8
            AiDifficulty.MASTER -> 3
        }
        val bestCandidates = scoredMoves.filter { it.second >= bestScore - tolerance }
        return bestCandidates[rng.nextInt(bestCandidates.size)].first
    }

    fun findHintMove(state: BoardState): Move? {
        return chooseMove(
            state = state,
            difficulty = AiDifficulty.CLUB,
            moveHistoryUci = emptyList(),
            allowOpeningBook = false,
        )
    }

    /**
     * Fast centipawn evaluation from White's perspective (positive = White advantage).
     */
    fun evaluateCentipawns(state: BoardState): Int {
        val sb = SearchBoard.fromBoardState(state)
        val raw = evaluate(sb)
        return if (sb.whiteToMove) raw else -raw
    }

    private class SearchContext(val deadline: Long) {
        var nodes: Int = 0
        var timedOut: Boolean = false

        fun checkTime(): Boolean {
            if ((++nodes and 1023) == 0 && System.currentTimeMillis() >= deadline) {
                timedOut = true
            }
            return timedOut
        }
    }

    private fun negamax(
        sb: SearchBoard,
        depth: Int,
        alphaInit: Int,
        beta: Int,
        ply: Int,
        ctx: SearchContext,
    ): Int {
        if (ctx.checkTime()) return 0
        if (depth <= 0) {
            return quiescence(sb, alphaInit, beta, 0, ctx)
        }

        val moves = sb.generateLegalMoves()
        if (moves.isEmpty()) {
            return if (sb.isInCheck(sb.whiteToMove)) {
                -MATE_SCORE + ply
            } else {
                0 // Stalemate
            }
        }

        val ordered = orderMoves(moves, sb)
        var alpha = alphaInit
        var best = -INF

        for (move in ordered) {
            val undo = sb.makeMove(move)
            val score = -negamax(sb, depth - 1, -beta, -alpha, ply + 1, ctx)
            sb.unmakeMove(move, undo)
            if (ctx.timedOut) return 0
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return best
    }

    private fun quiescence(
        sb: SearchBoard,
        alphaInit: Int,
        beta: Int,
        qDepth: Int,
        ctx: SearchContext,
    ): Int {
        if (ctx.checkTime()) return 0
        val standPat = evaluate(sb)
        if (standPat >= beta) return beta
        var alpha = if (standPat > alphaInit) standPat else alphaInit
        if (qDepth >= 4) return standPat

        val tacticalMoves = sb.generateLegalMoves(capturesOnly = true)
        val ordered = orderMoves(tacticalMoves, sb)
        for (move in ordered) {
            val undo = sb.makeMove(move)
            val score = -quiescence(sb, -beta, -alpha, qDepth + 1, ctx)
            sb.unmakeMove(move, undo)
            if (ctx.timedOut) return 0
            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun evaluate(sb: SearchBoard): Int {
        var score = 0
        var nonPawnMaterial = 0
        var whiteBishops = 0
        var blackBishops = 0
        var whiteKingIdx = -1
        var blackKingIdx = -1

        for (i in 0 until 64) {
            val code = sb.board[i]
            if (code == EMPTY) continue
            val isWhite = code > 0
            val type = abs(code)
            val pstIdx = if (isWhite) i else ((7 - (i / 8)) * 8 + (i % 8))

            val value = pieceValues[type]
            val bonus = when (type) {
                PAWN -> pawnPst[pstIdx]
                KNIGHT -> {
                    nonPawnMaterial += 320
                    knightPst[pstIdx]
                }
                BISHOP -> {
                    nonPawnMaterial += 330
                    if (isWhite) whiteBishops++ else blackBishops++
                    bishopPst[pstIdx]
                }
                ROOK -> {
                    nonPawnMaterial += 500
                    rookPst[pstIdx]
                }
                QUEEN -> {
                    nonPawnMaterial += 900
                    queenPst[pstIdx]
                }
                KING -> {
                    if (isWhite) whiteKingIdx = pstIdx else blackKingIdx = pstIdx
                    0
                }
                else -> 0
            }

            if (isWhite) score += value + bonus else score -= value + bonus
        }

        // Endgame king centralization vs middlegame safety
        val isEndgame = nonPawnMaterial < 2600
        if (whiteKingIdx >= 0) {
            score += if (isEndgame) kingEndPst[whiteKingIdx] else kingMiddlePst[whiteKingIdx]
        }
        if (blackKingIdx >= 0) {
            score -= if (isEndgame) kingEndPst[blackKingIdx] else kingMiddlePst[blackKingIdx]
        }

        // Bishop pair bonus
        if (whiteBishops >= 2) score += 32
        if (blackBishops >= 2) score -= 32

        return if (sb.whiteToMove) score else -score
    }

    private fun orderMoves(moves: List<Move>, sb: SearchBoard): List<Move> {
        return moves.sortedByDescending { m ->
            var s = 0
            val victim = if (m.isEnPassant) PAWN else abs(sb.board[m.to.index])
            val attacker = abs(sb.board[m.from.index])
            if (victim != EMPTY) {
                // MVV-LVA: prioritize capturing high-value pieces with low-value pieces
                s += 10_000 + pieceValues[victim] * 10 - pieceValues[attacker]
            }
            if (m.promotion != null) {
                s += 9_000 + (m.promotion.value * 100)
            }
            if (m.isCastleKingSide || m.isCastleQueenSide) {
                s += 400
            }
            s
        }
    }

    private data class UndoInfo(
        val capturedCode: Int,
        val capturedIndex: Int,
        val castlingMask: Int,
        val epIndex: Int,
        val halfMove: Int,
    )

    private class SearchBoard(
        val board: IntArray,
        var whiteToMove: Boolean,
        var castlingMask: Int, // bit 0: WK, 1: WQ, 2: BK, 3: BQ
        var epIndex: Int,      // -1 if none
        var halfMove: Int,
    ) {
        fun makeMove(move: Move): UndoInfo {
            val fromIdx = move.from.index
            val toIdx = move.to.index
            val moving = board[fromIdx]
            val capIdx = if (move.isEnPassant) move.from.row * 8 + move.to.col else toIdx
            val capCode = board[capIdx]

            val undo = UndoInfo(capCode, capIdx, castlingMask, epIndex, halfMove)

            board[fromIdx] = EMPTY
            if (move.isEnPassant) board[capIdx] = EMPTY
            board[toIdx] = if (move.promotion != null) {
                val pCode = typeToCode(move.promotion)
                if (moving > 0) pCode else -pCode
            } else {
                moving
            }

            if (move.isCastleKingSide) {
                val row = move.from.row
                board[row * 8 + 5] = board[row * 8 + 7]
                board[row * 8 + 7] = EMPTY
            } else if (move.isCastleQueenSide) {
                val row = move.from.row
                board[row * 8 + 3] = board[row * 8 + 0]
                board[row * 8 + 0] = EMPTY
            }

            // Castling mask updates
            if (moving == KING) castlingMask = castlingMask and 0b1100
            else if (moving == -KING) castlingMask = castlingMask and 0b0011
            if (fromIdx == 63 || toIdx == 63) castlingMask = castlingMask and 0b1110
            if (fromIdx == 56 || toIdx == 56) castlingMask = castlingMask and 0b1101
            if (fromIdx == 7 || toIdx == 7) castlingMask = castlingMask and 0b1011
            if (fromIdx == 0 || toIdx == 0) castlingMask = castlingMask and 0b0111

            epIndex = if (abs(moving) == PAWN && abs(move.to.row - move.from.row) == 2) {
                ((move.from.row + move.to.row) / 2) * 8 + move.from.col
            } else {
                -1
            }

            halfMove = if (abs(moving) == PAWN || capCode != EMPTY) 0 else halfMove + 1
            whiteToMove = !whiteToMove
            return undo
        }

        fun unmakeMove(move: Move, undo: UndoInfo) {
            whiteToMove = !whiteToMove
            val fromIdx = move.from.index
            val toIdx = move.to.index
            val placed = board[toIdx]
            board[fromIdx] = if (move.promotion != null) {
                if (placed > 0) PAWN else -PAWN
            } else {
                placed
            }
            board[toIdx] = EMPTY
            board[undo.capturedIndex] = undo.capturedCode

            if (move.isCastleKingSide) {
                val row = move.from.row
                board[row * 8 + 7] = board[row * 8 + 5]
                board[row * 8 + 5] = EMPTY
            } else if (move.isCastleQueenSide) {
                val row = move.from.row
                board[row * 8 + 0] = board[row * 8 + 3]
                board[row * 8 + 3] = EMPTY
            }

            castlingMask = undo.castlingMask
            epIndex = undo.epIndex
            halfMove = undo.halfMove
        }

        fun isInCheck(white: Boolean): Boolean {
            val targetKing = if (white) KING else -KING
            var kingIdx = -1
            for (i in 0 until 64) {
                if (board[i] == targetKing) {
                    kingIdx = i
                    break
                }
            }
            if (kingIdx == -1) return false
            return isAttacked(kingIdx / 8, kingIdx % 8, byWhite = !white)
        }

        private fun isAttacked(tr: Int, tc: Int, byWhite: Boolean): Boolean {
            val sign = if (byWhite) 1 else -1
            val pr = if (byWhite) tr + 1 else tr - 1
            if (pr in 0..7) {
                if (tc > 0 && board[pr * 8 + tc - 1] == sign * PAWN) return true
                if (tc < 7 && board[pr * 8 + tc + 1] == sign * PAWN) return true
            }
            for (k in knightDirs.indices) {
                val r = tr + knightDirs[k][0]
                val c = tc + knightDirs[k][1]
                if (r in 0..7 && c in 0..7 && board[r * 8 + c] == sign * KNIGHT) return true
            }
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val r = tr + dr
                    val c = tc + dc
                    if (r in 0..7 && c in 0..7 && board[r * 8 + c] == sign * KING) return true
                }
            }
            for (d in diagDirs) {
                var r = tr + d[0]
                var c = tc + d[1]
                while (r in 0..7 && c in 0..7) {
                    val p = board[r * 8 + c]
                    if (p != EMPTY) {
                        if (p == sign * BISHOP || p == sign * QUEEN) return true
                        break
                    }
                    r += d[0]
                    c += d[1]
                }
            }
            for (d in orthoDirs) {
                var r = tr + d[0]
                var c = tc + d[1]
                while (r in 0..7 && c in 0..7) {
                    val p = board[r * 8 + c]
                    if (p != EMPTY) {
                        if (p == sign * ROOK || p == sign * QUEEN) return true
                        break
                    }
                    r += d[0]
                    c += d[1]
                }
            }
            return false
        }

        fun generateLegalMoves(capturesOnly: Boolean = false): List<Move> {
            val pseudo = ArrayList<Move>(40)
            val movingWhite = whiteToMove
            for (i in 0 until 64) {
                val code = board[i]
                if (code == EMPTY) continue
                if (movingWhite && code < 0) continue
                if (!movingWhite && code > 0) continue
                val r = i / 8
                val c = i % 8
                val from = Square(r, c)
                when (abs(code)) {
                    PAWN -> addPawns(from, movingWhite, capturesOnly, pseudo)
                    KNIGHT -> addKnights(from, movingWhite, capturesOnly, pseudo)
                    BISHOP -> addSliders(from, movingWhite, diagDirs, capturesOnly, pseudo)
                    ROOK -> addSliders(from, movingWhite, orthoDirs, capturesOnly, pseudo)
                    QUEEN -> {
                        addSliders(from, movingWhite, diagDirs, capturesOnly, pseudo)
                        addSliders(from, movingWhite, orthoDirs, capturesOnly, pseudo)
                    }
                    KING -> addKing(from, movingWhite, capturesOnly, pseudo)
                }
            }
            val legal = ArrayList<Move>(pseudo.size)
            for (m in pseudo) {
                val u = makeMove(m)
                if (!isInCheck(movingWhite)) {
                    legal.add(m)
                }
                unmakeMove(m, u)
            }
            return legal
        }

        private fun addPawns(from: Square, white: Boolean, capturesOnly: Boolean, out: MutableList<Move>) {
            val dir = if (white) -1 else 1
            val startRow = if (white) 6 else 1
            val promoRow = if (white) 0 else 7
            val nr = from.row + dir
            if (nr !in 0..7) return

            if (!capturesOnly && board[nr * 8 + from.col] == EMPTY) {
                if (nr == promoRow) {
                    out.add(Move(from, Square(nr, from.col), promotion = PieceType.QUEEN))
                    out.add(Move(from, Square(nr, from.col), promotion = PieceType.KNIGHT))
                } else {
                    out.add(Move(from, Square(nr, from.col)))
                    if (from.row == startRow && board[(from.row + dir * 2) * 8 + from.col] == EMPTY) {
                        out.add(Move(from, Square(from.row + dir * 2, from.col)))
                    }
                }
            } else if (capturesOnly && nr == promoRow && board[nr * 8 + from.col] == EMPTY) {
                out.add(Move(from, Square(nr, from.col), promotion = PieceType.QUEEN))
            }

            for (dc in intArrayOf(-1, 1)) {
                val nc = from.col + dc
                if (nc !in 0..7) continue
                val tIdx = nr * 8 + nc
                val target = board[tIdx]
                val isEnemy = if (white) target < 0 else target > 0
                if (isEnemy) {
                    if (nr == promoRow) {
                        out.add(Move(from, Square(nr, nc), promotion = PieceType.QUEEN))
                    } else {
                        out.add(Move(from, Square(nr, nc)))
                    }
                } else if (tIdx == epIndex) {
                    out.add(Move(from, Square(nr, nc), isEnPassant = true))
                }
            }
        }

        private fun addKnights(from: Square, white: Boolean, capturesOnly: Boolean, out: MutableList<Move>) {
            for (k in knightDirs) {
                val r = from.row + k[0]
                val c = from.col + k[1]
                if (r !in 0..7 || c !in 0..7) continue
                val target = board[r * 8 + c]
                if (target == EMPTY) {
                    if (!capturesOnly) out.add(Move(from, Square(r, c)))
                } else if ((white && target < 0) || (!white && target > 0)) {
                    out.add(Move(from, Square(r, c)))
                }
            }
        }

        private fun addSliders(
            from: Square,
            white: Boolean,
            dirs: Array<IntArray>,
            capturesOnly: Boolean,
            out: MutableList<Move>,
        ) {
            for (d in dirs) {
                var r = from.row + d[0]
                var c = from.col + d[1]
                while (r in 0..7 && c in 0..7) {
                    val target = board[r * 8 + c]
                    if (target == EMPTY) {
                        if (!capturesOnly) out.add(Move(from, Square(r, c)))
                    } else {
                        if ((white && target < 0) || (!white && target > 0)) {
                            out.add(Move(from, Square(r, c)))
                        }
                        break
                    }
                    r += d[0]
                    c += d[1]
                }
            }
        }

        private fun addKing(from: Square, white: Boolean, capturesOnly: Boolean, out: MutableList<Move>) {
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val r = from.row + dr
                    val c = from.col + dc
                    if (r !in 0..7 || c !in 0..7) continue
                    val target = board[r * 8 + c]
                    if (target == EMPTY) {
                        if (!capturesOnly) out.add(Move(from, Square(r, c)))
                    } else if ((white && target < 0) || (!white && target > 0)) {
                        out.add(Move(from, Square(r, c)))
                    }
                }
            }
            if (capturesOnly) return
            val homeRow = if (white) 7 else 0
            if (from.row == homeRow && from.col == 4 && !isAttacked(homeRow, 4, byWhite = !white)) {
                val canK = if (white) (castlingMask and 1) != 0 else (castlingMask and 4) != 0
                val canQ = if (white) (castlingMask and 2) != 0 else (castlingMask and 8) != 0
                val rookCode = if (white) ROOK else -ROOK
                if (canK && board[homeRow * 8 + 7] == rookCode &&
                    board[homeRow * 8 + 5] == EMPTY && board[homeRow * 8 + 6] == EMPTY &&
                    !isAttacked(homeRow, 5, byWhite = !white) && !isAttacked(homeRow, 6, byWhite = !white)
                ) {
                    out.add(Move(from, Square(homeRow, 6), isCastleKingSide = true))
                }
                if (canQ && board[homeRow * 8 + 0] == rookCode &&
                    board[homeRow * 8 + 1] == EMPTY && board[homeRow * 8 + 2] == EMPTY &&
                    board[homeRow * 8 + 3] == EMPTY &&
                    !isAttacked(homeRow, 3, byWhite = !white) && !isAttacked(homeRow, 2, byWhite = !white)
                ) {
                    out.add(Move(from, Square(homeRow, 2), isCastleQueenSide = true))
                }
            }
        }

        companion object {
            private val knightDirs = arrayOf(
                intArrayOf(-2, -1), intArrayOf(-2, 1), intArrayOf(-1, -2), intArrayOf(-1, 2),
                intArrayOf(1, -2), intArrayOf(1, 2), intArrayOf(2, -1), intArrayOf(2, 1),
            )
            private val diagDirs = arrayOf(
                intArrayOf(-1, -1), intArrayOf(-1, 1), intArrayOf(1, -1), intArrayOf(1, 1),
            )
            private val orthoDirs = arrayOf(
                intArrayOf(-1, 0), intArrayOf(1, 0), intArrayOf(0, -1), intArrayOf(0, 1),
            )

            private fun typeToCode(t: PieceType): Int = when (t) {
                PieceType.PAWN -> PAWN
                PieceType.KNIGHT -> KNIGHT
                PieceType.BISHOP -> BISHOP
                PieceType.ROOK -> ROOK
                PieceType.QUEEN -> QUEEN
                PieceType.KING -> KING
            }

            fun fromBoardState(state: BoardState): SearchBoard {
                val arr = IntArray(64)
                for (i in 0 until 64) {
                    val p = state.squares[i] ?: continue
                    val c = typeToCode(p.type)
                    arr[i] = if (p.color == PieceColor.WHITE) c else -c
                }
                var mask = 0
                if (state.castling.whiteKingSide) mask = mask or 1
                if (state.castling.whiteQueenSide) mask = mask or 2
                if (state.castling.blackKingSide) mask = mask or 4
                if (state.castling.blackQueenSide) mask = mask or 8
                return SearchBoard(
                    board = arr,
                    whiteToMove = state.turn == PieceColor.WHITE,
                    castlingMask = mask,
                    epIndex = state.enPassantTarget?.index ?: -1,
                    halfMove = state.halfMoveClock,
                )
            }
        }
    }
}
