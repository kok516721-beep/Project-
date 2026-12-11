package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dama.DamaEngine
import com.example.dama.DamaMove
import com.example.dama.FinishReason
import com.example.dama.PieceColor
import com.example.data.DamaMatch
import com.example.data.DamaRepository
import com.example.data.GameChallenge
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.data.UserPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class ClubViewModel(
    private val repository: DamaRepository,
    val currentUserId: String
) : ViewModel() {

    val ownProfile: StateFlow<UiState<PlayerProfile?>> = repository.observeOwnProfile(currentUserId)
        .asUiState("ပရိုဖိုင် ဖွင့်၍မရပါ")

    val userPreferences: StateFlow<UiState<UserPreferences?>> = repository.observeUserPreferences(currentUserId)
        .asUiState("ဆက်တင်များ ဖွင့်၍မရပါ")

    val onlinePlayers: StateFlow<UiState<List<PlayerProfile>>> = repository.observeOnlinePlayers()
        .asUiState("အွန်လိုင်းကစားသမားစာရင်း ရယူ၍မရပါ")

    val myChallenges: StateFlow<UiState<List<GameChallenge>>> = repository.observeMyChallenges(currentUserId)
        .asUiState("စိန်ခေါ်မှုများ ရယူ၍မရပါ")

    val myMatches: StateFlow<UiState<List<DamaMatch>>> = repository.observeMyMatches(currentUserId)
        .asUiState("ပွဲစဉ်များ ရယူ၍မရပါ")

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun registerOrUpdateProfile(displayName: String, avatarIndex: Int, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.registerOrUpdateProfile(displayName, avatarIndex, online = true)
            _isBusy.value = false
            res.onSuccess {
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "ပရိုဖိုင် သိမ်းဆည်း၍မရပါ"
            }
        }
    }

    fun toggleOnline(online: Boolean) {
        viewModelScope.launch {
            repository.setOnlineStatus(online).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "အွန်လိုင်းအခြေအနေ ပြောင်း၍မရပါ"
            }
        }
    }

    fun updatePreferences(timeMinutes: Int, cpuLevel: Int) {
        viewModelScope.launch {
            repository.updatePreferences(timeMinutes, cpuLevel)
        }
    }

    fun recordCpuOutcome(didWin: Boolean) {
        viewModelScope.launch {
            repository.recordCpuMatchResult(didWin)
        }
    }

    fun sendChallenge(
        me: PlayerProfile,
        opponent: PlayerProfile,
        timeMinutes: Int,
        challengerColor: String,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.sendChallenge(me, opponent, timeMinutes, challengerColor)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = "${opponent.displayName} ထံ စိန်ခေါ်မှု ပေးပို့ပြီးပါပြီ"
                onSent()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "စိန်ခေါ်မှု ပေးပို့၍မရပါ"
            }
        }
    }

    fun cancelChallenge(challengeId: String) {
        viewModelScope.launch {
            repository.cancelChallenge(challengeId).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "စိန်ခေါ်မှု ပယ်ဖျက်၍မရပါ"
            }
        }
    }

    fun declineChallenge(challengeId: String) {
        viewModelScope.launch {
            repository.declineChallenge(challengeId).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "စိန်ခေါ်မှု ငြင်းပယ်၍မရပါ"
            }
        }
    }

    fun acceptChallenge(challenge: GameChallenge, onMatchCreated: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.acceptChallenge(challenge)
            _isBusy.value = false
            res.onSuccess { matchId ->
                onMatchCreated(matchId)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "စိန်ခေါ်မှု လက်ခံ၍မရပါ"
            }
        }
    }

    fun observeMatch(matchId: String): Flow<UiState<DamaMatch?>> =
        repository.observeMatch(matchId)
            .map<DamaMatch?, UiState<DamaMatch?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing match $matchId", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to observe match"))
            }

    fun submitOnlineMove(
        match: DamaMatch,
        move: DamaMove,
        whiteRemainingMs: Long,
        blackRemainingMs: Long
    ) {
        viewModelScope.launch {
            val board = DamaEngine.parseBoard(match.board)
            val nextBoard = DamaEngine.applyMove(board, move)
            val currentTurn = PieceColor.fromFirestoreString(match.turn)
            val nextTurn = currentTurn.opposite()
            val winnerResult = DamaEngine.checkWinnerAfterTurn(nextBoard, nextTurn)

            val winnerId = winnerResult?.first?.let { winnerColor ->
                if (winnerColor == PieceColor.WHITE) match.whitePlayerId else match.blackPlayerId
            }
            val finishReason = winnerResult?.second?.firestoreValue

            repository.submitMove(
                match = match,
                nextBoard = DamaEngine.encodeBoard(nextBoard),
                nextTurn = nextTurn.toFirestoreString(),
                moveNotation = move.toNotation(),
                nextWhiteMs = whiteRemainingMs,
                nextBlackMs = blackRemainingMs,
                winnerId = winnerId,
                finishReason = finishReason
            ).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "အကွက်ရွှေ့မှု ပေးပို့၍မရပါ"
            }
        }
    }

    fun resignOnlineMatch(match: DamaMatch, whiteMs: Long, blackMs: Long) {
        viewModelScope.launch {
            val winnerId = if (match.whitePlayerId == currentUserId) {
                match.blackPlayerId
            } else {
                match.whitePlayerId
            }
            repository.finishMatchEarly(
                match = match,
                winnerId = winnerId,
                finishReason = FinishReason.RESIGNED.firestoreValue,
                whiteMs = whiteMs,
                blackMs = blackMs
            ).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "အရှုံးပေး၍မရပါ"
            }
        }
    }

    fun claimOnlineTimeout(match: DamaMatch, timedOutColor: PieceColor, whiteMs: Long, blackMs: Long) {
        viewModelScope.launch {
            val winnerId = if (timedOutColor == PieceColor.WHITE) {
                match.blackPlayerId
            } else {
                match.whitePlayerId
            }
            repository.finishMatchEarly(
                match = match,
                winnerId = winnerId,
                finishReason = FinishReason.TIMEOUT.firestoreValue,
                whiteMs = whiteMs,
                blackMs = blackMs
            )
        }
    }

    fun recordMatchOutcomeOnProfile(profile: PlayerProfile, match: DamaMatch) {
        if (match.status != "finished" || match.winnerId.isNullOrBlank()) return
        val outcome = when (match.winnerId) {
            "draw" -> "draw"
            currentUserId -> "win"
            else -> "loss"
        }
        viewModelScope.launch {
            repository.recordOnlineMatchOutcome(profile, outcome)
        }
    }

    suspend fun goOfflineBeforeSignOut() {
        repository.setOnlineStatus(false)
    }

    private fun <T> Flow<T>.asUiState(fallbackMsg: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMsg, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "ClubVM"
    }
}
