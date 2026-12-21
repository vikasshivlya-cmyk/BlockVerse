package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.GlassCard
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVibeTheme
import kotlin.math.min

/**
 * Privacy-first local Image Puzzle Mode.
 * Uses Android's zero-permission Photo Picker (PickVisualMedia) to slice user photos
 * or built-in preset cosmic artwork directly on-device into swap-tile block puzzles.
 */
@Composable
fun ImagePuzzleScreen(
    onSolved: (gridSize: Int, moves: Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val theme = LocalVibeTheme.current

    var gridSize by remember { mutableIntStateOf(3) }
    var sourceBitmap by remember {
        mutableStateOf(
            cropCenterSquare(BitmapFactory.decodeResource(context.resources, R.drawable.img_cosmic_island))
        )
    }
    var tiles by remember(sourceBitmap, gridSize) { mutableStateOf(emptyList<Bitmap>()) }
    var order by remember { mutableStateOf(emptyList<Int>()) }
    var selectedSlot by remember { mutableStateOf<Int?>(null) }
    var moves by remember { mutableIntStateOf(0) }
    var showPreview by remember { mutableStateOf(false) }
    var isSolved by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.let { bmp ->
                        sourceBitmap = cropCenterSquare(bmp)
                    }
                }
            }
        }
    }

    LaunchedEffect(sourceBitmap, gridSize) {
        val count = gridSize * gridSize
        val sliceSize = sourceBitmap.width / gridSize
        val list = mutableListOf<Bitmap>()
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                list.add(Bitmap.createBitmap(sourceBitmap, c * sliceSize, r * sliceSize, sliceSize, sliceSize))
            }
        }
        tiles = list
        var shuffled = (0 until count).shuffled()
        if (shuffled.indices.all { shuffled[it] == it }) shuffled = shuffled.reversed()
        order = shuffled
        selectedSlot = null
        moves = 0
        isSolved = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = theme.onSurface)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Image Puzzle", style = MaterialTheme.typography.headlineSmall, color = theme.onSurface)
                Text("Processed privately on your device", fontSize = 11.sp, color = theme.onSurfaceMuted)
            }
            Text(
                text = "Moves: $moves",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = theme.accent,
                fontSize = 13.sp
            )
        }

        // Difficulty selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(3 to "3x3 Easy", 4 to "4x4 Med", 5 to "5x5 Pro").forEach { (sz, label) ->
                FilterChip(
                    selected = gridSize == sz,
                    onClick = { gridSize = sz },
                    label = { Text(label) }
                )
            }
        }

        // Puzzle Grid
        GlassCard(
            cornerRadius = 22.dp,
            borderColor = if (isSolved) EmeraldMint else theme.boardBorder,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            if (showPreview) {
                Image(
                    bitmap = sourceBitmap.asImageBitmap(),
                    contentDescription = "Original preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
                )
            } else if (tiles.size == gridSize * gridSize && order.size == gridSize * gridSize) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (r in 0 until gridSize) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (c in 0 until gridSize) {
                                val slot = r * gridSize + c
                                val tileIdx = order[slot]
                                val isSel = selectedSlot == slot
                                val isCorrect = tileIdx == slot
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (isSel) 3.dp else if (isCorrect && isSolved) 2.dp else 0.dp,
                                            color = if (isSel) theme.accent else if (isSolved) EmeraldMint else Color.Transparent,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable(enabled = !isSolved) {
                                            val cur = selectedSlot
                                            if (cur == null) {
                                                selectedSlot = slot
                                            } else if (cur == slot) {
                                                selectedSlot = null
                                            } else {
                                                val swapped = order.toMutableList()
                                                val tmp = swapped[cur]
                                                swapped[cur] = swapped[slot]
                                                swapped[slot] = tmp
                                                order = swapped
                                                selectedSlot = null
                                                moves++
                                                if (swapped.indices.all { swapped[it] == it }) {
                                                    isSolved = true
                                                    onSolved(gridSize, moves)
                                                }
                                            }
                                        }
                                ) {
                                    Image(
                                        bitmap = tiles[tileIdx].asImageBitmap(),
                                        contentDescription = "Tile ${slot + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isSolved) {
            Text(
                text = "Awesome! Image restored in $moves moves!",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldMint,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        } else {
            Text(
                text = "Tap any two tiles to swap them back into place.",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.onSurfaceMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        Spacer(Modifier.weight(1f))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.primary, contentColor = Color(0xFF061024)),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("My Photo", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { showPreview = !showPreview },
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Visibility, contentDescription = "Peek original")
            }
            OutlinedButton(
                onClick = {
                    order = order.shuffled()
                    selectedSlot = null
                    moves = 0
                    isSolved = false
                },
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle")
            }
        }
    }
}

private fun cropCenterSquare(src: Bitmap): Bitmap {
    val side = min(src.width, src.height)
    val x = (src.width - side) / 2
    val y = (src.height - side) / 2
    val cropped = Bitmap.createBitmap(src, x, y, side, side)
    val target = side.coerceAtMost(720)
    return if (target < side) Bitmap.createScaledBitmap(cropped, target, target, true) else cropped
}
