package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BlockSkin
import com.example.game.PlayerProgress
import com.example.game.PowerUpType
import com.example.ui.components.CurrencyPill
import com.example.ui.components.GlassCard
import com.example.ui.components.drawStyledBlockCell
import com.example.ui.theme.AllVibeThemes
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.LocalVibeTheme
import com.example.ui.theme.SolarGold

@Composable
fun ShopScreen(
    progress: PlayerProgress,
    onSelectOrBuyTheme: (String) -> Unit,
    onSelectOrBuySkin: (BlockSkin) -> Unit,
    onBuyPowerUp: (PowerUpType, Int) -> Unit
) {
    val theme = LocalVibeTheme.current
    var tab by remember { mutableIntStateOf(0) } // 0=Themes, 1=Block Skins, 2=Power-Ups

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Shop", style = MaterialTheme.typography.displayMedium.copy(fontSize = 28.sp), color = Color.White, modifier = Modifier.weight(1f))
                CurrencyPill(coins = progress.coins, gems = progress.gems)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Themes") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Block Skins") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("Power-Ups") })
            }
        }

        when (tab) {
            0 -> items(AllVibeThemes) { spec ->
                val unlocked = spec.id in progress.unlockedThemes
                val equipped = progress.selectedThemeId == spec.id
                GlassCard(
                    cornerRadius = 22.dp,
                    borderColor = if (equipped) EmeraldMint else if (spec.isSecret) SolarGold.copy(alpha = 0.6f) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(spec.bgTop, spec.primary, spec.secondary)))
                                .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(spec.displayName, style = MaterialTheme.typography.titleLarge, color = theme.onSurface)
                                if (spec.isSecret) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier.clip(CircleShape).background(SolarGold.copy(alpha = 0.25f)).padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) { Text("SECRET", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = SolarGold) }
                                }
                            }
                            Text(spec.subtitle, fontSize = 12.sp, color = theme.onSurfaceMuted)
                        }
                        Button(
                            onClick = { onSelectOrBuyTheme(spec.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    equipped -> EmeraldMint
                                    unlocked -> theme.surfaceElevated
                                    spec.gemCost > 0 -> Color(0xFF38BDF8)
                                    else -> SolarGold
                                },
                                contentColor = if (unlocked && !equipped) theme.onSurface else Color(0xFF061024)
                            ),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Text(
                                when {
                                    equipped -> "Active"
                                    unlocked -> "Equip"
                                    spec.gemCost > 0 -> "${spec.gemCost} Gems"
                                    else -> "${spec.coinCost} c"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            1 -> items(BlockSkin.entries) { skin ->
                val unlocked = skin.id in progress.unlockedSkins
                val equipped = progress.selectedSkinId == skin.id
                GlassCard(
                    cornerRadius = 22.dp,
                    borderColor = if (equipped) EmeraldMint else if (skin.isSecret) SolarGold.copy(alpha = 0.6f) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(modifier = Modifier.size(52.dp)) {
                            val half = size.width / 2f
                            drawStyledBlockCell(Offset(0f, 0f), half, 0, skin, theme.blockColors, false, shimmerPhase = 0.2f)
                            drawStyledBlockCell(Offset(half, 0f), half, 1, skin, theme.blockColors, false, shimmerPhase = 0.4f)
                            drawStyledBlockCell(Offset(0f, half), half, 2, skin, theme.blockColors, false, shimmerPhase = 0.6f)
                            drawStyledBlockCell(Offset(half, half), half, 3, skin, theme.blockColors, false, shimmerPhase = 0.8f)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(skin.displayName, style = MaterialTheme.typography.titleLarge, color = theme.onSurface)
                            Text(skin.subtitle, fontSize = 12.sp, color = theme.onSurfaceMuted)
                        }
                        Button(
                            onClick = { onSelectOrBuySkin(skin) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    equipped -> EmeraldMint
                                    unlocked -> theme.surfaceElevated
                                    skin.gemCost > 0 -> Color(0xFF38BDF8)
                                    else -> SolarGold
                                },
                                contentColor = if (unlocked && !equipped) theme.onSurface else Color(0xFF061024)
                            ),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Text(
                                when {
                                    equipped -> "Active"
                                    unlocked -> "Equip"
                                    skin.gemCost > 0 -> "${skin.gemCost} Gems"
                                    else -> "${skin.coinCost} c"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            else -> items(PowerUpType.entries) { type ->
                val owned = progress.powerUpInventory[type] ?: 0
                val cost = when (type) {
                    PowerUpType.RAINBOW -> 200
                    PowerUpType.BOMB, PowerUpType.LASER -> 150
                    else -> 110
                }
                GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${type.label} (Own x$owned)", style = MaterialTheme.typography.titleLarge, color = theme.onSurface)
                            Text(type.shortDesc, fontSize = 12.sp, color = theme.onSurfaceMuted)
                        }
                        Button(
                            onClick = { onBuyPowerUp(type, cost) },
                            colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = Color(0xFF061024)),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Text("+1 · $cost c", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
