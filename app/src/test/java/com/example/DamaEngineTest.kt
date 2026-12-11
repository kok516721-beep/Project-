package com.example

import com.example.dama.DamaCpu
import com.example.dama.DamaEngine
import com.example.dama.DamaPiece
import com.example.dama.PieceColor
import com.example.dama.PieceType
import com.example.dama.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DamaEngineTest {

    @Test
    fun initialBoardHas12PiecesPerSideAnd7LegalOpeningMoves() {
        val board = DamaEngine.parseBoard(DamaEngine.INITIAL_BOARD_STRING)
        assertEquals(12, DamaEngine.countPieces(board, PieceColor.WHITE))
        assertEquals(12, DamaEngine.countPieces(board, PieceColor.BLACK))

        val moves = DamaEngine.getLegalMoves(board, PieceColor.WHITE)
        assertEquals(7, moves.size)
        assertTrue(moves.none { it.isCapture })
    }

    @Test
    fun spanishDamaMenCannotCaptureBackward() {
        val board = arrayOfNulls<DamaPiece>(64)
        // White man at (3, 2), Black man behind it at (4, 3), empty at (5, 4)
        board[DamaEngine.indexOf(3, 2)] = DamaPiece(PieceColor.WHITE, PieceType.MAN)
        board[DamaEngine.indexOf(4, 3)] = DamaPiece(PieceColor.BLACK, PieceType.MAN)

        val moves = DamaEngine.getLegalMoves(board, PieceColor.WHITE)
        // Must NOT capture backward; only forward quiet steps (2,1) and (2,3)
        assertTrue(moves.none { it.isCapture })
        assertEquals(2, moves.size)
    }

    @Test
    fun majorityCaptureRuleEnforcesMaxCaptures() {
        val board = arrayOfNulls<DamaPiece>(64)
        // White man at (6, 1) can capture 1 piece to the left? No, let's set:
        // White man A at (5, 2) -> can jump 1 enemy at (4, 1) -> (3, 0)
        // White man B at (6, 5) -> can jump (5, 4) -> (4, 3) -> (3, 2) -> (2, 1) (2 captures!)
        board[DamaEngine.indexOf(5, 2)] = DamaPiece(PieceColor.WHITE, PieceType.MAN)
        board[DamaEngine.indexOf(4, 1)] = DamaPiece(PieceColor.BLACK, PieceType.MAN)

        board[DamaEngine.indexOf(6, 5)] = DamaPiece(PieceColor.WHITE, PieceType.MAN)
        board[DamaEngine.indexOf(5, 4)] = DamaPiece(PieceColor.BLACK, PieceType.MAN)
        board[DamaEngine.indexOf(3, 2)] = DamaPiece(PieceColor.BLACK, PieceType.MAN)

        val moves = DamaEngine.getLegalMoves(board, PieceColor.WHITE)
        assertEquals(1, moves.size)
        assertEquals(2, moves.first().captured.size)
        assertEquals(Square(6, 5), moves.first().from)
        assertEquals(Square(2, 1), moves.first().to)
    }

    @Test
    fun flyingDamaCapturesAtDistanceAndLandsBeyond() {
        val board = arrayOfNulls<DamaPiece>(64)
        // White Dama at (6, 1) captures Black man at (3, 4) -> can land at (2, 5), (1, 6), (0, 7)
        board[DamaEngine.indexOf(6, 1)] = DamaPiece(PieceColor.WHITE, PieceType.DAMA)
        board[DamaEngine.indexOf(3, 4)] = DamaPiece(PieceColor.BLACK, PieceType.MAN)

        val moves = DamaEngine.getLegalMoves(board, PieceColor.WHITE)
        assertEquals(3, moves.size)
        assertTrue(moves.all { it.isCapture && it.captured.single() == Square(3, 4) })
        assertFalse(moves.any { it.to == Square(4, 3) })
    }

    @Test
    fun cpuLevels1Through10ReturnValidMoves() {
        val board = DamaEngine.parseBoard(DamaEngine.INITIAL_BOARD_STRING)
        for (level in 1..10) {
            val move = DamaCpu.chooseMove(board, PieceColor.WHITE, level)
            assertNotNull("Level $level should return a move", move)
        }
    }
}
