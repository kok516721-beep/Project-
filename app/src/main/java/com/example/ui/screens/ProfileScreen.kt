package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.dama.FinishReason
import com.example.data.DamaMatch
import com.example.data.PlayerProfile
import com.example.data.UserPreferences
import com.example.ui.components.AvatarIcons
import com.example.ui.components.AvatarPhotoHelper
import com.example.ui.components.PlayerEmblem
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.SageEmerald
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProfileScreen(
    me: PlayerProfile,
    prefs: UserPreferences?,
    matches: List<DamaMatch>,
    onUpdateProfile: (displayName: String, avatarIndex: Int, photoBase64: String?, clearPhoto: Boolean) -> Unit,
    onUploadPhoto: (photoBase64: String?, clearPhoto: Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenMatchReview: (String) -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentLang = LocalAppLanguage.current
    val isEn = currentLang.isEnglish

    var showEditDialog by remember { mutableStateOf(false) }
    var photoBusy by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val quickPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                photoBusy = true
                photoError = null
                val encoded = AvatarPhotoHelper.encodeUriToBase64(context, uri)
                photoBusy = false
                encoded.onSuccess { b64 ->
                    onUploadPhoto(b64, false)
                }.onFailure { err ->
                    photoError = err.localizedMessage ?: if (isEn) "Failed to load image" else "ဓာတ်ပုံ ဖတ်၍မရပါ"
                }
            }
        }
    }

    val finishedMatches = remember(matches) {
        matches.filter { it.status == "finished" }
    }
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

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
            // Profile Header with direct Photo Picker tap
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.BottomEnd,
                                modifier = Modifier
                                    .clickable(enabled = !photoBusy) {
                                        quickPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("profile_photo_picker_avatar")
                            ) {
                                PlayerEmblem(
                                    avatarIndex = me.avatarIndex.toInt(),
                                    photoBase64 = me.photoBase64,
                                    size = 68.dp
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = AntiqueGold,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (photoBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.Black
                                            )
                                        } else {
                                            Icon(
                                                Icons.Rounded.AddAPhoto,
                                                contentDescription = if (isEn) "Upload photo" else "ဓာတ်ပုံတင်ရန်",
                                                tint = Color.Black,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = me.displayName,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = if (isEn) "${me.rating} pts" else "ရမှတ် ${me.rating}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AntiqueGold
                                )
                            }
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = if (isEn) "Edit profile" else "ပရိုဖိုင် ပြင်ဆင်ရန်"
                                )
                            }
                        }

                        if (photoError != null) {
                            Text(
                                text = photoError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    quickPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !photoBusy,
                                modifier = Modifier.testTag("upload_photo_button")
                            ) {
                                Icon(
                                    Icons.Rounded.AddAPhoto,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .padding(end = 4.dp)
                                )
                                Text(if (isEn) "Upload Photo" else "ဓာတ်ပုံတင်မည်")
                            }
                            if (!me.photoBase64.isNullOrBlank()) {
                                TextButton(
                                    onClick = { onUploadPhoto(null, true) },
                                    enabled = !photoBusy
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(if (isEn) "Remove" else "ဖယ်ရှား")
                                }
                            }
                        }
                    }
                }
            }

            // Stats Row
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatTile(
                        label = if (isEn) "Wins" else "အွန်လိုင်းနိုင်ပွဲ",
                        value = "${me.wins}",
                        accent = SageEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = if (isEn) "Losses" else "ရှုံးပွဲ",
                        value = "${me.losses}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = if (isEn) "Draws" else "သရေပွဲ",
                        value = "${me.draws}",
                        accent = AntiqueGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Language Settings Card (Myanmar / English)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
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
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = AntiqueGold)
                            Text(
                                text = if (isEn) "App Language" else "ဘာသာစကား ဆက်တင်",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AppLanguage.entries.forEachIndexed { idx, lang ->
                                SegmentedButton(
                                    selected = currentLang == lang,
                                    onClick = { onLanguageChange(lang) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = AppLanguage.entries.size
                                    ),
                                    modifier = Modifier.testTag("language_option_${lang.code}")
                                ) {
                                    Text(lang.label, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            // CPU Record Card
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
                            Text(
                                text = if (isEn) "CPU Record" else "CPU မှတ်တမ်း",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isEn) {
                                    "Won ${prefs?.cpuWins ?: 0} of ${prefs?.cpuGamesPlayed ?: 0} CPU games"
                                } else {
                                    "CPU ပွဲစုစုပေါင်း ${prefs?.cpuGamesPlayed ?: 0} ပွဲတွင် ${prefs?.cpuWins ?: 0} ပွဲ အနိုင်ရရှိထားသည်"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Match History Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AntiqueGold)
                    Text(
                        text = if (isEn) "Match History" else "ကစားထားသော ပွဲမှတ်တမ်း",
                        style = MaterialTheme.typography.titleMedium
                    )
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
                            text = if (isEn) {
                                "No finished online matches yet. Challenge players from the Lobby!"
                            } else {
                                "ပြီးဆုံးထားသော အွန်လိုင်းပွဲစဉ် မရှိသေးပါ။ Lobby မှတဆင့် အွန်လိုင်းကစားသမားများကို စိန်ခေါ်ကစားပါ!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(finishedMatches.take(25), key = { it.id }) { match ->
                    val amIWhite = match.whitePlayerId == me.userId
                    val opponentName = if (amIWhite) match.blackPlayerName else match.whitePlayerName
                    val didWin = match.winnerId == me.userId
                    val isDraw = match.winnerId == "draw"
                    val reason = FinishReason.fromFirestore(match.finishReason).localizedLabel(isEn)
                    val timeLabel = match.updatedAt?.toDate()?.let { dateFormat.format(it) }.orEmpty()

                    Surface(
                        onClick = { onOpenMatchReview(match.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_match_${match.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEn) {
                                        "vs $opponentName • ${match.timeMinutes} min"
                                    } else {
                                        "$opponentName နှင့် • ${match.timeMinutes} မိနစ်"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = buildString {
                                        append("$reason • ")
                                        append(if (isEn) "${match.moveCount} moves" else "${match.moveCount} ကြိမ်")
                                        if (timeLabel.isNotBlank()) {
                                            append(" • $timeLabel")
                                        }
                                    },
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
                                        didWin -> if (isEn) "Win" else "အနိုင်"
                                        isDraw -> if (isEn) "Draw" else "သရေ"
                                        else -> if (isEn) "Loss" else "အရှုံး"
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
                    Text(if (isEn) "Sign Out" else "အကောင့်မှ ထွက်မည်")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = me.displayName,
            initialAvatar = me.avatarIndex.toInt(),
            initialPhotoBase64 = me.photoBase64,
            onDismiss = { showEditDialog = false },
            onSave = { newName, newAvatar, newPhoto, clearPhoto ->
                onUpdateProfile(newName, newAvatar, newPhoto, clearPhoto)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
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
    initialPhotoBase64: String?,
    onDismiss: () -> Unit,
    onSave: (String, Int, String?, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isEn = LocalAppLanguage.current.isEnglish

    var name by remember { mutableStateOf(initialName) }
    var avatar by remember { mutableIntStateOf(initialAvatar.coerceIn(0, 7)) }
    var pendingPhoto by remember { mutableStateOf(initialPhotoBase64) }
    var clearPhoto by remember { mutableStateOf(false) }
    var photoBusy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                photoBusy = true
                val encoded = AvatarPhotoHelper.encodeUriToBase64(context, uri)
                photoBusy = false
                encoded.onSuccess {
                    pendingPhoto = it
                    clearPhoto = false
                }
            }
        }
    }

    val valid = name.trim().length in 2..30

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEn) "Edit Profile" else "ပရိုဖိုင် ပြင်ဆင်ရန်") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlayerEmblem(
                        avatarIndex = avatar,
                        photoBase64 = if (clearPhoto) null else pendingPhoto,
                        size = 54.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                picker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !photoBusy
                        ) {
                            Text(if (isEn) "Choose Photo" else "ဓာတ်ပုံရွေးမည်")
                        }
                        if (!clearPhoto && !pendingPhoto.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    pendingPhoto = null
                                    clearPhoto = true
                                }
                            ) {
                                Text(if (isEn) "Use Emblem Instead" else "တံဆိပ်ပြန်သုံးမည်")
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 30) name = it },
                    label = { Text(if (isEn) "Display Name" else "ကစားသမားအမည်") },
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
                                .size(48.dp)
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
                onClick = { onSave(name.trim(), avatar, pendingPhoto, clearPhoto) },
                enabled = valid && !photoBusy
            ) {
                Text(if (isEn) "Save" else "သိမ်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isEn) "Cancel" else "မလုပ်တော့ပါ") }
        }
    )
}
