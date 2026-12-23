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
import com.example.data.MatchMessage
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
        .asUiState("Unable to load profile")

    val userPreferences: StateFlow<UiState<UserPreferences?>> = repository.observeUserPreferences(currentUserId)
        .asUiState("Unable to load settings")

    val onlinePlayers: StateFlow<UiState<List<PlayerProfile>>> = repository.observeOnlinePlayers()
        .asUiState("Unable to load online players")

    val topPlayers: StateFlow<UiState<List<PlayerProfile>>> = repository.observeTopPlayers(limit = 10)
        .asUiState("Unable to load leaderboard")

    val myChallenges: StateFlow<UiState<List<GameChallenge>>> = repository.observeMyChallenges(currentUserId)
        .asUiState("Unable to load challenges")

    val openChallenges: StateFlow<UiState<List<GameChallenge>>> = repository.observeOpenChallenges()
        .asUiState("Unable to load open challenges")

    val myMatches: StateFlow<UiState<List<DamaMatch>>> = repository.observeMyMatches(currentUserId)
        .asUiState("Unable to load matches")

    val liveMatches: StateFlow<UiState<List<DamaMatch>>> = repository.observeLiveMatches()
        .asUiState("Unable to load live matches")

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun registerOrUpdateProfile(
        displayName: String,
        avatarIndex: Int,
        photoBase64: String? = null,
        clearPhoto: Boolean = false,
        languageCode: String = "my",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.registerOrUpdateProfile(
                displayName = displayName,
                avatarIndex = avatarIndex,
                photoBase64 = photoBase64,
                clearPhoto = clearPhoto,
                online = true,
                languageCode = languageCode
            )
            _isBusy.value = false
            res.onSuccess {
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save profile"
            }
        }
    }

    fun updateProfilePhoto(photoBase64: String?, clearPhoto: Boolean, isEnglish: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProfilePhoto(photoBase64, clearPhoto)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = if (clearPhoto) {
                    if (isEnglish) "Profile photo removed" else "ပရိုဖိုင်ဓာတ်ပုံ ဖယ်ရှားပြီးပါပြီ"
                } else {
                    if (isEnglish) "Profile photo updated" else "ပရိုဖိုင်ဓာတ်ပုံ အပ်ဒိတ်လုပ်ပြီးပါပြီ"
                }
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update photo"
            }
        }
    }

    fun toggleOnline(online: Boolean) {
        viewModelScope.launch {
            repository.setOnlineStatus(online).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update online status"
            }
        }
    }

    fun updateLanguage(languageCode: String) {
        viewModelScope.launch {
            repository.updateLanguage(languageCode).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save language"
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

    fun createOpenChallenge(
        me: PlayerProfile,
        timeMinutes: Int,
        challengerColor: String,
        isEnglish: Boolean,
        onCreated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createOpenChallenge(me, timeMinutes, challengerColor)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = if (isEnglish) {
                    "Open challenge posted! Any idle player can join."
                } else {
                    "အဖွင့်စိန်ခေါ်မှု တင်ပြီးပါပြီ။ ပွဲမဖြစ်သေးသူမည်သူမဆို ဝင်ကစားနိုင်ပါသည်။"
                }
                onCreated()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to create open challenge"
            }
        }
    }

    fun joinOpenChallenge(
        challenge: GameChallenge,
        me: PlayerProfile,
        isEnglish: Boolean,
        onMatchCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val startText = if (isEnglish) "Match started" else "ပွဲစတင်ပြီ"
            val res = repository.joinOpenChallenge(challenge, me, startText)
            _isBusy.value = false
            res.onSuccess { matchId ->
                onMatchCreated(matchId)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: if (isEnglish) {
                    "Could not join challenge"
                } else {
                    "စိန်ခေါ်မှုသို့ ဝင်ရောက်၍မရပါ"
                }
            }
        }
    }

    fun sendChallenge(
        me: PlayerProfile,
        opponent: PlayerProfile,
        timeMinutes: Int,
        challengerColor: String,
        isEnglish: Boolean,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.sendChallenge(me, opponent, timeMinutes, challengerColor)
            _isBusy.value = false
            res.onSuccess {
                _actionMessage.value = if (isEnglish) {
                    "Challenge sent to ${opponent.displayName}"
                } else {
                    "${opponent.displayName} ထံ စိန်ခေါ်မှု ပေးပို့ပြီးပါပြီ"
                }
                onSent()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to send challenge"
            }
        }
    }

    fun cancelChallenge(challengeId: String) {
        viewModelScope.launch {
            repository.cancelChallenge(challengeId).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to cancel challenge"
            }
        }
    }

    fun declineChallenge(challengeId: String) {
        viewModelScope.launch {
            repository.declineChallenge(challengeId).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to decline challenge"
            }
        }
    }

    fun acceptChallenge(
        challenge: GameChallenge,
        isEnglish: Boolean,
        onMatchCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val startText = if (isEnglish) "Match started" else "ပွဲစတင်ပြီ"
            val res = repository.acceptChallenge(challenge, startText)
            _isBusy.value = false
            res.onSuccess { matchId ->
                onMatchCreated(matchId)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to accept challenge"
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

    fun observeMatchMessages(matchId: String): Flow<UiState<List<MatchMessage>>> =
        repository.observeMatchMessages(matchId)
            .map<List<MatchMessage>, UiState<List<MatchMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing messages $matchId", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load chat"))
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
                _actionMessage.value = err.localizedMessage ?: "Failed to submit move"
            }
        }
    }

    fun resignOnlineMatch(
        match: DamaMatch,
        whiteMs: Long,
        blackMs: Long,
        onDone: () -> Unit = {}
    ) {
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
            ).onSuccess {
                onDone()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to resign"
            }
        }
    }

    fun offerDraw(match: DamaMatch, isEnglish: Boolean) {
        viewModelScope.launch {
            repository.offerDraw(match).onSuccess {
                _actionMessage.value = if (isEnglish) "Draw offer sent" else "သရေကမ်းလှမ်းမှု ပေးပို့ပြီးပါပြီ"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to offer draw"
            }
        }
    }

    fun declineOrCancelDraw(match: DamaMatch) {
        viewModelScope.launch {
            repository.declineOrCancelDraw(match).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to update draw offer"
            }
        }
    }

    fun acceptDraw(match: DamaMatch, whiteMs: Long, blackMs: Long) {
        viewModelScope.launch {
            repository.acceptDraw(match, whiteMs, blackMs).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to accept draw"
            }
        }
    }

    fun sendMatchMessage(
        matchId: String,
        senderName: String,
        text: String,
        isSpectator: Boolean
    ) {
        viewModelScope.launch {
            repository.sendMatchMessage(matchId, senderName, text, isSpectator).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to send message"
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
        if (currentUserId != match.whitePlayerId && currentUserId != match.blackPlayerId) return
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
