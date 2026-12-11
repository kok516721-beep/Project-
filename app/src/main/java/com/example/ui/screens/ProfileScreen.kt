package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.dama.FinishReason
import com.example.data.DamaMatch
import com.example.data.PlayerProfile
import com.example.data.UserPreferences
import com.example.ui.components.AvatarIcons
import com.example.ui.components.PlayerEmblem
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.SageEmerald

@Composable
fun ProfileScreen(
    me: PlayerProfile,
    prefs: UserPreferences?,
    matches: List<DamaMatch>,
    onUpdateProfile: (displayName: String, avatarIndex: Int) -> Unit,
    onSignOutClick: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    val finishedMatches = matches.filter { it.status == "finished" }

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
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PlayerEmblem(
                            avatarIndex = me.avatarIndex.toInt(),
                            size = 64.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = me.displayName,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "ရမှတ် ${me.rating}",
                                style = MaterialTheme.typography.titleSmall,
                                color = AntiqueGold
                            )
                        }
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "ပရိုဖိုင် ပြင်ဆင်ရန်")
                        }
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatTile(
                        label = "အွန်လိုင်းနိုင်ပွဲ",
                        value = "${me.wins}",
                        accent = SageEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "ရှုံးပွဲ",
                        value = "${me.losses}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "သရေပွဲ",
                        value = "${me.draws}",
                        accent = AntiqueGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = AntiqueGold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("CPU မှတ်တမ်း", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "CPU ပွဲစုစုပေါင်း ${prefs?.cpuGamesPlayed ?: 0} ပွဲတွင် ${prefs?.cpuWins ?: 0} ပွဲ အနိုင်ရရှိထားသည်",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AntiqueGold)
                    Text("မကြာသေးမီက အွန်လိုင်းပွဲများ", style = MaterialTheme.typography.titleMedium)
                }
            }

            if (finishedMatches.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ပြီးဆုံးထားသော အွန်လိုင်းပွဲစဉ် မရှိသေးပါ။ Lobby မှတဆင့် အွန်လိုင်းကစားသမားများကို စိန်ခေါ်ကစားပါ!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(finishedMatches.take(15), key = { it.id }) { match ->
                    val amIWhite = match.whitePlayerId == me.userId
                    val opponentName = if (amIWhite) match.blackPlayerName else match.whitePlayerName
                    val didWin = match.winnerId == me.userId
                    val isDraw = match.winnerId == "draw"
                    val reason = FinishReason.fromFirestore(match.finishReason).displayLabel

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$opponentName နှင့် • ${match.timeMinutes} မိနစ်",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "$reason • ${match.moveCount} ကြိမ်",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = when {
                                    didWin -> SageEmerald.copy(alpha = 0.2f)
                                    isDraw -> AntiqueGold.copy(alpha = 0.2f)
                                    else -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                }
                            ) {
                                Text(
                                    text = when {
                                        didWin -> "အနိုင်"
                                        isDraw -> "သရေ"
                                        else -> "အရှုံး"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        didWin -> SageEmerald
                                        isDraw -> AntiqueGold
                                        else -> MaterialTheme.colorScheme.error
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSignOutClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("အကောင့်မှ ထွက်မည်")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = me.displayName,
            initialAvatar = me.avatarIndex.toInt(),
            onDismiss = { showEditDialog = false },
            onSave = { newName, newAvatar ->
                onUpdateProfile(newName, newAvatar)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    initialName: String,
    initialAvatar: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var avatar by remember { mutableIntStateOf(initialAvatar.coerceIn(0, 7)) }
    val valid = name.trim().length in 2..30

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ပရိုဖိုင် ပြင်ဆင်ရန်") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 30) name = it },
                    label = { Text("ကစားသမားအမည်") },
                    singleLine = true,
                    isError = !valid,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarIcons.forEachIndexed { idx, icon ->
                        val selected = idx == avatar
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) AntiqueGold else MaterialTheme.colorScheme.outlineVariant,
                                    CircleShape
                                )
                                .clickable { avatar = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), avatar) },
                enabled = valid
            ) {
                Text("သိမ်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("မလုပ်တော့ပါ") }
        }
    )
}
