package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.dama.DamaCpu
import com.example.dama.PieceColor
import com.example.dama.TimeControl
import com.example.data.DamaMatch
import com.example.data.GameChallenge
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.ui.components.PlayerEmblem
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.SageEmerald
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LobbyScreen(
    me: PlayerProfile,
    onlinePlayersState: UiState<List<PlayerProfile>>,
    challengesState: UiState<List<GameChallenge>>,
    matchesState: UiState<List<DamaMatch>>,
    preferredTimeMinutes: Int,
    preferredCpuLevel: Int,
    isBusy: Boolean,
    onToggleOnline: (Boolean) -> Unit,
    onSendChallenge: (opponent: PlayerProfile, timeMinutes: Int, color: String) -> Unit,
    onAcceptChallenge: (GameChallenge) -> Unit,
    onDeclineChallenge: (String) -> Unit,
    onCancelChallenge: (String) -> Unit,
    onOpenMatch: (String) -> Unit,
    onStartCpuMatch: (level: Int, timeMinutes: Int, humanColor: PieceColor) -> Unit
) {
    var challengeTarget by remember { mutableStateOf<PlayerProfile?>(null) }
    var selectedCpuLevel by remember(preferredCpuLevel) { mutableIntStateOf(preferredCpuLevel.coerceIn(1, 10)) }
    var selectedCpuTime by remember(preferredTimeMinutes) { mutableIntStateOf(preferredTimeMinutes) }
    var selectedCpuColor by remember { mutableStateOf(PieceColor.WHITE) }

    val challenges = (challengesState as? UiState.Success)?.data.orEmpty()
    val incomingChallenges = challenges.filter { it.opponentId == me.userId && it.status == "pending" }
    val outgoingChallenges = challenges.filter { it.challengerId == me.userId && it.status == "pending" }
    val activeMatches = ((matchesState as? UiState.Success)?.data.orEmpty()).filter { it.status == "active" }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dama_hero_1796999089330),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.86f),
                                        Color.Black.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PlayerEmblem(
                            avatarIndex = me.avatarIndex.toInt(),
                            size = 54.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = me.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "ရမှတ် ${me.rating} • ${me.wins}နိုင် ${me.losses}ရှုံး ${me.draws}သရေ",
                                style = MaterialTheme.typography.bodySmall,
                                color = AntiqueGold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Switch(
                                checked = me.online,
                                onCheckedChange = onToggleOnline,
                                modifier = Modifier.testTag("online_presence_switch")
                            )
                            Text(
                                text = if (me.online) "အွန်လိုင်း" else "ခေတ္တနား",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (me.online) SageEmerald else Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            if (activeMatches.isNotEmpty()) {
                item {
                    Text(
                        text = "ကစားနေဆဲ အွန်လိုင်းပွဲများ",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(activeMatches, key = { it.id }) { match ->
                    val amIWhite = match.whitePlayerId == me.userId
                    val oppName = if (amIWhite) match.blackPlayerName else match.whitePlayerName
                    val isMyTurn = (match.turn == "white" && amIWhite) || (match.turn == "black" && !amIWhite)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$oppName နှင့် (${match.timeMinutes} မိနစ်)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = if (isMyTurn) "သင့်အလှည့် ဖြစ်ပါသည်" else "ပြိုင်ဘက်ကို စောင့်ဆိုင်းနေသည်",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Button(
                                onClick = { onOpenMatch(match.id) },
                                modifier = Modifier.testTag("resume_match_${match.id}")
                            ) {
                                Text("ပြန်ဝင်မည်")
                            }
                        }
                    }
                }
            }

            if (incomingChallenges.isNotEmpty()) {
                item {
                    Text(
                        text = "ဝင်ရောက်လာသော စိန်ခေါ်မှုများ",
                        style = MaterialTheme.typography.titleMedium,
                        color = AntiqueGold
                    )
                }
                items(incomingChallenges, key = { it.id }) { ch ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = AntiqueGold
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${ch.challengerName} က သင့်ကို စိန်ခေါ်နေပါသည်!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "ရမှတ် ${ch.challengerRating} • ${ch.timeMinutes} မိနစ် • Spanish Dama",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { onDeclineChallenge(ch.id) },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("decline_challenge_button")
                                ) {
                                    Text("ငြင်းပယ်မည်")
                                }
                                Button(
                                    onClick = { onAcceptChallenge(ch) },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("accept_challenge_button")
                                ) {
                                    Text("လက်ခံမည်")
                                }
                            }
                        }
                    }
                }
            }

            if (outgoingChallenges.isNotEmpty()) {
                item {
                    Text(
                        text = "ပေးပို့ထားသော စိန်ခေါ်မှုများ",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(outgoingChallenges, key = { it.id }) { ch ->
                    val colorText = when (ch.challengerColor) {
                        "white" -> "အဖြူ"
                        "black" -> "အမည်း"
                        else -> "ကျပန်း"
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ch.opponentName} ထံ စောင့်ဆိုင်းနေသည်",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${ch.timeMinutes} မိနစ် • အရောင်: $colorText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onCancelChallenge(ch.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "ပယ်ဖျက်မည်")
                                Text("ပယ်ဖျက်")
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.SportsEsports,
                        contentDescription = null,
                        tint = AntiqueGold
                    )
                    Text(
                        text = "အွန်လိုင်းကစားသမားများ",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            when (onlinePlayersState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = onlinePlayersState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val players = onlinePlayersState.data
                    if (players.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Rounded.SmartToy,
                                        contentDescription = null,
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "လက်ရှိ အွန်လိုင်းကစားသမား မရှိသေးပါ",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "အွန်လိုင်းကစားသမား မရှိသေးချိန်တွင် အောက်ပါ CPU (အဆင့် ၁ မှ ၁၀) နှင့် ယှဉ်ပြိုင်ကစားနိုင်ပါသည်။",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            onStartCpuMatch(selectedCpuLevel, selectedCpuTime, selectedCpuColor)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("empty_online_play_cpu_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                        Text("CPU အဆင့် $selectedCpuLevel ဖြင့် ယခုကစားမည်")
                                    }
                                }
                            }
                        }
                    } else {
                        items(players, key = { it.userId }) { player ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(contentAlignment = Alignment.BottomEnd) {
                                        PlayerEmblem(
                                            avatarIndex = player.avatarIndex.toInt(),
                                            size = 46.dp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(SageEmerald)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = player.displayName,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "ရမှတ် ${player.rating} • ${player.wins}နိုင် ${player.losses}ရှုံး",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { challengeTarget = player },
                                        modifier = Modifier.testTag("challenge_player_button")
                                    ) {
                                        Text("စိန်ခေါ်မည်")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // CPU Arena Card (Level 1 to 10 + Time Select)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.SmartToy,
                                contentDescription = null,
                                tint = AntiqueGold
                            )
                            Column {
                                Text(
                                    text = "CPU ကစားကွင်း (အဆင့် ၁–၁၀)",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "AI စွမ်းရည် အဆင့်ဆင့်ဖြင့် Spanish Dama ကစားပါ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "CPU ခက်ခဲမှုအဆင့်",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "အဆင့် $selectedCpuLevel • ${DamaCpu.levelTitle(selectedCpuLevel)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AntiqueGold
                                )
                            }
                            Slider(
                                value = selectedCpuLevel.toFloat(),
                                onValueChange = { selectedCpuLevel = it.roundToInt().coerceIn(1, 10) },
                                valueRange = 1f..10f,
                                steps = 8,
                                modifier = Modifier.testTag("cpu_level_slider")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = AntiqueGold
                                )
                                Text("အချိန်သတ်မှတ်ချက် ရွေးပါ", style = MaterialTheme.typography.titleSmall)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TimeControl.entries.forEach { tc ->
                                    FilterChip(
                                        selected = selectedCpuTime == tc.minutes,
                                        onClick = { selectedCpuTime = tc.minutes },
                                        label = { Text("${tc.label} (${tc.tag})") },
                                        modifier = Modifier.testTag("cpu_time_${tc.minutes}")
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedCpuColor == PieceColor.WHITE,
                                onClick = { selectedCpuColor = PieceColor.WHITE },
                                label = { Text("အဖြူ (ပထမရွှေ့)") }
                            )
                            FilterChip(
                                selected = selectedCpuColor == PieceColor.BLACK,
                                onClick = { selectedCpuColor = PieceColor.BLACK },
                                label = { Text("အမည်း (ဒုတိယရွှေ့)") }
                            )
                        }

                        Button(
                            onClick = {
                                onStartCpuMatch(selectedCpuLevel, selectedCpuTime, selectedCpuColor)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_cpu_match_button")
                        ) {
                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text("CPU ပွဲစတင်မည် (အဆင့် $selectedCpuLevel • $selectedCpuTime မိနစ်)")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    challengeTarget?.let { opponent ->
        ChallengeSetupDialog(
            opponent = opponent,
            defaultTimeMinutes = preferredTimeMinutes,
            onDismiss = { challengeTarget = null },
            onConfirm = { timeMin, color ->
                onSendChallenge(opponent, timeMin, color)
                challengeTarget = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChallengeSetupDialog(
    opponent: PlayerProfile,
    defaultTimeMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (timeMinutes: Int, color: String) -> Unit
) {
    var timeMinutes by remember { mutableIntStateOf(defaultTimeMinutes) }
    var colorChoice by remember { mutableStateOf("random") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${opponent.displayName} ကို စိန်ခေါ်ရန်") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "အချိန်သတ်မှတ်ချက် ရွေးပါ",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TimeControl.entries.forEach { tc ->
                        FilterChip(
                            selected = timeMinutes == tc.minutes,
                            onClick = { timeMinutes = tc.minutes },
                            label = { Text(tc.label) }
                        )
                    }
                }

                Text(
                    text = "သင့်အကွက်အရောင်",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("random" to "ကျပန်း", "white" to "အဖြူ", "black" to "အမည်း").forEach { (key, label) ->
                        FilterChip(
                            selected = colorChoice == key,
                            onClick = { colorChoice = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(timeMinutes, colorChoice) },
                modifier = Modifier.testTag("confirm_send_challenge_button")
            ) {
                Text("စိန်ခေါ်မှု ပေးပို့မည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("မလုပ်တော့ပါ")
            }
        }
    )
}
