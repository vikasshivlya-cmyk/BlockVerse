package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AllAchievements
import com.example.game.AvatarConfig
import com.example.game.PlayerProgress
import com.example.ui.components.GlassCard
import com.example.ui.components.PlayerAvatarView
import com.example.ui.components.ShareScoreCardDialog
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVibeTheme
import com.example.ui.theme.SolarGold

@Composable
fun ProfileScreen(
    progress: PlayerProgress,
    onUpdateUsername: (String) -> Unit,
    onUpdateAvatar: ((AvatarConfig) -> AvatarConfig) -> Unit,
    onBuyOrEquipAccessory: (Int, Int) -> Unit
) {
    val theme = LocalVibeTheme.current
    var showNameDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    val accessories = listOf("None", "Crown", "Headset", "Shades", "Halo", "Sprout")
    val expressions = listOf("Calm", "Happy", "Hype", "Win", "Think")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Player Header Card
        item {
            GlassCard(cornerRadius = 26.dp, borderColor = theme.primary.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerAvatarView(avatar = progress.avatar, size = 76.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(progress.username, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            IconButton(onClick = { showNameDialog = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit username", tint = theme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text("Player Level ${progress.playerLevel} · ${progress.xp} XP", fontSize = 12.sp, color = theme.onSurfaceMuted)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress.xpInCurrentLevel.toFloat() / progress.xpNeededForNext },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                            color = theme.primary,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                    }
                    IconButton(onClick = { showShareDialog = true }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share profile card", tint = theme.accent)
                    }
                }
            }
        }

        // Avatar Studio
        item {
            GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Avatar Studio", style = MaterialTheme.typography.titleLarge, color = theme.onSurface)

                    Text("Cube Color", fontSize = 12.sp, color = theme.onSurfaceMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        theme.blockColors.forEachIndexed { idx, color ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (progress.avatar.bodyColorIndex == idx) 3.dp else 1.dp,
                                        color = if (progress.avatar.bodyColorIndex == idx) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateAvatar { it.copy(bodyColorIndex = idx) } }
                            )
                        }
                    }

                    Text("Expression", fontSize = 12.sp, color = theme.onSurfaceMuted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        expressions.forEachIndexed { idx, label ->
                            val selected = progress.avatar.expressionIndex == idx
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) theme.primary.copy(alpha = 0.25f) else theme.surfaceElevated)
                                    .border(1.dp, if (selected) theme.primary else Color.Transparent, RoundedCornerShape(12.dp))
                                    .clickable { onUpdateAvatar { it.copy(expressionIndex = idx) } }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = theme.onSurface)
                            }
                        }
                    }

                    Text("Accessory", fontSize = 12.sp, color = theme.onSurfaceMuted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        accessories.forEachIndexed { idx, label ->
                            val unlocked = idx in progress.unlockedAccessories
                            val selected = progress.avatar.accessoryIndex == idx
                            Box(
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) theme.secondary.copy(alpha = 0.3f) else theme.surfaceElevated)
                                    .border(1.dp, if (selected) theme.secondary else Color.Transparent, RoundedCornerShape(12.dp))
                                    .clickable { onBuyOrEquipAccessory(idx, 180) }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unlocked) label else "$label · 180",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (unlocked) theme.onSurface else SolarGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Personal Stats Grid (No fake IQ claims!)
        item {
            Text("PERSONAL STATS", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.4.sp), color = theme.onSurfaceMuted)
            Spacer(Modifier.height(8.dp))
            val s = progress.stats
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBox("Classic Best", s.highScoreClassic.toString(), SolarGold, Modifier.weight(1f))
                    StatBox("Best Combo", "${s.bestCombo}x", theme.primary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBox("Lines Cleared", s.totalLinesCleared.toString(), EmeraldMint, Modifier.weight(1f))
                    StatBox("Blocks Placed", s.totalBlocksPlaced.toString(), theme.secondary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBox("Levels Won", s.levelsCompleted.toString(), Color(0xFFA855F7), Modifier.weight(1f))
                    StatBox("Daily Streak", "${s.dailyStreak} days", Color(0xFFFF6D3F), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatBox("Avg Score", s.averageScore.toString(), theme.onSurface, Modifier.weight(1f))
                    StatBox("Favorite Mode", s.favoriteMode, theme.accent, Modifier.weight(1f))
                }
            }
        }

        // Achievements
        item {
            Text(
                "ACHIEVEMENTS (${progress.unlockedAchievements.size}/${AllAchievements.size})",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.4.sp),
                color = theme.onSurfaceMuted
            )
        }
        items(AllAchievements) { a ->
            val earned = a.id in progress.unlockedAchievements
            GlassCard(
                cornerRadius = 18.dp,
                borderColor = if (earned) EmeraldMint.copy(alpha = 0.55f) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (earned) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (earned) EmeraldMint else theme.onSurfaceMuted,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (a.isSecret && !earned) "Secret Badge" else a.title,
                            fontWeight = FontWeight.Bold,
                            color = theme.onSurface
                        )
                        Text(
                            if (a.isSecret && !earned) "Explore rare shop cosmetics to reveal" else a.description,
                            fontSize = 12.sp,
                            color = theme.onSurfaceMuted
                        )
                    }
                    Text("+${a.rewardCoins}c", fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp, color = SolarGold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showNameDialog) {
        var draft by remember { mutableStateOf(progress.username) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = theme.surfaceElevated,
            title = { Text("Player Name", color = theme.onSurface) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(16) },
                    singleLine = true,
                    label = { Text("Username") }
                )
            },
            confirmButton = {
                Button(onClick = { onUpdateUsername(draft); showNameDialog = false }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showShareDialog) {
        ShareScoreCardDialog(
            username = progress.username,
            playerLevel = progress.playerLevel,
            modeTitle = "Classic Record",
            score = progress.stats.highScoreClassic,
            bestCombo = progress.stats.bestCombo,
            avatar = progress.avatar,
            onDismiss = { showShareDialog = false }
        )
    }
}

@Composable
private fun StatBox(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val theme = LocalVibeTheme.current
    GlassCard(cornerRadius = 18.dp, modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, fontSize = 11.sp, color = theme.onSurfaceMuted)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = valueColor
            )
        }
    }
}
