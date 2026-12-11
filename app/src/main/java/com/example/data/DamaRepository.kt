package com.example.data

import android.content.Context
import com.example.R
import com.example.dama.DamaEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random

class DamaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    fun observeOwnProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile stream." }
        val path = "players/$uid"
        emitAll(
            db.collection("players").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeOnlinePlayers(): Flow<List<PlayerProfile>> = flow {
        val uid = requireUserId()
        val path = "players"
        emitAll(
            db.collection("players")
                .whereEqualTo("online", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId != uid }
                        .sortedByDescending { it.rating }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeUserPreferences(userId: String): Flow<UserPreferences?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user prefs stream." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserPreferences::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    fun observeMyChallenges(userId: String): Flow<List<GameChallenge>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user challenges stream." }
        val path = "challenges"
        emitAll(
            db.collection("challenges")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameChallenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMyMatches(userId: String): Flow<List<DamaMatch>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user matches stream." }
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DamaMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    fun observeMatch(matchId: String): Flow<DamaMatch?> = flow {
        val uid = requireUserId()
        val path = "matches/$matchId"
        emitAll(
            db.collection("matches").document(matchId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(DamaMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    suspend fun registerOrUpdateProfile(
        displayName: String,
        avatarIndex: Int,
        online: Boolean = true
    ): Result<Unit> {
        var path = "players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(30)
            require(cleanName.length >= 2) { "Player name must be at least 2 characters." }
            val safeAvatar = avatarIndex.coerceIn(0, 7).toLong()

            val playerRef = db.collection("players").document(uid)
            path = playerRef.path
            val existingPlayer = playerRef.get().await()

            val userRef = db.collection("users").document(uid)
            val existingPrefs = userRef.get().await()

            val batch = db.batch()
            if (!existingPlayer.exists()) {
                val playerPayload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "avatarIndex" to safeAvatar,
                    "rating" to 1200L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "draws" to 0L,
                    "online" to online,
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(playerRef, playerPayload)
            } else {
                batch.update(
                    playerRef,
                    mapOf(
                        "displayName" to cleanName,
                        "avatarIndex" to safeAvatar,
                        "online" to online,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (!existingPrefs.exists()) {
                val prefsPayload = mapOf(
                    "userId" to uid,
                    "preferredTimeMinutes" to 5L,
                    "preferredCpuLevel" to 3L,
                    "cpuWins" to 0L,
                    "cpuGamesPlayed" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(userRef, prefsPayload)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> {
        var path = "players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val playerRef = db.collection("players").document(uid)
            path = playerRef.path
            val snap = playerRef.get().await()
            if (snap.exists()) {
                playerRef.update(
                    mapOf(
                        "online" to online,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(preferredTimeMinutes: Int, preferredCpuLevel: Int): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val validTime = if (preferredTimeMinutes in listOf(1, 3, 5, 10, 15)) preferredTimeMinutes else 5
            val validCpu = preferredCpuLevel.coerceIn(1, 10)
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val snap = userRef.get().await()
            if (snap.exists()) {
                userRef.update(
                    mapOf(
                        "preferredTimeMinutes" to validTime.toLong(),
                        "preferredCpuLevel" to validCpu.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "preferredTimeMinutes" to validTime.toLong(),
                        "preferredCpuLevel" to validCpu.toLong(),
                        "cpuWins" to 0L,
                        "cpuGamesPlayed" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordCpuMatchResult(didWin: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val snap = userRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "cpuGamesPlayed" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (didWin) {
                    updates["cpuWins"] = FieldValue.increment(1L)
                }
                userRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendChallenge(
        me: PlayerProfile,
        opponent: PlayerProfile,
        timeMinutes: Int,
        challengerColor: String
    ): Result<String> {
        var path = "challenges"
        return try {
            val uid = requireUserId()
            check(uid == me.userId) { "Challenger mismatch." }
            require(opponent.userId.isNotBlank() && opponent.userId != uid) { "Invalid opponent." }
            val validTime = if (timeMinutes in listOf(1, 3, 5, 10, 15)) timeMinutes else 5
            val validColor = if (challengerColor in listOf("white", "black", "random")) challengerColor else "random"

            val docRef = db.collection("challenges").document()
            path = docRef.path
            val payload = mapOf(
                "challengerId" to uid,
                "challengerName" to me.displayName.take(30).ifBlank { "Player" },
                "challengerRating" to me.rating.coerceIn(100L, 4000L),
                "opponentId" to opponent.userId,
                "opponentName" to opponent.displayName.take(30).ifBlank { "Opponent" },
                "participantUids" to listOf(uid, opponent.userId),
                "timeMinutes" to validTime.toLong(),
                "challengerColor" to validColor,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelChallenge(challengeId: String): Result<Unit> {
        val path = "challenges/$challengeId"
        return try {
            requireUserId()
            require(challengeId.isNotBlank())
            db.collection("challenges").document(challengeId)
                .update(
                    mapOf(
                        "status" to "cancelled",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun declineChallenge(challengeId: String): Result<Unit> {
        val path = "challenges/$challengeId"
        return try {
            requireUserId()
            require(challengeId.isNotBlank())
            db.collection("challenges").document(challengeId)
                .update(
                    mapOf(
                        "status" to "declined",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptChallenge(challenge: GameChallenge): Result<String> {
        var path = "challenges/${challenge.id}"
        return try {
            val uid = requireUserId()
            require(challenge.id.isNotBlank())
            check(challenge.opponentId == uid) { "Only the challenged opponent can accept." }

            val challengerIsWhite = when (challenge.challengerColor) {
                "white" -> true
                "black" -> false
                else -> Random.nextBoolean()
            }
            val whiteId = if (challengerIsWhite) challenge.challengerId else challenge.opponentId
            val whiteName = if (challengerIsWhite) challenge.challengerName else challenge.opponentName
            val blackId = if (challengerIsWhite) challenge.opponentId else challenge.challengerId
            val blackName = if (challengerIsWhite) challenge.opponentName else challenge.challengerName

            val totalMs = challenge.timeMinutes.coerceIn(1L, 15L) * 60_000L
            val matchRef = db.collection("matches").document()
            val challengeRef = db.collection("challenges").document(challenge.id)
            path = matchRef.path

            val matchPayload = mapOf(
                "challengeId" to challenge.id,
                "whitePlayerId" to whiteId,
                "whitePlayerName" to whiteName,
                "blackPlayerId" to blackId,
                "blackPlayerName" to blackName,
                "participantUids" to listOf(whiteId, blackId),
                "board" to DamaEngine.INITIAL_BOARD_STRING,
                "turn" to "white",
                "moveCount" to 0L,
                "lastMoveText" to "ပွဲစတင်ပြီ",
                "timeMinutes" to challenge.timeMinutes,
                "whiteRemainingMs" to totalMs,
                "blackRemainingMs" to totalMs,
                "status" to "active",
                "turnStartedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(matchRef, matchPayload)
            batch.update(
                challengeRef,
                mapOf(
                    "status" to "accepted",
                    "matchId" to matchRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(matchRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitMove(
        match: DamaMatch,
        nextBoard: String,
        nextTurn: String,
        moveNotation: String,
        nextWhiteMs: Long,
        nextBlackMs: Long,
        winnerId: String?,
        finishReason: String?
    ): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            requireUserId()
            require(match.id.isNotBlank())
            val isFinished = winnerId != null && finishReason != null
            val payload = mutableMapOf<String, Any?>(
                "board" to nextBoard,
                "turn" to nextTurn,
                "moveCount" to (match.moveCount + 1L),
                "lastMoveText" to moveNotation.take(60),
                "whiteRemainingMs" to nextWhiteMs.coerceIn(0L, 3_600_000L),
                "blackRemainingMs" to nextBlackMs.coerceIn(0L, 3_600_000L),
                "turnStartedAt" to FieldValue.serverTimestamp(),
                "status" to if (isFinished) "finished" else "active",
                "winnerId" to winnerId,
                "finishReason" to finishReason,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("matches").document(match.id)
                .update(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun finishMatchEarly(
        match: DamaMatch,
        winnerId: String,
        finishReason: String,
        whiteMs: Long,
        blackMs: Long
    ): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            requireUserId()
            require(match.id.isNotBlank())
            db.collection("matches").document(match.id)
                .update(
                    mapOf(
                        "status" to "finished",
                        "winnerId" to winnerId,
                        "finishReason" to finishReason,
                        "whiteRemainingMs" to whiteMs.coerceIn(0L, 3_600_000L),
                        "blackRemainingMs" to blackMs.coerceIn(0L, 3_600_000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordOnlineMatchOutcome(currentProfile: PlayerProfile, outcome: String): Result<Unit> {
        var path = "players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            check(uid == currentProfile.userId)
            val ref = db.collection("players").document(uid)
            path = ref.path
            val deltaRating = when (outcome) {
                "win" -> 16L
                "loss" -> -12L
                else -> 2L
            }
            val nextRating = (currentProfile.rating + deltaRating).coerceIn(100L, 4000L)
            val updates = mutableMapOf<String, Any>(
                "rating" to nextRating,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            when (outcome) {
                "win" -> updates["wins"] = FieldValue.increment(1L)
                "loss" -> updates["losses"] = FieldValue.increment(1L)
                else -> updates["draws"] = FieldValue.increment(1L)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
