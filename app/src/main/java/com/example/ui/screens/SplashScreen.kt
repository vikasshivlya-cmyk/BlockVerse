package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.MascotMood
import com.example.ui.components.BlockyMascot
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.LocalVibeTheme
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onEnter: () -> Unit,
    onInstantPlay: () -> Unit
) {
    val theme = LocalVibeTheme.current
    val pulse by rememberInfiniteTransition(label = "splash_pulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    // Brief automatic transition to Home only if user stays idle
    LaunchedEffect(Unit) {
        delay(2800)
        onEnter()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onEnter)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_splash_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x660B102E),
                            Color(0xAA0B102E),
                            Color(0xDD0B102E)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 32.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.weight(1f))

            Image(
                painter = painterResource(id = R.drawable.ic_blockverse_logo),
                contentDescription = "Blockverse logo",
                modifier = Modifier
                    .size(136.dp)
                    .scale(pulse)
                    .clip(RoundedCornerShape(32.dp))
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "BLOCKVERSE",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                ),
                color = Color.White
            )
            Text(
                text = "THE ULTIMATE BLOCK PUZZLE",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                color = theme.primary
            )

            Spacer(Modifier.height(26.dp))

            BlockyMascot(
                mood = MascotMood.EXCITED,
                size = 86.dp
            )

            Spacer(Modifier.weight(1f))

            NeonGradientButton(
                text = "PLAY NOW",
                icon = Icons.Rounded.PlayArrow,
                onClick = onInstantPlay,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Tap anywhere to enter menu",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}
