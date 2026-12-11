package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.components.AvatarIcons
import com.example.ui.components.PlayerEmblem
import com.example.ui.theme.AntiqueGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileRegistrationScreen(
    suggestedName: String,
    isBusy: Boolean,
    errorMessage: String?,
    onCompleteRegistration: (displayName: String, avatarIndex: Int) -> Unit,
    onSignOutClick: () -> Unit
) {
    var displayName by remember(suggestedName) {
        mutableStateOf(suggestedName.trim().take(24).ifBlank { "DamaPlayer" })
    }
    var selectedAvatar by remember { mutableIntStateOf(0) }
    val isNameValid = displayName.trim().length in 2..30

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ကစားသမား မှတ်ပုံတင်ခြင်း",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "အွန်လိုင်းစိန်ခေါ်မှုများနှင့် ပွဲစဉ်များတွင် အခြားကစားသမားများ မြင်တွေ့မည့် အမည်နှင့် တံဆိပ်ကို ရွေးချယ်ပါ။",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PlayerEmblem(
                avatarIndex = selectedAvatar,
                size = 84.dp
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 30) displayName = it },
                        label = { Text("ကစားသမားအမည်") },
                        singleLine = true,
                        supportingText = { Text("စာလုံး ၂ လုံးမှ ၃၀ လုံးအတွင်း") },
                        isError = !isNameValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("register_nickname_input")
                    )

                    Text(
                        text = "ကလပ်တံဆိပ် ရွေးချယ်ပါ",
                        style = MaterialTheme.typography.titleSmall
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AvatarIcons.forEachIndexed { idx, icon ->
                            val selected = idx == selectedAvatar
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) AntiqueGold else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedAvatar = idx }
                                    .testTag("avatar_option_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "တံဆိပ် $idx",
                                    tint = if (selected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Button(
                        onClick = { onCompleteRegistration(displayName.trim(), selectedAvatar) },
                        enabled = isNameValid && !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("complete_registration_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Spanish Dama ကလပ်သို့ ဝင်ရောက်မည်")
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOutClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("registration_sign_out_button")
            ) {
                Text("အခြား Google အကောင့်ဖြင့် ဝင်မည်")
            }
        }
    }
}
