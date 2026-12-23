package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.SageEmerald
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LobbyScreen(
    me: PlayerProfile,
    onlinePlayersState: UiState<List<PlayerProfile>>,
    topPlayersState: UiState<List<PlayerProfile>>,
    challengesState: UiState<List<GameChallenge>>,
    openChallengesState: UiState<List<GameChallenge>>,
    matchesState: UiState<List<DamaMatch>>,
    liveMatchesState: UiState<List<DamaMatch>>,
    preferredTimeMinutes: Int,
    preferredCpuLevel: Int,
    isBusy: Boolean,
    onToggleOnline: (Boolean) -> Unit,
    onCreateOpenChallenge: (timeMinutes: Int, color: String) -> Unit,
    onJoinOpenChallenge: (GameChallenge) -> Unit,
    onSendChallenge: (opponent: PlayerProfile, timeMinutes: Int, color: String) -> Unit,
    onAcceptChallenge: (GameChallenge) -> Unit,
    onDeclineChallenge: (String) -> Unit,
    onCancelChallenge: (String) -> Unit,
    onOpenMatch: (String) -> Unit,
    onStartCpuMatch: (level: Int, timeMinutes: Int, humanColor: PieceColor) -> Unit
) {
    val isEn = LocalAppLanguage.current.isEnglish
    var dashboardTab by remember { mutableIntStateOf(0) } // 0 = Challenges, 1 = Live
    var challengeTarget by remember { mutableStateOf<PlayerProfile?>(null) }
    var showOpenChallengeDialog by remember { mutableStateOf(false) }

    var selectedCpuLevel by remember(preferredCpuLevel) { mutableIntStateOf(preferredCpuLevel.coerceIn(1, 10)) }
    var selectedCpuTime by remember(preferredTimeMinutes) { mutableIntStateOf(preferredTimeMinutes) }
    var selectedCpuColor by remember { mutableStateOf(PieceColor.WHITE) }

    val myChallenges = (challengesState as? UiState.Success)?.data.orEmpty()
    val incomingDirect = myChallenges.filter { !it.isOpen && it.opponentId == me.userId && it.status == "pending" }
    val outgoingDirect = myChallenges.filter { !it.isOpen && it.challengerId == me.userId && it.status == "pending" }

    val openChallenges = (openChallengesState as? UiState.Success)?.data.orEmpty()
    val myOpenChallenges = openChallenges.filter { it.challengerId == me.userId }
    val otherOpenChallenges = openChallenges.filter { it.challengerId != me.userId }

    val myActiveMatches = ((matchesState as? UiState.Success)?.data.orEmpty()).filter { it.status == "active" }
    val isInActiveMatch = myActiveMatches.isNotEmpty()
    val liveMatches = (liveMatchesState as? UiState.Success)?.data.orEmpty()
    val champion = (topPlayersState as? UiState.Success)?.data?.firstOrNull()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Player Hero Card (clean, without unnecessary points clutter)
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
                            photoBase64 = me.photoBase64,
                            size = 54.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = me.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = if (isEn) {
                                    "${me.wins}W • ${me.losses}L • ${me.draws}D"
                                } else {
                                    "${me.wins}နိုင် • ${me.losses}ရှုံး • ${me.draws}သရေ"
                                },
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
                                text = if (me.online) {
                                    if (isEn) "Online" else "အွန်လိုင်း"
                                } else {
                                    if (isEn) "Away" else "ခေတ္တနား"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (me.online) SageEmerald else Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            // #1 Champion Highlight Card (single authoritative points showcase on Dashboard)
            if (champion != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = AntiqueGold.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("champion_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                PlayerEmblem(
                                    avatarIndex = champion.avatarIndex.toInt(),
                                    photoBase64 = champion.photoBase64,
                                    size = 50.dp
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = AntiqueGold,
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "1",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (isEn) "#1 Top Player" else "ပထမအဆင့် (အမှတ်အများဆုံး)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AntiqueGold
                                    )
                                }
                                Text(
                                    text = champion.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AntiqueGold.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = if (isEn) "${champion.rating} pts" else "${champion.rating} မှတ်",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Dashboard Tabs: Challenges vs Live Matches
            item {
                val tabs = listOf(
                    "challenges" to (if (isEn) "Challenges" else "စိန်ခေါ်မှု"),
                    "live" to (if (isEn) "Live (${liveMatches.size})" else "ပွဲကြည့်ရန် (${liveMatches.size})")
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, (tag, label) ->
                        SegmentedButton(
                            selected = dashboardTab == idx,
                            onClick = { dashboardTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("dashboard_tab_$tag")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            if (dashboardTab == 1) {
                // LIVE MATCHES TAB (Spectate mode)
                when (liveMatchesState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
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
                                    text = liveMatchesState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        if (liveMatches.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = if (isEn) "No live matches right now" else "လက်ရှိ ကစားနေဆဲ ပွဲမရှိသေးပါ",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = if (isEn) {
                                                "Post an open challenge so others can join and viewers can watch!"
                                            } else {
                                                "အဖွင့်စိန်ခေါ်မှု ဖန်တီးပြီး အခြားသူများနှင့် ကစားကာ ပွဲကြည့်နိုင်ပါသည်"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(liveMatches, key = { it.id }) { match ->
                                val isParticipant = me.userId == match.whitePlayerId || me.userId == match.blackPlayerId
                                Surface(
                                    onClick = { onOpenMatch(match.id) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isParticipant) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("live_match_card_${match.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(SageEmerald)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${match.whitePlayerName} vs ${match.blackPlayerName}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (isEn) {
                                                    "Move ${match.moveCount} • ${match.timeMinutes} min • Live"
                                                } else {
                                                    "အကြိမ် ${match.moveCount} • ${match.timeMinutes} မိနစ် • တိုက်ရိုက်"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { onOpenMatch(match.id) },
                                            modifier = Modifier.testTag("watch_match_${match.id}")
                                        ) {
                                            Icon(
                                                if (isParticipant) Icons.Rounded.PlayArrow else Icons.Rounded.Visibility,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .padding(end = 4.dp)
                                            )
                                            Text(
                                                if (isParticipant) {
                                                    if (isEn) "Resume" else "ပြန်ဝင်"
                                                } else {
                                                    if (isEn) "Watch" else "ကြည့်မည်"
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // CHALLENGES TAB
                if (myActiveMatches.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isEn) "Your Active Match" else "ကစားနေဆဲ အွန်လိုင်းပွဲ",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(myActiveMatches, key = { it.id }) { match ->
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
                                        text = if (isEn) {
                                            "vs $oppName (${match.timeMinutes} min)"
                                        } else {
                                            "$oppName နှင့် (${match.timeMinutes} မိနစ်)"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = if (isMyTurn) {
                                            if (isEn) "Your turn" else "သင့်အလှည့် ဖြစ်ပါသည်"
                                        } else {
                                            if (isEn) "Waiting for opponent" else "ပြိုင်ဘက်ကို စောင့်ဆိုင်းနေသည်"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Button(
                                    onClick = { onOpenMatch(match.id) },
                                    modifier = Modifier.testTag("resume_match_${match.id}")
                                ) {
                                    Text(if (isEn) "Resume" else "ပြန်ဝင်မည်")
                                }
                            }
                        }
                    }
                }

                // Incoming direct challenges
                if (incomingDirect.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isEn) "Incoming Direct Challenges" else "ဝင်ရောက်လာသော စိန်ခေါ်မှုများ",
                            style = MaterialTheme.typography.titleMedium,
                            color = AntiqueGold
                        )
                    }
                    items(incomingDirect, key = { it.id }) { ch ->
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
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = AntiqueGold)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isEn) {
                                                "${ch.challengerName} challenged you!"
                                            } else {
                                                "${ch.challengerName} က သင့်ကို စိန်ခေါ်နေပါသည်!"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = if (isEn) {
                                                "${ch.timeMinutes} min • Spanish Dama"
                                            } else {
                                                "${ch.timeMinutes} မိနစ် • Spanish Dama"
                                            },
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
                                        Text(if (isEn) "Decline" else "ငြင်းပယ်မည်")
                                    }
                                    Button(
                                        onClick = { onAcceptChallenge(ch) },
                                        enabled = !isBusy && !isInActiveMatch,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("accept_challenge_button")
                                    ) {
                                        Text(if (isEn) "Accept" else "လက်ခံမည်")
                                    }
                                }
                            }
                        }
                    }
                }

                // Open Challenges Header + Post Open Challenge Button
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, tint = AntiqueGold)
                            Text(
                                text = if (isEn) "Open Challenges" else "အဖွင့်စိန်ခေါ်မှုများ",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Button(
                            onClick = { showOpenChallengeDialog = true },
                            enabled = !isBusy && !isInActiveMatch,
                            modifier = Modifier.testTag("create_open_challenge_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(if (isEn) "Post" else "ဖန်တီးမည်")
                        }
                    }
                }

                if (isInActiveMatch) {
                    item {
                        Text(
                            text = if (isEn) {
                                "Finish your active match before joining another challenge."
                            } else {
                                "အခြားစိန်ခေါ်မှုသို့ ဝင်ရောက်ရန် လက်ရှိပွဲစဉ်ကို ဦးစွာပြီးဆုံးပါစေ။"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AntiqueGold
                        )
                    }
                }

                if (myOpenChallenges.isNotEmpty()) {
                    items(myOpenChallenges, key = { "mine_${it.id}" }) { ch ->
                        val colorText = colorLabel(ch.challengerColor, isEn)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEn) "Your Open Challenge" else "သင့် အဖွင့်စိန်ခေါ်မှု",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AntiqueGold
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "${ch.timeMinutes} min • $colorText • Waiting for anyone"
                                        } else {
                                            "${ch.timeMinutes} မိနစ် • $colorText • မည်သူမဆို ဝင်ကစားနိုင်"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onCancelChallenge(ch.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null)
                                    Text(if (isEn) "Cancel" else "ပယ်ဖျက်")
                                }
                            }
                        }
                    }
                }

                if (otherOpenChallenges.isEmpty() && myOpenChallenges.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isEn) {
                                    "No open challenges yet. Tap Post so any idle online player can join!"
                                } else {
                                    "အဖွင့်စိန်ခေါ်မှု မရှိသေးပါ။ 'ဖန်တီးမည်' ကိုနှိပ်၍ ပွဲမဖြစ်သေးသူမည်သူမဆို ဝင်ကစားရန် တင်ထားနိုင်ပါသည်။"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(otherOpenChallenges, key = { it.id }) { ch ->
                        val colorText = colorLabel(ch.challengerColor, isEn)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = AntiqueGold)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ch.challengerName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "${ch.timeMinutes} min • Creator: $colorText"
                                        } else {
                                            "${ch.timeMinutes} မိနစ် • ဖန်တီးသူ: $colorText"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Button(
                                    onClick = { onJoinOpenChallenge(ch) },
                                    enabled = !isBusy && !isInActiveMatch,
                                    modifier = Modifier.testTag("join_open_challenge_${ch.id}")
                                ) {
                                    Text(if (isEn) "Join" else "ဝင်ကစားမည်")
                                }
                            }
                        }
                    }
                }

                // Outgoing direct challenges
                if (outgoingDirect.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isEn) "Sent Direct Challenges" else "ပေးပို့ထားသော စိန်ခေါ်မှုများ",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(outgoingDirect, key = { it.id }) { ch ->
                        val colorText = colorLabel(ch.challengerColor, isEn)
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
                                        text = if (isEn) {
                                            "Waiting for ${ch.opponentName}"
                                        } else {
                                            "${ch.opponentName} ထံ စောင့်ဆိုင်းနေသည်"
                                        },
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "${ch.timeMinutes} min • Color: $colorText"
                                        } else {
                                            "${ch.timeMinutes} မိနစ် • အရောင်: $colorText"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { onCancelChallenge(ch.id) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = null)
                                    Text(if (isEn) "Cancel" else "ပယ်ဖျက်")
                                }
                            }
                        }
                    }
                }

                // Online Players List
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = AntiqueGold)
                        Text(
                            text = if (isEn) "Online Players" else "အွန်လိုင်းကစားသမားများ",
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
                                            text = if (isEn) "No other players online" else "လက်ရှိ အွန်လိုင်းကစားသမား မရှိသေးပါ",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = if (isEn) {
                                                "Practice against CPU Levels 1–10 while waiting for players."
                                            } else {
                                                "အွန်လိုင်းကစားသမား မရှိသေးချိန်တွင် CPU (အဆင့် ၁ မှ ၁၀) နှင့် ယှဉ်ပြိုင်ကစားနိုင်ပါသည်။"
                                            },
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
                                            Text(
                                                if (isEn) "Play CPU Level $selectedCpuLevel" else "CPU အဆင့် $selectedCpuLevel ဖြင့် ယခုကစားမည်"
                                            )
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
                                                photoBase64 = player.photoBase64,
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
                                                text = if (isEn) {
                                                    "${player.wins}W • ${player.losses}L"
                                                } else {
                                                    "${player.wins}နိုင် • ${player.losses}ရှုံး"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { challengeTarget = player },
                                            enabled = !isInActiveMatch,
                                            modifier = Modifier.testTag("challenge_player_button")
                                        ) {
                                            Text(if (isEn) "Challenge" else "စိန်ခေါ်မည်")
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
                                Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = AntiqueGold)
                                Column {
                                    Text(
                                        text = if (isEn) "CPU Arena (Levels 1–10)" else "CPU ကစားကွင်း (အဆင့် ၁–၁၀)",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Play Spanish Dama against scaled AI levels"
                                        } else {
                                            "AI စွမ်းရည် အဆင့်ဆင့်ဖြင့် Spanish Dama ကစားပါ"
                                        },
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
                                        text = if (isEn) "CPU Difficulty" else "CPU ခက်ခဲမှုအဆင့်",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Lv.$selectedCpuLevel • ${DamaCpu.levelTitle(selectedCpuLevel, true)}"
                                        } else {
                                            "အဆင့် $selectedCpuLevel • ${DamaCpu.levelTitle(selectedCpuLevel, false)}"
                                        },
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
                                    Text(
                                        if (isEn) "Select time control" else "အချိန်သတ်မှတ်ချက် ရွေးပါ",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TimeControl.entries.forEach { tc ->
                                        FilterChip(
                                            selected = selectedCpuTime == tc.minutes,
                                            onClick = { selectedCpuTime = tc.minutes },
                                            label = { Text("${tc.displayLabel(isEn)} (${tc.displayTag(isEn)})") },
                                            modifier = Modifier.testTag("cpu_time_${tc.minutes}")
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectedCpuColor == PieceColor.WHITE,
                                    onClick = { selectedCpuColor = PieceColor.WHITE },
                                    label = { Text(if (isEn) "White (First)" else "အဖြူ (ပထမရွှေ့)") }
                                )
                                FilterChip(
                                    selected = selectedCpuColor == PieceColor.BLACK,
                                    onClick = { selectedCpuColor = PieceColor.BLACK },
                                    label = { Text(if (isEn) "Black (Second)" else "အမည်း (ဒုတိယရွှေ့)") }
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
                                Text(
                                    if (isEn) {
                                        "Start CPU Match (Lv.$selectedCpuLevel • ${selectedCpuTime}m)"
                                    } else {
                                        "CPU ပွဲစတင်မည် (အဆင့် $selectedCpuLevel • $selectedCpuTime မိနစ်)"
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    challengeTarget?.let { opponent ->
        ChallengeSetupDialog(
            title = if (isEn) "Challenge ${opponent.displayName}" else "${opponent.displayName} ကို စိန်ခေါ်ရန်",
            confirmText = if (isEn) "Send Challenge" else "စိန်ခေါ်မှု ပေးပို့မည်",
            defaultTimeMinutes = preferredTimeMinutes,
            onDismiss = { challengeTarget = null },
            onConfirm = { timeMin, color ->
                onSendChallenge(opponent, timeMin, color)
                challengeTarget = null
            }
        )
    }

    if (showOpenChallengeDialog) {
        ChallengeSetupDialog(
            title = if (isEn) "Post Open Challenge" else "အဖွင့်စိန်ခေါ်မှု ဖန်တီးရန်",
            confirmText = if (isEn) "Post Open Challenge" else "အဖွင့်စိန်ခေါ်မှု တင်မည်",
            defaultTimeMinutes = preferredTimeMinutes,
            onDismiss = { showOpenChallengeDialog = false },
            onConfirm = { timeMin, color ->
                onCreateOpenChallenge(timeMin, color)
                showOpenChallengeDialog = false
            }
        )
    }
}

private fun colorLabel(color: String, isEn: Boolean): String = when (color) {
    "white" -> if (isEn) "White" else "အဖြူ"
    "black" -> if (isEn) "Black" else "အမည်း"
    else -> if (isEn) "Random" else "ကျပန်း"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChallengeSetupDialog(
    title: String,
    confirmText: String,
    defaultTimeMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (timeMinutes: Int, color: String) -> Unit
) {
    val isEn = LocalAppLanguage.current.isEnglish
    var timeMinutes by remember { mutableIntStateOf(defaultTimeMinutes) }
    var colorChoice by remember { mutableStateOf("random") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isEn) "Time control" else "အချိန်သတ်မှတ်ချက် ရွေးပါ",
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
                            label = { Text(tc.displayLabel(isEn)) }
                        )
                    }
                }

                Text(
                    text = if (isEn) "Your piece color" else "သင့်အကွက်အရောင်",
                    style = MaterialTheme.typography.titleSmall
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "random" to colorLabel("random", isEn),
                        "white" to colorLabel("white", isEn),
                        "black" to colorLabel("black", isEn)
                    ).forEach { (key, label) ->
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
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "မလုပ်တော့ပါ")
            }
        }
    )
}
