package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dama.DamaEngine
import com.example.dama.FinishReason
import com.example.dama.PieceColor
import com.example.data.DamaMatch
import com.example.data.MatchMessage
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.ui.components.InteractiveDamaBoard
import com.example.ui.components.PlayerClockBanner
import com.example.ui.i18n.LocalAppLanguage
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
    val isEn = LocalAppLanguage.current.isEnglish
    val matchFlow = remember(matchId) { viewModel.observeMatch(matchId) }
    val matchState by matchFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    val messagesFlow = remember(matchId) { viewModel.observeMatchMessages(matchId) }
    val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    var showResignConfirm by remember { mutableStateOf(false) }
    var showLeaveForfeitConfirm by remember { mutableStateOf(false) }
    var showChatSheet by remember { mutableStateOf(false) }
    var flipBoard by remember { mutableStateOf(false) }
    var wasActiveInSession by remember { mutableStateOf(false) }
    var recordedMatchId by remember { mutableStateOf<String?>(null) }

    val loadedMatch = (matchState as? UiState.Success)?.data
    val isParticipant = loadedMatch != null &&
        (me.userId == loadedMatch.whitePlayerId || me.userId == loadedMatch.blackPlayerId)
    val isSpectator = loadedMatch != null && !isParticipant
    val isPlayingActive = loadedMatch != null && loadedMatch.status == "active" && isParticipant

    val requestExit: () -> Unit = {
        if (isPlayingActive) {
            showLeaveForfeitConfirm = true
        } else {
            onBack()
        }
    }

    BackHandler(onBack = requestExit)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSpectator) {
                            Icon(
                                Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = when {
                                isSpectator -> if (isEn) "Spectating Live" else "တိုက်ရိုက် ပွဲကြည့်ရှုနေသည်"
                                loadedMatch?.status == "finished" -> if (isEn) "Match Review" else "ပွဲမှတ်တမ်း"
                                else -> if (isEn) "Online Spanish Dama" else "အွန်လိုင်း Spanish Dama"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = requestExit,
                        modifier = Modifier.testTag("online_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isEn) "Back" else "နောက်သို့"
                        )
                    }
                },
                actions = {
                    if (isSpectator || loadedMatch?.status == "finished") {
                        IconButton(
                            onClick = { flipBoard = !flipBoard },
                            modifier = Modifier.testTag("flip_board_button")
                        ) {
                            Icon(
                                Icons.Rounded.FlipCameraAndroid,
                                contentDescription = if (isEn) "Flip board" else "ဘုတ်ပြားလှည့်ရန်"
                            )
                        }
                    }
                    IconButton(
                        onClick = { showChatSheet = true },
                        modifier = Modifier.testTag("open_chat_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (messages.isNotEmpty()) {
                                    Badge { Text("${messages.size.coerceAtMost(99)}") }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Rounded.ChatBubbleOutline,
                                contentDescription = if (isEn) "Open chat" else "စကားပြောခန်းဖွင့်ရန်"
                            )
                        }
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
                        Text(text = state.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onBack) {
                            Text(if (isEn) "Back to Lobby" else "Lobby သို့ ပြန်သွားမည်")
                        }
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
                            Text(if (isEn) "Match not found." else "ပွဲစဉ် ရှာမတွေ့ပါ။")
                            Button(onClick = onBack) {
                                Text(if (isEn) "Back to Lobby" else "Lobby သို့ ပြန်သွားမည်")
                            }
                        }
                    } else {
                        LaunchedEffect(match.id, match.status) {
                            if (match.status == "active" && isParticipant) {
                                wasActiveInSession = true
                            }
                            if (match.status == "finished" && wasActiveInSession && isParticipant && recordedMatchId != match.id) {
                                recordedMatchId = match.id
                                viewModel.recordMatchOutcomeOnProfile(me, match)
                            }
                        }

                        OnlineMatchContent(
                            match = match,
                            me = me,
                            isSpectator = isSpectator,
                            flipBoard = flipBoard,
                            latestMessage = messages.lastOrNull(),
                            onSubmitMove = { move, whiteMs, blackMs ->
                                viewModel.submitOnlineMove(match, move, whiteMs, blackMs)
                            },
                            onClaimTimeout = { timedOutColor, whiteMs, blackMs ->
                                if (isParticipant) {
                                    viewModel.claimOnlineTimeout(match, timedOutColor, whiteMs, blackMs)
                                }
                            },
                            onOfferDraw = { viewModel.offerDraw(match, isEn) },
                            onAcceptDraw = { whiteMs, blackMs ->
                                viewModel.acceptDraw(match, whiteMs, blackMs)
                            },
                            onDeclineOrCancelDraw = { viewModel.declineOrCancelDraw(match) },
                            onRequestResign = { showResignConfirm = true },
                            onOpenChat = { showChatSheet = true },
                            onBack = onBack
                        )

                        if (showResignConfirm) {
                            AlertDialog(
                                onDismissRequest = { showResignConfirm = false },
                                title = { Text(if (isEn) "Resign Match?" else "ပွဲမှ အရှုံးပေးမည်လား?") },
                                text = {
                                    Text(
                                        if (isEn) {
                                            "Resigning immediately awards victory to your opponent."
                                        } else {
                                            "အရှုံးပေးပါက ပြိုင်ဘက်ကို အနိုင်ပေးမည်ဖြစ်ပါသည်။"
                                        }
                                    )
                                },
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
                                    ) { Text(if (isEn) "Resign" else "အရှုံးပေးမည်") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showResignConfirm = false }) {
                                        Text(if (isEn) "Cancel" else "မလုပ်တော့ပါ")
                                    }
                                }
                            )
                        }

                        if (showLeaveForfeitConfirm) {
                            AlertDialog(
                                onDismissRequest = { showLeaveForfeitConfirm = false },
                                title = {
                                    Text(
                                        if (isEn) "Leave & Forfeit Match?" else "ကစားပွဲမှ ထွက်မည်လား? (အရှုံး)"
                                    )
                                },
                                text = {
                                    Text(
                                        if (isEn) {
                                            "Leaving while the match is in progress counts as a forfeit loss."
                                        } else {
                                            "ကစားနေစဉ် ပွဲမှထွက်ပါက အရှုံးအဖြစ် သတ်မှတ်ပါမည်။ ထွက်ရန် သေချာပါသလား?"
                                        }
                                    )
                                },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            showLeaveForfeitConfirm = false
                                            viewModel.resignOnlineMatch(
                                                match,
                                                match.whiteRemainingMs,
                                                match.blackRemainingMs,
                                                onDone = onBack
                                            )
                                        },
                                        modifier = Modifier.testTag("confirm_leave_forfeit_button")
                                    ) {
                                        Text(if (isEn) "Leave & Lose" else "ထွက်ပြီး အရှုံးပေးမည်")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showLeaveForfeitConfirm = false }) {
                                        Text(if (isEn) "Stay" else "ဆက်ကစားမည်")
                                    }
                                }
                            )
                        }

                        if (showChatSheet) {
                            MatchChatSheet(
                                messages = messages,
                                myUserId = me.userId,
                                onDismiss = { showChatSheet = false },
                                onSend = { text ->
                                    viewModel.sendMatchMessage(
                                        matchId = match.id,
                                        senderName = me.displayName,
                                        text = text,
                                        isSpectator = isSpectator
                                    )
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
    isSpectator: Boolean,
    flipBoard: Boolean,
    latestMessage: MatchMessage?,
    onSubmitMove: (com.example.dama.DamaMove, Long, Long) -> Unit,
    onClaimTimeout: (PieceColor, Long, Long) -> Unit,
    onOfferDraw: () -> Unit,
    onAcceptDraw: (Long, Long) -> Unit,
    onDeclineOrCancelDraw: () -> Unit,
    onRequestResign: () -> Unit,
    onOpenChat: () -> Unit,
    onBack: () -> Unit
) {
    val isEn = LocalAppLanguage.current.isEnglish
    val basePerspective = when {
        isSpectator -> PieceColor.WHITE
        match.whitePlayerId == me.userId -> PieceColor.WHITE
        else -> PieceColor.BLACK
    }
    val bottomColor = if (flipBoard) basePerspective.opposite() else basePerspective
    val topColor = bottomColor.opposite()

    val topName = if (topColor == PieceColor.WHITE) match.whitePlayerName else match.blackPlayerName
    val bottomNameBase = if (bottomColor == PieceColor.WHITE) match.whitePlayerName else match.blackPlayerName
    val bottomDisplayName = if (!isSpectator && bottomColor == basePerspective) {
        if (isEn) "$bottomNameBase (You)" else "$bottomNameBase (သင်)"
    } else {
        bottomNameBase
    }

    val currentTurn = PieceColor.fromFirestoreString(match.turn)
    val isActive = match.status == "active"
    val isMyTurn = isActive && !isSpectator && currentTurn == basePerspective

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
                if (rem == 0L && !isSpectator) {
                    onClaimTimeout(PieceColor.WHITE, 0L, match.blackRemainingMs)
                    break
                }
            } else {
                val rem = (match.blackRemainingMs - elapsed).coerceAtLeast(0L)
                liveBlackMs = rem
                liveWhiteMs = match.whiteRemainingMs
                if (rem == 0L && !isSpectator) {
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

    val drawOfferBy = match.drawOfferBy
    val iOfferedDraw = !isSpectator && drawOfferBy == me.userId
    val opponentOfferedDraw = !isSpectator && !drawOfferBy.isNullOrBlank() && drawOfferBy != me.userId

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
            name = topName,
            subtitle = colorSubtitle(topColor, isEn),
            pieceColor = topColor,
            remainingMs = if (topColor == PieceColor.WHITE) liveWhiteMs else liveBlackMs,
            pieceCount = if (topColor == PieceColor.WHITE) whiteCount else blackCount,
            isActiveTurn = isActive && currentTurn == topColor,
            avatarIndex = if (topColor == PieceColor.WHITE) 0 else 2
        )

        InteractiveDamaBoard(
            boardString = match.board,
            turn = currentTurn,
            perspectiveColor = bottomColor,
            interactive = isMyTurn,
            onMoveSelected = { move ->
                onSubmitMove(move, liveWhiteMs, liveBlackMs)
            }
        )

        PlayerClockBanner(
            name = bottomDisplayName,
            subtitle = colorSubtitle(bottomColor, isEn),
            pieceColor = bottomColor,
            remainingMs = if (bottomColor == PieceColor.WHITE) liveWhiteMs else liveBlackMs,
            pieceCount = if (bottomColor == PieceColor.WHITE) whiteCount else blackCount,
            isActiveTurn = isActive && currentTurn == bottomColor,
            avatarIndex = if (!isSpectator && bottomColor == basePerspective) me.avatarIndex.toInt() else 1,
            photoBase64 = if (!isSpectator && bottomColor == basePerspective) me.photoBase64 else null
        )

        // Incoming Draw Offer Banner
        if (isActive && opponentOfferedDraw) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Handshake, contentDescription = null, tint = AntiqueGold)
                        Text(
                            text = if (isEn) "Opponent offered a draw" else "ပြိုင်ဘက်က သရေကမ်းလှမ်းနေပါသည်",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onDeclineOrCancelDraw,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("decline_draw_button")
                        ) {
                            Text(if (isEn) "Decline" else "ငြင်းမည်")
                        }
                        Button(
                            onClick = { onAcceptDraw(liveWhiteMs, liveBlackMs) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("accept_draw_button")
                        ) {
                            Text(if (isEn) "Accept Draw" else "သရေလက်ခံမည်")
                        }
                    }
                }
            }
        }

        if (!isActive) {
            val isDraw = match.winnerId == "draw"
            val winnerName = when (match.winnerId) {
                match.whitePlayerId -> match.whitePlayerName
                match.blackPlayerId -> match.blackPlayerName
                else -> ""
            }
            val didWin = !isSpectator && match.winnerId == me.userId
            val reasonText = FinishReason.fromFirestore(match.finishReason).localizedLabel(isEn)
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
                            isDraw -> if (isEn) "Match Drawn" else "သရေကျသွားသည်"
                            didWin -> if (isEn) "You Won!" else "သင် အနိုင်ရရှိပါသည်!"
                            else -> if (isEn) "$winnerName Won" else "$winnerName အနိုင်ရရှိသွားသည်"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (didWin) SageEmerald else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isEn) {
                            "$reasonText • ${match.moveCount} moves"
                        } else {
                            "$reasonText • ${match.moveCount} ကြိမ်"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isEn) "Back" else "ပြန်သွားမည်")
                    }
                }
            }
        } else if (isSpectator) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) {
                                "Turn: ${if (currentTurn == PieceColor.WHITE) match.whitePlayerName else match.blackPlayerName}"
                            } else {
                                "အလှည့်: ${if (currentTurn == PieceColor.WHITE) match.whitePlayerName else match.blackPlayerName}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = AntiqueGold
                        )
                        Text(
                            text = if (isEn) {
                                "Move ${match.moveCount} • ${match.lastMoveText}"
                            } else {
                                "အကြိမ် ${match.moveCount} • ${match.lastMoveText}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onBack) {
                        Text(if (isEn) "Leave" else "ထွက်မည်")
                    }
                }
            }
        } else {
            val opponentName = if (basePerspective == PieceColor.WHITE) match.blackPlayerName else match.whitePlayerName
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMyTurn) {
                                if (isEn) "Your turn" else "သင့်အလှည့်"
                            } else {
                                if (isEn) "Waiting for $opponentName…" else "$opponentName ကို စောင့်ဆိုင်းနေသည်…"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isMyTurn) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isEn) {
                                "Move ${match.moveCount} • ${match.lastMoveText}"
                            } else {
                                "အကြိမ် ${match.moveCount} • ${match.lastMoveText}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (iOfferedDraw) {
                        OutlinedButton(
                            onClick = onDeclineOrCancelDraw,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cancel_draw_offer_button")
                        ) {
                            Text(if (isEn) "Cancel Draw Offer" else "သရေကမ်းလှမ်းမှု ပယ်ဖျက်")
                        }
                    } else if (!opponentOfferedDraw) {
                        OutlinedButton(
                            onClick = onOfferDraw,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("offer_draw_button")
                        ) {
                            Icon(
                                Icons.Rounded.Handshake,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(18.dp)
                                    .padding(end = 4.dp)
                            )
                            Text(if (isEn) "Offer Draw" else "သရေကမ်းလှမ်း")
                        }
                    }
                    OutlinedButton(
                        onClick = onRequestResign,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("online_resign_button")
                    ) {
                        Icon(
                            Icons.Rounded.Flag,
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(end = 4.dp)
                        )
                        Text(if (isEn) "Resign" else "အရှုံးပေးမည်")
                    }
                }
            }
        }

        // Latest Chat Preview Chip (opens full chat sheet)
        Surface(
            onClick = onOpenChat,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chat_preview_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Rounded.ChatBubbleOutline,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (latestMessage != null) {
                        "${latestMessage.senderName}: ${latestMessage.text}"
                    } else {
                        if (isEn) "Tap to open match chat…" else "ပွဲတွင်း စာပို့ရန် နှိပ်ပါ…"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

private fun colorSubtitle(color: PieceColor, isEn: Boolean): String =
    if (color == PieceColor.WHITE) {
        if (isEn) "White (Ivory)" else "အဖြူ (ဆင်စွယ်)"
    } else {
        if (isEn) "Black (Crimson)" else "အမည်း (ကြက်သွေး)"
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MatchChatSheet(
    messages: List<MatchMessage>,
    myUserId: String,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    val isEn = LocalAppLanguage.current.isEnglish
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isEn) "Match Chat" else "ပွဲတွင်း စကားပြောခန်း",
                style = MaterialTheme.typography.titleLarge
            )

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            text = if (isEn) "No messages yet. Say hello!" else "စာမရှိသေးပါ။ နှုတ်ဆက်စကား ပို့လိုက်ပါ!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                } else {
                    items(messages, key = { it.id.ifBlank { "${it.senderId}_${it.createdAt?.seconds}" } }) { msg ->
                        val isMine = msg.senderId == myUserId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isMine) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = msg.senderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AntiqueGold
                                        )
                                        if (msg.isSpectator) {
                                            Text(
                                                text = if (isEn) "Viewer" else "ပွဲကြည့်သူ",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .background(
                                                        MaterialTheme.colorScheme.surfaceContainerHighest,
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 240) draft = it },
                    placeholder = { Text(if (isEn) "Type a message…" else "စာရိုက်ထည့်ပါ…") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                IconButton(
                    onClick = {
                        val trimmed = draft.trim()
                        if (trimmed.isNotEmpty()) {
                            onSend(trimmed)
                            draft = ""
                        }
                    },
                    enabled = draft.trim().isNotEmpty(),
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = if (isEn) "Send" else "ပို့မည်",
                        tint = if (draft.trim().isNotEmpty()) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
