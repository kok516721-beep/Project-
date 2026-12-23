package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dama.DamaCpu
import com.example.dama.DamaEngine
import com.example.dama.PieceColor
import com.example.dama.TimeControl
import com.example.ui.components.InteractiveDamaBoard
import com.example.ui.components.PlayerClockBanner
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.SageEmerald
import com.example.ui.viewmodel.CpuMatchViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CpuMatchScreen(
    initialLevel: Int,
    initialTimeMinutes: Int,
    initialHumanColor: PieceColor,
    playerName: String,
    playerAvatarIndex: Int,
    playerPhotoBase64: String? = null,
    onMatchFinished: (didHumanWin: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val isEn = LocalAppLanguage.current.isEnglish
    val vm: CpuMatchViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    var showSettingsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialLevel, initialTimeMinutes, initialHumanColor) {
        vm.startNewMatch(initialLevel, initialTimeMinutes, initialHumanColor)
    }

    BackHandler(onBack = onBack)

    val parsedBoard = remember(state.boardString) { DamaEngine.parseBoard(state.boardString) }
    val whiteCount = remember(parsedBoard) { DamaEngine.countPieces(parsedBoard, PieceColor.WHITE) }
    val blackCount = remember(parsedBoard) { DamaEngine.countPieces(parsedBoard, PieceColor.BLACK) }

    val topColor = state.cpuColor
    val bottomColor = state.humanColor

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isEn) {
                                "CPU Lv.${state.cpuLevel} • ${DamaCpu.levelTitle(state.cpuLevel, true)}"
                            } else {
                                "CPU အဆင့် ${state.cpuLevel} • ${DamaCpu.levelTitle(state.cpuLevel, false)}"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isEn) {
                                "Spanish Dama • ${state.timeMinutes} min"
                            } else {
                                "Spanish Dama • ${state.timeMinutes} မိနစ်"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("cpu_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isEn) "Back" else "နောက်သို့"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("cpu_tune_button")
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = if (isEn) "Change level and time" else "CPU အဆင့်နှင့် အချိန်ပြောင်းရန်"
                        )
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
                    name = "CPU Lv.${state.cpuLevel} (${DamaCpu.levelTitle(state.cpuLevel, isEn)})",
                    subtitle = if (topColor == PieceColor.WHITE) {
                        if (isEn) "White (Ivory)" else "အဖြူ (ဆင်စွယ်)"
                    } else {
                        if (isEn) "Black (Crimson)" else "အမည်း (ကြက်သွေး)"
                    },
                    pieceColor = topColor,
                    remainingMs = if (topColor == PieceColor.WHITE) state.whiteRemainingMs else state.blackRemainingMs,
                    pieceCount = if (topColor == PieceColor.WHITE) whiteCount else blackCount,
                    isActiveTurn = !state.isFinished && state.turn == topColor,
                    avatarIndex = 6
                )

                if (state.isCpuThinking) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = AntiqueGold
                    )
                }

                InteractiveDamaBoard(
                    boardString = state.boardString,
                    turn = state.turn,
                    perspectiveColor = state.humanColor,
                    interactive = state.isHumanTurn,
                    onMoveSelected = { move ->
                        vm.submitHumanMove(move, onMatchFinished)
                    }
                )

                PlayerClockBanner(
                    name = playerName,
                    subtitle = if (bottomColor == PieceColor.WHITE) {
                        if (isEn) "White (Ivory)" else "အဖြူ (ဆင်စွယ်)"
                    } else {
                        if (isEn) "Black (Crimson)" else "အမည်း (ကြက်သွေး)"
                    },
                    pieceColor = bottomColor,
                    remainingMs = if (bottomColor == PieceColor.WHITE) state.whiteRemainingMs else state.blackRemainingMs,
                    pieceCount = if (bottomColor == PieceColor.WHITE) whiteCount else blackCount,
                    isActiveTurn = !state.isFinished && state.turn == bottomColor,
                    avatarIndex = playerAvatarIndex,
                    photoBase64 = playerPhotoBase64
                )

                if (state.isFinished) {
                    val didWin = state.winner == state.humanColor
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (didWin) SageEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (didWin) {
                                    if (isEn) "You Won!" else "သင် အနိုင်ရရှိပါသည်!"
                                } else {
                                    if (isEn) "CPU Won" else "CPU အနိုင်ရရှိသွားသည်"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (didWin) SageEmerald else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (isEn) {
                                    "${state.finishReason?.localizedLabel(true) ?: "Match finished"} • ${state.moveCount} moves"
                                } else {
                                    "${state.finishReason?.localizedLabel(false) ?: "ပွဲပြီးဆုံးပါပြီ"} • ${state.moveCount} ကြိမ်"
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { showSettingsDialog = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (isEn) "Level / Time" else "အဆင့် / အချိန်")
                                }
                                Button(
                                    onClick = {
                                        vm.startNewMatch(state.cpuLevel, state.timeMinutes, state.humanColor)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("cpu_rematch_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .padding(end = 4.dp)
                                    )
                                    Text(if (isEn) "Rematch" else "ပြန်ကစားမည်")
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEn) {
                                "Move ${state.moveCount} • ${state.lastMoveText}"
                            } else {
                                "အကြိမ် ${state.moveCount} • ${state.lastMoveText}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { vm.resign(onMatchFinished) },
                            modifier = Modifier.testTag("cpu_resign_button")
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

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showSettingsDialog) {
        var newLevel by remember { mutableIntStateOf(state.cpuLevel) }
        var newTime by remember { mutableIntStateOf(state.timeMinutes) }
        var newColor by remember { mutableStateOf(state.humanColor) }

        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text(if (isEn) "New CPU Match" else "CPU ပွဲအသစ် ပြင်ဆင်ရန်") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isEn) {
                            "CPU Lv.$newLevel • ${DamaCpu.levelTitle(newLevel, true)}"
                        } else {
                            "CPU အဆင့် $newLevel • ${DamaCpu.levelTitle(newLevel, false)}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = AntiqueGold
                    )
                    Slider(
                        value = newLevel.toFloat(),
                        onValueChange = { newLevel = it.roundToInt().coerceIn(1, 10) },
                        valueRange = 1f..10f,
                        steps = 8
                    )
                    Text(
                        if (isEn) "Time control" else "အချိန်သတ်မှတ်ချက် ရွေးပါ",
                        style = MaterialTheme.typography.titleSmall
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TimeControl.entries.forEach { tc ->
                            FilterChip(
                                selected = newTime == tc.minutes,
                                onClick = { newTime = tc.minutes },
                                label = { Text(tc.displayLabel(isEn)) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = newColor == PieceColor.WHITE,
                            onClick = { newColor = PieceColor.WHITE },
                            label = { Text(if (isEn) "White" else "အဖြူ") }
                        )
                        FilterChip(
                            selected = newColor == PieceColor.BLACK,
                            onClick = { newColor = PieceColor.BLACK },
                            label = { Text(if (isEn) "Black" else "အမည်း") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.startNewMatch(newLevel, newTime, newColor)
                        showSettingsDialog = false
                    }
                ) {
                    Text(if (isEn) "Start" else "ပွဲစတင်မည်")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text(if (isEn) "Cancel" else "မလုပ်တော့ပါ")
                }
            }
        )
    }
}
