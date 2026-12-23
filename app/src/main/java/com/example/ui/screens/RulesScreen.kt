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
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BlackPieceMain
import com.example.ui.theme.BlackPieceRim
import com.example.ui.theme.BoardDarkSquare
import com.example.ui.theme.BoardLightSquare
import com.example.ui.theme.WhitePieceMain
import com.example.ui.theme.WhitePieceRim

@Composable
fun RulesScreen() {
    val isEn = LocalAppLanguage.current.isEnglish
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
                        text = if (isEn) "Spanish Dama Rules" else "Spanish Dama စည်းမျဉ်းများ",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = if (isEn) {
                            "Official Damas Españolas rules used across online and CPU matches."
                        } else {
                            "အွန်လိုင်းနှင့် CPU ပွဲစဉ်အားလုံးတွင် အသုံးပြုသည့် တရားဝင် Damas Españolas စည်းမျဉ်းများ"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.GridOn,
                    title = if (isEn) "1. Board & Setup" else "၁။ ဘုတ်ပြားနှင့် စတင်နေရာချထားပုံ",
                    body = if (isEn) {
                        "Played on the 32 dark squares of an 8×8 board with the long dark diagonal running from top-left to bottom-right. Each player starts with 12 men, and White moves first."
                    } else {
                        "၈×၈ ဘုတ်ပြားပေါ်ရှိ အညိုရင့်ကွက် ၃၂ ကွက်ပေါ်တွင် ကစားရပါသည်။ အညိုရင့် ထောင့်ဖြတ်ရှည်လိုင်းသည် ဘယ်ဘက်အပေါ်မှ ညာဘက်အောက်သို့ ရှိပြီး တစ်ဖက်လျှင် ၁၂ ခုစီဖြင့် အဖြူက ပထမဆုံး စတင်ရွှေ့ရပါသည်။"
                    }
                )
            }

            item {
                RuleCard(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    title = if (isEn) "2. Regular Men (Peones) — Forward Only" else "၂။ ရိုးရိုးအကွက် (Peones) — ရှေ့သို့သာ",
                    body = if (isEn) {
                        "Men move one square diagonally forward and capture diagonally forward only (no backward captures)."
                    } else {
                        "ရိုးရိုးအကွက်များသည် ရှေ့ဘက် ထောင့်ဖြတ်အတိုင်း ၁ ကွက်သာ ရွှေ့နိုင်ပါသည်။ စပိန် Dama စည်းမျဉ်းအရ ရိုးရိုးအကွက်သည် ရှေ့ဘက် ထောင့်ဖြတ်အတိုင်းသာ ကျော်စားနိုင်ပြီး နောက်ပြန် မစားနိုင်ပါ။"
                    },
                    diagram = { MiniForwardMoveDiagram() }
                )
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.WorkspacePremium,
                    title = if (isEn) "3. La Dama (Flying King)" else "၃။ La Dama (ဘုရင် / Flying King)",
                    body = if (isEn) {
                        "Reaching the far rank promotes a man to a Dama (King) and ends the turn. A Dama glides any distance diagonally in all four directions and can jump enemies from afar, landing on any empty square beyond."
                    } else {
                        "ရိုးရိုးအကွက်တစ်ခုသည် ပြိုင်ဘက်၏ နောက်ဆုံးတန်းသို့ ရောက်ရှိပါက Dama (ဘုရင်) ဖြစ်သွားပြီး ထိုအလှည့် ပြီးဆုံးပါသည်။ Dama ဘုရင်သည် ထောင့်ဖြတ် ၄ ဘက်လုံးသို့ အကန့်အသတ်မရှိ ရွှေ့နိုင်ပြီး ရန်သူအကွက်ကို အဝေးမှ ကျော်စားကာ နောက်ကွယ်ရှိ လွတ်နေသော မည်သည့်အကွက်တွင်မဆို ရပ်တန့်နိုင်ပါသည်။"
                    },
                    diagram = { MiniFlyingKingDiagram() }
                )
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.Gavel,
                    title = if (isEn) "4. Mandatory & Majority Capture" else "၄။ မဖြစ်မနေ စားရမည့် စည်းမျဉ်းနှင့် အများဆုံးစားခြင်း",
                    body = if (isEn) {
                        "If a capture is available, you must take it. By the Spanish Majority rule (Ley de la Cantidad), you must choose a sequence that captures the maximum number of enemy pieces."
                    } else {
                        "စားနိုင်သည့်အကွက် ရှိပါက မဖြစ်မနေ စားရပါမည်။ Spanish Dama ၏ Ley de la Cantidad စည်းမျဉ်းအရ စားနိုင်သည့်လမ်းကြောင်း တစ်ခုထက်ပိုရှိပါက ရန်သူအကွက် အများဆုံး စားနိုင်မည့် လမ်းကြောင်းကို မဖြစ်မနေ ရွေးချယ်စားရပါမည်။"
                    }
                )
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.Timer,
                    title = if (isEn) "5. Time Controls, Draws & Winning" else "၅။ အချိန်သတ်မှတ်ချက်၊ သရေနှင့် အနိုင်ရပုံ",
                    body = if (isEn) {
                        "Choose 1, 3, 5, 10, or 15 minutes per side. Win by capturing all opponent pieces, blocking all legal moves, timeout, or opponent resignation/leaving an active match. Players may also offer a mutual draw during online games."
                    } else {
                        "တစ်ဖက်လျှင် ၁၊ ၃၊ ၅၊ ၁၀ သို့မဟုတ် ၁၅ မိနစ် ရွေးချယ်နိုင်ပါသည်။ ပြိုင်ဘက်အကွက်အားလုံး စားနိုင်ခြင်း၊ ရွှေ့စရာမကျန်တော့ခြင်း၊ အချိန်ကုန်ခြင်း သို့မဟုတ် အရှုံးပေး/ပွဲမှထွက်ခြင်းဖြင့် အနိုင်ရရှိပါသည်။ အွန်လိုင်းပွဲစဉ်တွင် သရေကမ်းလှမ်းနိုင်ပါသည်။"
                    }
                )
            }

            item {
                RuleCard(
                    icon = Icons.Rounded.EmojiEvents,
                    title = if (isEn) "6. CPU Levels 1–10 & Live Spectating" else "၆။ CPU အဆင့် ၁–၁၀ နှင့် တိုက်ရိုက်ပွဲကြည့်ခြင်း",
                    body = if (isEn) {
                        "Practice anytime against CPU Level 1 (Beginner) to Level 10 (Grandmaster), join open challenges, or watch live matches with in-match chat."
                    } else {
                        "CPU အဆင့် ၁ မှ ၁၀ အထိ အချိန်မရွေး လေ့ကျင့်နိုင်သလို အဖွင့်စိန်ခေါ်မှုများတွင် ဝင်ကစားနိုင်ပြီး တိုက်ရိုက်ပွဲစဉ်များကို ကြည့်ရှုကာ စာပို့နိုင်ပါသည်။"
                    }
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
                val dark = (r + c) % 2 == 0
                drawRect(
                    color = if (dark) BoardDarkSquare else BoardLightSquare,
                    topLeft = Offset(c * cell, r * cell),
                    size = Size(cell, cell)
                )
            }
        }
        // Long dark diagonal running top-left to bottom-right
        val kingCenter = Offset(3.5f * cell, 3.5f * cell)
        val enemyCenter = Offset(1.5f * cell, 1.5f * cell)
        val landCenter = Offset(0.5f * cell, 0.5f * cell)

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
