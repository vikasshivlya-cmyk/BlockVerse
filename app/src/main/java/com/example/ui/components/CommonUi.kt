package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.game.AvatarConfig
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVibeTheme
import com.example.ui.theme.SolarGold
import java.io.File
import java.io.FileOutputStream

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val theme = LocalVibeTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(theme.surface)
            .border(1.dp, borderColor ?: theme.boardBorder.copy(alpha = 0.45f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        content()
    }
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    colors: List<Color>? = null
) {
    val theme = LocalVibeTheme.current
    val brush = Brush.horizontalGradient(colors ?: listOf(theme.primary, theme.secondary))
    Box(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(brush)
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF061024),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF061024)
            )
        }
    }
}

@Composable
fun CurrencyPill(
    coins: Int,
    gems: Int,
    modifier: Modifier = Modifier
) {
    val theme = LocalVibeTheme.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(theme.surfaceElevated)
                .border(1.dp, SolarGold.copy(alpha = 0.4f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.MonetizationOn, contentDescription = "Coins", tint = SolarGold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = coins.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = theme.onSurface
            )
        }
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(theme.surfaceElevated)
                .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Diamond, contentDescription = "Gems", tint = Color(0xFF38BDF8), modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = gems.toString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = theme.onSurface
            )
        }
    }
}

@Composable
fun StarRatingRow(
    stars: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 32.dp
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 1..3) {
            val filled = i <= stars
            Icon(
                imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = if (filled) "Star earned" else "Empty star",
                tint = if (filled) SolarGold else Color.White.copy(alpha = 0.3f),
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun ShareScoreCardDialog(
    username: String,
    playerLevel: Int,
    modeTitle: String,
    score: Int,
    bestCombo: Int,
    avatar: AvatarConfig,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val theme = LocalVibeTheme.current

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            cornerRadius = 28.dp,
            borderColor = theme.primary.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(theme.bgTop, theme.bgBottom)
                        )
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "BLOCKVERSE",
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.primary,
                    letterSpacing = 2.sp
                )
                Spacer(Modifier.height(10.dp))
                PlayerAvatarView(avatar = avatar, size = 72.dp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = username,
                    style = MaterialTheme.typography.headlineSmall,
                    color = theme.onSurface
                )
                Text(
                    text = "LVL $playerLevel · $modeTitle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.onSurfaceMuted
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = score.toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 44.sp,
                    color = theme.accent
                )
                Text(
                    text = "POINTS · BEST COMBO ${bestCombo}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.onSurfaceMuted,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Close")
                    }
                    Button(
                        onClick = {
                            shareScoreCardBitmap(context, username, playerLevel, modeTitle, score, bestCombo)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary, contentColor = Color(0xFF061024)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }
        }
    }
}

private fun shareScoreCardBitmap(
    context: Context,
    username: String,
    level: Int,
    mode: String,
    score: Int,
    bestCombo: Int
) {
    val shareText = "I scored $score in Blockverse ($mode) with a ${bestCombo}x combo! Level $level · #Blockverse"
    try {
        val w = 800
        val h = 1000
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF0B102E.toInt(), 0xFF2B125E.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF00F0FF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        val rect = RectF(70f, 90f, w - 70f, h - 90f)
        c.drawRoundRect(rect, 48f, 48f, cardPaint)
        c.drawRoundRect(rect, 48f, 48f, strokePaint)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        p.color = 0xFF00F0FF.toInt(); p.textSize = 46f
        c.drawText("BLOCKVERSE", w / 2f, 210f, p)
        p.color = 0xFFF4F7FF.toInt(); p.textSize = 54f
        c.drawText(username, w / 2f, 340f, p)
        p.color = 0xFF9EB0D6.toInt(); p.textSize = 32f
        c.drawText("LVL $level  ·  $mode", w / 2f, 405f, p)
        p.color = 0xFFFFC93C.toInt(); p.textSize = 138f
        c.drawText(score.toString(), w / 2f, 600f, p)
        p.color = 0xFFF4F7FF.toInt(); p.textSize = 34f
        c.drawText("POINTS", w / 2f, 660f, p)
        p.color = 0xFF2EE59D.toInt(); p.textSize = 40f
        c.drawText("BEST COMBO  ${bestCombo}x", w / 2f, 765f, p)

        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "blockverse_score.png")
        FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Blockverse Score"))
    } catch (_: Throwable) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share Blockverse Score"))
    }
}
