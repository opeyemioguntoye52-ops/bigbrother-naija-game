package com.example.viewmodel

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiBroadcastService
import com.example.data.CastCatalog
import com.example.data.GamePersistence
import com.example.data.InteractiveProp
import com.example.data.InteractivePropType
import com.example.data.MansionMap
import com.example.model.ActiveDialogue
import com.example.model.Archetype
import com.example.model.DayOfWeek
import com.example.model.DialogueOption
import com.example.model.GameState
import com.example.model.Housemate
import com.example.model.MoodActivity
import com.example.model.NaijaTrendPost
import com.example.model.RoomId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

sealed interface BroadcastModal {
    data object CastDirectory : BroadcastModal
    data object NaijaTrendsFeed : BroadcastModal
    data object HoHChallenge : BroadcastModal
    data object PickDeputy : BroadcastModal
    data object KitchenDrama : BroadcastModal
    data object WagerChallenge : BroadcastModal
    data object Nominations : BroadcastModal
    data object PoolMixer : BroadcastModal
    data object DanceParty : BroadcastModal
    data class LiveEviction(
        val nominees: List<Housemate>,
        val playerNominated: Boolean
    ) : BroadcastModal
    data class SeasonEnd(
        val wonSeason: Boolean,
        val headline: String,
        val summary: String
    ) : BroadcastModal
}

data class ProximityContext(
    val nearestNpc: Housemate? = null,
    val nearestProp: InteractiveProp? = null,
    val nearLockedHoHDoor: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val persistence = GamePersistence(application.applicationContext)
    private val geminiService = GeminiBroadcastService()

    private val _hasSavedGame = MutableStateFlow(persistence.hasSavedGame())
    val hasSavedGame: StateFlow<Boolean> = _hasSavedGame.asStateFlow()

    private val _gameState = MutableStateFlow<GameState?>(null)
    val gameState: StateFlow<GameState?> = _gameState.asStateFlow()

    private val _activeDialogue = MutableStateFlow<ActiveDialogue?>(null)
    val activeDialogue: StateFlow<ActiveDialogue?> = _activeDialogue.asStateFlow()

    private val _activeModal = MutableStateFlow<BroadcastModal?>(null)
    val activeModal: StateFlow<BroadcastModal?> = _activeModal.asStateFlow()

    private val _proximity = MutableStateFlow(ProximityContext())
    val proximity: StateFlow<ProximityContext> = _proximity.asStateFlow()

    private val _bannerToast = MutableStateFlow<String?>(null)
    val bannerToast: StateFlow<String?> = _bannerToast.asStateFlow()

    private var lastAutoSaveTimeMs = 0L

    fun startNewSeason(
        playerName: String,
        archetype: Archetype,
        skinColorHex: Long,
        outfitColorHex: Long
    ) {
        val fresh = CastCatalog.createNewGame(playerName, archetype, skinColorHex, outfitColorHex)
        _gameState.value = fresh
        _activeModal.value = null
        _activeDialogue.value = null
        saveNow(fresh)
    }

    fun continueSavedSeason() {
        viewModelScope.launch {
            val loaded = persistence.loadGame()
            if (loaded != null) {
                _gameState.value = loaded
                _activeModal.value = null
                _activeDialogue.value = null
            } else {
                _hasSavedGame.value = false
                showToast("No saved season found. Start a fresh cast entry!")
            }
        }
    }

    fun exitToLobby() {
        _gameState.value?.let { saveNow(it) }
        _gameState.value = null
        _hasSavedGame.value = persistence.hasSavedGame()
    }

    fun dismissToast() {
        _bannerToast.value = null
    }

    private fun showToast(msg: String) {
        _bannerToast.value = msg
    }

    fun openModal(modal: BroadcastModal) {
        _activeModal.value = modal
    }

    fun closeModal() {
        _activeModal.value = null
    }

    fun closeDialogue() {
        _activeDialogue.value = null
    }

    fun saveOnPause() {
        _gameState.value?.let { saveNow(it) }
    }

    private fun saveNow(state: GameState) {
        viewModelScope.launch {
            persistence.saveGame(state)
            _hasSavedGame.value = true
        }
    }

    fun tickSimulation(dtSec: Float, moveVector: Offset) {
        val state = _gameState.value ?: return
        if (_activeDialogue.value != null || _activeModal.value != null || state.player.isEliminated) {
            return
        }

        val clampedDt = dtSec.coerceIn(0.001f, 0.05f)
        val canEnterHoH = state.player.isHoH || state.player.isDeputy

        // 1. Move Player
        val speed = 240f
        var updatedPlayer = state.player
        if (hypot(moveVector.x, moveVector.y) > 0.05f) {
            val dx = moveVector.x * speed * clampedDt
            val dy = moveVector.y * speed * clampedDt
            val newPos = MansionMap.resolveMovement(
                currentX = updatedPlayer.x,
                currentY = updatedPlayer.y,
                dx = dx,
                dy = dy,
                radius = MansionMap.PLAYER_RADIUS,
                canEnterHoH = canEnterHoH
            )
            val angle = atan2(moveVector.y, moveVector.x)
            updatedPlayer = updatedPlayer.copy(
                x = newPos.x,
                y = newPos.y,
                facingAngle = angle
            )
        }

        // 2. Move Autonomous NPCs
        val updatedHousemates = state.housemates.map { hm ->
            if (hm.isEvicted) {
                hm
            } else {
                val distToPlayer = hypot(updatedPlayer.x - hm.x, updatedPlayer.y - hm.y)
                if (distToPlayer < 105f) {
                    // Dynamically turn to face the player when approached
                    val facePlayer = atan2(updatedPlayer.y - hm.y, updatedPlayer.x - hm.x)
                    hm.copy(facingAngle = facePlayer)
                } else if (hm.pauseSeconds > 0f) {
                    val remaining = hm.pauseSeconds - clampedDt
                    if (remaining <= 0f) {
                        // Pick a new room waypoint (party days bias toward Garden)
                        val nextRoom = pickNextNpcRoom(state.day, hm)
                        val waypoints = MansionMap.npcWaypoints[nextRoom]
                            ?: MansionMap.npcWaypoints.getValue(RoomId.LOUNGE)
                        val wp = waypoints[Random.nextInt(waypoints.size)]
                        val nextMood = pickMoodForRoom(nextRoom, state.day, hm.archetype)
                        hm.copy(
                            targetX = wp.x + Random.nextFloat() * 36f - 18f,
                            targetY = wp.y + Random.nextFloat() * 36f - 18f,
                            pauseSeconds = 0f,
                            mood = nextMood
                        )
                    } else {
                        hm.copy(pauseSeconds = remaining)
                    }
                } else {
                    val dx = hm.targetX - hm.x
                    val dy = hm.targetY - hm.y
                    val dist = hypot(dx, dy)
                    if (dist < 10f) {
                        hm.copy(
                            pauseSeconds = 2.4f + Random.nextFloat() * 3.5f,
                            currentRoom = MansionMap.roomAt(hm.x, hm.y)
                        )
                    } else {
                        val npcSpeed = 72f
                        val step = npcSpeed * clampedDt
                        val vx = (dx / dist) * step
                        val vy = (dy / dist) * step
                        val resolved = MansionMap.resolveMovement(
                            currentX = hm.x,
                            currentY = hm.y,
                            dx = vx,
                            dy = vy,
                            radius = MansionMap.PLAYER_RADIUS,
                            canEnterHoH = hm.isHoH || hm.isDeputy
                        )
                        val stuck = hypot(resolved.x - hm.x, resolved.y - hm.y) < 0.25f
                        if (stuck) {
                            hm.copy(pauseSeconds = 1.4f)
                        } else {
                            hm.copy(
                                x = resolved.x,
                                y = resolved.y,
                                facingAngle = atan2(dy, dx),
                                currentRoom = MansionMap.roomAt(resolved.x, resolved.y)
                            )
                        }
                    }
                }
            }
        }

        // 3. Compute Proximity Targets
        val nearestNpc = updatedHousemates
            .filter { !it.isEvicted }
            .minByOrNull { hypot(it.x - updatedPlayer.x, it.y - updatedPlayer.y) }
            ?.takeIf { hypot(it.x - updatedPlayer.x, it.y - updatedPlayer.y) <= 95f }

        val nearestProp = MansionMap.interactiveProps
            .minByOrNull { hypot(it.x - updatedPlayer.x, it.y - updatedPlayer.y) }
            ?.takeIf { hypot(it.x - updatedPlayer.x, it.y - updatedPlayer.y) <= it.radius }

        val gateCenter = MansionMap.hohDoorGate.center
        val nearLockedHoH = !canEnterHoH &&
            hypot(gateCenter.x - updatedPlayer.x, gateCenter.y - updatedPlayer.y) <= 85f

        _proximity.value = ProximityContext(
            nearestNpc = nearestNpc,
            nearestProp = nearestProp,
            nearLockedHoHDoor = nearLockedHoH
        )

        val nextState = state.copy(player = updatedPlayer, housemates = updatedHousemates)
        _gameState.value = nextState

        val now = System.currentTimeMillis()
        if (now - lastAutoSaveTimeMs > 6000L) {
            lastAutoSaveTimeMs = now
            saveNow(nextState)
        }
    }

    private fun pickNextNpcRoom(day: DayOfWeek, hm: Housemate): RoomId {
        if (day == DayOfWeek.FRIDAY || day == DayOfWeek.SATURDAY) {
            return if (Random.nextFloat() < 0.72f) RoomId.GARDEN else RoomId.KITCHEN
        }
        if (day == DayOfWeek.TUESDAY && hm.archetype == Archetype.HOT_TEMPERED) {
            return RoomId.KITCHEN
        }
        return listOf(RoomId.LOUNGE, RoomId.KITCHEN, RoomId.GARDEN).random()
    }

    private fun pickMoodForRoom(room: RoomId, day: DayOfWeek, archetype: Archetype): MoodActivity {
        if (day == DayOfWeek.SATURDAY && room == RoomId.GARDEN) return MoodActivity.DANCING
        return when (room) {
            RoomId.KITCHEN -> when (archetype) {
                Archetype.HOT_TEMPERED -> if (Random.nextBoolean()) MoodActivity.ARGUING else MoodActivity.COOKING
                Archetype.CLOUT_CHASER -> MoodActivity.GOSSIPING
                else -> MoodActivity.COOKING
            }
            RoomId.GARDEN -> when (archetype) {
                Archetype.LOVERBOY -> MoodActivity.FLIRTING
                Archetype.CLOUT_CHASER -> MoodActivity.DANCING
                else -> MoodActivity.CHILLING
            }
            else -> when (archetype) {
                Archetype.STRATEGIST -> MoodActivity.SCHEMING
                Archetype.CLOUT_CHASER -> MoodActivity.GOSSIPING
                Archetype.LOVERBOY -> MoodActivity.FLIRTING
                else -> MoodActivity.CHILLING
            }
        }
    }

    fun triggerContextAction() {
        val state = _gameState.value ?: return
        val prox = _proximity.value

        if (prox.nearLockedHoHDoor) {
            showToast("HoH Luxury Suite is locked! Win Monday's HoH Arena or get picked as Deputy.")
            return
        }

        // Prioritize mission-critical prop if standing right on it, else nearest NPC
        val prop = prox.nearestProp
        if (prop != null && isPropMissionActive(prop.type, state)) {
            handlePropInteraction(prop.type, state)
            return
        }

        val npc = prox.nearestNpc
        if (npc != null) {
            startNpcConversation(npc, state)
            return
        }

        if (prop != null) {
            handlePropInteraction(prop.type, state)
        }
    }

    fun isPropMissionActive(type: InteractivePropType, state: GameState): Boolean = when (type) {
        InteractivePropType.HOH_PODIUM -> state.day == DayOfWeek.MONDAY && !state.hohPlayedThisWeek
        InteractivePropType.KITCHEN_ISLAND -> state.day == DayOfWeek.TUESDAY && !state.kitchenDramaDoneThisWeek
        InteractivePropType.WAGER_BOARD -> state.day == DayOfWeek.WEDNESDAY && !state.wagerPlayedThisWeek
        InteractivePropType.DIARY_CHAIR -> state.day == DayOfWeek.THURSDAY && !state.diaryDoneThisWeek
        InteractivePropType.POOL_BAR -> state.day == DayOfWeek.FRIDAY && !state.poolMixerDoneThisWeek
        InteractivePropType.DJ_STAGE -> state.day == DayOfWeek.SATURDAY && !state.partyPlayedThisWeek
        InteractivePropType.EVICTION_STAGE -> state.day == DayOfWeek.SUNDAY && !state.evictionDoneThisWeek
    }

    fun missionPropForDay(state: GameState): InteractivePropType? = when (state.day) {
        DayOfWeek.MONDAY -> if (!state.hohPlayedThisWeek) InteractivePropType.HOH_PODIUM else null
        DayOfWeek.TUESDAY -> if (!state.kitchenDramaDoneThisWeek) InteractivePropType.KITCHEN_ISLAND else null
        DayOfWeek.WEDNESDAY -> if (!state.wagerPlayedThisWeek) InteractivePropType.WAGER_BOARD else null
        DayOfWeek.THURSDAY -> if (!state.diaryDoneThisWeek) InteractivePropType.DIARY_CHAIR else null
        DayOfWeek.FRIDAY -> if (!state.poolMixerDoneThisWeek) InteractivePropType.POOL_BAR else null
        DayOfWeek.SATURDAY -> if (!state.partyPlayedThisWeek) InteractivePropType.DJ_STAGE else null
        DayOfWeek.SUNDAY -> if (!state.evictionDoneThisWeek) InteractivePropType.EVICTION_STAGE else null
    }

    private fun handlePropInteraction(type: InteractivePropType, state: GameState) {
        when (type) {
            InteractivePropType.HOH_PODIUM -> {
                if (state.day == DayOfWeek.MONDAY && !state.hohPlayedThisWeek) {
                    _activeModal.value = BroadcastModal.HoHChallenge
                } else {
                    showToast("HoH Arena opens every Monday! Current HoH: ${currentHoHName(state)}.")
                }
            }
            InteractivePropType.KITCHEN_ISLAND -> {
                if (state.day == DayOfWeek.TUESDAY && !state.kitchenDramaDoneThisWeek) {
                    _activeModal.value = BroadcastModal.KitchenDrama
                } else {
                    showToast("Kitchen smells like smoky Jollof! Talk to housemates nearby for gist.")
                }
            }
            InteractivePropType.WAGER_BOARD -> {
                if (state.day == DayOfWeek.WEDNESDAY && !state.wagerPlayedThisWeek) {
                    _activeModal.value = BroadcastModal.WagerChallenge
                } else {
                    showToast("Weekly Wager Task runs every Wednesday.")
                }
            }
            InteractivePropType.DIARY_CHAIR -> {
                startDiarySession(state)
            }
            InteractivePropType.POOL_BAR -> {
                if (state.day == DayOfWeek.FRIDAY && !state.poolMixerDoneThisWeek) {
                    _activeModal.value = BroadcastModal.PoolMixer
                } else {
                    showToast("Friday Night Jacuzzi Pool Mixer pops off every Friday!")
                }
            }
            InteractivePropType.DJ_STAGE -> {
                if (state.day == DayOfWeek.SATURDAY && !state.partyPlayedThisWeek) {
                    _activeModal.value = BroadcastModal.DanceParty
                } else {
                    showToast("DJ decks are waiting for Saturday Night Party!")
                }
            }
            InteractivePropType.EVICTION_STAGE -> {
                if (state.day == DayOfWeek.SUNDAY && !state.evictionDoneThisWeek) {
                    launchLiveEviction(state)
                } else {
                    showToast("Live Eviction Broadcast goes live every Sunday night.")
                }
            }
        }
    }

    private fun currentHoHName(state: GameState): String {
        if (state.player.isHoH) return state.player.name
        return state.housemates.firstOrNull { it.isHoH }?.nickname ?: "Unclaimed"
    }

    fun startNpcConversation(npc: Housemate, providedState: GameState? = null) {
        val state = providedState ?: _gameState.value ?: return
        val room = MansionMap.roomAt(state.player.x, state.player.y)
        _activeDialogue.value = ActiveDialogue(
            speakerId = npc.id,
            speakerName = "${npc.name} (\"${npc.nickname}\")",
            speakerRole = "${npc.archetype.title} • Rel ${npc.relationshipWithPlayer}",
            speakerArchetype = npc.archetype,
            roomName = room.displayName,
            openingLine = "Tuning into ${room.camCode} microphone...",
            options = emptyList(),
            sourceLabel = "CONNECTING...",
            isDiarySession = false,
            isLoading = true
        )
        viewModelScope.launch {
            val generated = geminiService.generateNpcConversation(npc, state, room)
            _activeDialogue.value = generated
        }
    }

    private fun startDiarySession(state: GameState) {
        _activeDialogue.value = ActiveDialogue(
            speakerId = "biggie",
            speakerName = "BIGGIE",
            speakerRole = "Voice of Lagos House • Confidential",
            speakerArchetype = null,
            roomName = "DIARY ROOM",
            openingLine = "${state.player.name}, adjust your microphone. Biggie is listening...",
            options = emptyList(),
            sourceLabel = "CONNECTING...",
            isDiarySession = true,
            isLoading = true
        )
        viewModelScope.launch {
            val generated = geminiService.generateDiarySession(state)
            _activeDialogue.value = generated
        }
    }

    fun selectDialogueOption(option: DialogueOption) {
        val current = _activeDialogue.value ?: return
        val state = _gameState.value ?: return

        val archFanBonus = when (state.player.archetype) {
            Archetype.CLOUT_CHASER -> 2
            Archetype.LOVERBOY -> 1
            else -> 0
        }
        val actualFanDelta = option.fanbaseDelta + if (option.fanbaseDelta > 0) archFanBonus else 0
        val newStrikes = if (option.strikeRisk) (state.player.strikes + 1).coerceAtMost(3) else state.player.strikes
        val newFanbase = (state.player.fanbase + actualFanDelta).coerceIn(0, 100)

        val updatedHousemates = if (!current.isDiarySession) {
            state.housemates.map { hm ->
                if (hm.id == current.speakerId) {
                    val peaceOffset = if (state.player.archetype == Archetype.PEACEMAKER && option.relationshipDelta < 0) 4 else 0
                    val nextRel = (hm.relationshipWithPlayer + option.relationshipDelta + peaceOffset).coerceIn(-100, 100)
                    hm.copy(
                        relationshipWithPlayer = nextRel,
                        isAllied = hm.isAllied || nextRel >= 45,
                        isShip = hm.isShip || (nextRel >= 60 && hm.archetype == Archetype.LOVERBOY)
                    )
                } else hm
            }
        } else {
            state.housemates
        }

        val deltaSummary = buildString {
            if (!current.isDiarySession && option.relationshipDelta != 0) {
                val sign = if (option.relationshipDelta > 0) "+" else ""
                append("Relationship $sign${option.relationshipDelta}  •  ")
            }
            val fSign = if (actualFanDelta >= 0) "+" else ""
            append("Fanbase $fSign$actualFanDelta%")
            if (option.strikeRisk) append("  •  ⚠ BIGGIE STRIKE!")
        }

        _activeDialogue.value = current.copy(
            selectedReply = option.npcReply,
            selectedDeltaSummary = deltaSummary
        )

        val updatedState = state.copy(
            player = state.player.copy(
                fanbase = newFanbase,
                strikes = newStrikes
            ),
            housemates = updatedHousemates,
            recentDramaSummary = option.newsHeadline,
            tickerHeadlines = (listOf(option.newsHeadline) + state.tickerHeadlines).take(8)
        )
        _gameState.value = updatedState
        saveNow(updatedState)
        refreshNaijaTrends(option.newsHeadline, updatedState.player.name)

        if (newStrikes >= 3) {
            _activeDialogue.value = null
            triggerSeasonEnd(
                won = false,
                headline = "DISQUALIFIED BY BIGGIE (3/3 STRIKES)",
                summary = "Biggie summoned security to escort ${updatedState.player.name} out of Lagos House after accumulating 3 disciplinary Strikes."
            )
            return
        }

        // If Thursday Diary session finished, mark Diary done and open Nominations!
        if (current.isDiarySession && updatedState.day == DayOfWeek.THURSDAY && !updatedState.diaryDoneThisWeek) {
            // Keep reply visible; when closed, user can nominate via button or we handle in finishDialogue()
        }
    }

    fun finishDialogue() {
        val current = _activeDialogue.value
        val state = _gameState.value
        _activeDialogue.value = null
        if (current?.isDiarySession == true && state != null &&
            state.day == DayOfWeek.THURSDAY && !state.diaryDoneThisWeek && current.selectedReply != null
        ) {
            _activeModal.value = BroadcastModal.Nominations
        }
    }

    // --- MONDAY: HoH ARENA CHALLENGE ---
    fun completeHoHChallenge(score: Int) {
        val state = _gameState.value ?: return
        val playerWon = score >= 12
        if (playerWon) {
            val nextState = state.copy(
                player = state.player.copy(
                    isHoH = true,
                    isDeputy = false,
                    fanbase = (state.player.fanbase + 8).coerceAtMost(100)
                ),
                housemates = state.housemates.map { it.copy(isHoH = false, isDeputy = false) },
                hohPlayedThisWeek = true,
                recentDramaSummary = "${state.player.name} crushed the HoH Arena ($score pts) and claimed the Luxury Suite!",
                tickerHeadlines = (listOf("NEW HoH: ${state.player.name} wins Head of House immunity & VIP Suite!") + state.tickerHeadlines).take(8)
            )
            _gameState.value = nextState
            saveNow(nextState)
            refreshNaijaTrends(nextState.recentDramaSummary, state.player.name)
            _activeModal.value = BroadcastModal.PickDeputy
        } else {
            val active = state.housemates.filter { !it.isEvicted }
            val winner = active.maxByOrNull { it.fanbaseScore + Random.nextInt(25) } ?: active.first()
            val deputy = active.filter { it.id != winner.id }.maxByOrNull { it.relationshipWithPlayer + Random.nextInt(20) }
            val nextState = state.copy(
                player = state.player.copy(isHoH = false, isDeputy = false),
                housemates = state.housemates.map { hm ->
                    hm.copy(
                        isHoH = hm.id == winner.id,
                        isDeputy = hm.id == deputy?.id
                    )
                },
                hohPlayedThisWeek = true,
                recentDramaSummary = "${winner.nickname} won Monday's HoH Crown and chose ${deputy?.nickname ?: "nobody"} as Deputy.",
                tickerHeadlines = (listOf("HoH RESULT: ${winner.nickname} claims HoH Suite with ${deputy?.nickname ?: "solo"} as Deputy.") + state.tickerHeadlines).take(8)
            )
            _gameState.value = nextState
            saveNow(nextState)
            _activeModal.value = null
            showToast("${winner.nickname} won HoH ($score pts wasn't enough). HoH Suite remains locked!")
        }
    }

    fun pickDeputy(housemateId: String) {
        val state = _gameState.value ?: return
        val picked = state.housemates.firstOrNull { it.id == housemateId } ?: return
        val nextState = state.copy(
            housemates = state.housemates.map { hm ->
                if (hm.id == housemateId) {
                    hm.copy(
                        isDeputy = true,
                        relationshipWithPlayer = (hm.relationshipWithPlayer + 25).coerceAtMost(100),
                        isAllied = true
                    )
                } else hm.copy(isDeputy = false)
            },
            recentDramaSummary = "${state.player.name} named ${picked.nickname} as Deputy Head of House!",
            tickerHeadlines = (listOf("VIP DUO: ${state.player.name} & Deputy ${picked.nickname} move into HoH Suite!") + state.tickerHeadlines).take(8)
        )
        _gameState.value = nextState
        saveNow(nextState)
        _activeModal.value = null
        showToast("${picked.nickname} is now your Deputy HoH! HoH Luxury Suite is unlocked.")
    }

    // --- TUESDAY: KITCHEN DRAMA ---
    fun resolveKitchenDrama(choiceIndex: Int) {
        val state = _gameState.value ?: return
        val (fanDelta, relZee, relPepper, strike, headline) = when (choiceIndex) {
            0 -> Quint(5, 16, 16, false, "PEACEMAKER: ${state.player.name} settled the Jollof war between Zee & Pepper!")
            1 -> Quint(8, 20, -18, false, "KITCHEN SIDES: ${state.player.name} backed Zee—Pepper is fuming!")
            2 -> Quint(10, -20, -15, true, "FULL WAHALA: ${state.player.name} poured fuel on the Kitchen fire! Biggie issues a Strike!")
            else -> Quint(7, -8, -8, false, "CAM-MAGNET: ${state.player.name} eavesdropped & leaked the Kitchen gist to the Lounge!")
        }
        val newStrikes = if (strike) (state.player.strikes + 1).coerceAtMost(3) else state.player.strikes
        val nextState = state.copy(
            player = state.player.copy(
                fanbase = (state.player.fanbase + fanDelta).coerceIn(0, 100),
                strikes = newStrikes
            ),
            housemates = state.housemates.map { hm ->
                when (hm.id) {
                    "hm_zainab" -> hm.copy(relationshipWithPlayer = (hm.relationshipWithPlayer + relZee).coerceIn(-100, 100))
                    "hm_kemi" -> hm.copy(relationshipWithPlayer = (hm.relationshipWithPlayer + relPepper).coerceIn(-100, 100))
                    else -> hm
                }
            },
            kitchenDramaDoneThisWeek = true,
            recentDramaSummary = headline,
            tickerHeadlines = (listOf(headline) + state.tickerHeadlines).take(8)
        )
        _gameState.value = nextState
        saveNow(nextState)
        _activeModal.value = null
        refreshNaijaTrends(headline, state.player.name)
        if (newStrikes >= 3) {
            triggerSeasonEnd(
                won = false,
                headline = "DISQUALIFIED BY BIGGIE (3/3 STRIKES)",
                summary = "Three disciplinary strikes ended ${state.player.name}'s Lagos House journey."
            )
        } else {
            showToast(headline)
        }
    }

    // --- WEDNESDAY: WAGER TASK ---
    fun completeWagerChallenge(correctCount: Int) {
        val state = _gameState.value ?: return
        val won = correctCount >= 2
        val fanDelta = if (won) 10 else -4
        val headline = if (won) {
            "WAGER WON: Housemates smashed Biggie's Wager ($correctCount/3) — 100% luxury food budget!"
        } else {
            "WAGER LOST: Only $correctCount/3 right—garri & groundnut diet this week!"
        }
        val nextState = state.copy(
            player = state.player.copy(fanbase = (state.player.fanbase + fanDelta).coerceIn(0, 100)),
            wagerPassed = won,
            wagerPlayedThisWeek = true,
            recentDramaSummary = headline,
            tickerHeadlines = (listOf(headline) + state.tickerHeadlines).take(8)
        )
        _gameState.value = nextState
        saveNow(nextState)
        _activeModal.value = null
        refreshNaijaTrends(headline, state.player.name)
        showToast(headline)
    }

    // --- THURSDAY: DIARY & NOMINATIONS ---
    fun submitNominations(selectedIds: List<String>) {
        val state = _gameState.value ?: return
        val activeNonImmune = state.housemates.filter { !it.isEvicted && !it.isHoH && !it.isDeputy }

        // Housemates also vote; low relationship / threat housemates + player's picks enter eviction block
        val voteCounts = mutableMapOf<String, Int>()
        selectedIds.forEach { voteCounts[it] = (voteCounts[it] ?: 0) + 2 }

        // NPCs cast nominations (if player isn't HoH/Deputy and has poor relationships, player can be nominated)
        var playerVotes = 0
        for (hm in state.housemates.filter { !it.isEvicted }) {
            if (!state.player.isHoH && !state.player.isDeputy && hm.relationshipWithPlayer < 0) {
                playerVotes++
            } else if (activeNonImmune.isNotEmpty()) {
                val target = activeNonImmune.filter { it.id != hm.id }.randomOrNull()
                if (target != null) {
                    voteCounts[target.id] = (voteCounts[target.id] ?: 0) + 1
                }
            }
        }

        val finalNpcNominees = voteCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(if (playerVotes >= 2 && !state.player.isHoH && !state.player.isDeputy) 2 else 3)
            .ifEmpty { activeNonImmune.take(3).map { it.id } }

        val nomIds = if (playerVotes >= 2 && !state.player.isHoH && !state.player.isDeputy) {
            finalNpcNominees + "PLAYER"
        } else {
            finalNpcNominees
        }

        val nomNames = nomIds.map { id ->
            if (id == "PLAYER") state.player.name
            else state.housemates.firstOrNull { it.id == id }?.nickname ?: id
        }
        val headline = "NOMINATIONS SEALED: ${nomNames.joinToString(", ")} are up for Sunday Eviction!"
        val nextState = state.copy(
            nominatedIds = nomIds,
            diaryDoneThisWeek = true,
            recentDramaSummary = headline,
            tickerHeadlines = (listOf(headline) + state.tickerHeadlines).take(8)
        )
        _gameState.value = nextState
        saveNow(nextState)
        _activeModal.value = null
        refreshNaijaTrends(headline, state.player.name)
        showToast("Diary Room nominations locked!")
    }

    // --- FRIDAY: POOL MIXER ---
    fun completePoolMixer(partnerId: String, mode: String) {
        val state = _gameState.value ?: return
        val partner = state.housemates.firstOrNull { it.id == partnerId } ?: return
        val loverBonus = if (state.player.archetype == Archetype.LOVERBOY && mode == "Flirt") 6 else 0
        val fanDelta = (if (mode == "Flirt") 8 else 5) + loverBonus
        val relDelta = if (mode == "Flirt") 22 else 18
        val headline = if (mode == "Flirt") {
            "POOL SHIP ALERT: ${state.player.name} & ${partner.nickname} spotted getting cozy by the Jacuzzi!"
        } else {
            "JACUZZI PACT: ${state.player.name} & ${partner.nickname} locked down votes poolside!"
        }
        val nextState = state.copy(
            player = state.player.copy(fanbase = (state.player.fanbase + fanDelta).coerceIn(0, 100)),
            housemates = state.housemates.map { hm ->
                if (hm.id == partnerId) {
                    val newRel = (hm.relationshipWithPlayer + relDelta).coerceIn(-100, 100)
                    hm.copy(
                        relationshipWithPlayer = newRel,
                        isAllied = hm.isAllied || mode == "Strategize" || newRel >= 40,
                        isShip = hm.isShip || (mode == "Flirt" && newRel >= 35)
                    )
                } else hm
            },
            poolMixerDoneThisWeek = true,
            recentDramaSummary = headline,
            tickerHeadlines = (listOf(headline) + state.tickerHeadlines).take(8)
        )
        _gameState.value = nextState
        saveNow(nextState)
        _activeModal.value = null
        refreshNaijaTrends(headline, state.player.name)
        showToast(headline)
    }

    // --- SATURDAY: NIGHT PARTY RHYTHM ---
    fun completeDanceParty(hits: Int, totalNotes: Int) {
        val state = _gameState.value ?: return
        val ratio = hits.toFloat() / totalNotes.coerceAtLeast(1)
        val fanGain = when {
            ratio >= 0.75f -> 12
            ratio >= 0.45f -> 7
            else -> 3
        }
        val headline = if (ratio >= 0.75f) {
            "SATURDAY RAVE: ${state.player.name} shut down the Garden DJ floor ($hits/$totalNotes beats)!"
        } else {
            "PARTY VIBES: ${state.player.name} danced under the Lagos lights ($hits/$totalNotes beats)."
        }
        val nextState = state.copy(
            player = state.player.copy(fanbase = (state.player.fanbase + fanGain).coerceIn(0, 100)),
            housemates = state.housemates.map { hm ->
                if (!hm.isEvicted) {
                    hm.copy(relationshipWithPlayer = (hm.relationshipWithPlayer + if (ratio >= 0.5f) 5 else 1).coerceIn(-100, 100))
                } else hm
            },
            partyPlayedThisWeek = true,
            recentDramaSummary = headline,
            tickerHeadlines = (listOf(headline) + state.tickerHeadlines).take(8)
        )
        _gameState.value = nextState
        saveNow(nextState)
        _activeModal.value = null
        refreshNaijaTrends(headline, state.player.name)
        showToast(headline)
    }

    // --- SUNDAY: LIVE EVICTION ---
    private fun launchLiveEviction(state: GameState) {
        val active = state.housemates.filter { !it.isEvicted }
        val nomIds = if (state.nominatedIds.isNotEmpty()) {
            state.nominatedIds
        } else {
            active.filter { !it.isHoH && !it.isDeputy }.sortedBy { it.fanbaseScore }.take(3).map { it.id }
        }
        val nominees = active.filter { it.id in nomIds }
        val playerNom = "PLAYER" in nomIds
        _activeModal.value = BroadcastModal.LiveEviction(nominees = nominees, playerNominated = playerNom)
    }

    fun resolveEvictionShow() {
        val state = _gameState.value ?: return
        val modal = _activeModal.value as? BroadcastModal.LiveEviction ?: return

        // Combined score: Fanbase + Housemate goodwill
        val nomineeScores = mutableListOf<Pair<String, Int>>()
        modal.nominees.forEach { hm ->
            val score = hm.fanbaseScore + (hm.relationshipWithPlayer / 4) + Random.nextInt(-8, 9)
            nomineeScores.add(hm.id to score)
        }
        if (modal.playerNominated) {
            val allies = state.housemates.count { !it.isEvicted && it.isAllied }
            val pScore = state.player.fanbase + allies * 6
            nomineeScores.add("PLAYER" to pScore)
        }

        val lowest = nomineeScores.minByOrNull { it.second }
        if (lowest?.first == "PLAYER") {
            _activeModal.value = null
            triggerSeasonEnd(
                won = false,
                headline = "EVICTED ON SUNDAY LIVE SHOW",
                summary = "Chief Olamide read the sealed envelope: ${state.player.name} received the lowest combined Fanbase & House votes in Week ${state.week}."
            )
            return
        }

        val evictedHm = state.housemates.firstOrNull { it.id == lowest?.first }
        val remainingHousemates = state.housemates.map { hm ->
            if (hm.id == evictedHm?.id) hm.copy(isEvicted = true, isHoH = false, isDeputy = false)
            else hm.copy(isHoH = false, isDeputy = false)
        }
        val activeRemaining = remainingHousemates.count { !it.isEvicted }

        val headline = if (evictedHm != null) {
            "EVICTION SHOCKER: ${evictedHm.name} (\"${evictedHm.nickname}\") has been evicted from Lagos House!"
        } else {
            "LIVE TWIST: Biggie declared a Fake Eviction Sunday — everyone stays another week!"
        }

        val nextState = state.copy(
            player = state.player.copy(
                isHoH = false,
                isDeputy = false,
                fanbase = (state.player.fanbase + 5).coerceAtMost(100)
            ),
            housemates = remainingHousemates,
            nominatedIds = emptyList(),
            evictionDoneThisWeek = true,
            recentDramaSummary = headline,
            tickerHeadlines = (listOf(headline) + state.tickerHeadlines).take(8)
        )
        _gameState.value = nextState
        saveNow(nextState)
        _activeModal.value = null
        refreshNaijaTrends(headline, state.player.name)

        // Finale check: if <= 3 housemates remain or Week 4 Sunday completed!
        if (activeRemaining <= 2 || state.week >= 4) {
            val topNpc = remainingHousemates.filter { !it.isEvicted }.maxByOrNull { it.fanbaseScore }
            val playerWins = state.player.fanbase >= (topNpc?.fanbaseScore ?: 0)
            triggerSeasonEnd(
                won = playerWins,
                headline = if (playerWins) "WINNER OF LAGOS HOUSE: ALL STARS!" else "GRAND FINALE RUNNER-UP",
                summary = if (playerWins) {
                    "Confetti rains across Lagos! ${state.player.name} (${state.player.fanbase}% Fanbase) takes home the N120 Million Grand Prize!"
                } else {
                    "${topNpc?.name ?: "A rival"} edged out the finale vote, while ${state.player.name} finishes as a fan-favorite All-Star finalist!"
                }
            )
        } else {
            showToast(headline)
        }
    }

    fun advanceToNextDay() {
        val state = _gameState.value ?: return
        val nextDay = state.day.next()
        val isNewWeek = nextDay == DayOfWeek.MONDAY
        val nextWeek = if (isNewWeek) state.week + 1 else state.week

        val nextState = state.copy(
            week = nextWeek,
            day = nextDay,
            wagerPassed = if (isNewWeek) false else state.wagerPassed,
            hohPlayedThisWeek = if (isNewWeek) false else state.hohPlayedThisWeek,
            kitchenDramaDoneThisWeek = if (isNewWeek) false else state.kitchenDramaDoneThisWeek,
            wagerPlayedThisWeek = if (isNewWeek) false else state.wagerPlayedThisWeek,
            diaryDoneThisWeek = if (isNewWeek) false else state.diaryDoneThisWeek,
            poolMixerDoneThisWeek = if (isNewWeek) false else state.poolMixerDoneThisWeek,
            partyPlayedThisWeek = if (isNewWeek) false else state.partyPlayedThisWeek,
            evictionDoneThisWeek = if (isNewWeek) false else state.evictionDoneThisWeek,
            tickerHeadlines = (listOf("DAY SHIFT: Welcome to Week $nextWeek • ${nextDay.displayName.uppercase()} — ${nextDay.broadcastTitle}") + state.tickerHeadlines).take(8)
        )
        _gameState.value = nextState
        saveNow(nextState)
        showToast("${nextDay.displayName}: ${nextDay.broadcastTitle}")
    }

    private fun triggerSeasonEnd(won: Boolean, headline: String, summary: String) {
        val state = _gameState.value
        if (state != null) {
            val endState = state.copy(
                player = state.player.copy(isEliminated = !won),
                seasonWinnerName = if (won) state.player.name else null
            )
            _gameState.value = endState
            saveNow(endState)
        }
        _activeModal.value = BroadcastModal.SeasonEnd(
            wonSeason = won,
            headline = headline,
            summary = summary
        )
    }

    private fun refreshNaijaTrends(eventSummary: String, playerName: String) {
        viewModelScope.launch {
            val newPosts = geminiService.generateNaijaTrends(eventSummary, playerName)
            val current = _gameState.value ?: return@launch
            val updated = current.copy(
                naijaTrends = (newPosts + current.naijaTrends).take(12)
            )
            _gameState.value = updated
            saveNow(updated)
        }
    }

    private data class Quint(
        val a: Int,
        val b: Int,
        val c: Int,
        val d: Boolean,
        val e: String
    )
}
