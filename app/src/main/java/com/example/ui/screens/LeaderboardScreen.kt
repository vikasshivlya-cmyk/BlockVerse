package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AvatarConfig
import com.example.game.LeaderboardEntry
import com.example.game.PlayerProgress
import com.example.ui.components.GlassCard
import com.example.ui.components.PlayerAvatarView
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVibeTheme
import com.example.ui.theme.SolarGold

@Composable
fun LeaderboardScreen(
    progress: PlayerProgress,
    entriesAll: List<LeaderboardEntry>,
    entriesFriends: List<LeaderboardEntry>
) {
    val theme = LocalVibeTheme.current
    var tab by remember { mutableIntStateOf(0) } // 0=All, 1=Friends, 2=History
    val displayed = if (tab == 1) entriesFriends else entriesAll

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = SolarGold, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("Leaderboard", style = MaterialTheme.typography.displayMedium.copy(fontSize = 28.sp), color = Color.White)
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(theme.surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = theme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Local ranking with clearly labeled sample rivals & your real records. Ready for online sync later.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                    color = theme.onSurfaceMuted
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Global (Local)") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Friends") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("History") })
            }
        }

        if (tab == 2) {
            if (progress.scoreHistory.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = theme.onSurfaceMuted, modifier = Modifier.size(38.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No games recorded yet", color = theme.onSurface, fontWeight = FontWeight.Bold)
                            Text("Finish a match to see your personal score history here.", color = theme.onSurfaceMuted, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                itemsIndexed(progress.scoreHistory) { idx, item ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("#${idx + 1}", fontFamily = JetBrainsMonoFontFamily, color = theme.onSurfaceMuted, modifier = Modifier.width(34.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.mode, fontWeight = FontWeight.Bold, color = theme.onSurface)
                                Text("${item.dateLabel} · Best combo ${item.combo}x", fontSize = 12.sp, color = theme.onSurfaceMuted)
                            }
                            Text(
                                item.score.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = SolarGold
                            )
                        }
                    }
                }
            }
        } else {
            itemsIndexed(displayed) { idx, entry ->
                val rankColor = when (idx) {
                    0 -> SolarGold
                    1 -> Color(0xFFE2E8F0)
                    2 -> Color(0xFFCD7F32)
                    else -> theme.onSurfaceMuted
                }
                GlassCard(
                    cornerRadius = 18.dp,
                    borderColor = if (entry.isPlayer) theme.primary else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (entry.isPlayer) theme.primary.copy(alpha = 0.14f) else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(rankColor.copy(alpha = 0.2f))
                                .border(1.dp, rankColor.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${idx + 1}", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = rankColor)
                        }
                        Spacer(Modifier.width(10.dp))
                        PlayerAvatarView(
                            avatar = AvatarConfig(entry.avatarColorIndex, if (entry.isPlayer) progress.avatar.expressionIndex else 0, entry.avatarAccessoryIndex),
                            size = 40.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                entry.name,
                                fontWeight = FontWeight.Bold,
                                color = if (entry.isPlayer) theme.primary else theme.onSurface,
                                fontSize = 14.sp
                            )
                            Text("LVL ${entry.level}", fontSize = 11.sp, color = theme.onSurfaceMuted)
                        }
                        Text(
                            entry.score.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = if (entry.isPlayer) theme.accent else theme.onSurface
                        )
                    }
                }
            }
        }
    }
}
