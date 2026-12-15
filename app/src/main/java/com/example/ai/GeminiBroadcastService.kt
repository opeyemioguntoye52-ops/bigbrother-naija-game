package com.example.ai

import android.util.Log
import com.example.model.ActiveDialogue
import com.example.model.DayOfWeek
import com.example.model.DialogueOption
import com.example.model.GameState
import com.example.model.Housemate
import com.example.model.NaijaTrendPost
import com.example.model.RoomId
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiBroadcast"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiBroadcastService {

    private val conversationSchema = Schema.obj(
        properties = mapOf(
            "openingLine" to Schema.string("Character's opening Nigerian English / Pidgin line (1-3 vivid sentences)"),
            "options" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string("Player dialogue choice in natural Nigerian English/Pidgin (max 14 words)"),
                        "tone" to Schema.string("Short 1-2 word tone tag e.g. Strategic, Spicy, Diplomatic"),
                        "relationshipDelta" to Schema.integer("Relationship score shift between -20 and +22"),
                        "fanbaseDelta" to Schema.integer("Fanbase score shift between -5 and +10"),
                        "strikeRisk" to Schema.boolean("True only if response risks a Biggie strike"),
                        "npcReply" to Schema.string("Character's immediate Nigerian English/Pidgin reaction (1-2 sentences)"),
                        "newsHeadline" to Schema.string("Short live TV ticker headline summarizing the exchange")
                    )
                ),
                description = "Exactly 3 distinct player dialogue choices"
            )
        )
    )

    private val trendsSchema = Schema.obj(
        properties = mapOf(
            "posts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "handle" to Schema.string("Social handle starting with @"),
                        "displayName" to Schema.string("Nigerian fan display name"),
                        "body" to Schema.string("Punchy Nigerian Twitter/X reaction in English & Pidgin"),
                        "hashtag" to Schema.string("Trending hashtag starting with #")
                    )
                ),
                description = "Exactly 2 viral fan reactions"
            )
        )
    )

    private val broadcastSystemInstruction = content {
        text(
            "You are the narrative writer for LAGOS HOUSE: ALL STARS, a high-budget Nigerian reality TV show inspired by Big Brother Naija. " +
                "Write authentic, witty, charismatic Lagos Nigerian English and natural Pidgin (words like omo, abeg, wahala, cruise, sabi, gist, dey, jollof, sharp). " +
                "Keep content entertaining, dramatic, and PG-13 broadcast safe."
        )
    }

    private fun buildConversationModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = broadcastSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = conversationSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun buildTrendsModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = broadcastSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = trendsSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryConvModel by lazy {
        buildConversationModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackConvModel by lazy {
        buildConversationModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryTrendsModel by lazy {
        buildTrendsModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackTrendsModel by lazy {
        buildTrendsModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateNpcConversation(
        npc: Housemate,
        gameState: GameState,
        room: RoomId
    ): ActiveDialogue {
        val prompt = """
            Generate a live reality TV conversation in ${room.displayName} (${room.camCode}) on Week ${gameState.week}, ${gameState.day.displayName}.
            Player: ${gameState.player.name} (Archetype: ${gameState.player.archetype.title}, Fanbase: ${gameState.player.fanbase}%, HoH: ${gameState.player.isHoH}).
            Housemate speaking: ${npc.name} aka "${npc.nickname}" (Archetype: ${npc.archetype.title}, Current Mood: ${npc.mood.label}, Relationship with player: ${npc.relationshipWithPlayer}/100, Bio: ${npc.bio}).
            Recent house context: ${gameState.recentDramaSummary}.
            Return openingLine and 3 varied player dialogue options with authentic Nigerian English & Pidgin replies.
        """.trimIndent()

        return try {
            val rawJson = runWithFallback(primaryConvModel, fallbackConvModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return OfflinePidginFallback.buildNpcDialogue(
                    npc = npc,
                    playerName = gameState.player.name,
                    room = room,
                    day = gameState.day,
                    notice = "Live AI returned empty output — switched to offline script."
                )
            }
            parseDialogueJson(
                jsonText = rawJson,
                speakerId = npc.id,
                speakerName = "${npc.name} (\"${npc.nickname}\")",
                speakerRole = "${npc.archetype.title} • Rel ${npc.relationshipWithPlayer}",
                speakerArchetype = npc.archetype,
                roomName = room.displayName,
                isDiary = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating NPC dialogue via Firebase AI", e)
            OfflinePidginFallback.buildNpcDialogue(
                npc = npc,
                playerName = gameState.player.name,
                room = room,
                day = gameState.day,
                notice = "Offline script active (${e.localizedMessage ?: "network unavailable"})."
            )
        }
    }

    suspend fun generateDiarySession(gameState: GameState): ActiveDialogue {
        val nomStatus = if (gameState.nominatedIds.isEmpty()) "none yet" else "${gameState.nominatedIds.size} nominated"
        val prompt = """
            Generate a Biggie Diary Room interrogation for ${gameState.player.name} (${gameState.player.archetype.title}) on Week ${gameState.week}, ${gameState.day.displayName}.
            Stats: Fanbase ${gameState.player.fanbase}%, Strikes ${gameState.player.strikes}/3, HoH: ${gameState.player.isHoH}, Deputy: ${gameState.player.isDeputy}, Nominations: $nomStatus.
            Recent house drama: ${gameState.recentDramaSummary}.
            Biggie speaks in commanding, dry-humored Nigerian broadcast English. Player options are bold, loyal, or strategic Nigerian English/Pidgin confessions.
        """.trimIndent()

        return try {
            val rawJson = runWithFallback(primaryConvModel, fallbackConvModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return OfflinePidginFallback.buildDiarySession(
                    playerName = gameState.player.name,
                    week = gameState.week,
                    fanbase = gameState.player.fanbase,
                    strikes = gameState.player.strikes,
                    notice = "Live AI returned empty output — switched to offline script."
                )
            }
            parseDialogueJson(
                jsonText = rawJson,
                speakerId = "biggie",
                speakerName = "BIGGIE",
                speakerRole = "Voice of Lagos House • Confidential",
                speakerArchetype = null,
                roomName = "DIARY ROOM",
                isDiary = true
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating Diary Room session via Firebase AI", e)
            OfflinePidginFallback.buildDiarySession(
                playerName = gameState.player.name,
                week = gameState.week,
                fanbase = gameState.player.fanbase,
                strikes = gameState.player.strikes,
                notice = "Offline script active (${e.localizedMessage ?: "network unavailable"})."
            )
        }
    }

    suspend fun generateNaijaTrends(
        eventSummary: String,
        playerName: String
    ): List<NaijaTrendPost> {
        val prompt = """
            Generate 2 funny, realistic Nigerian social media reactions on #NaijaTrends reacting to this Lagos House: All Stars moment:
            "$eventSummary" involving contestant $playerName.
        """.trimIndent()

        return try {
            val rawJson = runWithFallback(primaryTrendsModel, fallbackTrendsModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return OfflinePidginFallback.buildFallbackTrends(eventSummary, playerName)
            }
            val root = JSONObject(rawJson)
            val arr = root.getJSONArray("posts")
            (0 until arr.length()).map { i ->
                val p = arr.getJSONObject(i)
                NaijaTrendPost(
                    id = "ai_${System.currentTimeMillis()}_$i",
                    handle = p.getString("handle"),
                    displayName = p.getString("displayName"),
                    body = p.getString("body"),
                    hashtag = p.getString("hashtag"),
                    likes = (900..5400).random(),
                    timeAgo = "Just now"
                )
            }.ifEmpty { OfflinePidginFallback.buildFallbackTrends(eventSummary, playerName) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed generating NaijaTrends via Firebase AI", e)
            OfflinePidginFallback.buildFallbackTrends(eventSummary, playerName)
        }
    }

    private fun parseDialogueJson(
        jsonText: String,
        speakerId: String,
        speakerName: String,
        speakerRole: String,
        speakerArchetype: com.example.model.Archetype?,
        roomName: String,
        isDiary: Boolean
    ): ActiveDialogue {
        val obj = JSONObject(jsonText)
        val openingLine = obj.getString("openingLine")
        val optArr = obj.getJSONArray("options")
        val options = (0 until optArr.length()).map { i ->
            val o = optArr.getJSONObject(i)
            DialogueOption(
                label = o.getString("label"),
                tone = o.getString("tone"),
                relationshipDelta = o.getInt("relationshipDelta").coerceIn(-25, 25),
                fanbaseDelta = o.getInt("fanbaseDelta").coerceIn(-10, 12),
                strikeRisk = o.optBoolean("strikeRisk", false),
                npcReply = o.getString("npcReply"),
                newsHeadline = o.getString("newsHeadline")
            )
        }
        return ActiveDialogue(
            speakerId = speakerId,
            speakerName = speakerName,
            speakerRole = speakerRole,
            speakerArchetype = speakerArchetype,
            roomName = roomName,
            openingLine = openingLine,
            options = options,
            sourceLabel = "GEMINI LIVE AI",
            isDiarySession = isDiary
        )
    }
}
