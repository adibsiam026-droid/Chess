package com.example.chess

import androidx.compose.ui.graphics.Color

enum class PieceColor {
    WHITE,
    BLACK;

    val opposite: PieceColor
        get() = if (this == WHITE) BLACK else WHITE

    val shortName: String
        get() = if (this == WHITE) "White" else "Black"
}

enum class PieceType(val symbol: String, val value: Int, val fenChar: Char) {
    PAWN("", 1, 'p'),
    KNIGHT("N", 3, 'n'),
    BISHOP("B", 3, 'b'),
    ROOK("R", 5, 'r'),
    QUEEN("Q", 9, 'q'),
    KING("K", 0, 'k');

    companion object {
        val PROMOTION_OPTIONS = listOf(QUEEN, ROOK, BISHOP, KNIGHT)
        fun fromFen(c: Char): PieceType? = when (c.lowercaseChar()) {
            'p' -> PAWN
            'n' -> KNIGHT
            'b' -> BISHOP
            'r' -> ROOK
            'q' -> QUEEN
            'k' -> KING
            else -> null
        }
    }
}

data class Piece(
    val color: PieceColor,
    val type: PieceType,
) {
    val fenChar: Char
        get() = if (color == PieceColor.WHITE) type.fenChar.uppercaseChar() else type.fenChar

    companion object {
        fun fromFen(c: Char): Piece? {
            val type = PieceType.fromFen(c) ?: return null
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            return Piece(color, type)
        }
    }
}

/**
 * Board coordinate where row 0 = rank 8 (Black back rank), row 7 = rank 1 (White back rank),
 * col 0 = file 'a', col 7 = file 'h'.
 */
data class Square(val row: Int, val col: Int) {
    val index: Int get() = row * 8 + col
    val isValid: Boolean get() = row in 0..7 && col in 0..7
    val isLight: Boolean get() = (row + col) % 2 == 0

    val fileChar: Char get() = ('a' + col)
    val rankChar: Char get() = ('8' - row)
    val algebraic: String get() = "$fileChar$rankChar"

    companion object {
        fun fromIndex(index: Int): Square = Square(index / 8, index % 8)
        fun fromAlgebraic(s: String): Square? {
            if (s.length != 2) return null
            val col = s[0] - 'a'
            val row = '8' - s[1]
            val sq = Square(row, col)
            return if (sq.isValid) sq else null
        }
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true,
) {
    fun toFen(): String {
        val sb = StringBuilder()
        if (whiteKingSide) sb.append('K')
        if (whiteQueenSide) sb.append('Q')
        if (blackKingSide) sb.append('k')
        if (blackQueenSide) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        fun fromFen(s: String): CastlingRights = CastlingRights(
            whiteKingSide = s.contains('K'),
            whiteQueenSide = s.contains('Q'),
            blackKingSide = s.contains('k'),
            blackQueenSide = s.contains('q'),
        )
    }
}

data class Move(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val capturedPiece: Piece? = null,
) {
    val uci: String
        get() = from.algebraic + to.algebraic + (promotion?.fenChar?.toString() ?: "")
}

data class MoveRecord(
    val move: Move,
    val san: String,
    val color: PieceColor,
    val fullMoveNumber: Int,
    val fenAfter: String,
)

enum class GameMode(val label: String) {
    VS_AI("vs AI"),
    LOCAL_MULTIPLAYER("Local 2P"),
}

enum class AiDifficulty(
    val label: String,
    val ratingLabel: String,
    val searchDepth: Int,
    val maxTimeMs: Long,
    val blunderChance: Float,
) {
    NOVICE("Novice", "~800", 1, 300L, 0.28f),
    CASUAL("Casual", "~1200", 2, 500L, 0.12f),
    CLUB("Club", "~1600", 3, 950L, 0.02f),
    MASTER("Master", "~2000", 4, 1500L, 0f),
}

enum class ColorPreference(val label: String) {
    WHITE("White"),
    RANDOM("Random"),
    BLACK("Black"),
}

enum class TimeControl(
    val label: String,
    val subtitle: String,
    val initialMillis: Long?,
    val incrementMillis: Long = 0L,
) {
    UNTIMED("Untimed", "Relaxed", null, 0L),
    BLITZ_3_2("3 + 2", "Blitz", 3 * 60_000L, 2_000L),
    BLITZ_5_0("5 + 0", "Blitz", 5 * 60_000L, 0L),
    RAPID_10_0("10 + 0", "Rapid", 10 * 60_000L, 0L),
    CLASSICAL_15_10("15 + 10", "Classical", 15 * 60_000L, 10_000L),
}

enum class BoardTheme(
    val label: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val frameColor: Color,
    val lastMoveLight: Color,
    val lastMoveDark: Color,
    val selectedColor: Color,
) {
    WALNUT(
        label = "Walnut",
        lightSquare = Color(0xFFEDD6B0),
        darkSquare = Color(0xFFB07D56),
        frameColor = Color(0xFF3E2A1C),
        lastMoveLight = Color(0xFFEBD079),
        lastMoveDark = Color(0xFFC9A042),
        selectedColor = Color(0xFFD4A853),
    ),
    EMERALD(
        label = "Tournament",
        lightSquare = Color(0xFFECECD4),
        darkSquare = Color(0xFF6B8E5B),
        frameColor = Color(0xFF283524),
        lastMoveLight = Color(0xFFE4E482),
        lastMoveDark = Color(0xFFAEC048),
        selectedColor = Color(0xFFD4A853),
    ),
    SLATE(
        label = "Slate",
        lightSquare = Color(0xFFDCE2E8),
        darkSquare = Color(0xFF677E94),
        frameColor = Color(0xFF252F38),
        lastMoveLight = Color(0xFFD7D28E),
        lastMoveDark = Color(0xFF8AA39B),
        selectedColor = Color(0xFFD4A853),
    ),
    BURGUNDY(
        label = "Mahogany",
        lightSquare = Color(0xFFF0DEC9),
        darkSquare = Color(0xFF8F4E4B),
        frameColor = Color(0xFF381E1D),
        lastMoveLight = Color(0xFFEAD082),
        lastMoveDark = Color(0xFFBF8546),
        selectedColor = Color(0xFFE6C173),
    ),
}

enum class EndReason(val description: String) {
    CHECKMATE("Checkmate"),
    STALEMATE("Stalemate"),
    INSUFFICIENT_MATERIAL("Insufficient material"),
    FIFTY_MOVE_RULE("50-move rule"),
    THREEFOLD_REPETITION("Threefold repetition"),
    RESIGNATION("Resignation"),
    TIMEOUT("Time expired"),
    AGREED_DRAW("Draw agreed"),
}

sealed interface GameStatus {
    data object Active : GameStatus
    data class InCheck(val color: PieceColor) : GameStatus
    data class Finished(
        val winner: PieceColor?,
        val reason: EndReason,
    ) : GameStatus
}

data class BoardState(
    val squares: List<Piece?>,
    val turn: PieceColor = PieceColor.WHITE,
    val castling: CastlingRights = CastlingRights(),
    val enPassantTarget: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1,
) {
    fun pieceAt(row: Int, col: Int): Piece? {
        if (row !in 0..7 || col !in 0..7) return null
        return squares[row * 8 + col]
    }

    fun pieceAt(square: Square): Piece? = pieceAt(square.row, square.col)

    fun findKing(color: PieceColor): Square? {
        for (i in 0 until 64) {
            val p = squares[i]
            if (p != null && p.color == color && p.type == PieceType.KING) {
                return Square.fromIndex(i)
            }
        }
        return null
    }

    fun positionKey(): String {
        val sb = StringBuilder(72)
        for (r in 0 until 8) {
            var empty = 0
            for (c in 0 until 8) {
                val p = squares[r * 8 + c]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.fenChar)
                }
            }
            if (empty > 0) sb.append(empty)
            if (r < 7) sb.append('/')
        }
        sb.append(' ')
        sb.append(if (turn == PieceColor.WHITE) 'w' else 'b')
        sb.append(' ')
        sb.append(castling.toFen())
        sb.append(' ')
        sb.append(enPassantTarget?.algebraic ?: "-")
        return sb.toString()
    }

    fun toFen(): String = "${positionKey()} $halfMoveClock $fullMoveNumber"

    companion object {
        const val STARTING_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun startingPosition(): BoardState = fromFen(STARTING_FEN)

        fun fromFen(fen: String): BoardState {
            val parts = fen.trim().split(Regex("\\s+"))
            val board = MutableList<Piece?>(64) { null }
            val ranks = parts[0].split('/')
            for (r in 0 until minOf(8, ranks.size)) {
                var c = 0
                for (ch in ranks[r]) {
                    if (ch.isDigit()) {
                        c += ch - '0'
                    } else {
                        val piece = Piece.fromFen(ch)
                        if (piece != null && c in 0..7) {
                            board[r * 8 + c] = piece
                        }
                        c++
                    }
                }
            }
            val turn = if (parts.getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
            val castling = CastlingRights.fromFen(parts.getOrNull(2) ?: "-")
            val ep = parts.getOrNull(3)?.takeIf { it != "-" }?.let { Square.fromAlgebraic(it) }
            val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return BoardState(board, turn, castling, ep, halfMove, fullMove)
        }
    }
}

data class MaterialSummary(
    val whiteCaptured: List<PieceType>, // Pieces captured BY White (Black pieces taken)
    val blackCaptured: List<PieceType>, // Pieces captured BY Black (White pieces taken)
    val advantageForWhite: Int,         // Positive if White is up material
)
