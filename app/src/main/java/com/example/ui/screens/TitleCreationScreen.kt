package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CastCatalog
import com.example.model.Archetype
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EditorialOffWhite
import com.example.ui.theme.Obsidian
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.WarmSandMuted
import com.example.ui.theme.WarmTerracotta

@Composable
fun TitleCreationScreen(
    hasSavedGame: Boolean,
    onContinueSaved: () -> Unit,
    onStartNewSeason: (name: String, archetype: Archetype, skinHex: Long, outfitHex: Long) -> Unit
) {
    var contestantName by remember { mutableStateOf("Tunde") }
    var selectedArchetype by remember { mutableStateOf(Archetype.STRATEGIST) }
    var selectedSkin by remember { mutableLongStateOf(CastCatalog.skinSwatches[0]) }
    var selectedOutfit by remember { mutableLongStateOf(CastCatalog.outfitSwatches[0]) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian)
    ) {
        // Editorial Backdrop Stage Image
        Image(
            painter = painterResource(id = R.drawable.img_broadcast_stage_1797297761358),
            contentDescription = stringResource(R.string.app_name),
            contentScale = ContentScale.Crop,
            alpha = 0.36f,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Obsidian.copy(alpha = 0.72f),
                            Obsidian.copy(alpha = 0.88f),
                            Obsidian
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                // Top Broadcast Crest & Live Tag
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BroadcastCrimson)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(EditorialOffWhite)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SEASON 8 • ALL STARS",
                            style = MaterialTheme.typography.labelLarge,
                            color = EditorialOffWhite
                        )
                    }

                    Text(
                        text = "N120M GRAND PRIZE",
                        style = MaterialTheme.typography.labelLarge,
                        color = AntiqueGold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "LAGOS HOUSE",
                    style = MaterialTheme.typography.displayLarge,
                    color = EditorialOffWhite
                )
                Text(
                    text = "ALL STARS",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AntiqueGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Walk the mansion in real time. Out-scheme 9 All-Stars, survive Biggie's Diary Room, and win Nigeria's vote.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandMuted
                )

                if (hasSavedGame) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onContinueSaved,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DeepEmerald,
                            contentColor = EditorialOffWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .border(1.5.dp, AntiqueGold, RoundedCornerShape(14.dp))
                            .testTag("continue_season_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CONTINUE SAVED SEASON",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Contestant Casting Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianSurface.copy(alpha = 0.94f))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "CASTING PROFILE",
                        style = MaterialTheme.typography.labelLarge,
                        color = AntiqueGold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = contestantName,
                        onValueChange = { if (it.length <= 14) contestantName = it },
                        label = { Text("Housemate Stage Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AntiqueGold,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = EditorialOffWhite,
                            unfocusedTextColor = EditorialOffWhite,
                            focusedLabelColor = AntiqueGold,
                            unfocusedLabelColor = WarmSandMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contestant_name_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "CHOOSE YOUR ARCHETYPE",
                        style = MaterialTheme.typography.labelLarge,
                        color = WarmSandMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Archetype.entries.forEach { arch ->
                        val isSelected = arch == selectedArchetype
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) DeepEmerald.copy(alpha = 0.7f) else ObsidianCard)
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) AntiqueGold else ObsidianBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedArchetype = arch }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("archetype_${arch.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (isSelected) AntiqueGold else WarmSandMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = arch.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EditorialOffWhite
                                    )
                                    Text(
                                        text = arch.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) AntiqueGold else WarmTerracotta
                                    )
                                }
                                Text(
                                    text = arch.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmSandMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Skin & Outfit Color Swatches
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "COMPLEXION",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmSandMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CastCatalog.skinSwatches.forEach { hex ->
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(
                                                width = if (selectedSkin == hex) 2.5.dp else 1.dp,
                                                color = if (selectedSkin == hex) AntiqueGold else ObsidianBorder,
                                                shape = CircleShape
                                            )
                                            .clickable { selectedSkin = hex }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "LAUNCH NIGHT OUTFIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSandMuted
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CastCatalog.outfitSwatches.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (selectedOutfit == hex) 2.5.dp else 1.dp,
                                            color = if (selectedOutfit == hex) EditorialOffWhite else ObsidianBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedOutfit = hex }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        onStartNewSeason(
                            contestantName,
                            selectedArchetype,
                            selectedSkin,
                            selectedOutfit
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = Obsidian
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("enter_mansion_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (hasSavedGame) "START NEW SEASON" else "ENTER LAGOS MANSION",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
