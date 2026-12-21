package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.game.BOARD_SIZE
import com.example.game.BlockSkin
import com.example.game.FloatingText
import com.example.game.GameEngine
import com.example.game.GameMode
import com.example.game.GameSessionState
import com.example.game.GridPos
import com.example.game.LineSweep
import com.example.game.Particle
import com.example.game.PlayerProgress
import com.example.game.PowerUpType
import com.example.game.Shockwave
import com.example.ui.components.BlockyBannerRow
import com.example.ui.components.GlassCard
import com.example.ui.components.PieceTray
import com.example.ui.components.PuzzleBoardView
import com.example.ui.components.ShareScoreCardDialog
import com.example.ui.components.StarRatingRow
import com.example.ui.components.drawStyledBlockCell
import com.example.ui.theme.ColorblindBlockColors
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVibeTheme
import com.example.ui.theme.SolarGold
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameplayScreen(
    session: GameSessionState,
    progress: PlayerProgress,
    particles: List<Particle>,
    shockwaves: List<Shockwave>,
    lineSweeps: List<LineSweep>,
    floatingTexts: List<FloatingText>,
    shakeIntensity: Float,
    onSelectTrayPiece: (Int) -> Unit,
    onPlacePiece: (Int, Int, Int) -> Boolean,
    onCellTap: (Int, Int) -> Unit,
    onPowerUpClick: (PowerUpType) -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onToggleMute: () -> Unit,
    onExitHome: () -> Unit
) {
    BackHandler { onExitHome() }

    val theme = LocalVibeTheme.current
    val skin = BlockSkin.fromId(progress.selectedSkinId)
    val palette = if (progress.settings.colorblindMode) ColorblindBlockColors else theme.blockColors

    val needsShimmer = skin == BlockSkin.RAINBOW || skin == BlockSkin.LIQUID || skin == BlockSkin.HOLOGRAPHIC
    val shimmerPhase = if (needsShimmer && !progress.settings.reducedMotionMode) {
        val anim by rememberInfiniteTransition(label = "block_shimmer").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer"
        )
        anim
    } else 0f

    var boardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragFingerRoot by remember { mutableStateOf<Offset?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }

    // Offset lifted piece above the finger so thumb never hides target cells!
    val liftedPieceOffsetY = 170f
    val previewAnchor: GridPos? = remember(draggingIndex, dragFingerRoot, boardCoords, session.tray) {
        val idx = draggingIndex ?: return@remember null
        val rootPos = dragFingerRoot ?: return@remember null
        val coords = boardCoords ?: return@remember null
        val piece = session.tray.getOrNull(idx) ?: return@remember null
        val bounds = coords.boundsInRoot()
        val pad = bounds.width * 0.025f
        val inner = bounds.width - pad * 2f
        val cell = inner / BOARD_SIZE
        val targetCenterX = rootPos.x
        val targetCenterY = rootPos.y - liftedPieceOffsetY
        val cFloat = (targetCenterX - bounds.left - pad) / cell - piece.shape.cols / 2f
        val rFloat = (targetCenterY - bounds.top - pad) / cell - piece.shape.rows / 2f
        val r = kotlin.math.round(rFloat).toInt()
        val c = kotlin.math.round(cFloat).toInt()
        if (r in -1..BOARD_SIZE && c in -1..BOARD_SIZE) {
            GridPos(
                r.coerceIn(0, BOARD_SIZE - piece.shape.rows),
                c.coerceIn(0, BOARD_SIZE - piece.shape.cols)
            )
        } else null
    }

    val shakeOffset = remember(shakeIntensity) {
        if (shakeIntensity > 0.3f) {
            Offset(
                (Random.nextFloat() * 2f - 1f) * shakeIntensity,
                sin(shakeIntensity * 2f) * shakeIntensity * 0.5f
            )
        } else Offset.Zero
    }

    val canFitFlags = remember(session.board, session.tray) {
        session.tray.map { !it.used && GameEngine.canShapeFitAnywhere(session.board, it.shape) }
    }

    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Game HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExitHome, modifier = Modifier.testTag("game_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to menu", tint = theme.onSurface)
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (session.levelConfig != null && session.mode == GameMode.ADVENTURE) {
                            "LVL ${session.levelConfig.levelNumber} · ${session.levelConfig.tierName}"
                        } else session.mode.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = theme.primary
                    )
                    Text(
                        text = session.score.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        color = Color.White,
                        modifier = Modifier.testTag("game_score_text")
                    )
                }
                IconButton(onClick = onToggleMute) {
                    Icon(
                        if (progress.settings.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Toggle sound",
                        tint = theme.onSurface
                    )
                }
                IconButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                    Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = theme.onSurface)
                }
            }

            // Secondary Objective / Timer / Combo Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    session.mode == GameMode.TIME_ATTACK -> {
                        val urgent = session.timeRemainingSec <= 10
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        session.freezeRemainingSec > 0 -> Color(0xFF38BDF8).copy(alpha = 0.25f)
                                        urgent -> Color(0xFFFF4D6D).copy(alpha = 0.28f)
                                        else -> theme.surface
                                    }
                                )
                                .border(1.dp, if (urgent) Color(0xFFFF4D6D) else theme.boardBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (session.freezeRemainingSec > 0) Icons.Rounded.AcUnit else Icons.Rounded.Timer,
                                contentDescription = "Timer",
                                tint = if (session.freezeRemainingSec > 0) Color(0xFF38BDF8) else if (urgent) Color(0xFFFF4D6D) else theme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "${session.timeRemainingSec}s" + if (session.freezeRemainingSec > 0) " ❄" else "",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }
                    }
                    session.objective != null -> {
                        val obj = session.objective
                        val movesLeft = ((session.levelConfig?.moveLimit ?: 0) - session.movesUsed).coerceAtLeast(0)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.surface)
                                .border(1.dp, SolarGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${obj.type?.symbol ?: "★"} ${obj.collectedCount}/${obj.targetCount}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = SolarGold,
                                fontSize = 13.sp
                            )
                            if ((session.levelConfig?.moveLimit ?: 0) > 0) {
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "$movesLeft moves",
                                    color = if (movesLeft <= 4) Color(0xFFFF6D3F) else theme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    session.mode == GameMode.BATTLE -> {
                        Column(
                            modifier = Modifier
                                .width(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.surface)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("vs ${session.rivalName}: ${session.rivalTargetScore}", fontSize = 11.sp, color = theme.onSurfaceMuted)
                            LinearProgressIndicator(
                                progress = { (session.score.toFloat() / session.rivalTargetScore.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                color = theme.accent,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.surface)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BEST ", fontSize = 11.sp, color = theme.onSurfaceMuted, fontWeight = FontWeight.Bold)
                            Text(
                                session.bestScore.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SolarGold
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                // Combo badge
                AnimatedVisibility(
                    visible = session.combo >= 1,
                    enter = fadeIn() + scaleIn()
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFF6D3F).copy(alpha = 0.25f))
                            .border(1.dp, Color(0xFFFFC93C), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Combo", tint = SolarGold, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${session.combo}x",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = SolarGold
                        )
                    }
                }
            }

            // Blocky Mascot Reaction Strip
            BlockyBannerRow(
                mood = session.mascotMood,
                message = session.mascotMessage,
                reducedMotion = progress.settings.reducedMotionMode,
                modifier = Modifier.fillMaxWidth()
            )

            // Main 10x10 Glossy Block Puzzle Board
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                PuzzleBoardView(
                    board = session.board,
                    skin = skin,
                    colorblindMode = progress.settings.colorblindMode,
                    shimmerPhase = shimmerPhase,
                    previewShape = draggingIndex?.let { session.tray.getOrNull(it)?.shape },
                    previewAnchor = previewAnchor,
                    activePowerUp = session.activePowerUp,
                    particles = particles,
                    shockwaves = shockwaves,
                    lineSweeps = lineSweeps,
                    floatingTexts = floatingTexts,
                    boardShakeOffset = shakeOffset,
                    onBoardPositioned = { boardCoords = it },
                    onCellTap = onCellTap,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 3-Piece Tray (Drag OR Tap-to-Select)
            PieceTray(
                tray = session.tray,
                selectedIndex = session.selectedPieceIndex,
                skin = skin,
                colorblindMode = progress.settings.colorblindMode,
                shimmerPhase = shimmerPhase,
                canFitFlags = canFitFlags,
                onSelect = onSelectTrayPiece,
                onDragStart = { idx, rootOffset ->
                    draggingIndex = idx
                    dragFingerRoot = rootOffset
                },
                onDragMove = { rootOffset ->
                    dragFingerRoot = rootOffset
                },
                onDragEnd = {
                    val idx = draggingIndex
                    val anchor = previewAnchor
                    if (idx != null && anchor != null) {
                        onPlacePiece(idx, anchor.r, anchor.c)
                    }
                    draggingIndex = null
                    dragFingerRoot = null
                },
                onDragCancel = {
                    draggingIndex = null
                    dragFingerRoot = null
                }
            )

            // Power-Ups Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val powerList = listOf(
                    PowerUpType.HAMMER to Icons.Rounded.Build,
                    PowerUpType.BOMB to Icons.Rounded.Bolt,
                    PowerUpType.RAINBOW to Icons.Rounded.AutoAwesome,
                    PowerUpType.LASER to Icons.Rounded.LocalFireDepartment,
                    PowerUpType.SHUFFLE to Icons.Rounded.Shuffle,
                    PowerUpType.UNDO to Icons.AutoMirrored.Rounded.Undo,
                    PowerUpType.FREEZE to Icons.Rounded.AcUnit
                )
                powerList.forEach { (type, icon) ->
                    val count = session.powerUpCounts[type] ?: 0
                    val active = session.activePowerUp == type
                    PowerUpChip(
                        label = type.label,
                        count = count,
                        icon = icon,
                        active = active,
                        onClick = { onPowerUpClick(type) }
                    )
                }
            }
        }

        // Lifted floating drag piece overlay
        val dragIdx = draggingIndex
        val dragPos = dragFingerRoot
        val coords = boardCoords
        if (dragIdx != null && dragPos != null && coords != null) {
            val piece = session.tray.getOrNull(dragIdx)
            if (piece != null && !piece.used) {
                val cellPx = (coords.boundsInRoot().width * 0.95f) / BOARD_SIZE
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val originX = dragPos.x - (piece.shape.cols * cellPx) / 2f
                    val originY = dragPos.y - liftedPieceOffsetY - (piece.shape.rows * cellPx) / 2f
                    for (cell in piece.shape.cells) {
                        drawStyledBlockCell(
                            topLeft = Offset(originX + cell.c * cellPx, originY + cell.r * cellPx),
                            cellSize = cellPx,
                            colorIndex = piece.shape.colorIndex,
                            skin = skin,
                            palette = palette,
                            colorblindMode = progress.settings.colorblindMode,
                            shimmerPhase = shimmerPhase
                        )
                    }
                }
            }
        }
    }

    // Pause Dialog
    if (session.isPaused) {
        Dialog(onDismissRequest = onPause) {
            GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Paused", style = MaterialTheme.typography.displayMedium, color = Color.White)
                    Button(
                        onClick = onPause,
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary, contentColor = Color(0xFF061024)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Resume", fontWeight = FontWeight.Bold) }
                    OutlinedButton(
                        onClick = { onPause(); onRestart() },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restart")
                    }
                    OutlinedButton(
                        onClick = onExitHome,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Main Menu") }
                }
            }
        }
    }

    // Victory / Game Over Dialog
    if (session.isVictory || session.isGameOver) {
        Dialog(onDismissRequest = {}) {
            GlassCard(
                cornerRadius = 28.dp,
                borderColor = if (session.isVictory) EmeraldMint else theme.primary.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (session.isVictory) "VICTORY!" else if (session.isNewHighScore) "NEW BEST!" else "GAME OVER",
                        style = MaterialTheme.typography.displayMedium,
                        color = if (session.isVictory) EmeraldMint else if (session.isNewHighScore) SolarGold else Color.White
                    )
                    if (session.isVictory) {
                        Spacer(Modifier.height(6.dp))
                        StarRatingRow(stars = session.starsEarned, starSize = 36.dp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = session.score.toString(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 44.sp,
                        color = SolarGold
                    )
                    Text(
                        text = "Best Combo ${session.bestCombo}x · Lines ${session.linesCleared}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.onSurfaceMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(theme.surfaceElevated)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("+${session.rewardCoins} Coins", color = SolarGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        if (session.rewardGems > 0) Text("+${session.rewardGems} Gems", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("+${session.rewardXp} XP", color = EmeraldMint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(18.dp))
                    if (session.isVictory && (session.mode == GameMode.ADVENTURE || session.mode == GameMode.BRAIN)) {
                        Button(
                            onClick = onNextLevel,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = Color(0xFF061024)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Next Level", fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.height(8.dp))
                    }
                    Button(
                        onClick = onRestart,
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary, contentColor = Color(0xFF061024)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Play Again", fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showShareDialog = true },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Share")
                        }
                        OutlinedButton(
                            onClick = onExitHome,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Menu") }
                    }
                }
            }
        }
    }

    if (showShareDialog) {
        ShareScoreCardDialog(
            username = progress.username,
            playerLevel = progress.playerLevel,
            modeTitle = session.mode.title,
            score = session.score,
            bestCombo = session.bestCombo,
            avatar = progress.avatar,
            onDismiss = { showShareDialog = false }
        )
    }
}

@Composable
private fun PowerUpChip(
    label: String,
    count: Int,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalVibeTheme.current
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) theme.accent.copy(alpha = 0.28f) else theme.surface)
            .border(
                width = if (active) 2.dp else 1.dp,
                color = if (active) theme.accent else theme.boardBorder.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (count > 0) (if (active) theme.accent else theme.primary) else theme.onSurfaceMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(5.dp))
        Column {
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = theme.onSurface)
            Text("x$count", fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily, color = if (count > 0) SolarGold else Color(0xFFFF6D6D))
        }
    }
}
