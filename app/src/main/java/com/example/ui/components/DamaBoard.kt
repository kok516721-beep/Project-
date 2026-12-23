package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Castle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dama.DamaEngine
import com.example.dama.DamaMove
import com.example.dama.DamaPiece
import com.example.dama.PieceColor
import com.example.dama.PieceType
import com.example.dama.Square
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BlackPieceMain
import com.example.ui.theme.BlackPieceRim
import com.example.ui.theme.BoardDarkSquare
import com.example.ui.theme.BoardFrameWood
import com.example.ui.theme.BoardHighlightGold
import com.example.ui.theme.BoardLightSquare
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.WhitePieceMain
import com.example.ui.theme.WhitePieceRim
import java.util.Locale

val AvatarIcons: List<ImageVector> = listOf(
    Icons.Rounded.WorkspacePremium,
    Icons.Rounded.Shield,
    Icons.Rounded.Castle,
    Icons.Rounded.EmojiEvents,
    Icons.Rounded.MilitaryTech,
    Icons.Rounded.Diamond,
    Icons.Rounded.Bolt,
    Icons.Rounded.AutoAwesome
)

@Composable
fun PlayerEmblem(
    avatarIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    photoBase64: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    val icon = AvatarIcons[avatarIndex.coerceIn(0, AvatarIcons.lastIndex)]
    val bitmap = remember(photoBase64) { AvatarPhotoHelper.decodeBase64ToBitmap(photoBase64) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.5.dp, AntiqueGold.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = if (isEnglish) "Player photo" else "ကစားသမားပုံ",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = if (isEnglish) "Player emblem" else "ကစားသမားတံဆိပ်",
                tint = iconTint,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

fun formatClockMillis(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalSec = (clamped + 999L) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
fun PlayerClockBanner(
    name: String,
    subtitle: String,
    pieceColor: PieceColor,
    remainingMs: Long,
    pieceCount: Int,
    isActiveTurn: Boolean,
    avatarIndex: Int = 0,
    photoBase64: String? = null,
    modifier: Modifier = Modifier
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    val isLowTime = remainingMs in 1L..30_000L
    val containerColor = if (isActiveTurn) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = if (isActiveTurn) {
        AntiqueGold
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        tonalElevation = if (isActiveTurn) 4.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .border(if (isActiveTurn) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                PlayerEmblem(
                    avatarIndex = avatarIndex,
                    size = 42.dp,
                    photoBase64 = photoBase64,
                    containerColor = if (pieceColor == PieceColor.WHITE) {
                        WhitePieceMain.copy(alpha = 0.2f)
                    } else {
                        BlackPieceRim.copy(alpha = 0.35f)
                    },
                    iconTint = if (pieceColor == PieceColor.WHITE) WhitePieceMain else AntiqueGold
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (pieceColor == PieceColor.WHITE) WhitePieceMain else BlackPieceMain)
                        .border(
                            1.5.dp,
                            if (pieceColor == PieceColor.WHITE) WhitePieceRim else BlackPieceRim,
                            CircleShape
                        )
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = if (isEnglish) "$subtitle • $pieceCount pieces" else "$subtitle • အကွက် $pieceCount ခု",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = when {
                    isLowTime && isActiveTurn -> MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
                    isActiveTurn -> AntiqueGold.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.surfaceContainer
                }
            ) {
                Text(
                    text = formatClockMillis(remainingMs),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        isLowTime && isActiveTurn -> MaterialTheme.colorScheme.error
                        isActiveTurn -> AntiqueGold
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Interactive Spanish Dama 8x8 board with step-by-step multi-capture guidance,
 * mandatory capture / majority rule highlights, and flying king crown rendering.
 */
@Composable
fun InteractiveDamaBoard(
    boardString: String,
    turn: PieceColor,
    perspectiveColor: PieceColor,
    interactive: Boolean,
    onMoveSelected: (DamaMove) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalMoves = remember(boardString, turn, interactive) {
        if (!interactive) emptyList()
        else DamaEngine.getLegalMoves(DamaEngine.parseBoard(boardString), turn)
    }

    // Track partial path for multi-capture turns: [startSq, step1, ...]
    var partialPath by remember(boardString, turn) { mutableStateOf<List<Square>>(emptyList()) }

    LaunchedEffect(boardString, turn) {
        partialPath = emptyList()
    }

    // Candidate moves matching the current partialPath prefix
    val matchingMoves = remember(legalMoves, partialPath) {
        if (partialPath.isEmpty()) legalMoves
        else legalMoves.filter { move ->
            move.path.size >= partialPath.size &&
                partialPath.indices.all { idx -> move.path[idx] == partialPath[idx] }
        }
    }

    val selectableStartSquares = remember(legalMoves) {
        legalMoves.map { it.from }.toSet()
    }

    val nextStepSquares = remember(matchingMoves, partialPath) {
        if (partialPath.isEmpty()) emptySet()
        else {
            val stepIdx = partialPath.size
            matchingMoves.mapNotNull { it.path.getOrNull(stepIdx) }.toSet()
        }
    }

    // Compute preview board if mid-capture
    val displayBoard = remember(boardString, partialPath, matchingMoves) {
        val base = DamaEngine.parseBoard(boardString)
        if (partialPath.size <= 1) {
            base
        } else {
            val preview = base.copyOf()
            val start = partialPath.first()
            val movingPiece = preview[DamaEngine.indexOf(start.row, start.col)]
            preview[DamaEngine.indexOf(start.row, start.col)] = null
            // Remove pieces already jumped along partialPath
            val sampleMove = matchingMoves.firstOrNull()
            if (sampleMove != null) {
                val stepsCompleted = partialPath.size - 1
                for (i in 0 until stepsCompleted.coerceAtMost(sampleMove.captured.size)) {
                    val cap = sampleMove.captured[i]
                    preview[DamaEngine.indexOf(cap.row, cap.col)] = null
                }
            }
            val currentPos = partialPath.last()
            preview[DamaEngine.indexOf(currentPos.row, currentPos.col)] = movingPiece
            preview
        }
    }

    val flipped = perspectiveColor == PieceColor.BLACK
    val isCaptureForced = legalMoves.isNotEmpty() && legalMoves.first().isCapture
    val isEnglish = LocalAppLanguage.current.isEnglish

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (interactive && partialPath.size > 1) {
            Surface(
                color = AntiqueGold.copy(alpha = 0.2f),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (isEnglish) "Continue multi-capture!" else "ဆက်လက်စားရန် လိုအပ်ပါသည်!",
                    style = MaterialTheme.typography.labelMedium,
                    color = AntiqueGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        } else if (interactive && isCaptureForced) {
            val maxCap = legalMoves.first().captured.size
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (isEnglish) {
                        if (maxCap > 1) "Mandatory capture (max $maxCap)" else "Mandatory capture available"
                    } else {
                        if (maxCap > 1) "မဖြစ်မနေ စားရမည် (အများဆုံး $maxCap ခု)" else "မဖြစ်မနေ စားရမည့်အကွက် ရှိပါသည်"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(BoardFrameWood)
                .border(2.dp, AntiqueGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .padding(8.dp)
                .testTag("dama_board")
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .pointerInput(boardString, turn, interactive, partialPath, legalMoves) {
                        if (!interactive) return@pointerInput
                        detectTapGestures { offset ->
                            val cellSize = size.width / 8f
                            val visualCol = (offset.x / cellSize).toInt().coerceIn(0, 7)
                            val visualRow = (offset.y / cellSize).toInt().coerceIn(0, 7)
                            val boardRow = if (flipped) 7 - visualRow else visualRow
                            // Mirror columns horizontally so the long dark diagonal runs top-left to bottom-right
                            val boardCol = if (flipped) visualCol else 7 - visualCol
                            val tapped = Square(boardRow, boardCol)

                            if (partialPath.isEmpty()) {
                                if (tapped in selectableStartSquares) {
                                    partialPath = listOf(tapped)
                                }
                            } else {
                                if (tapped in nextStepSquares) {
                                    val newPath = partialPath + tapped
                                    val completedMove = matchingMoves.firstOrNull { it.path == newPath }
                                    val hasLongerPrefix = matchingMoves.any {
                                        it.path.size > newPath.size &&
                                            newPath.indices.all { idx -> it.path[idx] == newPath[idx] }
                                    }
                                    if (completedMove != null && !hasLongerPrefix) {
                                        partialPath = emptyList()
                                        onMoveSelected(completedMove)
                                    } else {
                                        partialPath = newPath
                                    }
                                } else if (partialPath.size == 1 && tapped in selectableStartSquares && tapped != partialPath.first()) {
                                    // Switch selection cleanly before first jump
                                    partialPath = listOf(tapped)
                                } else if (partialPath.size == 1 && tapped == partialPath.first()) {
                                    partialPath = emptyList()
                                }
                            }
                        }
                    }
            ) {
                val cell = size.width / 8f
                val selectedSq = partialPath.lastOrNull()

                for (vr in 0 until 8) {
                    for (vc in 0 until 8) {
                        val br = if (flipped) 7 - vr else vr
                        val bc = if (flipped) vc else 7 - vc
                        val sq = Square(br, bc)
                        val isDark = (br + bc) % 2 == 1

                        val topLeft = Offset(vc * cell, vr * cell)
                        drawRect(
                            color = if (isDark) BoardDarkSquare else BoardLightSquare,
                            topLeft = topLeft,
                            size = Size(cell, cell)
                        )

                        if (sq == selectedSq) {
                            drawRect(
                                color = BoardHighlightGold.copy(alpha = 0.38f),
                                topLeft = topLeft,
                                size = Size(cell, cell)
                            )
                        } else if (interactive && partialPath.isEmpty() && sq in selectableStartSquares && isCaptureForced) {
                            drawRect(
                                color = BoardHighlightGold.copy(alpha = 0.16f),
                                topLeft = topLeft,
                                size = Size(cell, cell)
                            )
                        }

                        val piece = displayBoard[DamaEngine.indexOf(br, bc)]
                        if (piece != null) {
                            val center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f)
                            drawDamaPiece(
                                piece = piece,
                                center = center,
                                radius = cell * 0.38f,
                                isSelected = (sq == selectedSq),
                                hasForcedMove = interactive && partialPath.isEmpty() && sq in selectableStartSquares && isCaptureForced
                            )
                        }

                        if (sq in nextStepSquares) {
                            val center = Offset(topLeft.x + cell / 2f, topLeft.y + cell / 2f)
                            drawCircle(
                                color = BoardHighlightGold.copy(alpha = 0.9f),
                                radius = cell * 0.14f,
                                center = center
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f),
                                radius = cell * 0.22f,
                                center = center,
                                style = Stroke(width = cell * 0.04f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawDamaPiece(
    piece: DamaPiece,
    center: Offset,
    radius: Float,
    isSelected: Boolean,
    hasForcedMove: Boolean
) {
    val isWhite = piece.color == PieceColor.WHITE
    val mainColor = if (isWhite) WhitePieceMain else BlackPieceMain
    val rimColor = if (isWhite) WhitePieceRim else BlackPieceRim

    // Drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.42f),
        radius = radius * 1.03f,
        center = Offset(center.x, center.y + radius * 0.1f)
    )

    if (isSelected || hasForcedMove) {
        drawCircle(
            color = BoardHighlightGold,
            radius = radius * 1.12f,
            center = center,
            style = Stroke(width = radius * 0.12f)
        )
    }

    // Outer disk with gradient
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (isWhite) {
                listOf(Color.White, WhitePieceMain, WhitePieceRim)
            } else {
                listOf(Color(0xFF4B302A), BlackPieceMain, Color(0xFF150E0C))
            },
            center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
            radius = radius * 1.3f
        ),
        radius = radius,
        center = center
    )

    // Rim ring
    drawCircle(
        color = rimColor,
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.12f)
    )

    // Inner lathe groove
    drawCircle(
        color = if (isWhite) WhitePieceRim.copy(alpha = 0.55f) else BlackPieceRim.copy(alpha = 0.65f),
        radius = radius * 0.68f,
        center = center,
        style = Stroke(width = radius * 0.07f)
    )

    // Gold Crown for Dama (Flying King)
    if (piece.type == PieceType.DAMA) {
        val crownColor = AntiqueGold
        val w = radius * 0.86f
        val h = radius * 0.64f
        val baseY = center.y + h * 0.42f
        val topY = center.y - h * 0.45f
        val path = Path().apply {
            moveTo(center.x - w * 0.5f, baseY)
            lineTo(center.x - w * 0.56f, topY + h * 0.18f)
            lineTo(center.x - w * 0.22f, center.y + h * 0.02f)
            lineTo(center.x, topY)
            lineTo(center.x + w * 0.22f, center.y + h * 0.02f)
            lineTo(center.x + w * 0.56f, topY + h * 0.18f)
            lineTo(center.x + w * 0.5f, baseY)
            close()
        }
        drawPath(path = path, color = crownColor)
        drawLine(
            color = crownColor,
            start = Offset(center.x - w * 0.5f, baseY + radius * 0.12f),
            end = Offset(center.x + w * 0.5f, baseY + radius * 0.12f),
            strokeWidth = radius * 0.11f,
            cap = StrokeCap.Round
        )
    }
}
