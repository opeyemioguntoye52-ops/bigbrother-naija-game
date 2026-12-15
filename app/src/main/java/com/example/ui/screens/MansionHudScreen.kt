package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InteractivePropType
import com.example.data.MansionMap
import com.example.model.DayOfWeek
import com.example.model.GameState
import com.example.ui.game.ContextActionButton
import com.example.ui.game.ContextActionStyle
import com.example.ui.game.MansionCanvas
import com.example.ui.game.VirtualThumbJoystick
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
import com.example.viewmodel.BroadcastModal
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.ProximityContext
import kotlinx.coroutines.delay

@Composable
fun MansionHudScreen(
    gameState: GameState,
    proximity: ProximityContext,
    viewModel: GameViewModel,
    activeDialogue: com.example.model.ActiveDialogue?,
    activeModal: BroadcastModal?,
    bannerToast: String?
) {
    var joystickVector by remember { mutableStateOf(Offset.Zero) }
    val pressedKeys = remember { mutableSetOf<Key>() }
    var animTimeSec by remember { mutableFloatStateOf(0f) }

    // 60fps Game Loop using Compose Frame Clock
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    animTimeSec += dt
                    val kbX = (if (Key.D in pressedKeys || Key.DirectionRight in pressedKeys) 1f else 0f) -
                        (if (Key.A in pressedKeys || Key.DirectionLeft in pressedKeys) 1f else 0f)
                    val kbY = (if (Key.S in pressedKeys || Key.DirectionDown in pressedKeys) 1f else 0f) -
                        (if (Key.W in pressedKeys || Key.DirectionUp in pressedKeys) 1f else 0f)
                    val combined = if (kbX != 0f || kbY != 0f) Offset(kbX, kbY) else joystickVector
                    viewModel.tickSimulation(dt, combined)
                }
                lastNanos = now
            }
        }
    }

    // Rotate breaking-news ticker headline smoothly every 5s
    var tickerIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(gameState.tickerHeadlines) {
        tickerIdx = 0
        while (true) {
            delay(4800L)
            if (gameState.tickerHeadlines.isNotEmpty()) {
                tickerIdx = (tickerIdx + 1) % gameState.tickerHeadlines.size
            }
        }
    }

    // Auto-dismiss transient toast
    LaunchedEffect(bannerToast) {
        if (bannerToast != null) {
            delay(3600L)
            viewModel.dismissToast()
        }
    }

    val currentRoom = MansionMap.roomAt(gameState.player.x, gameState.player.y)
    val highlightedPropType = viewModel.missionPropForDay(gameState)

    val isDailyGoalDone = when (gameState.day) {
        DayOfWeek.MONDAY -> gameState.hohPlayedThisWeek
        DayOfWeek.TUESDAY -> gameState.kitchenDramaDoneThisWeek
        DayOfWeek.WEDNESDAY -> gameState.wagerPlayedThisWeek
        DayOfWeek.THURSDAY -> gameState.diaryDoneThisWeek
        DayOfWeek.FRIDAY -> gameState.poolMixerDoneThisWeek
        DayOfWeek.SATURDAY -> gameState.partyPlayedThisWeek
        DayOfWeek.SUNDAY -> gameState.evictionDoneThisWeek
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian)
            .onPreviewKeyEvent { event ->
                when (event.type) {
                    KeyEventType.KeyDown -> {
                        if (event.key == Key.Spacebar || event.key == Key.Enter) {
                            viewModel.triggerContextAction()
                            true
                        } else {
                            pressedKeys.add(event.key)
                            false
                        }
                    }
                    KeyEventType.KeyUp -> {
                        pressedKeys.remove(event.key)
                        false
                    }
                    else -> false
                }
            }
    ) {
        // 1. Playable 2D Mansion Canvas
        MansionCanvas(
            gameState = gameState,
            animTimeSec = animTimeSec,
            nearestNpcId = proximity.nearestNpc?.id,
            nearestProp = proximity.nearestProp,
            highlightedPropType = highlightedPropType,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top Compact Live Reality-TV Broadcast HUD
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Live Camera Strip + Season/Day + Stats
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianSurface.copy(alpha = 0.92f))
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(BroadcastCrimson)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${currentRoom.camCode} • ${currentRoom.displayName} • ${currentRoom.accentLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EditorialOffWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    BroadcastPill(
                        text = "S${gameState.season} W${gameState.week} • ${gameState.day.shortCode}",
                        bg = DeepEmerald,
                        fg = AntiqueGold
                    )
                    BroadcastPill(
                        text = "FAN ${gameState.player.fanbase}%",
                        bg = ObsidianCard,
                        fg = EditorialOffWhite
                    )
                    BroadcastPill(
                        text = "STR ${gameState.player.strikes}/3",
                        bg = if (gameState.player.strikes > 0) BroadcastCrimson.copy(alpha = 0.3f) else ObsidianCard,
                        fg = if (gameState.player.strikes > 0) BroadcastCrimson else WarmSandMuted
                    )
                    if (gameState.player.isHoH || gameState.player.isDeputy) {
                        BroadcastPill(
                            text = if (gameState.player.isHoH) "HoH" else "DEPUTY",
                            bg = AntiqueGold,
                            fg = Obsidian
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Breaking News Broadcast Ticker
            val headline = gameState.tickerHeadlines.getOrNull(tickerIdx)
                ?: "LIVE: Cameras rolling across Lagos House: All Stars."
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Obsidian.copy(alpha = 0.86f))
                    .border(1.dp, AntiqueGold.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(WarmTerracotta)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("BREAKING", style = MaterialTheme.typography.labelSmall, color = EditorialOffWhite)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EditorialOffWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Compact Mission Bar + Next Day Control
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isDailyGoalDone) {
                        "${gameState.day.displayName} highlight complete! Mingle or advance to ${gameState.day.next().displayName}."
                    } else {
                        gameState.day.missionHint
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDailyGoalDone) AntiqueGold else WarmSandMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Obsidian.copy(alpha = 0.72f))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDailyGoalDone) AntiqueGold else ObsidianCard.copy(alpha = 0.9f))
                        .border(1.dp, AntiqueGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .clickable { viewModel.advanceToNextDay() }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("next_day_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = "Advance Day",
                        tint = if (isDailyGoalDone) Obsidian else AntiqueGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = gameState.day.next().shortCode,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDailyGoalDone) Obsidian else AntiqueGold
                    )
                }
            }

            // Toast notification banner
            AnimatedVisibility(visible = bannerToast != null, enter = fadeIn(), exit = fadeOut()) {
                if (bannerToast != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DeepEmerald.copy(alpha = 0.95f))
                            .border(1.dp, AntiqueGold, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = bannerToast,
                            style = MaterialTheme.typography.bodyMedium,
                            color = EditorialOffWhite
                        )
                    }
                }
            }
        }

        // 3. Bottom Controls Overlay (Joystick Bottom-Left + Quick Drawers & Context Action Bottom-Right)
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            VirtualThumbJoystick(
                onVectorChange = { joystickVector = it }
            )

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Broadcast Drawers (Cast, NaijaTrends, Lobby)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HudChipButton(
                        icon = Icons.Filled.Groups,
                        label = "CAST",
                        onClick = { viewModel.openModal(BroadcastModal.CastDirectory) },
                        testTag = "cast_button"
                    )
                    HudChipButton(
                        icon = Icons.Filled.Tag,
                        label = "TRENDS",
                        onClick = { viewModel.openModal(BroadcastModal.NaijaTrendsFeed) },
                        testTag = "trends_button"
                    )
                    IconButton(
                        onClick = { viewModel.exitToLobby() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ObsidianSurface.copy(alpha = 0.9f))
                            .border(1.dp, ObsidianBorder, CircleShape)
                            .testTag("lobby_exit_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Save & Exit to Lobby",
                            tint = WarmSandMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Context-Sensitive Action Button
                val actionConfig = resolveContextButton(gameState, proximity, viewModel)
                ContextActionButton(
                    label = actionConfig.label,
                    subLabel = actionConfig.subLabel,
                    style = actionConfig.style,
                    enabled = actionConfig.enabled,
                    onClick = { viewModel.triggerContextAction() }
                )
            }
        }

        // 4. Active Conversation Overlay (Housemate or Biggie Diary Room)
        if (activeDialogue != null) {
            DialogueOverlayCard(
                dialogue = activeDialogue,
                onSelectOption = { viewModel.selectDialogueOption(it) },
                onClose = { viewModel.finishDialogue() }
            )
        }

        // 5. Weekly Gameplay & Broadcast Modals
        if (activeModal != null) {
            BroadcastModalHost(
                modal = activeModal,
                gameState = gameState,
                onClose = { viewModel.closeModal() },
                onHoHComplete = { viewModel.completeHoHChallenge(it) },
                onPickDeputy = { viewModel.pickDeputy(it) },
                onKitchenChoice = { viewModel.resolveKitchenDrama(it) },
                onWagerComplete = { viewModel.completeWagerChallenge(it) },
                onSubmitNominations = { viewModel.submitNominations(it) },
                onPoolMixerComplete = { id, mode -> viewModel.completePoolMixer(id, mode) },
                onDanceComplete = { hits, total -> viewModel.completeDanceParty(hits, total) },
                onResolveEviction = { viewModel.resolveEvictionShow() },
                onExitToLobby = { viewModel.exitToLobby() }
            )
        }
    }
}

private data class ContextButtonConfig(
    val label: String,
    val subLabel: String?,
    val style: ContextActionStyle,
    val enabled: Boolean
)

private fun resolveContextButton(
    gameState: GameState,
    proximity: ProximityContext,
    viewModel: GameViewModel
): ContextButtonConfig {
    if (proximity.nearLockedHoHDoor) {
        return ContextButtonConfig(
            label = "HoH Suite Locked",
            subLabel = "Win HoH or Deputy",
            style = ContextActionStyle.LOCKED,
            enabled = true
        )
    }
    val prop = proximity.nearestProp
    if (prop != null && viewModel.isPropMissionActive(prop.type, gameState)) {
        val (label, style) = when (prop.type) {
            InteractivePropType.HOH_PODIUM -> "Start HoH Arena" to ContextActionStyle.CHALLENGE
            InteractivePropType.KITCHEN_ISLAND -> "Join Kitchen Gist" to ContextActionStyle.CHALLENGE
            InteractivePropType.WAGER_BOARD -> "Start Wager Task" to ContextActionStyle.CHALLENGE
            InteractivePropType.DIARY_CHAIR -> "Enter Diary Room" to ContextActionStyle.DIARY
            InteractivePropType.POOL_BAR -> "Join Pool Mixer" to ContextActionStyle.CHALLENGE
            InteractivePropType.DJ_STAGE -> "Hit Dance Floor" to ContextActionStyle.CHALLENGE
            InteractivePropType.EVICTION_STAGE -> "Live Eviction Show" to ContextActionStyle.DIARY
        }
        return ContextButtonConfig(label, gameState.day.displayName, style, true)
    }

    val npc = proximity.nearestNpc
    if (npc != null) {
        val sub = if (npc.mood.tag == "DRAMA") "Eavesdrop / Talk" else "${npc.archetype.title} • Rel ${npc.relationshipWithPlayer}"
        return ContextButtonConfig(
            label = "Talk to ${npc.nickname}",
            subLabel = sub,
            style = ContextActionStyle.TALK,
            enabled = true
        )
    }

    if (prop != null) {
        val style = if (prop.type == InteractivePropType.DIARY_CHAIR) ContextActionStyle.DIARY else ContextActionStyle.CHALLENGE
        return ContextButtonConfig(
            label = prop.defaultActionLabel,
            subLabel = prop.roomId.displayName,
            style = style,
            enabled = true
        )
    }

    return ContextButtonConfig(
        label = "Explore Mansion",
        subLabel = "Walk near housemates",
        style = ContextActionStyle.IDLE,
        enabled = false
    )
}

@Composable
private fun BroadcastPill(
    text: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
private fun HudChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(ObsidianSurface.copy(alpha = 0.92f))
            .border(1.dp, AntiqueGold.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, tint = AntiqueGold, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = EditorialOffWhite)
    }
}
