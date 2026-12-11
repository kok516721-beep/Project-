package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BlackPieceMain
import com.example.ui.theme.BlackPieceRim
import com.example.ui.theme.BoardDarkSquare
import com.example.ui.theme.BoardLightSquare
import com.example.ui.theme.WhitePieceMain
import com.example.ui.theme.WhitePieceRim

@Composable
fun RulesScreen() {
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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Spanish Dama စည်းမျဉ်းများ",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "အွန်လိုင်းနှင့် CPU ပွဲစဉ်အားလုံးတွင် အသုံးပြုသည့် တရားဝင် Damas Españolas စည်းမျဉ်းများ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.GridOn,
                    title = "၁။ ဘုတ်ပြားနှင့် စတင်နေရာချထားပုံ",
                    body = "၈×၈ ဘုတ်ပြားပေါ်ရှိ အညိုရင့်ကွက် ၃၂ ကွက်ပေါ်တွင် ကစားရပါသည်။ တစ်ဖက်လျှင် ရိုးရိုးအကွက် ၁၂ ခုစီဖြင့် စတင်ပြီး အဖြူက အောက်ဘက်မှ ပထမဆုံး စတင်ရွှေ့ရပါသည်။"
                )
            }

            item {
                RuleCard(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    title = "၂။ ရိုးရိုးအကွက် (Peones) — ရှေ့သို့သာ",
                    body = "ရိုးရိုးအကွက်များသည် ရှေ့ဘက် ထောင့်ဖြတ်အတိုင်း ၁ ကွက်သာ ရွှေ့နိုင်ပါသည်။ စပိန် Dama စည်းမျဉ်းအရ ရိုးရိုးအကွက်သည် ရှေ့ဘက် ထောင့်ဖြတ်အတိုင်းသာ ကျော်စားနိုင်ပြီး နောက်ပြန် မစားနိုင်ပါ။",
                    diagram = { MiniForwardMoveDiagram() }
                )
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.WorkspacePremium,
                    title = "၃။ La Dama (ဘုရင် / Flying King)",
                    body = "ရိုးရိုးအကွက်တစ်ခုသည် ပြိုင်ဘက်၏ နောက်ဆုံးတန်းသို့ ရောက်ရှိပါက Dama (ဘုရင်) ဖြစ်သွားပြီး ထိုအလှည့် ပြီးဆုံးပါသည်။ Dama ဘုရင်သည် ထောင့်ဖြတ် ၄ ဘက်လုံးသို့ အကန့်အသတ်မရှိ ကြိုက်သလောက် အကွာအဝေး ရွှေ့နိုင်ပြီး ရန်သူအကွက်ကို အဝေးမှ ကျော်စားကာ နောက်ကွယ်ရှိ လွတ်နေသော မည်သည့်အကွက်တွင်မဆို ရပ်တန့်နိုင်ပါသည်။",
                    diagram = { MiniFlyingKingDiagram() }
                )
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.Gavel,
                    title = "၄။ မဖြစ်မနေ စားရမည့် စည်းမျဉ်းနှင့် အများဆုံးစားခြင်း",
                    body = "စားနိုင်သည့်အကွက် ရှိပါက မဖြစ်မနေ စားရပါမည်။ Spanish Dama ၏ Ley de la Cantidad စည်းမျဉ်းအရ စားနိုင်သည့်လမ်းကြောင်း တစ်ခုထက်ပိုရှိပါက ရန်သူအကွက် အများဆုံး စားနိုင်မည့် လမ်းကြောင်းကို မဖြစ်မနေ ရွေးချယ်စားရပါမည်။"
                )
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.Timer,
                    title = "၅။ အချိန်သတ်မှတ်ချက်နှင့် အနိုင်ရပုံ",
                    body = "ပွဲမစတင်မီ တစ်ဖက်လျှင် ၁၊ ၃၊ ၅၊ ၁၀ သို့မဟုတ် ၁၅ မိနစ် ရွေးချယ်နိုင်ပါသည်။ ပြိုင်ဘက်အကွက်အားလုံးကို စားနိုင်ခြင်း၊ ပြိုင်ဘက်တွင် ရွှေ့စရာအကွက် မကျန်တော့ခြင်း၊ ပြိုင်ဘက် အရှုံးပေးခြင်း သို့မဟုတ် အချိန်ကုန်ဆုံးခြင်းဖြင့် အနိုင်ရရှိပါမည်။"
                )
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "၆။ CPU အဆင့် ၁ မှ ၁၀",
                    body = "အွန်လိုင်းကစားသမား မရှိသေးချိန်တွင် စတင်လေ့လာသူ (Level 1) မှ ဂရင်းမာစတာ (Level 10) အထိ ခက်ခဲမှုအဆင့် ၁၀ မျိုးရှိသော CPU AI နှင့် အချိန်မရွေး ကစားနိုင်ပါသည်။"
                )
            }
        }
    }
}

@Composable
private fun RuleCard(
    icon: ImageVector,
    title: String,
    body: String,
    diagram: (@Composable () -> Unit)? = null
) {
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
                Icon(icon, contentDescription = null, tint = AntiqueGold)
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (diagram != null) {
                diagram()
            }
        }
    }
}

@Composable
private fun MiniForwardMoveDiagram() {
    Canvas(
        modifier = Modifier
            .size(132.dp)
            .clip(RoundedCornerShape(10.dp))
    ) {
        val cell = size.width / 3f
        for (r in 0..2) {
            for (c in 0..2) {
                val dark = (r + c) % 2 == 1
                drawRect(
                    color = if (dark) BoardDarkSquare else BoardLightSquare,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
        val start = Offset(1.5f * cell, 2.5f * cell)
        drawCircle(color = WhitePieceRim, radius = cell * 0.34f, center = start)
        drawCircle(color = WhitePieceMain, radius = cell * 0.28f, center = start)

        val leftTarget = Offset(0.5f * cell, 1.5f * cell)
        val rightTarget = Offset(2.5f * cell, 1.5f * cell)
        drawLine(AntiqueGold, start, leftTarget, strokeWidth = 5f, cap = StrokeCap.Round)
        drawLine(AntiqueGold, start, rightTarget, strokeWidth = 5f, cap = StrokeCap.Round)
        drawCircle(AntiqueGold, radius = cell * 0.14f, center = leftTarget)
        drawCircle(AntiqueGold, radius = cell * 0.14f, center = rightTarget)
    }
}

@Composable
private fun MiniFlyingKingDiagram() {
    Canvas(
        modifier = Modifier
            .size(160.dp)
            .clip(RoundedCornerShape(10.dp))
    ) {
        val cell = size.width / 4f
        for (r in 0..3) {
            for (c in 0..3) {
                val dark = (r + c) % 2 == 1
                drawRect(
                    color = if (dark) BoardDarkSquare else BoardLightSquare,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
        val kingCenter = Offset(0.5f * cell, 3.5f * cell)
        val enemyCenter = Offset(2.5f * cell, 1.5f * cell)
        val landCenter = Offset(3.5f * cell, 0.5f * cell)

        drawLine(AntiqueGold, kingCenter, landCenter, strokeWidth = 5f, cap = StrokeCap.Round)
        drawCircle(color = WhitePieceRim, radius = cell * 0.36f, center = kingCenter)
        drawCircle(color = WhitePieceMain, radius = cell * 0.30f, center = kingCenter)
        drawCircle(color = AntiqueGold, radius = cell * 0.13f, center = kingCenter)

        drawCircle(color = BlackPieceRim, radius = cell * 0.34f, center = enemyCenter)
        drawCircle(color = BlackPieceMain, radius = cell * 0.28f, center = enemyCenter)

        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = cell * 0.18f, center = landCenter)
        drawCircle(color = AntiqueGold, radius = cell * 0.11f, center = landCenter)
    }
}
