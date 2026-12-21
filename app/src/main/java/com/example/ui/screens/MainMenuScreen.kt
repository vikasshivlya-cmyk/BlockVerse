package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BattleChallenge
import com.example.game.BattleChallenges
import com.example.game.GameMode
import com.example.game.MascotMood
import com.example.game.PlayerProgress
import com.example.ui.components.BlockyMascot
import com.example.ui.components.CurrencyPill
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.PlayerAvatarView
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.HotMagenta
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVibeTheme
import com.example.ui.theme.SolarGold

@Composable
fun MainMenuScreen(
    progress: PlayerProgress,
    onPlayMode: (GameMode, Int, Int, BattleChallenge?) -> Unit,
    onOpenImagePuzzle: () -> Unit,
    onOpenPlatformer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val theme = LocalVibeTheme.current
    var showTimePicker by remember { mutableStateOf(false) }
    var showBattlePicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenProfile)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerAvatarView(avatar = progress.avatar, size = 44.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = progress.username,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = theme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "LVL ${progress.playerLevel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.primary
                            )
                            Spacer(Modifier.width(6.dp))
                            LinearProgressIndicator(
                                progress = { progress.xpInCurrentLevel.toFloat() / progress.xpNeededForNext },
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(5.dp)
                                    .clip(CircleShape),
                                color = theme.primary,
                                trackColor = Color.White.copy(alpha = 0.16f)
                            )
                        }
                    }
                }
                CurrencyPill(coins = progress.coins, gems = progress.gems)
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = theme.onSurface)
                }
            }
        }

        // Hero Play Classic Banner with Blocky Mascot
        item {
            GlassCard(
                cornerRadius = 26.dp,
                borderColor = theme.primary.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    theme.primary.copy(alpha = 0.22f),
                                    theme.secondary.copy(alpha = 0.26f),
                                    theme.bgBottom.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "BLOCKVERSE",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                                    color = theme.primary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Ready to\nStack & Clear?",
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontSize = 27.sp,
                                        lineHeight = 31.sp
                                    ),
                                    color = Color.White
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Best Classic: ${progress.stats.highScoreClassic}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SolarGold
                                )
                            }
                            BlockyMascot(
                                mood = MascotMood.HAPPY,
                                size = 94.dp,
                                reducedMotion = progress.settings.reducedMotionMode
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeonGradientButton(
                                text = "PLAY CLASSIC",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onPlayMode(GameMode.CLASSIC, 1, 60, null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("play_classic_button")
                            )
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(theme.surfaceElevated)
                                    .border(1.dp, theme.boardBorder, RoundedCornerShape(18.dp))
                                    .clickable(onClick = onOpenTutorial),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.HelpOutline,
                                    contentDescription = "How to play",
                                    tint = theme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Featured 60fps Sky Run Platformer Banner
        item {
            GlassCard(
                cornerRadius = 24.dp,
                borderColor = Color(0xFFFF405E).copy(alpha = 0.65f),
                onClick = onOpenPlatformer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("play_platformer_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF281038),
                                    Color(0xFF14214A),
                                    Color(0xFF0E2C40)
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFF2442).copy(alpha = 0.22f))
                            .border(1.5.dp, Color(0xFFFF405E), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play Sky Run platformer",
                            tint = Color(0xFFFF6B81),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "SKY RUN · 60FPS",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF2442))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text("HD", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        Text(
                            "Pixel-art platformer · clear red spike hitboxes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.onSurfaceMuted
                        )
                    }
                }
            }
        }

        // Adventure Worlds Illustrated Card
        item {
            GlassCard(
                cornerRadius = 24.dp,
                borderColor = theme.secondary.copy(alpha = 0.55f),
                onClick = { onPlayMode(GameMode.ADVENTURE, progress.currentAdventureLevel, 60, null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .testTag("play_adventure_card")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_adventure_banner),
                        contentDescription = "Adventure Worlds",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE00A0F2C), Color(0x880A0F2C), Color(0x220A0F2C))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(theme.secondary)
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text("1000+ LEVELS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Adventure Mode",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Continue Level ${progress.currentAdventureLevel} · ${progress.stats.levelsCompleted} Cleared",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Explore, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }

        // Daily Challenge Streak Card
        item {
            GlassCard(
                cornerRadius = 22.dp,
                borderColor = SolarGold.copy(alpha = 0.45f),
                onClick = { onPlayMode(GameMode.DAILY, 1, 60, null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("play_daily_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SolarGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = SolarGold, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Challenge", style = MaterialTheme.typography.titleLarge, color = theme.onSurface)
                        Text(
                            text = "Shared daily puzzle seed · +5 Gems",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.onSurfaceMuted
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFF6D3F).copy(alpha = 0.22f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Streak", tint = Color(0xFFFF6D3F), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${progress.stats.dailyStreak}d",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFFF9F68)
                        )
                    }
                }
            }
        }

        // Section Label
        item {
            Text(
                text = "MORE GAME MODES",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.4.sp),
                color = theme.onSurfaceMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Mode Grid Row 1
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ModeTile(
                    title = "Time Attack",
                    subtitle = "60s / 120s rush",
                    icon = Icons.Rounded.Timer,
                    tint = Color(0xFFFF5E62),
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f)
                )
                ModeTile(
                    title = "Zen Mode",
                    subtitle = "No timer · chill",
                    icon = Icons.Rounded.Spa,
                    tint = EmeraldMint,
                    onClick = { onPlayMode(GameMode.ZEN, 1, 0, null) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Mode Grid Row 2
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ModeTile(
                    title = "Brain Train",
                    subtitle = "Pattern tactics",
                    icon = Icons.Rounded.Psychology,
                    tint = Color(0xFFA855F7),
                    onClick = { onPlayMode(GameMode.BRAIN, (progress.stats.gamesPlayed % 12) + 1, 0, null) },
                    modifier = Modifier.weight(1f)
                )
                ModeTile(
                    title = "Battle Mode",
                    subtitle = "Friendly rivals",
                    icon = Icons.Rounded.SportsEsports,
                    tint = HotMagenta,
                    onClick = { showBattlePicker = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Image Puzzle Highlight Card
        item {
            GlassCard(
                cornerRadius = 22.dp,
                borderColor = theme.primary.copy(alpha = 0.45f),
                onClick = onOpenImagePuzzle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cosmic_island),
                        contentDescription = "Image puzzle preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Image, contentDescription = null, tint = theme.primary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Image Puzzle Mode", style = MaterialTheme.typography.titleLarge, color = theme.onSurface)
                        }
                        Text(
                            text = "Use your own photo privately on-device",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.onSurfaceMuted
                        )
                    }
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = theme.accent)
                }
            }
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = theme.surfaceElevated,
            title = { Text("Time Attack", color = theme.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pick your sprint duration. Combos grant bonus seconds!", color = theme.onSurfaceMuted)
                    Button(
                        onClick = {
                            showTimePicker = false
                            onPlayMode(GameMode.TIME_ATTACK, 1, 60, null)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary, contentColor = Color(0xFF061024)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("60 Seconds Blitz", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            showTimePicker = false
                            onPlayMode(GameMode.TIME_ATTACK, 1, 120, null)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.secondary, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("120 Seconds Marathon", fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showBattlePicker) {
        AlertDialog(
            onDismissRequest = { showBattlePicker = false },
            containerColor = theme.surfaceElevated,
            title = { Text("Friendly Battle", color = theme.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Beat these local sample rival target scores for bonus coins. No real-money betting.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.onSurfaceMuted
                    )
                    BattleChallenges.forEach { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(theme.surface)
                                .clickable {
                                    showBattlePicker = false
                                    onPlayMode(GameMode.BATTLE, 1, 0, c)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = SolarGold, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${c.rivalName} · ${c.tierLabel}", fontWeight = FontWeight.Bold, color = theme.onSurface, fontSize = 14.sp)
                                Text("Target ${c.targetScore} pts", color = theme.onSurfaceMuted, fontSize = 12.sp)
                            }
                            Text("+${c.rewardCoins}", color = SolarGold, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBattlePicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalVibeTheme.current
    GlassCard(
        cornerRadius = 22.dp,
        borderColor = tint.copy(alpha = 0.42f),
        onClick = onClick,
        modifier = modifier.height(106.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = theme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = theme.onSurfaceMuted)
            }
        }
    }
}
