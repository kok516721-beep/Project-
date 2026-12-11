package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dama.DamaCpu
import com.example.dama.DamaEngine
import com.example.dama.DamaMove
import com.example.dama.DamaPiece
import com.example.dama.FinishReason
import com.example.dama.PieceColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CpuMatchUiState(
    val boardString: String = DamaEngine.INITIAL_BOARD_STRING,
    val turn: PieceColor = PieceColor.WHITE,
    val humanColor: PieceColor = PieceColor.WHITE,
    val cpuLevel: Int = 3,
    val timeMinutes: Int = 5,
    val whiteRemainingMs: Long = 300_000L,
    val blackRemainingMs: Long = 300_000L,
    val moveCount: Int = 0,
    val lastMoveText: String = "စတင်ရန် အဖြူအကွက်ကို နှိပ်ပါ",
    val isCpuThinking: Boolean = false,
    val isFinished: Boolean = false,
    val winner: PieceColor? = null,
    val finishReason: FinishReason? = null
) {
    val cpuColor: PieceColor get() = humanColor.opposite()
    val isHumanTurn: Boolean get() = !isFinished && turn == humanColor && !isCpuThinking
}

class CpuMatchViewModel : ViewModel() {

    private val _state = MutableStateFlow(CpuMatchUiState())
    val state: StateFlow<CpuMatchUiState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var cpuJob: Job? = null

    fun startNewMatch(
        cpuLevel: Int,
        timeMinutes: Int,
        humanColor: PieceColor = PieceColor.WHITE
    ) {
        timerJob?.cancel()
        cpuJob?.cancel()
        val initialMs = timeMinutes.coerceIn(1, 15) * 60_000L
        _state.value = CpuMatchUiState(
            boardString = DamaEngine.INITIAL_BOARD_STRING,
            turn = PieceColor.WHITE,
            humanColor = humanColor,
            cpuLevel = cpuLevel.coerceIn(1, 10),
            timeMinutes = timeMinutes.coerceIn(1, 15),
            whiteRemainingMs = initialMs,
            blackRemainingMs = initialMs,
            moveCount = 0,
            lastMoveText = if (humanColor == PieceColor.WHITE) "သင့်အလှည့် (အဖြူ)" else "CPU စတင်ရွှေ့နေသည်...",
            isCpuThinking = false,
            isFinished = false,
            winner = null,
            finishReason = null
        )
        startClock()
        if (humanColor == PieceColor.BLACK) {
            triggerCpuMove()
        }
    }

    fun submitHumanMove(move: DamaMove, onMatchFinished: (didHumanWin: Boolean) -> Unit = {}) {
        val current = _state.value
        if (!current.isHumanTurn) return
        applyResolvedMove(move, onMatchFinished)
        if (!_state.value.isFinished) {
            triggerCpuMove(onMatchFinished)
        }
    }

    fun resign(onMatchFinished: (didHumanWin: Boolean) -> Unit = {}) {
        val current = _state.value
        if (current.isFinished) return
        timerJob?.cancel()
        cpuJob?.cancel()
        _state.update {
            it.copy(
                isFinished = true,
                isCpuThinking = false,
                winner = it.cpuColor,
                finishReason = FinishReason.RESIGNED,
                lastMoveText = "သင် အရှုံးပေးလိုက်သည်"
            )
        }
        onMatchFinished(false)
    }

    private fun triggerCpuMove(onMatchFinished: (didHumanWin: Boolean) -> Unit = {}) {
        cpuJob?.cancel()
        cpuJob = viewModelScope.launch {
            _state.update { it.copy(isCpuThinking = true) }
            val snapshot = _state.value
            val board = DamaEngine.parseBoard(snapshot.boardString)

            val thinkStart = System.currentTimeMillis()
            val move = withContext(Dispatchers.Default) {
                DamaCpu.chooseMove(board, snapshot.cpuColor, snapshot.cpuLevel)
            }
            val elapsed = System.currentTimeMillis() - thinkStart
            val minDelay = if (snapshot.cpuLevel <= 3) 420L else 280L
            if (elapsed < minDelay) {
                delay(minDelay - elapsed)
            }

            if (_state.value.isFinished) return@launch

            if (move == null) {
                timerJob?.cancel()
                val humanWon = true
                _state.update {
                    it.copy(
                        isCpuThinking = false,
                        isFinished = true,
                        winner = it.humanColor,
                        finishReason = FinishReason.NO_MOVES,
                        lastMoveText = "CPU တွင် ရွှေ့စရာအကွက် မရှိတော့ပါ"
                    )
                }
                onMatchFinished(humanWon)
                return@launch
            }

            applyResolvedMove(move, onMatchFinished)
        }
    }

    private fun applyResolvedMove(move: DamaMove, onMatchFinished: (didHumanWin: Boolean) -> Unit) {
        val cur = _state.value
        val board: Array<DamaPiece?> = DamaEngine.parseBoard(cur.boardString)
        val nextBoard = DamaEngine.applyMove(board, move)
        val nextTurn = cur.turn.opposite()
        val winnerPair = DamaEngine.checkWinnerAfterTurn(nextBoard, nextTurn)

        if (winnerPair != null) {
            timerJob?.cancel()
            val (winnerColor, reason) = winnerPair
            _state.update {
                it.copy(
                    boardString = DamaEngine.encodeBoard(nextBoard),
                    turn = nextTurn,
                    moveCount = cur.moveCount + 1,
                    lastMoveText = move.toNotation(),
                    isCpuThinking = false,
                    isFinished = true,
                    winner = winnerColor,
                    finishReason = reason
                )
            }
            onMatchFinished(winnerColor == cur.humanColor)
        } else {
            _state.update {
                it.copy(
                    boardString = DamaEngine.encodeBoard(nextBoard),
                    turn = nextTurn,
                    moveCount = cur.moveCount + 1,
                    lastMoveText = move.toNotation(),
                    isCpuThinking = false
                )
            }
        }
    }

    private fun startClock() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(250L)
                val cur = _state.value
                if (cur.isFinished) break
                if (cur.turn == PieceColor.WHITE) {
                    val nextMs = (cur.whiteRemainingMs - 250L).coerceAtLeast(0L)
                    if (nextMs == 0L) {
                        cpuJob?.cancel()
                        _state.update {
                            it.copy(
                                whiteRemainingMs = 0L,
                                isCpuThinking = false,
                                isFinished = true,
                                winner = PieceColor.BLACK,
                                finishReason = FinishReason.TIMEOUT,
                                lastMoveText = "အဖြူ အချိန်ကုန်ဆုံးသွားသည်"
                            )
                        }
                        break
                    } else {
                        _state.update { it.copy(whiteRemainingMs = nextMs) }
                    }
                } else {
                    val nextMs = (cur.blackRemainingMs - 250L).coerceAtLeast(0L)
                    if (nextMs == 0L) {
                        cpuJob?.cancel()
                        _state.update {
                            it.copy(
                                blackRemainingMs = 0L,
                                isCpuThinking = false,
                                isFinished = true,
                                winner = PieceColor.WHITE,
                                finishReason = FinishReason.TIMEOUT,
                                lastMoveText = "အမည်း အချိန်ကုန်ဆုံးသွားသည်"
                            )
                        }
                        break
                    } else {
                        _state.update { it.copy(blackRemainingMs = nextMs) }
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        cpuJob?.cancel()
    }
}
