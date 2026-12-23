package com.example.data

import androidx.annotation.Keep
import com.example.dama.DamaEngine
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarIndex: Long = 0L,
    val photoBase64: String? = null,
    val rating: Long = 1200L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val online: Boolean = false,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val preferredTimeMinutes: Long = 5L,
    val preferredCpuLevel: Long = 3L,
    val cpuWins: Long = 0L,
    val cpuGamesPlayed: Long = 0L,
    val language: String = "my",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameChallenge(
    @DocumentId val id: String = "",
    val challengerId: String = "",
    val challengerName: String = "",
    val challengerRating: Long = 1200L,
    val opponentId: String = "",
    val opponentName: String = "",
    @get:PropertyName("isOpen")
    @PropertyName("isOpen")
    val isOpen: Boolean = false,
    val participantUids: List<String> = emptyList(),
    val timeMinutes: Long = 5L,
    val challengerColor: String = "random",
    val status: String = "pending",
    val matchId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DamaMatch(
    @DocumentId val id: String = "",
    val challengeId: String = "",
    val whitePlayerId: String = "",
    val whitePlayerName: String = "",
    val blackPlayerId: String = "",
    val blackPlayerName: String = "",
    val participantUids: List<String> = emptyList(),
    val board: String = DamaEngine.INITIAL_BOARD_STRING,
    val turn: String = "white",
    val moveCount: Long = 0L,
    val lastMoveText: String = "",
    val timeMinutes: Long = 5L,
    val whiteRemainingMs: Long = 300_000L,
    val blackRemainingMs: Long = 300_000L,
    val status: String = "active",
    val winnerId: String? = null,
    val finishReason: String? = null,
    val drawOfferBy: String? = null,
    @ServerTimestamp val turnStartedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    @get:PropertyName("isSpectator")
    @PropertyName("isSpectator")
    val isSpectator: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
