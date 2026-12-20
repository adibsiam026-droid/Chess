package com.example.chess

import kotlin.math.abs

object ChessEngine {

    private val knightOffsets = arrayOf(
        -2 to -1, -2 to 1, -1 to -2, -1 to 2,
        1 to -2, 1 to 2, 2 to -1, 2 to 1,
    )
    private val bishopDirs = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
    private val rookDirs = arrayOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
    private val kingDirs = arrayOf(
        -1 to -1, -1 to 0, -1 to 1,
        0 to -1,           0 to 1,
        1 to -1,  1 to 0,  1 to 1,
    )

    fun isSquareAttacked(state: BoardState, target: Square, byColor: PieceColor): Boolean {
        val tr = target.row
        val tc = target.col

        // Pawn attacks: a pawn of byColor attacks target from behind relative to its movement.
        val pawnSourceRow = if (byColor == PieceColor.WHITE) tr + 1 else tr - 1
        if (pawnSourceRow in 0..7) {
            for (dc in intArrayOf(-1, 1)) {
                val pc = tc + dc
                if (pc in 0..7) {
                    val p = state.pieceAt(pawnSourceRow, pc)
                    if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
                }
            }
        }

        // Knight attacks
        for ((dr, dc) in knightOffsets) {
            val r = tr + dr
            val c = tc + dc
            if (r in 0..7 && c in 0..7) {
                val p = state.pieceAt(r, c)
                if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for ((dr, dc) in kingDirs) {
            val r = tr + dr
            val c = tc + dc
            if (r in 0..7 && c in 0..7) {
                val p = state.pieceAt(r, c)
                if (p != null && p.color == byColor && p.type == PieceType.KING) return true
            }
        }

        // Diagonal sliders (Bishop / Queen)
        for ((dr, dc) in bishopDirs) {
            var r = tr + dr
            var c = tc + dc
            while (r in 0..7 && c in 0..7) {
                val p = state.pieceAt(r, c)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        // Orthogonal sliders (Rook / Queen)
        for ((dr, dc) in rookDirs) {
            var r = tr + dr
            var c = tc + dc
            while (r in 0..7 && c in 0..7) {
                val p = state.pieceAt(r, c)
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        return false
    }

    fun isInCheck(state: BoardState, color: PieceColor): Boolean {
        val kingSq = state.findKing(color) ?: return false
        return isSquareAttacked(state, kingSq, color.opposite)
    }

    fun generateLegalMoves(state: BoardState, color: PieceColor = state.turn): List<Move> {
        val pseudo = generatePseudoLegalMoves(state, color)
        return pseudo.filter { move ->
            val next = applyMoveUnchecked(state, move)
            !isInCheck(next, color)
        }
    }

    fun generateLegalMovesFrom(state: BoardState, from: Square): List<Move> {
        val piece = state.pieceAt(from) ?: return emptyList()
        if (piece.color != state.turn) return emptyList()
        return generateLegalMoves(state, state.turn).filter { it.from == from }
    }

    private fun generatePseudoLegalMoves(state: BoardState, color: PieceColor): List<Move> {
        val moves = ArrayList<Move>(48)
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                val piece = state.pieceAt(r, c) ?: continue
                if (piece.color != color) continue
                val from = Square(r, c)
                when (piece.type) {
                    PieceType.PAWN -> addPawnMoves(state, from, color, moves)
                    PieceType.KNIGHT -> addKnightMoves(state, from, color, moves)
                    PieceType.BISHOP -> addSliderMoves(state, from, color, bishopDirs, moves)
                    PieceType.ROOK -> addSliderMoves(state, from, color, rookDirs, moves)
                    PieceType.QUEEN -> {
                        addSliderMoves(state, from, color, bishopDirs, moves)
                        addSliderMoves(state, from, color, rookDirs, moves)
                    }
                    PieceType.KING -> addKingMoves(state, from, color, moves)
                }
            }
        }
        return moves
    }

    private fun addPawnMoves(
        state: BoardState,
        from: Square,
        color: PieceColor,
        out: MutableList<Move>,
    ) {
        val dir = if (color == PieceColor.WHITE) -1 else 1
        val startRow = if (color == PieceColor.WHITE) 6 else 1
        val promoRow = if (color == PieceColor.WHITE) 0 else 7

        val oneRow = from.row + dir
        if (oneRow in 0..7) {
            // Single push
            if (state.pieceAt(oneRow, from.col) == null) {
                val to = Square(oneRow, from.col)
                if (oneRow == promoRow) {
                    for (promo in PieceType.PROMOTION_OPTIONS) {
                        out.add(Move(from, to, promotion = promo))
                    }
                } else {
                    out.add(Move(from, to))
                    // Double push
                    if (from.row == startRow) {
                        val twoRow = from.row + dir * 2
                        if (state.pieceAt(twoRow, from.col) == null) {
                            out.add(Move(from, Square(twoRow, from.col)))
                        }
                    }
                }
            }

            // Captures & en passant
            for (dc in intArrayOf(-1, 1)) {
                val nc = from.col + dc
                if (nc !in 0..7) continue
                val to = Square(oneRow, nc)
                val target = state.pieceAt(oneRow, nc)
                if (target != null && target.color != color) {
                    if (oneRow == promoRow) {
                        for (promo in PieceType.PROMOTION_OPTIONS) {
                            out.add(Move(from, to, promotion = promo, capturedPiece = target))
                        }
                    } else {
                        out.add(Move(from, to, capturedPiece = target))
                    }
                } else if (state.enPassantTarget == to) {
                    val epCaptured = state.pieceAt(from.row, nc)
                    if (epCaptured != null && epCaptured.color != color && epCaptured.type == PieceType.PAWN) {
                        out.add(
                            Move(
                                from = from,
                                to = to,
                                isEnPassant = true,
                                capturedPiece = epCaptured,
                            )
                        )
                    }
                }
            }
        }
    }

    private fun addKnightMoves(
        state: BoardState,
        from: Square,
        color: PieceColor,
        out: MutableList<Move>,
    ) {
        for ((dr, dc) in knightOffsets) {
            val r = from.row + dr
            val c = from.col + dc
            if (r !in 0..7 || c !in 0..7) continue
            val target = state.pieceAt(r, c)
            if (target == null || target.color != color) {
                out.add(Move(from, Square(r, c), capturedPiece = target))
            }
        }
    }

    private fun addSliderMoves(
        state: BoardState,
        from: Square,
        color: PieceColor,
        dirs: Array<Pair<Int, Int>>,
        out: MutableList<Move>,
    ) {
        for ((dr, dc) in dirs) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val target = state.pieceAt(r, c)
                if (target == null) {
                    out.add(Move(from, Square(r, c)))
                } else {
                    if (target.color != color) {
                        out.add(Move(from, Square(r, c), capturedPiece = target))
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
    }

    private fun addKingMoves(
        state: BoardState,
        from: Square,
        color: PieceColor,
        out: MutableList<Move>,
    ) {
        for ((dr, dc) in kingDirs) {
            val r = from.row + dr
            val c = from.col + dc
            if (r !in 0..7 || c !in 0..7) continue
            val target = state.pieceAt(r, c)
            if (target == null || target.color != color) {
                out.add(Move(from, Square(r, c), capturedPiece = target))
            }
        }

        // Castling
        val enemy = color.opposite
        val homeRow = if (color == PieceColor.WHITE) 7 else 0
        if (from.row == homeRow && from.col == 4 && !isSquareAttacked(state, from, enemy)) {
            val canKingSide = if (color == PieceColor.WHITE) state.castling.whiteKingSide else state.castling.blackKingSide
            val canQueenSide = if (color == PieceColor.WHITE) state.castling.whiteQueenSide else state.castling.blackQueenSide

            if (canKingSide) {
                val rook = state.pieceAt(homeRow, 7)
                if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                    state.pieceAt(homeRow, 5) == null &&
                    state.pieceAt(homeRow, 6) == null &&
                    !isSquareAttacked(state, Square(homeRow, 5), enemy) &&
                    !isSquareAttacked(state, Square(homeRow, 6), enemy)
                ) {
                    out.add(Move(from, Square(homeRow, 6), isCastleKingSide = true))
                }
            }

            if (canQueenSide) {
                val rook = state.pieceAt(homeRow, 0)
                if (rook != null && rook.color == color && rook.type == PieceType.ROOK &&
                    state.pieceAt(homeRow, 1) == null &&
                    state.pieceAt(homeRow, 2) == null &&
                    state.pieceAt(homeRow, 3) == null &&
                    !isSquareAttacked(state, Square(homeRow, 3), enemy) &&
                    !isSquareAttacked(state, Square(homeRow, 2), enemy)
                ) {
                    out.add(Move(from, Square(homeRow, 2), isCastleQueenSide = true))
                }
            }
        }
    }

    fun applyMoveUnchecked(state: BoardState, move: Move): BoardState {
        val board = state.squares.toMutableList()
        val moving = board[move.from.index] ?: return state
        board[move.from.index] = null

        val captured = if (move.isEnPassant) {
            val epIdx = move.from.row * 8 + move.to.col
            val epPiece = board[epIdx]
            board[epIdx] = null
            epPiece
        } else {
            board[move.to.index]
        }

        val placedPiece = if (move.promotion != null) {
            Piece(moving.color, move.promotion)
        } else {
            moving
        }
        board[move.to.index] = placedPiece

        if (move.isCastleKingSide) {
            val row = move.from.row
            board[row * 8 + 5] = board[row * 8 + 7]
            board[row * 8 + 7] = null
        } else if (move.isCastleQueenSide) {
            val row = move.from.row
            board[row * 8 + 3] = board[row * 8 + 0]
            board[row * 8 + 0] = null
        }

        // Update castling rights
        var c = state.castling
        if (moving.type == PieceType.KING) {
            c = if (moving.color == PieceColor.WHITE) {
                c.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                c.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) c = c.copy(whiteKingSide = false)
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) c = c.copy(whiteQueenSide = false)
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) c = c.copy(blackKingSide = false)
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) c = c.copy(blackQueenSide = false)

        // Update en passant square
        val newEp = if (moving.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
            Square((move.from.row + move.to.row) / 2, move.from.col)
        } else {
            null
        }

        val newHalfMove = if (moving.type == PieceType.PAWN || captured != null) 0 else state.halfMoveClock + 1
        val newFullMove = if (state.turn == PieceColor.BLACK) state.fullMoveNumber + 1 else state.fullMoveNumber

        return BoardState(
            squares = board,
            turn = state.turn.opposite,
            castling = c,
            enPassantTarget = newEp,
            halfMoveClock = newHalfMove,
            fullMoveNumber = newFullMove,
        )
    }

    fun applyMove(state: BoardState, move: Move): BoardState {
        val legal = generateLegalMoves(state, state.turn)
        val matched = legal.firstOrNull {
            it.from == move.from && it.to == move.to && it.promotion == move.promotion
        } ?: throw IllegalArgumentException("Illegal move: ${move.uci} in position ${state.toFen()}")
        return applyMoveUnchecked(state, matched)
    }

    fun evaluateStatus(
        state: BoardState,
        positionCounts: Map<String, Int> = emptyMap(),
    ): GameStatus {
        val legalMoves = generateLegalMoves(state, state.turn)
        val inCheck = isInCheck(state, state.turn)

        if (legalMoves.isEmpty()) {
            return if (inCheck) {
                GameStatus.Finished(winner = state.turn.opposite, reason = EndReason.CHECKMATE)
            } else {
                GameStatus.Finished(winner = null, reason = EndReason.STALEMATE)
            }
        }

        if (isInsufficientMaterial(state)) {
            return GameStatus.Finished(winner = null, reason = EndReason.INSUFFICIENT_MATERIAL)
        }

        if (state.halfMoveClock >= 100) {
            return GameStatus.Finished(winner = null, reason = EndReason.FIFTY_MOVE_RULE)
        }

        val key = state.positionKey()
        if ((positionCounts[key] ?: 0) >= 3) {
            return GameStatus.Finished(winner = null, reason = EndReason.THREEFOLD_REPETITION)
        }

        return if (inCheck) GameStatus.InCheck(state.turn) else GameStatus.Active
    }

    fun isInsufficientMaterial(state: BoardState): Boolean {
        val pieces = ArrayList<Pair<Square, Piece>>()
        for (i in 0 until 64) {
            val p = state.squares[i] ?: continue
            if (p.type == PieceType.PAWN || p.type == PieceType.ROOK || p.type == PieceType.QUEEN) {
                return false
            }
            if (p.type != PieceType.KING) {
                pieces.add(Square.fromIndex(i) to p)
            }
        }
        return when (pieces.size) {
            0 -> true // K vs K
            1 -> true // K+B vs K or K+N vs K
            2 -> {
                val (sq1, p1) = pieces[0]
                val (sq2, p2) = pieces[1]
                // K+B vs K+B on same-colored squares
                p1.type == PieceType.BISHOP &&
                    p2.type == PieceType.BISHOP &&
                    p1.color != p2.color &&
                    sq1.isLight == sq2.isLight
            }
            else -> false
        }
    }

    fun formatSan(
        before: BoardState,
        move: Move,
        after: BoardState,
        positionCountsAfter: Map<String, Int> = emptyMap(),
    ): String {
        val base = when {
            move.isCastleKingSide -> "O-O"
            move.isCastleQueenSide -> "O-O-O"
            else -> {
                val piece = before.pieceAt(move.from) ?: return move.uci
                val isCapture = move.capturedPiece != null || move.isEnPassant
                val sb = StringBuilder()
                if (piece.type == PieceType.PAWN) {
                    if (isCapture) sb.append(move.from.fileChar)
                } else {
                    sb.append(piece.type.symbol)
                    val ambiguous = generateLegalMoves(before, before.turn).filter { other ->
                        other.from != move.from &&
                            other.to == move.to &&
                            before.pieceAt(other.from)?.type == piece.type
                    }
                    if (ambiguous.isNotEmpty()) {
                        val sameFile = ambiguous.any { it.from.col == move.from.col }
                        val sameRank = ambiguous.any { it.from.row == move.from.row }
                        when {
                            !sameFile -> sb.append(move.from.fileChar)
                            !sameRank -> sb.append(move.from.rankChar)
                            else -> sb.append(move.from.algebraic)
                        }
                    }
                }
                if (isCapture) sb.append('x')
                sb.append(move.to.algebraic)
                if (move.promotion != null) {
                    sb.append('=').append(move.promotion.symbol)
                }
                sb.toString()
            }
        }

        val status = evaluateStatus(after, positionCountsAfter)
        return when (status) {
            is GameStatus.Finished -> if (status.reason == EndReason.CHECKMATE) "$base#" else base
            is GameStatus.InCheck -> "$base+"
            GameStatus.Active -> base
        }
    }

    fun computeMaterialSummary(state: BoardState): MaterialSummary {
        val startingCounts = mapOf(
            PieceType.PAWN to 8,
            PieceType.KNIGHT to 2,
            PieceType.BISHOP to 2,
            PieceType.ROOK to 2,
            PieceType.QUEEN to 1,
        )
        val whiteAlive = mutableMapOf<PieceType, Int>()
        val blackAlive = mutableMapOf<PieceType, Int>()
        var whiteScore = 0
        var blackScore = 0

        for (p in state.squares) {
            if (p == null) continue
            if (p.color == PieceColor.WHITE) {
                whiteAlive[p.type] = (whiteAlive[p.type] ?: 0) + 1
                whiteScore += p.type.value
            } else {
                blackAlive[p.type] = (blackAlive[p.type] ?: 0) + 1
                blackScore += p.type.value
            }
        }

        val order = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT, PieceType.PAWN)
        val whiteCaptured = ArrayList<PieceType>()
        val blackCaptured = ArrayList<PieceType>()

        for (type in order) {
            val expected = startingCounts[type] ?: 0
            val missingBlack = (expected - (blackAlive[type] ?: 0)).coerceAtLeast(0)
            val missingWhite = (expected - (whiteAlive[type] ?: 0)).coerceAtLeast(0)
            repeat(missingBlack) { whiteCaptured.add(type) }
            repeat(missingWhite) { blackCaptured.add(type) }
        }

        return MaterialSummary(
            whiteCaptured = whiteCaptured,
            blackCaptured = blackCaptured,
            advantageForWhite = whiteScore - blackScore,
        )
    }
}
