package com.example

import com.example.chess.AiDifficulty
import com.example.chess.BoardState
import com.example.chess.ChessAiEngine
import com.example.chess.ChessEngine
import com.example.chess.EndReason
import com.example.chess.GameStatus
import com.example.chess.Move
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    @Test
    fun startingPositionHas20LegalMoves() {
        val state = BoardState.startingPosition()
        val legal = ChessEngine.generateLegalMoves(state)
        assertEquals(20, legal.size)
        assertFalse(ChessEngine.isInCheck(state, PieceColor.WHITE))
    }

    @Test
    fun foolsMateIsCheckmate() {
        var state = BoardState.startingPosition()
        state = playUci(state, "f2f3")
        state = playUci(state, "e7e5")
        state = playUci(state, "g2g4")
        val before = state
        val mateMove = ChessEngine.generateLegalMoves(state).first { it.uci == "d8h4" }
        state = ChessEngine.applyMove(state, mateMove)

        val status = ChessEngine.evaluateStatus(state)
        assertTrue(status is GameStatus.Finished)
        val finished = status as GameStatus.Finished
        assertEquals(PieceColor.BLACK, finished.winner)
        assertEquals(EndReason.CHECKMATE, finished.reason)
        assertEquals("Qh4#", ChessEngine.formatSan(before, mateMove, state))
    }

    @Test
    fun enPassantCaptureWorks() {
        val fen = "rnbqkbnr/ppp1pppp/8/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 2"
        val state = BoardState.fromFen(fen)
        val epMoves = ChessEngine.generateLegalMovesFrom(state, Square.fromAlgebraic("e5")!!)
        val ep = epMoves.firstOrNull { it.isEnPassant }
        assertNotNull("Expected en passant capture move", ep)
        assertEquals("e5d6", ep!!.uci)

        val after = ChessEngine.applyMove(state, ep)
        assertNull("Captured pawn on d5 should be removed", after.pieceAt(Square.fromAlgebraic("d5")!!))
        assertEquals(PieceType.PAWN, after.pieceAt(Square.fromAlgebraic("d6")!!)?.type)
    }

    @Test
    fun castlingBlockedWhenPassingThroughCheck() {
        // Black bishop on c4 attacks f1, preventing kingside castle (O-O) while leaving O-O-O legal
        val fen = "r3k2r/8/8/8/2b5/8/8/R3K2R w KQkq - 0 1"
        val state = BoardState.fromFen(fen)
        val kingMoves = ChessEngine.generateLegalMovesFrom(state, Square.fromAlgebraic("e1")!!)
        assertFalse("Should not allow O-O through attacked f1", kingMoves.any { it.isCastleKingSide })
        assertTrue("Should still allow O-O-O", kingMoves.any { it.isCastleQueenSide })
    }

    @Test
    fun promotionGeneratesAllFourPieces() {
        val fen = "8/P3k3/8/8/8/8/8/4K3 w - - 0 1"
        val state = BoardState.fromFen(fen)
        val moves = ChessEngine.generateLegalMovesFrom(state, Square.fromAlgebraic("a7")!!)
        assertEquals(4, moves.size)
        val promos = moves.mapNotNull { it.promotion }.toSet()
        assertEquals(setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT), promos)

        val qMove = moves.first { it.promotion == PieceType.QUEEN }
        val after = ChessEngine.applyMove(state, qMove)
        assertEquals(PieceType.QUEEN, after.pieceAt(Square.fromAlgebraic("a8")!!)?.type)
    }

    @Test
    fun stalemateDetectedCorrectly() {
        val fen = "7k/5Q2/6K1/8/8/8/8/8 b - - 0 1"
        val state = BoardState.fromFen(fen)
        val status = ChessEngine.evaluateStatus(state)
        assertTrue(status is GameStatus.Finished)
        val finished = status as GameStatus.Finished
        assertNull(finished.winner)
        assertEquals(EndReason.STALEMATE, finished.reason)
    }

    @Test
    fun aiFindsMateInOneAndReturnsLegalMovesAcrossDifficulties() {
        // White to move, Qh5-f7# mate in 1 available
        val mateInOneFen = "r1bqkb1r/pppp1ppp/2n2n2/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR w KQkq - 4 4"
        val state = BoardState.fromFen(mateInOneFen)
        val masterPick = ChessAiEngine.chooseMove(state, AiDifficulty.MASTER)
        assertNotNull(masterPick)
        assertEquals("h5f7", masterPick!!.uci)

        val start = BoardState.startingPosition()
        for (diff in AiDifficulty.entries) {
            val pick = ChessAiEngine.chooseMove(start, diff)
            assertNotNull("AI ${diff.name} must return a move", pick)
            val legal = ChessEngine.generateLegalMoves(start)
            assertTrue("AI move must be legal", legal.any { it.uci == pick!!.uci })
        }
    }

    private fun playUci(state: BoardState, uci: String): BoardState {
        val move = ChessEngine.generateLegalMoves(state).first { it.uci == uci }
        return ChessEngine.applyMove(state, move)
    }
}
