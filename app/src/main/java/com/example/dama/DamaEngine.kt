package com.example.dama

/**
 * Pure Spanish Dama (Damas Españolas) rules engine:
 * - 8x8 board, 12 pieces per side on dark squares ((row + col) % 2 == 1).
 * - Men move 1 square diagonally forward and capture diagonally forward ONLY.
 * - Damas (flying kings) slide any number of squares diagonally in all 4 directions
 *   and capture at any distance, landing on any empty square beyond the captured piece.
 * - Mandatory capture + Majority capture rule ("Ley de la Cantidad"):
 *   when captures exist, players MUST choose a capture sequence capturing the maximum
 *   number of pieces.
 * - Promotion happens at the opponent's back rank (row 0 for White, row 7 for Black),
 *   ending a Man's turn upon reaching the back rank.
 */
object DamaEngine {

    const val INITIAL_BOARD_STRING =
        ".b.b.b.bb.b.b.b..b.b.b.b................w.w.w.w..w.w.w.ww.w.w.w."

    fun parseBoard(boardStr: String): Array<DamaPiece?> {
        val cells = arrayOfNulls<DamaPiece>(64)
        val source = if (boardStr.length == 64) boardStr else INITIAL_BOARD_STRING
        for (i in 0 until 64) {
            cells[i] = DamaPiece.fromChar(source[i])
        }
        return cells
    }

    fun encodeBoard(cells: Array<DamaPiece?>): String {
        val sb = StringBuilder(64)
        for (i in 0 until 64) {
            sb.append(cells[i]?.toChar() ?: '.')
        }
        return sb.toString()
    }

    fun indexOf(row: Int, col: Int): Int = row * 8 + col

    fun getPiece(cells: Array<DamaPiece?>, row: Int, col: Int): DamaPiece? =
        if (row in 0..7 && col in 0..7) cells[row * 8 + col] else null

    fun countPieces(cells: Array<DamaPiece?>, color: PieceColor): Int {
        var count = 0
        for (p in cells) {
            if (p != null && p.color == color) count++
        }
        return count
    }

    /**
     * Returns all legal full-turn moves for [turn] under Spanish Dama rules
     * (enforcing mandatory capture & maximum capture majority rule).
     */
    fun getLegalMoves(cells: Array<DamaPiece?>, turn: PieceColor): List<DamaMove> {
        val captures = mutableListOf<DamaMove>()
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val piece = cells[row * 8 + col] ?: continue
                if (piece.color != turn) continue
                collectCapturesForPiece(cells, Square(row, col), piece, captures)
            }
        }
        if (captures.isNotEmpty()) {
            val maxCap = captures.maxOf { it.captured.size }
            return captures.filter { it.captured.size == maxCap }
        }

        val quietMoves = mutableListOf<DamaMove>()
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val piece = cells[row * 8 + col] ?: continue
                if (piece.color != turn) continue
                collectQuietMovesForPiece(cells, Square(row, col), piece, quietMoves)
            }
        }
        return quietMoves
    }

    fun applyMove(cells: Array<DamaPiece?>, move: DamaMove): Array<DamaPiece?> {
        val next = cells.copyOf()
        val moving = next[indexOf(move.from.row, move.from.col)] ?: return next
        next[indexOf(move.from.row, move.from.col)] = null
        for (cap in move.captured) {
            next[indexOf(cap.row, cap.col)] = null
        }
        val finalPiece = if (move.promotes) {
            moving.copy(type = PieceType.DAMA)
        } else {
            moving
        }
        next[indexOf(move.to.row, move.to.col)] = finalPiece
        return next
    }

    fun checkWinnerAfterTurn(nextBoard: Array<DamaPiece?>, nextTurn: PieceColor): Pair<PieceColor, FinishReason>? {
        val opponentCount = countPieces(nextBoard, nextTurn)
        if (opponentCount == 0) {
            return nextTurn.opposite() to FinishReason.CAPTURE_ALL
        }
        val nextMoves = getLegalMoves(nextBoard, nextTurn)
        if (nextMoves.isEmpty()) {
            return nextTurn.opposite() to FinishReason.NO_MOVES
        }
        return null
    }

    private fun collectQuietMovesForPiece(
        cells: Array<DamaPiece?>,
        pos: Square,
        piece: DamaPiece,
        out: MutableList<DamaMove>
    ) {
        if (piece.type == PieceType.MAN) {
            val dr = if (piece.color == PieceColor.WHITE) -1 else 1
            for (dc in listOf(-1, 1)) {
                val nr = pos.row + dr
                val nc = pos.col + dc
                if (nr in 0..7 && nc in 0..7 && cells[indexOf(nr, nc)] == null) {
                    val promotes = (piece.color == PieceColor.WHITE && nr == 0) ||
                        (piece.color == PieceColor.BLACK && nr == 7)
                    out.add(DamaMove(listOf(pos, Square(nr, nc)), emptyList(), promotes))
                }
            }
        } else {
            val dirs = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
            for ((dr, dc) in dirs) {
                var r = pos.row + dr
                var c = pos.col + dc
                while (r in 0..7 && c in 0..7) {
                    if (cells[indexOf(r, c)] != null) break
                    out.add(DamaMove(listOf(pos, Square(r, c)), emptyList(), false))
                    r += dr
                    c += dc
                }
            }
        }
    }

    private fun collectCapturesForPiece(
        cells: Array<DamaPiece?>,
        start: Square,
        piece: DamaPiece,
        out: MutableList<DamaMove>
    ) {
        val work = cells.copyOf()
        work[indexOf(start.row, start.col)] = null
        val capturedSet = HashSet<Int>(8)
        dfsCapture(
            board = work,
            current = start,
            piece = piece,
            path = mutableListOf(start),
            captured = mutableListOf(),
            capturedIndices = capturedSet,
            out = out
        )
    }

    private fun dfsCapture(
        board: Array<DamaPiece?>,
        current: Square,
        piece: DamaPiece,
        path: MutableList<Square>,
        captured: MutableList<Square>,
        capturedIndices: MutableSet<Int>,
        out: MutableList<DamaMove>
    ) {
        var foundExtension = false

        if (piece.type == PieceType.MAN) {
            val dr = if (piece.color == PieceColor.WHITE) -1 else 1
            for (dc in listOf(-1, 1)) {
                val er = current.row + dr
                val ec = current.col + dc
                val lr = current.row + 2 * dr
                val lc = current.col + 2 * dc
                if (lr !in 0..7 || lc !in 0..7) continue

                val enemyIdx = indexOf(er, ec)
                val enemy = board[enemyIdx]
                if (enemy != null &&
                    enemy.color != piece.color &&
                    enemyIdx !in capturedIndices &&
                    board[indexOf(lr, lc)] == null
                ) {
                    foundExtension = true
                    val landing = Square(lr, lc)
                    val enemySq = Square(er, ec)
                    path.add(landing)
                    captured.add(enemySq)
                    capturedIndices.add(enemyIdx)

                    val promotesHere = (piece.color == PieceColor.WHITE && lr == 0) ||
                        (piece.color == PieceColor.BLACK && lr == 7)
                    if (promotesHere) {
                        // In Spanish Dama, a man reaching the back rank promotes and stops
                        out.add(DamaMove(path.toList(), captured.toList(), promotes = true))
                    } else {
                        dfsCapture(board, landing, piece, path, captured, capturedIndices, out)
                    }

                    capturedIndices.remove(enemyIdx)
                    captured.removeAt(captured.lastIndex)
                    path.removeAt(path.lastIndex)
                }
            }
        } else {
            val dirs = arrayOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
            for ((dr, dc) in dirs) {
                var r = current.row + dr
                var c = current.col + dc
                while (r in 0..7 && c in 0..7) {
                    val idx = indexOf(r, c)
                    val cell = board[idx]
                    if (cell != null) {
                        // Found a piece along this diagonal
                        if (cell.color != piece.color && idx !in capturedIndices) {
                            var lr = r + dr
                            var lc = c + dc
                            while (lr in 0..7 && lc in 0..7) {
                                val landIdx = indexOf(lr, lc)
                                if (board[landIdx] != null) break
                                foundExtension = true
                                val landing = Square(lr, lc)
                                val enemySq = Square(r, c)
                                path.add(landing)
                                captured.add(enemySq)
                                capturedIndices.add(idx)

                                dfsCapture(board, landing, piece, path, captured, capturedIndices, out)

                                capturedIndices.remove(idx)
                                captured.removeAt(captured.lastIndex)
                                path.removeAt(path.lastIndex)
                                lr += dr
                                lc += dc
                            }
                        }
                        break
                    }
                    r += dr
                    c += dc
                }
            }
        }

        if (!foundExtension && captured.isNotEmpty()) {
            out.add(DamaMove(path.toList(), captured.toList(), promotes = false))
        }
    }
}
