package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.game.MascotMood
import com.example.ui.components.BlockyMascot
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalVibeTheme

@Composable
fun OnboardingDialog(onFinish: () -> Unit) {
    val theme = LocalVibeTheme.current
    var step by remember { mutableIntStateOf(0) }
    val steps = listOf(
        Triple("Drag or Tap Blocks", "Drag pieces straight onto the 10×10 grid—or tap a piece then tap any open spot!", MascotMood.HAPPY),
        Triple("Clear Rows & Columns", "Fill full horizontal or vertical lines to blast them. Consecutive clears ignite combo multipliers!", MascotMood.EXCITED),
        Triple("Use Power-Ups Wisely", "Smash tough spots with Hammer, Bomb, Laser, Rainbow, Shuffle, Undo, or Freeze!", MascotMood.VICTORY)
    )
    val (title, body, mood) = steps[step]

    Dialog(onDismissRequest = onFinish) {
        GlassCard(cornerRadius = 28.dp, borderColor = theme.primary.copy(alpha = 0.65f), modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BlockyMascot(mood = mood, size = 76.dp)
                Spacer(Modifier.height(12.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(body, style = MaterialTheme.typography.bodyLarge, color = theme.onSurfaceMuted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Text("Step ${step + 1} of ${steps.size}", style = MaterialTheme.typography.labelSmall, color = theme.primary)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onFinish, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Skip")
                    }
                    Button(
                        onClick = { if (step < steps.lastIndex) step++ else onFinish() },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary, contentColor = Color(0xFF061024)),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(if (step < steps.lastIndex) "Next" else "Let's Play!", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
