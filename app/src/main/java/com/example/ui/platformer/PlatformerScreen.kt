package com.example.ui.platformer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SfxType
import com.example.audio.SoundEngine
import com.example.game.PlatEvent
import com.example.game.PlatInput
import com.example.game.PlatPhase
import com.example.game.PlatformerEngine
import com.example.game.PlatformerState
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVibeTheme
import com.example.ui.theme.SolarGold
import kotlin.random.Random

/**
 * Full 60fps delta-time platformer runner ("Sky Run") featuring crisp pixel-art
 * HD sprites, clear red spike hitboxes, smooth look-ahead camera framing,
 * multi-touch controls, and clean Start / Pause / Game-Over / Stage-Clear UI.
 */
@Composable
fun PlatformerScreen(
    bestScore: Int,
    sound: SoundEngine,
    onStageReward: (stage: Int, score: Int, coins: Int, cleared: Boolean) -> Unit,
    onExitHome: () -> Unit
) {
    BackHandler { onExitHome() }
    val theme = LocalVibeTheme.current

    var state by remember { mutableStateOf(PlatformerEngine.createStage(1, bestScore = bestScore)) }
    val liveRef = remember { arrayOf(state) }
    val prevRef = remember { arrayOf(state) }
    var interpAlpha by remember { mutableLongStateOf(0L) } // packed Float bits for zero-box draw read
    var frameTick by remember { mutableLongStateOf(0L) }

    var leftHeld by remember { mutableStateOf(false) }
    var rightHeld by remember { mutableStateOf(false) }
    var jumpHeld by remember { mutableStateOf(false) }
    var jumpQueued by remember { mutableStateOf(false) }
    var rewardSent by remember { mutableStateOf(false) }

    fun syncState(next: PlatformerState, forceHud: Boolean = false) {
        liveRef[0] = next
        val cur = state
        if (forceHud ||
            cur.phase != next.phase ||
            cur.hearts != next.hearts ||
            cur.coinsCollected != next.coinsCollected ||
            cur.stageIndex != next.stageIndex ||
            cur.showHitboxes != next.showHitboxes ||
            (cur.score / 20) != (next.score / 20) ||
            cur.bestScore != next.bestScore
        ) {
            state = next
        }
    }

    // 60/120fps fixed-timestep simulation loop with draw-only frameTick & interpolation
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        var accumulator = 0f
        val fixedDt = 1f / 60f
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val frameDt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                accumulator += frameDt

                var stepped = false
                while (accumulator >= fixedDt) {
                    stepped = true
                    prevRef[0] = liveRef[0]
                    val input = PlatInput(
                        left = leftHeld,
                        right = rightHeld,
                        jumpHeld = jumpHeld,
                        jumpJustPressed = jumpQueued
                    )
                    jumpQueued = false
                    val result = PlatformerEngine.step(liveRef[0], input, fixedDt)
                    val next = result.state
                    syncState(next)
                    if (result.events.isNotEmpty()) {
                        result.events.forEach { evt ->
                            when (evt) {
                                PlatEvent.JUMP -> sound.play(SfxType.PICKUP)
                                PlatEvent.DOUBLE_JUMP -> sound.play(SfxType.COMBO_UP)
                                PlatEvent.BOUNCE -> sound.play(SfxType.POWER_UP)
                                PlatEvent.COIN -> sound.play(SfxType.STAR_COLLECT)
                                PlatEvent.CHECKPOINT -> sound.play(SfxType.GEM_COLLECT)
                                PlatEvent.HURT -> sound.play(SfxType.INVALID)
                                PlatEvent.STAGE_CLEAR -> sound.play(SfxType.LEVEL_COMPLETE)
                            }
                        }
                    }
                    if (!rewardSent && (next.phase == PlatPhase.GAME_OVER || next.phase == PlatPhase.STAGE_CLEAR)) {
                        rewardSent = true
                        onStageReward(next.stageIndex, next.score, next.coinsCollected, next.phase == PlatPhase.STAGE_CLEAR)
                    }
                    accumulator -= fixedDt
                }
                val alpha = (accumulator / fixedDt).coerceIn(0f, 1f)
                interpAlpha = java.lang.Float.floatToRawIntBits(alpha).toLong()
                if (stepped || liveRef[0].phase == PlatPhase.PLAYING) {
                    frameTick = nanos
                }
            }
        }
    }

    fun startStage(stageIdx: Int) {
        sound.play(SfxType.CLICK)
        rewardSent = false
        leftHeld = false; rightHeld = false; jumpHeld = false; jumpQueued = false
        val created = PlatformerEngine.createStage(
            stageIdx,
            bestScore = maxOf(bestScore, liveRef[0].bestScore),
            showHitboxes = liveRef[0].showHitboxes
        ).copy(phase = PlatPhase.PLAYING)
        prevRef[0] = created
        syncState(created, forceHud = true)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // ── Live 60/120fps Canvas World with Look-Ahead Camera Framing & Sub-frame Interpolation ──
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick inside draw scope ONLY to eliminate full-screen recompositions
            @Suppress("UNUSED_EXPRESSION")
            frameTick
            val alpha = java.lang.Float.intBitsToFloat(interpAlpha.toInt())
            val prev = prevRef[0]
            val cur = liveRef[0]

            val camX = prev.camX + (cur.camX - prev.camX) * alpha
            val camY = prev.camY + (cur.camY - prev.camY) * alpha
            val renderPlayer = cur.player.copy(
                x = if (kotlin.math.abs(cur.player.x - prev.player.x) < 3f) prev.player.x + (cur.player.x - prev.player.x) * alpha else cur.player.x,
                y = if (kotlin.math.abs(cur.player.y - prev.player.y) < 3f) prev.player.y + (cur.player.y - prev.player.y) * alpha else cur.player.y
            )
            val renderTime = prev.worldTime + (cur.worldTime - prev.worldTime) * alpha

            val w = size.width
            val h = size.height
            val tilePx = (w / 11.2f).coerceIn(48f, 118f)
            val shakeX = if (cur.camShake > 0.02f) (Random.nextFloat() - 0.5f) * cur.camShake * tilePx else 0f
            val shakeY = if (cur.camShake > 0.02f) (Random.nextFloat() - 0.5f) * cur.camShake * tilePx else 0f

            val originX = w * 0.40f - camX * tilePx + shakeX
            val originY = h * 0.50f - camY * tilePx + shakeY

            drawParallaxBackdrop(
                camX = camX,
                worldTime = renderTime,
                skyTop = theme.bgTop,
                skyBottom = theme.bgBottom,
                accent = theme.primary
            )

            // Platforms
            cur.platforms.forEach { plat ->
                drawPixelPlatform(plat, renderTime, tilePx, originX, originY)
            }

            // Checkpoints & Goal Portal
            cur.checkpoints.forEach { cp ->
                drawCheckpointFlag(cp, renderTime, tilePx, originX, originY)
            }
            drawGoalPortal(cur.goalX, cur.goalY, renderTime, tilePx, originX, originY)

            // Clear Red Spikes + Hitboxes
            cur.spikes.forEach { sp ->
                drawRedSpikeStrip(sp, tilePx, originX, originY, cur.showHitboxes, renderTime)
            }

            // Coins
            cur.coins.forEach { c ->
                drawPixelCoin(c, renderTime, tilePx, originX, originY)
            }

            // Interpolated HD Blocky Hero Sprite
            drawHeroSprite(
                player = renderPlayer,
                bodyColor = theme.primary,
                invulnTimer = cur.invulnTimer,
                tilePx = tilePx,
                originX = originX,
                originY = originY
            )

            // Crisp Pixel Particles
            cur.particles.forEach { pt ->
                val pAlpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                val sz = pt.size * tilePx
                drawRect(
                    color = Color(pt.colorArgb).copy(alpha = pAlpha),
                    topLeft = Offset(originX + pt.x * tilePx - sz / 2f, originY + pt.y * tilePx - sz / 2f),
                    size = Size(sz, sz)
                )
            }
        }

        // ── Minimalist Top Gameplay HUD ──
        if (state.phase == PlatPhase.PLAYING || state.phase == PlatPhase.PAUSED) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExitHome) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }

                // Hearts
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (i in 1..3) {
                        Icon(
                            if (i <= state.hearts) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Heart",
                            tint = if (i <= state.hearts) Color(0xFFFF2442) else Color.White.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                // Coins & Score pill
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xBB0B102E))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = "Coins", tint = SolarGold, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(state.coinsCollected.toString(), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                    }
                    Text("·", color = Color.White.copy(alpha = 0.4f))
                    Text(state.score.toString(), fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SolarGold)
                }

                // Red Spike Hitbox toggle
                IconButton(onClick = {
                    val cur = liveRef[0]
                    syncState(cur.copy(showHitboxes = !cur.showHitboxes), forceHud = true)
                }) {
                    Icon(
                        if (state.showHitboxes) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = "Toggle spike hitboxes",
                        tint = if (state.showHitboxes) Color(0xFFFF405E) else Color.White.copy(alpha = 0.6f)
                    )
                }

                IconButton(onClick = {
                    val cur = liveRef[0]
                    syncState(cur.copy(phase = if (cur.phase == PlatPhase.PAUSED) PlatPhase.PLAYING else PlatPhase.PAUSED), forceHud = true)
                }) {
                    Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = Color.White)
                }
            }

            // ── Multi-touch Responsive Controls (Bottom Dock) ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HoldControlButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Move left",
                        active = leftHeld,
                        tint = theme.primary,
                        onPressChange = { leftHeld = it }
                    )
                    HoldControlButton(
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Move right",
                        active = rightHeld,
                        tint = theme.primary,
                        onPressChange = { rightHeld = it }
                    )
                }

                HoldControlButton(
                    icon = Icons.Rounded.ArrowUpward,
                    contentDescription = "Jump",
                    active = jumpHeld,
                    tint = EmeraldMint,
                    sizeDp = 76,
                    onPressChange = { pressed ->
                        if (pressed && !jumpHeld) jumpQueued = true
                        jumpHeld = pressed
                    }
                )
            }
        }

        // ── Clean Start Overlay ──
        AnimatedVisibility(
            visible = state.phase == PlatPhase.START,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x990A0F2C), Color(0xBB0A0F2C), Color(0xDD0A0F2C))
                        )
                    )
                    .safeDrawingPadding()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    cornerRadius = 28.dp,
                    borderColor = theme.primary.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "60 FPS PRECISION RUNNER",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                            color = theme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "SKY RUN",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                            color = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Dodge red spikes, bounce off springs & reach the portal!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.onSurfaceMuted
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1 to "Stage 1", 2 to "Stage 2", 3 to "Stage 3").forEach { (idx, label) ->
                                FilterChip(
                                    selected = state.stageIndex == idx,
                                    onClick = {
                                        val cur = liveRef[0]
                                        val created = PlatformerEngine.createStage(idx, bestScore = cur.bestScore, showHitboxes = cur.showHitboxes)
                                        prevRef[0] = created
                                        syncState(created, forceHud = true)
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFFF2442).copy(alpha = 0.16f))
                                .border(1.dp, Color(0xFFFF2442).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                .clickable {
                                    val cur = liveRef[0]
                                    syncState(cur.copy(showHitboxes = !cur.showHitboxes), forceHud = true)
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (state.showHitboxes) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = Color(0xFFFF405E),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (state.showHitboxes) "Red Spike Hitboxes: ON" else "Red Spike Hitboxes: OFF",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        NeonGradientButton(
                            text = "PLAY STAGE ${state.stageIndex}",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { startStage(state.stageIndex) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onExitHome,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Back to Menu")
                        }
                    }
                }
            }
        }

        // ── Pause Overlay ──
        if (state.phase == PlatPhase.PAUSED) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xAA060A1D)).padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Paused", style = MaterialTheme.typography.displayMedium, color = Color.White)
                        Button(
                            onClick = { syncState(liveRef[0].copy(phase = PlatPhase.PLAYING), forceHud = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = theme.primary, contentColor = Color(0xFF061024)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Resume", fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = { startStage(state.stageIndex) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Restart Stage") }
                        OutlinedButton(
                            onClick = onExitHome,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Main Menu") }
                    }
                }
            }
        }

        // ── Clean Game-Over / Stage-Clear Overlay ──
        AnimatedVisibility(
            visible = state.phase == PlatPhase.GAME_OVER || state.phase == PlatPhase.STAGE_CLEAR,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val cleared = state.phase == PlatPhase.STAGE_CLEAR
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xBB060A1D)).padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    cornerRadius = 28.dp,
                    borderColor = if (cleared) EmeraldMint else Color(0xFFFF2442),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (cleared) "STAGE CLEAR!" else "GAME OVER",
                            style = MaterialTheme.typography.displayMedium,
                            color = if (cleared) EmeraldMint else Color(0xFFFF405E)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (cleared) "Sharp jumps & clean dodge!" else "Hit a red spike or fell off—try again!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.onSurfaceMuted
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = state.score.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 46.sp,
                            color = SolarGold
                        )
                        Text(
                            text = "BEST ${state.bestScore} · COINS ${state.coinsCollected}",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.onSurfaceMuted,
                            letterSpacing = 1.sp
                        )
                        Spacer(Modifier.height(20.dp))
                        if (cleared && state.stageIndex < 3) {
                            NeonGradientButton(
                                text = "NEXT STAGE ${state.stageIndex + 1}",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { startStage(state.stageIndex + 1) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        Button(
                            onClick = { startStage(state.stageIndex) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (cleared) theme.surfaceElevated else Color(0xFFFF405E),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (cleared) "Replay Stage" else "Retry Now", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                rewardSent = false
                                val cur = liveRef[0]
                                val created = PlatformerEngine.createStage(cur.stageIndex, bestScore = cur.bestScore, showHitboxes = cur.showHitboxes)
                                prevRef[0] = created
                                syncState(created, forceHud = true)
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Stage Select") }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldControlButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    tint: Color,
    sizeDp: Int = 64,
    onPressChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (active) tint.copy(alpha = 0.42f) else Color(0x990B102E))
            .border(2.dp, if (active) Color.White else tint.copy(alpha = 0.72f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChange(true)
                    waitForUpOrCancellation()
                    onPressChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size((sizeDp * 0.48f).dp)
        )
    }
}
