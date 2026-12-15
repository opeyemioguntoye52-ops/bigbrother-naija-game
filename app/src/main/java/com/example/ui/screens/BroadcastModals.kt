package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ActiveDialogue
import com.example.model.DialogueOption
import com.example.model.GameState
import com.example.model.Housemate
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DiaryCrimson
import com.example.ui.theme.EditorialOffWhite
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.Obsidian
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PoolShimmer
import com.example.ui.theme.PoolTeal
import com.example.ui.theme.WarmSandMuted
import com.example.ui.theme.WarmTerracotta
import com.example.viewmodel.BroadcastModal
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun DialogueOverlayCard(
    dialogue: ActiveDialogue,
    onSelectOption: (DialogueOption) -> Unit,
    onClose: () -> Unit
) {
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian.copy(alpha = 0.68f))
            .clickable(enabled = false) {}
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if (dialogue.isDiarySession) Color(0xFF1D0D0F) else ObsidianSurface)
                .border(
                    width = 1.5.dp,
                    color = if (dialogue.isDiarySession) BroadcastCrimson else AntiqueGold,
                    shape = RoundedCornerShape(20.dp)
                )
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = dialogue.roomName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dialogue.isDiarySession) BroadcastCrimson else AntiqueGold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "• ${dialogue.sourceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dialogue.sourceLabel.contains("GEMINI")) EmeraldBright else WarmSandMuted
                        )
                    }
                    Text(
                        text = dialogue.speakerName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = EditorialOffWhite
                    )
                    Text(
                        text = dialogue.speakerRole,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmSandMuted
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close conversation",
                        tint = EditorialOffWhite
                    )
                }
            }

            if (!dialogue.aiNotice.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = dialogue.aiNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmTerracotta
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (dialogue.isLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 18.dp)
                ) {
                    CircularProgressIndicator(
                        color = AntiqueGold,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = dialogue.openingLine,
                        style = MaterialTheme.typography.bodyLarge,
                        color = EditorialOffWhite
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianCard)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "\"${dialogue.openingLine}\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = EditorialOffWhite
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (dialogue.selectedReply == null) {
                    Text(
                        text = "CHOOSE YOUR RESPONSE",
                        style = MaterialTheme.typography.labelSmall,
                        color = AntiqueGold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    dialogue.options.forEachIndexed { idx, opt ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DeepEmerald.copy(alpha = 0.45f))
                                .border(1.dp, AntiqueGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable { onSelectOption(opt) }
                                .padding(12.dp)
                                .testTag("dialogue_option_$idx")
                        ) {
                            Text(
                                text = opt.tone.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = AntiqueGold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = EditorialOffWhite
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DeepEmerald.copy(alpha = 0.55f))
                            .border(1.dp, AntiqueGold, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "\"${dialogue.selectedReply}\"",
                                style = MaterialTheme.typography.bodyLarge,
                                color = EditorialOffWhite
                            )
                            if (!dialogue.selectedDeltaSummary.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = dialogue.selectedDeltaSummary,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AntiqueGold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueGold,
                            contentColor = Obsidian
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dialogue_continue_button")
                    ) {
                        Text(
                            text = if (dialogue.isDiarySession) "PROCEED TO NOMINATIONS" else "BACK TO MANSION",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BroadcastModalHost(
    modal: BroadcastModal,
    gameState: GameState,
    onClose: () -> Unit,
    onHoHComplete: (Int) -> Unit,
    onPickDeputy: (String) -> Unit,
    onKitchenChoice: (Int) -> Unit,
    onWagerComplete: (Int) -> Unit,
    onSubmitNominations: (List<String>) -> Unit,
    onPoolMixerComplete: (String, String) -> Unit,
    onDanceComplete: (Int, Int) -> Unit,
    onResolveEviction: () -> Unit,
    onExitToLobby: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian.copy(alpha = 0.80f))
            .clickable(enabled = false) {}
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianSurface)
                .border(1.5.dp, AntiqueGold.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            when (modal) {
                is BroadcastModal.HoHChallenge -> HoHArenaMiniGameModal(onClose, onHoHComplete)
                is BroadcastModal.PickDeputy -> PickDeputyModal(gameState, onPickDeputy)
                is BroadcastModal.KitchenDrama -> KitchenDramaModal(onClose, onKitchenChoice)
                is BroadcastModal.WagerChallenge -> WagerChallengeModal(onClose, onWagerComplete)
                is BroadcastModal.Nominations -> NominationsModal(gameState, onSubmitNominations)
                is BroadcastModal.PoolMixer -> PoolMixerModal(gameState, onClose, onPoolMixerComplete)
                is BroadcastModal.DanceParty -> DancePartyMiniGameModal(onClose, onDanceComplete)
                is BroadcastModal.LiveEviction -> LiveEvictionModal(modal, gameState, onResolveEviction)
                is BroadcastModal.CastDirectory -> CastDirectoryModal(gameState, onClose)
                is BroadcastModal.NaijaTrendsFeed -> NaijaTrendsModal(gameState, onClose)
                is BroadcastModal.SeasonEnd -> SeasonEndModal(modal, onExitToLobby)
            }
        }
    }
}

@Composable
private fun ModalHeader(tag: String, title: String, onClose: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = tag, style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
            Text(text = title, style = MaterialTheme.typography.headlineMedium, color = EditorialOffWhite)
        }
        if (onClose != null) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = EditorialOffWhite)
            }
        }
    }
}

@Composable
private fun HoHArenaMiniGameModal(onClose: () -> Unit, onComplete: (Int) -> Unit) {
    var timeLeft by remember { mutableIntStateOf(12) }
    var score by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var targetX by remember { mutableFloatStateOf(0.5f) }
    var targetY by remember { mutableFloatStateOf(0.5f) }

    LaunchedEffect(started) {
        if (!started) return@LaunchedEffect
        while (timeLeft > 0) {
            delay(1000L)
            timeLeft--
            targetX = 0.18f + Random.nextFloat() * 0.64f
            targetY = 0.18f + Random.nextFloat() * 0.64f
        }
        onComplete(score)
    }

    ModalHeader("MONDAY ARENA • HEAD OF HOUSE", "Golden Crown Reflex", onClose)
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Tap the moving Golden Crown 12+ times in 12 seconds to win HoH Immunity & unlock the VIP Suite!",
        style = MaterialTheme.typography.bodyMedium,
        color = WarmSandMuted
    )
    Spacer(modifier = Modifier.height(12.dp))

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("SCORE: $score / 12", style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
        Text("TIME: ${timeLeft}s", style = MaterialTheme.typography.labelLarge, color = BroadcastCrimson)
    }
    Spacer(modifier = Modifier.height(10.dp))

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(started) {
                    detectTapGestures { tap ->
                        if (!started) return@detectTapGestures
                        val cx = size.width * targetX
                        val cy = size.height * targetY
                        if (hypot(tap.x - cx, tap.y - cy) <= 68f) {
                            score++
                            targetX = 0.16f + Random.nextFloat() * 0.68f
                            targetY = 0.16f + Random.nextFloat() * 0.68f
                        }
                    }
                }
        ) {
            val cx = size.width * targetX
            val cy = size.height * targetY
            drawCircle(
                color = DeepEmerald,
                radius = 44f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = AntiqueGold,
                radius = 44f,
                center = Offset(cx, cy),
                style = Stroke(width = 4f)
            )
            drawCircle(
                color = WarmTerracotta,
                radius = 18f,
                center = Offset(cx, cy)
            )
        }
    }

    Spacer(modifier = Modifier.height(14.dp))
    if (!started) {
        Button(
            onClick = { started = true },
            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = Obsidian),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("start_hoh_game")
        ) {
            Text("START HoH CHALLENGE", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun PickDeputyModal(gameState: GameState, onPickDeputy: (String) -> Unit) {
    ModalHeader("NEW HEAD OF HOUSE!", "Choose Your Deputy HoH")
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "You conquered the Arena! Select a housemate to share the HoH Luxury Suite & gain immunity with you.",
        style = MaterialTheme.typography.bodyMedium,
        color = WarmSandMuted
    )
    Spacer(modifier = Modifier.height(12.dp))
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.height(280.dp)
    ) {
        items(gameState.housemates.filter { !it.isEvicted }) { hm ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                    .clickable { onPickDeputy(hm.id) }
                    .padding(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${hm.name} (\"${hm.nickname}\")", style = MaterialTheme.typography.titleMedium, color = EditorialOffWhite)
                    Text("${hm.archetype.title} • Relationship: ${hm.relationshipWithPlayer}", style = MaterialTheme.typography.bodyMedium, color = WarmSandMuted)
                }
                Text("SELECT", style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
            }
        }
    }
}

@Composable
private fun KitchenDramaModal(onClose: () -> Unit, onChoice: (Int) -> Unit) {
    ModalHeader("CAM 02 • KITCHEN WAHALA", "The Missing Smoky Jollof", onClose)
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Zee and Pepper are shouting across the Kitchen Island! Somebody ate the last bowl of party jollof and plantain. Everybody is watching how you handle it.",
        style = MaterialTheme.typography.bodyLarge,
        color = EditorialOffWhite
    )
    Spacer(modifier = Modifier.height(14.dp))
    val choices = listOf(
        "Mediate Peacefully: Cool both tempers down and offer to cook fresh Indomie & eggs." to "Peacemaker • +Rel Both, +5% Fanbase",
        "Back Zainab (Zee): Tell Pepper to stop eyeing Zee's kitchen station." to "Pick Sides • +Zee, -Pepper, +8% Fanbase",
        "Turn Up the Heat: Shout 'Everybody for this house dey hide food!' and bang the counter." to "Maximum Drama • +10% Fanbase, ⚠ Strike Risk",
        "Eavesdrop & Leak: Slip out to the Lounge and broadcast the gist to cameras." to "Clout Move • +7% Fanbase, -Rel Both"
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEachIndexed { idx, (label, sub) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCard)
                    .border(1.dp, AntiqueGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .clickable { onChoice(idx) }
                    .padding(12.dp)
            ) {
                Text(label, style = MaterialTheme.typography.bodyLarge, color = EditorialOffWhite)
                Spacer(modifier = Modifier.height(2.dp))
                Text(sub, style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
            }
        }
    }
}

@Composable
private fun WagerChallengeModal(onClose: () -> Unit, onComplete: (Int) -> Unit) {
    val questions = remember {
        listOf(
            Triple(
                "Which Lagos neighborhood is famous for its vibrant nightlife, Lekki Toll, and high-rise luxury?",
                listOf("Victoria Island & Lekki", "Zuma Rock", "Yankari Game Reserve"),
                0
            ),
            Triple(
                "In Nigerian reality TV tradition, what does 'HoH' immunity protect you from on Thursday?",
                listOf("Cooking dinner", "Weekly Eviction Nominations", "Saturday Night Party"),
                1
            ),
            Triple(
                "In Nigerian Pidgin, what does 'No dulling' mean?",
                listOf("Go to sleep early", "Stay sharp and seize the moment", "Turn off the lights"),
                1
            )
        )
    }
    var qIndex by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }

    ModalHeader("WEDNESDAY • WAGER TASK", "Lagos All-Stars Wager Quiz", onClose)
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Question ${qIndex + 1} of ${questions.size} • Get 2/3 right to win the 100% House Wager!",
        style = MaterialTheme.typography.labelSmall,
        color = WarmSandMuted
    )
    Spacer(modifier = Modifier.height(14.dp))

    val (qText, opts, correctIdx) = questions[qIndex]
    Text(qText, style = MaterialTheme.typography.titleLarge, color = EditorialOffWhite)
    Spacer(modifier = Modifier.height(14.dp))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        opts.forEachIndexed { idx, opt ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DeepEmerald.copy(alpha = 0.55f))
                    .border(1.dp, AntiqueGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable {
                        val nextCorrect = correctCount + if (idx == correctIdx) 1 else 0
                        if (qIndex + 1 >= questions.size) {
                            onComplete(nextCorrect)
                        } else {
                            correctCount = nextCorrect
                            qIndex++
                        }
                    }
                    .padding(14.dp)
            ) {
                Text(opt, style = MaterialTheme.typography.bodyLarge, color = EditorialOffWhite)
            }
        }
    }
}

@Composable
private fun NominationsModal(gameState: GameState, onSubmit: (List<String>) -> Unit) {
    val eligible = remember(gameState.housemates) {
        gameState.housemates.filter { !it.isEvicted && !it.isHoH && !it.isDeputy }
    }
    val selected = remember { mutableStateListOf<String>() }

    ModalHeader("CONFIDENTIAL • DIARY ROOM", "Nominate 2 Housemates")
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Biggie requires 2 names for possible Sunday Eviction. HoH & Deputy are immune.",
        style = MaterialTheme.typography.bodyMedium,
        color = WarmSandMuted
    )
    Spacer(modifier = Modifier.height(10.dp))

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.height(250.dp)
    ) {
        items(eligible) { hm ->
            val isPicked = hm.id in selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isPicked) DiaryCrimson.copy(alpha = 0.65f) else ObsidianCard)
                    .border(
                        width = if (isPicked) 1.5.dp else 1.dp,
                        color = if (isPicked) BroadcastCrimson else ObsidianBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        if (isPicked) selected.remove(hm.id)
                        else if (selected.size < 2) selected.add(hm.id)
                    }
                    .padding(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${hm.name} (\"${hm.nickname}\")", style = MaterialTheme.typography.titleMedium, color = EditorialOffWhite)
                    Text("${hm.archetype.title} • Rel ${hm.relationshipWithPlayer} • Fan ${hm.fanbaseScore}%", style = MaterialTheme.typography.bodyMedium, color = WarmSandMuted)
                }
                Text(
                    text = if (isPicked) "NOMINATED" else "PICK",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isPicked) EditorialOffWhite else AntiqueGold
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Button(
        onClick = { onSubmit(selected.toList()) },
        enabled = selected.size == 2 || eligible.size < 2,
        colors = ButtonDefaults.buttonColors(containerColor = BroadcastCrimson, contentColor = EditorialOffWhite),
        modifier = Modifier.fillMaxWidth().height(50.dp)
    ) {
        Text("SEAL NOMINATIONS (${selected.size}/2)", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PoolMixerModal(
    gameState: GameState,
    onClose: () -> Unit,
    onComplete: (String, String) -> Unit
) {
    val active = gameState.housemates.filter { !it.isEvicted }
    var pickedId by remember { mutableStateOf(active.firstOrNull()?.id.orEmpty()) }

    ModalHeader("FRIDAY • JACUZZI POOL MIXER", "Vibes, Ships & Strategy", onClose)
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Choose a housemate to spend Friday night with by the glowing Garden Pool.",
        style = MaterialTheme.typography.bodyMedium,
        color = WarmSandMuted
    )
    Spacer(modifier = Modifier.height(10.dp))

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.height(200.dp)
    ) {
        items(active) { hm ->
            val isSelected = hm.id == pickedId
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) PoolTeal.copy(alpha = 0.55f) else ObsidianCard)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) PoolShimmer else ObsidianBorder,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { pickedId = hm.id }
                    .padding(10.dp)
            ) {
                Text("${hm.name} (\"${hm.nickname}\")", style = MaterialTheme.typography.titleMedium, color = EditorialOffWhite)
                Text("Rel ${hm.relationshipWithPlayer}", style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = { if (pickedId.isNotEmpty()) onComplete(pickedId, "Flirt") },
            colors = ButtonDefaults.buttonColors(containerColor = WarmTerracotta, contentColor = EditorialOffWhite),
            modifier = Modifier.weight(1f).height(50.dp)
        ) {
            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("FLIRT / SHIP", style = MaterialTheme.typography.labelLarge)
        }
        Button(
            onClick = { if (pickedId.isNotEmpty()) onComplete(pickedId, "Strategize") },
            colors = ButtonDefaults.buttonColors(containerColor = DeepEmerald, contentColor = EditorialOffWhite),
            modifier = Modifier.weight(1f).height(50.dp)
        ) {
            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("ALLY / PLOT", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun DancePartyMiniGameModal(onClose: () -> Unit, onComplete: (Int, Int) -> Unit) {
    val totalNotes = 10
    var noteIdx by remember { mutableIntStateOf(0) }
    var hits by remember { mutableIntStateOf(0) }
    var beatY by remember { mutableFloatStateOf(0f) }
    var beatTapped by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        for (i in 0 until totalNotes) {
            noteIdx = i
            beatTapped = false
            beatY = 0f
            val steps = 32
            for (s in 1..steps) {
                delay(38L)
                beatY = s / steps.toFloat()
            }
        }
        onComplete(hits, totalNotes)
    }

    ModalHeader("SATURDAY NIGHT PARTY", "Afrobeats Rhythm Floor", onClose)
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Tap the golden DJ floor right when the Afrobeats pulse enters the Gold Ring! Beat ${noteIdx + 1}/$totalNotes",
        style = MaterialTheme.typography.bodyMedium,
        color = WarmSandMuted
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text("HITS: $hits / $totalNotes", style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
    Spacer(modifier = Modifier.height(10.dp))

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.5.dp, WarmTerracotta, RoundedCornerShape(14.dp))
            .clickable {
                if (!beatTapped && beatY in 0.62f..0.95f) {
                    beatTapped = true
                    hits++
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val targetCenter = Offset(size.width / 2f, size.height * 0.78f)
            drawCircle(
                color = AntiqueGold,
                radius = 44f,
                center = targetCenter,
                style = Stroke(width = 4f)
            )
            val noteCenter = Offset(size.width / 2f, size.height * beatY)
            drawCircle(
                color = if (beatTapped) EmeraldBright else WarmTerracotta,
                radius = 28f,
                center = noteCenter
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        ) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = AntiqueGold, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("TAP ANYWHERE ON BEAT!", style = MaterialTheme.typography.labelSmall, color = EditorialOffWhite)
        }
    }
}

@Composable
private fun LiveEvictionModal(
    modal: BroadcastModal.LiveEviction,
    gameState: GameState,
    onResolve: () -> Unit
) {
    ModalHeader("SUNDAY LIVE BROADCAST", "Chief Olamide's Eviction Reveal")
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "\"Lagos House, this is Big Brother. Tonight, one housemate leaves the mansion immediately. Viewers and housemates have voted.\"",
        style = MaterialTheme.typography.bodyLarge,
        color = EditorialOffWhite
    )
    Spacer(modifier = Modifier.height(12.dp))
    Text("UP FOR EVICTION:", style = MaterialTheme.typography.labelSmall, color = BroadcastCrimson)
    Spacer(modifier = Modifier.height(8.dp))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        modal.nominees.forEach { hm ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text("${hm.name} (\"${hm.nickname}\")", style = MaterialTheme.typography.titleMedium, color = EditorialOffWhite)
                    Text(hm.archetype.title, style = MaterialTheme.typography.bodyMedium, color = WarmSandMuted)
                }
                Text("FAN ${hm.fanbaseScore}%", style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
            }
        }
        if (modal.playerNominated) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DiaryCrimson.copy(alpha = 0.55f))
                    .border(1.5.dp, BroadcastCrimson, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Column {
                    Text("${gameState.player.name} (YOU)", style = MaterialTheme.typography.titleMedium, color = EditorialOffWhite)
                    Text("On the Eviction Block!", style = MaterialTheme.typography.bodyMedium, color = WarmSandMuted)
                }
                Text("FAN ${gameState.player.fanbase}%", style = MaterialTheme.typography.labelLarge, color = AntiqueGold)
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    Button(
        onClick = onResolve,
        colors = ButtonDefaults.buttonColors(containerColor = BroadcastCrimson, contentColor = EditorialOffWhite),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("open_eviction_envelope")
    ) {
        Text("OPEN SEALED ENVELOPE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CastDirectoryModal(gameState: GameState, onClose: () -> Unit) {
    ModalHeader("HOUSEMATES & ALLIANCES", "Week ${gameState.week} Cast Status", onClose)
    Spacer(modifier = Modifier.height(10.dp))
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.height(360.dp)
    ) {
        items(gameState.housemates) { hm ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (hm.isEvicted) Obsidian else ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${hm.name} (\"${hm.nickname}\")",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (hm.isEvicted) WarmSandMuted else EditorialOffWhite
                    )
                    val tag = when {
                        hm.isEvicted -> "EVICTED"
                        hm.isHoH -> "HoH"
                        hm.isDeputy -> "DEPUTY"
                        hm.isShip -> "SHIP ♥"
                        hm.isAllied -> "ALLY ★"
                        else -> hm.currentRoom.camCode
                    }
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hm.isEvicted) BroadcastCrimson else AntiqueGold
                    )
                }
                Text(
                    text = "${hm.archetype.title} • ${hm.mood.label} • Fanbase ${hm.fanbaseScore}%",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmSandMuted
                )
                if (!hm.isEvicted) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val normRel = ((hm.relationshipWithPlayer + 100) / 200f).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { normRel },
                        color = if (hm.relationshipWithPlayer >= 0) EmeraldBright else BroadcastCrimson,
                        trackColor = Obsidian,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun NaijaTrendsModal(gameState: GameState, onClose: () -> Unit) {
    ModalHeader("#NAIJATRENDS LIVE", "Social Media Pulse", onClose)
    Spacer(modifier = Modifier.height(10.dp))
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.height(360.dp)
    ) {
        items(gameState.naijaTrends) { post ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${post.displayName} ${post.handle}", style = MaterialTheme.typography.titleMedium, color = AntiqueGold)
                    Text(post.timeAgo, style = MaterialTheme.typography.labelSmall, color = WarmSandMuted)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(post.body, style = MaterialTheme.typography.bodyLarge, color = EditorialOffWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(post.hashtag, style = MaterialTheme.typography.labelSmall, color = PoolShimmer)
                    Text("♥ ${post.likes}", style = MaterialTheme.typography.labelSmall, color = WarmTerracotta)
                }
            }
        }
    }
}

@Composable
private fun SeasonEndModal(modal: BroadcastModal.SeasonEnd, onExitToLobby: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(8.dp)
    ) {
        Icon(
            imageVector = if (modal.wonSeason) Icons.Filled.Star else Icons.Filled.Warning,
            contentDescription = null,
            tint = if (modal.wonSeason) AntiqueGold else BroadcastCrimson,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = modal.headline,
            style = MaterialTheme.typography.headlineMedium,
            color = if (modal.wonSeason) AntiqueGold else EditorialOffWhite,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = modal.summary,
            style = MaterialTheme.typography.bodyLarge,
            color = WarmSandMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        OutlinedButton(
            onClick = onExitToLobby,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text("RETURN TO CASTING LOBBY", style = MaterialTheme.typography.titleMedium, color = AntiqueGold)
        }
    }
}
