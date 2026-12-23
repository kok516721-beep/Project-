package com.example.dama

import kotlin.math.abs
import kotlin.random.Random

/**
 * 10-level Spanish Dama CPU engine using Alpha-Beta Minimax with depth & heuristics
 * scaled smoothly from Level 1 (Novice) to Level 10 (Grandmaster).
 */
object DamaCpu {

    fun levelTitle(level: Int, isEnglish: Boolean = false): String = if (isEnglish) {
        when (level.coerceIn(1, 10)) {
            1 -> "Novice"
            2 -> "Beginner"
            3 -> "Casual"
            4 -> "Amateur"
            5 -> "Club"
            6 -> "Intermediate"
            7 -> "Advanced"
            8 -> "Expert"
            9 -> "Master"
            else -> "Grandmaster"
        }
    } else {
        when (level.coerceIn(1, 10)) {
            1 -> "စတင်လေ့လာသူ"
            2 -> "အခြေခံ"
            3 -> "သာမန်"
            4 -> "အပျော်တမ်း"
            5 -> "ကလပ်အဆင့်"
            6 -> "အလယ်အလတ်"
            7 -> "အဆင့်မြင့်"
            8 -> "ကျွမ်းကျင်"
            9 -> "ဆရာကြီး"
            else -> "ဂရင်းမာစတာ"
        }
    }

    fun chooseMove(board: Array<DamaPiece?>, cpuColor: PieceColor, level: Int): DamaMove? {
        val clampedLevel = level.coerceIn(1, 10)
        val legalMoves = DamaEngine.getLegalMoves(board, cpuColor)
        if (legalMoves.isEmpty()) return null
        if (legalMoves.size == 1) return legalMoves.first()

        // Level 1: mostly random with occasional capture/promotion bias
        if (clampedLevel == 1) {
            return if (Random.nextFloat() < 0.7f) {
                legalMoves.random()
            } else {
                bestMoveAtDepth(board, cpuColor, depth = 1, noiseRange = 180, deadlineMs = Long.MAX_VALUE)
            }
        }

        val depth = when (clampedLevel) {
            2 -> 1
            3 -> 2
            4 -> 2
            5 -> 3
            6 -> 3
            7 -> 4
            8 -> 4
            9 -> 5
            else -> 6
        }

        val noiseRange = when (clampedLevel) {
            2 -> 110
            3 -> 55
            4 -> 25
            5 -> 10
            else -> 0
        }

        val budgetMs = when (clampedLevel) {
            in 2..6 -> 350L
            7, 8 -> 550L
            9 -> 800L
            else -> 1100L
        }

        val deadline = System.currentTimeMillis() + budgetMs

        // Levels 9 and 10 use iterative deepening so they never exceed the time budget
        if (clampedLevel >= 9) {
            var bestMove = legalMoves.first()
            for (d in 2..depth) {
                if (System.currentTimeMillis() >= deadline) break
                val candidate = bestMoveAtDepth(board, cpuColor, d, noiseRange = 0, deadlineMs = deadline)
                if (System.currentTimeMillis() < deadline || d == 2) {
                    bestMove = candidate
                }
            }
            return bestMove
        }

        return bestMoveAtDepth(board, cpuColor, depth, noiseRange, deadline)
    }

    private fun bestMoveAtDepth(
        board: Array<DamaPiece?>,
        cpuColor: PieceColor,
        depth: Int,
        noiseRange: Int,
        deadlineMs: Long
    ): DamaMove {
        val legalMoves = orderMoves(DamaEngine.getLegalMoves(board, cpuColor))
        var bestMove = legalMoves.first()
        var bestScore = Int.MIN_VALUE / 2
        var alpha = Int.MIN_VALUE / 2
        val beta = Int.MAX_VALUE / 2

        for (move in legalMoves) {
            val nextBoard = DamaEngine.applyMove(board, move)
            val rawScore = -alphaBeta(
                board = nextBoard,
                turn = cpuColor.opposite(),
                depth = depth - 1,
                alpha = -beta,
                beta = -alpha,
                deadlineMs = deadlineMs
            )
            val score = if (noiseRange > 0) {
                rawScore + Random.nextInt(-noiseRange, noiseRange + 1)
            } else {
                rawScore
            }
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
            if (score > alpha) alpha = score
            if (System.currentTimeMillis() >= deadlineMs) break
        }
        return bestMove
    }

    private fun alphaBeta(
        board: Array<DamaPiece?>,
        turn: PieceColor,
        depth: Int,
        alpha: Int,
        beta: Int,
        deadlineMs: Long
    ): Int {
        val moves = DamaEngine.getLegalMoves(board, turn)
        if (moves.isEmpty()) {
            // Current player loses (either 0 pieces or blocked)
            return -50_000 - depth * 100
        }
        if (depth <= 0 || System.currentTimeMillis() >= deadlineMs) {
            return evaluateBoard(board, turn)
        }

        var localAlpha = alpha
        val ordered = orderMoves(moves)
        var best = Int.MIN_VALUE / 2

        for (move in ordered) {
            val nextBoard = DamaEngine.applyMove(board, move)
            val score = -alphaBeta(
                board = nextBoard,
                turn = turn.opposite(),
                depth = depth - 1,
                alpha = -beta,
                beta = -localAlpha,
                deadlineMs = deadlineMs
            )
            if (score > best) best = score
            if (best > localAlpha) localAlpha = best
            if (localAlpha >= beta) break
        }
        return best
    }

    private fun orderMoves(moves: List<DamaMove>): List<DamaMove> {
        if (moves.size <= 1) return moves
        return moves.sortedByDescending { move ->
            (if (move.isCapture) 1000 + move.captured.size * 100 else 0) +
                (if (move.promotes) 500 else 0) +
                (3 - abs(move.to.col - 3))
        }
    }

    private fun evaluateBoard(board: Array<DamaPiece?>, perspective: PieceColor): Int {
        var score = 0
        var whiteCount = 0
        var blackCount = 0

        for (r in 0 until 8) {
            for (c in 0 until 8) {
                val piece = board[r * 8 + c] ?: continue
                val isWhite = piece.color == PieceColor.WHITE
                if (isWhite) whiteCount++ else blackCount++

                val baseVal = if (piece.type == PieceType.DAMA) 360 else 100
                val centerBonus = (3 - abs(c - 3)) * 5 + (3 - abs(r - 3)) * 3
                val advBonus = if (piece.type == PieceType.MAN) {
                    if (isWhite) (7 - r) * 8 else r * 8
                } else {
                    // Damas love central diagonals
                    if (r in 2..5 && c in 2..5) 28 else 8
                }
                val backRankGuard = if (piece.type == PieceType.MAN) {
                    if ((isWhite && r == 7) || (!isWhite && r == 0)) 16 else 0
                } else 0
                val edgePenalty = if (c == 0 || c == 7) -6 else 4

                val total = baseVal + centerBonus + advBonus + backRankGuard + edgePenalty
                if (piece.color == perspective) score += total else score -= total
            }
        }

        if (whiteCount == 0) return if (perspective == PieceColor.WHITE) -50_000 else 50_000
        if (blackCount == 0) return if (perspective == PieceColor.BLACK) -50_000 else 50_000
        return score
    }
}
