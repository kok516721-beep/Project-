package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dama.DamaEngine
import com.example.dama.FinishReason
import com.example.dama.PieceColor
import com.example.data.DamaMatch
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.ui.components.InteractiveDamaBoard
import com.example.ui.components.PlayerClockBanner
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.SageEmerald
import com.example.ui.viewmodel.ClubViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineMatchScreen(
    matchId: String,
    me: PlayerProfile,
    viewModel: ClubViewModel,
    onBack: () -> Unit
) {
    val matchFlow = remember(matchId) { viewModel.observeMatch(matchId) }
    val matchState by matchFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    var showResignConfirm by remember { mutableStateOf(false) }
    var recordedMatchId by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "အွန်လိုင်း Spanish Dama",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("online_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Lobby သို့ ပြန်သွားမည်")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = matchState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = onBack) { Text("Lobby သို့ ပြန်သွားမည်") }
                    }
                }

                is UiState.Success -> {
                    val match = state.data
                    if (match == null) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("ပွဲစဉ် ရှာမတွေ့ပါ။")
                            Button(onClick = onBack) { Text("Lobby သို့ ပြန်သွားမည်") }
                        }
                    } else {
                        OnlineMatchContent(
                            match = match,
                            me = me,
                            onSubmitMove = { move, whiteMs, blackMs ->
                                viewModel.submitOnlineMove(match, move, whiteMs, blackMs)
                            },
                            onClaimTimeout = { timedOutColor, whiteMs, blackMs ->
                                viewModel.claimOnlineTimeout(match, timedOutColor, whiteMs, blackMs)
                            },
                            onRequestResign = { showResignConfirm = true },
                            onBack = onBack
                        )

                        LaunchedEffect(match.id, match.status) {
                            if (match.status == "finished" && recordedMatchId != match.id) {
                                recordedMatchId = match.id
                                viewModel.recordMatchOutcomeOnProfile(me, match)
                            }
                        }

                        if (showResignConfirm) {
                            AlertDialog(
                                onDismissRequest = { showResignConfirm = false },
                                title = { Text("ပွဲမှ အရှုံးပေးမည်လား?") },
                                text = { Text("အရှုံးပေးပါက ပြိုင်ဘက်ကို အနိုင်ပေးမည်ဖြစ်ပါသည်။") },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            showResignConfirm = false
                                            viewModel.resignOnlineMatch(
                                                match,
                                                match.whiteRemainingMs,
                                                match.blackRemainingMs
                                            )
                                        }
                                    ) { Text("အရှုံးပေးမည်") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showResignConfirm = false }) {
                                        Text("မလုပ်တော့ပါ")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineMatchContent(
    match: DamaMatch,
    me: PlayerProfile,
    onSubmitMove: (com.example.dama.DamaMove, Long, Long) -> Unit,
    onClaimTimeout: (PieceColor, Long, Long) -> Unit,
    onRequestResign: () -> Unit,
    onBack: () -> Unit
) {
    val myColor = if (match.whitePlayerId == me.userId) PieceColor.WHITE else PieceColor.BLACK
    val opponentColor = myColor.opposite()
    val opponentName = if (myColor == PieceColor.WHITE) match.blackPlayerName else match.whitePlayerName
    val currentTurn = PieceColor.fromFirestoreString(match.turn)
    val isActive = match.status == "active"
    val isMyTurn = isActive && currentTurn == myColor

    var liveWhiteMs by remember(match.id, match.moveCount, match.whiteRemainingMs, match.status) {
        mutableLongStateOf(match.whiteRemainingMs)
    }
    var liveBlackMs by remember(match.id, match.moveCount, match.blackRemainingMs, match.status) {
        mutableLongStateOf(match.blackRemainingMs)
    }

    LaunchedEffect(match.id, match.moveCount, match.turn, match.status, match.turnStartedAt) {
        if (!isActive) {
            liveWhiteMs = match.whiteRemainingMs
            liveBlackMs = match.blackRemainingMs
            return@LaunchedEffect
        }
        val turnStartEpochMs = match.turnStartedAt?.toDate()?.time ?: System.currentTimeMillis()
        while (true) {
            val elapsed = (System.currentTimeMillis() - turnStartEpochMs).coerceAtLeast(0L)
            if (currentTurn == PieceColor.WHITE) {
                val rem = (match.whiteRemainingMs - elapsed).coerceAtLeast(0L)
                liveWhiteMs = rem
                liveBlackMs = match.blackRemainingMs
                if (rem == 0L) {
                    onClaimTimeout(PieceColor.WHITE, 0L, match.blackRemainingMs)
                    break
                }
            } else {
                val rem = (match.blackRemainingMs - elapsed).coerceAtLeast(0L)
                liveBlackMs = rem
                liveWhiteMs = match.whiteRemainingMs
                if (rem == 0L) {
                    onClaimTimeout(PieceColor.BLACK, match.whiteRemainingMs, 0L)
                    break
                }
            }
            delay(250L)
        }
    }

    val parsedBoard = remember(match.board) { DamaEngine.parseBoard(match.board) }
    val whiteCount = remember(parsedBoard) { DamaEngine.countPieces(parsedBoard, PieceColor.WHITE) }
    val blackCount = remember(parsedBoard) { DamaEngine.countPieces(parsedBoard, PieceColor.BLACK) }

    Column(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PlayerClockBanner(
            name = opponentName,
            subtitle = if (opponentColor == PieceColor.WHITE) "အဖြူ (ဆင်စွယ်)" else "အမည်း (ကြက်သွေး)",
            pieceColor = opponentColor,
            remainingMs = if (opponentColor == PieceColor.WHITE) liveWhiteMs else liveBlackMs,
            pieceCount = if (opponentColor == PieceColor.WHITE) whiteCount else blackCount,
            isActiveTurn = isActive && currentTurn == opponentColor,
            avatarIndex = 2
        )

        InteractiveDamaBoard(
            boardString = match.board,
            turn = currentTurn,
            perspectiveColor = myColor,
            interactive = isMyTurn,
            onMoveSelected = { move ->
                onSubmitMove(move, liveWhiteMs, liveBlackMs)
            }
        )

        PlayerClockBanner(
            name = "${me.displayName} (သင်)",
            subtitle = if (myColor == PieceColor.WHITE) "အဖြူ (ဆင်စွယ်)" else "အမည်း (ကြက်သွေး)",
            pieceColor = myColor,
            remainingMs = if (myColor == PieceColor.WHITE) liveWhiteMs else liveBlackMs,
            pieceCount = if (myColor == PieceColor.WHITE) whiteCount else blackCount,
            isActiveTurn = isMyTurn,
            avatarIndex = me.avatarIndex.toInt()
        )

        if (!isActive) {
            val didWin = match.winnerId == me.userId
            val isDraw = match.winnerId == "draw"
            val reasonText = FinishReason.fromFirestore(match.finishReason).displayLabel
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = when {
                    didWin -> SageEmerald.copy(alpha = 0.16f)
                    isDraw -> AntiqueGold.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = when {
                            didWin -> "သင် အနိုင်ရရှိပါသည်!"
                            isDraw -> "သရေကျသွားသည်"
                            else -> "$opponentName အနိုင်ရရှိသွားသည်"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (didWin) SageEmerald else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$reasonText • ${match.moveCount} ကြိမ်",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Lobby သို့ ပြန်သွားမည်")
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMyTurn) "သင့်အလှည့်" else "$opponentName ကို စောင့်ဆိုင်းနေသည်…",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isMyTurn) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "အကြိမ် ${match.moveCount} • ${match.lastMoveText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onRequestResign,
                    modifier = Modifier.testTag("online_resign_button")
                ) {
                    Icon(
                        Icons.Rounded.Flag,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp).padding(end = 4.dp)
                    )
                    Text("အရှုံးပေးမည်")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
