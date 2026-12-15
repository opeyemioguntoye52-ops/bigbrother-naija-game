package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.Archetype
import com.example.model.DayOfWeek
import com.example.model.GameState
import com.example.model.Housemate
import com.example.model.MoodActivity
import com.example.model.NaijaTrendPost
import com.example.model.PlayerProfile
import com.example.model.RoomId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class GamePersistence(private val context: Context) {

    private val saveFile: File
        get() = File(context.filesDir, "lagos_house_allstars_save.json")

    fun hasSavedGame(): Boolean = saveFile.exists() && saveFile.length() > 10L

    suspend fun saveGame(state: GameState) = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject().apply {
                put("season", state.season)
                put("week", state.week)
                put("day", state.day.name)
                put("wagerPassed", state.wagerPassed)
                put("hohPlayedThisWeek", state.hohPlayedThisWeek)
                put("kitchenDramaDoneThisWeek", state.kitchenDramaDoneThisWeek)
                put("wagerPlayedThisWeek", state.wagerPlayedThisWeek)
                put("diaryDoneThisWeek", state.diaryDoneThisWeek)
                put("poolMixerDoneThisWeek", state.poolMixerDoneThisWeek)
                put("partyPlayedThisWeek", state.partyPlayedThisWeek)
                put("evictionDoneThisWeek", state.evictionDoneThisWeek)
                put("recentDramaSummary", state.recentDramaSummary)
                put("seasonWinnerName", state.seasonWinnerName ?: "")

                put("player", JSONObject().apply {
                    put("name", state.player.name)
                    put("archetype", state.player.archetype.name)
                    put("skinColorHex", state.player.skinColorHex)
                    put("outfitColorHex", state.player.outfitColorHex)
                    put("hairColorHex", state.player.hairColorHex)
                    put("x", state.player.x.toDouble())
                    put("y", state.player.y.toDouble())
                    put("facingAngle", state.player.facingAngle.toDouble())
                    put("fanbase", state.player.fanbase)
                    put("strikes", state.player.strikes)
                    put("isHoH", state.player.isHoH)
                    put("isDeputy", state.player.isDeputy)
                    put("isEliminated", state.player.isEliminated)
                })

                put("housemates", JSONArray().apply {
                    state.housemates.forEach { hm ->
                        put(JSONObject().apply {
                            put("id", hm.id)
                            put("name", hm.name)
                            put("nickname", hm.nickname)
                            put("archetype", hm.archetype.name)
                            put("bio", hm.bio)
                            put("skinColorHex", hm.skinColorHex)
                            put("outfitColorHex", hm.outfitColorHex)
                            put("hairColorHex", hm.hairColorHex)
                            put("x", hm.x.toDouble())
                            put("y", hm.y.toDouble())
                            put("targetX", hm.targetX.toDouble())
                            put("targetY", hm.targetY.toDouble())
                            put("facingAngle", hm.facingAngle.toDouble())
                            put("currentRoom", hm.currentRoom.name)
                            put("mood", hm.mood.name)
                            put("relationshipWithPlayer", hm.relationshipWithPlayer)
                            put("fanbaseScore", hm.fanbaseScore)
                            put("strikes", hm.strikes)
                            put("isHoH", hm.isHoH)
                            put("isDeputy", hm.isDeputy)
                            put("isEvicted", hm.isEvicted)
                            put("isAllied", hm.isAllied)
                            put("isShip", hm.isShip)
                        })
                    }
                })

                put("nominatedIds", JSONArray(state.nominatedIds))
                put("tickerHeadlines", JSONArray(state.tickerHeadlines))
                put("naijaTrends", JSONArray().apply {
                    state.naijaTrends.forEach { post ->
                        put(JSONObject().apply {
                            put("id", post.id)
                            put("handle", post.handle)
                            put("displayName", post.displayName)
                            put("body", post.body)
                            put("hashtag", post.hashtag)
                            put("likes", post.likes)
                            put("timeAgo", post.timeAgo)
                        })
                    }
                })
            }

            val tmp = File(context.filesDir, "lagos_house_allstars_save.tmp")
            tmp.writeText(root.toString())
            tmp.renameTo(saveFile)
        } catch (e: Exception) {
            Log.e("GamePersistence", "Failed to auto-save game state", e)
        }
    }

    suspend fun loadGame(): GameState? = withContext(Dispatchers.IO) {
        if (!hasSavedGame()) return@withContext null
        try {
            val root = JSONObject(saveFile.readText())
            val pObj = root.getJSONObject("player")
            val player = PlayerProfile(
                name = pObj.getString("name"),
                archetype = Archetype.valueOf(pObj.getString("archetype")),
                skinColorHex = pObj.getLong("skinColorHex"),
                outfitColorHex = pObj.getLong("outfitColorHex"),
                hairColorHex = pObj.getLong("hairColorHex"),
                x = pObj.getDouble("x").toFloat(),
                y = pObj.getDouble("y").toFloat(),
                facingAngle = pObj.optDouble("facingAngle", 0.0).toFloat(),
                fanbase = pObj.getInt("fanbase"),
                strikes = pObj.getInt("strikes"),
                isHoH = pObj.getBoolean("isHoH"),
                isDeputy = pObj.getBoolean("isDeputy"),
                isEliminated = pObj.getBoolean("isEliminated")
            )

            val hmArr = root.getJSONArray("housemates")
            val housemates = (0 until hmArr.length()).map { i ->
                val obj = hmArr.getJSONObject(i)
                Housemate(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    nickname = obj.getString("nickname"),
                    archetype = Archetype.valueOf(obj.getString("archetype")),
                    bio = obj.getString("bio"),
                    skinColorHex = obj.getLong("skinColorHex"),
                    outfitColorHex = obj.getLong("outfitColorHex"),
                    hairColorHex = obj.getLong("hairColorHex"),
                    x = obj.getDouble("x").toFloat(),
                    y = obj.getDouble("y").toFloat(),
                    targetX = obj.getDouble("targetX").toFloat(),
                    targetY = obj.getDouble("targetY").toFloat(),
                    facingAngle = obj.optDouble("facingAngle", 0.0).toFloat(),
                    currentRoom = RoomId.valueOf(obj.getString("currentRoom")),
                    mood = MoodActivity.valueOf(obj.getString("mood")),
                    relationshipWithPlayer = obj.getInt("relationshipWithPlayer"),
                    fanbaseScore = obj.getInt("fanbaseScore"),
                    strikes = obj.getInt("strikes"),
                    isHoH = obj.getBoolean("isHoH"),
                    isDeputy = obj.getBoolean("isDeputy"),
                    isEvicted = obj.getBoolean("isEvicted"),
                    isAllied = obj.getBoolean("isAllied"),
                    isShip = obj.getBoolean("isShip")
                )
            }

            val nomArr = root.getJSONArray("nominatedIds")
            val nominatedIds = (0 until nomArr.length()).map { nomArr.getString(it) }

            val tickArr = root.getJSONArray("tickerHeadlines")
            val tickerHeadlines = (0 until tickArr.length()).map { tickArr.getString(it) }

            val trendsArr = root.getJSONArray("naijaTrends")
            val trends = (0 until trendsArr.length()).map { i ->
                val t = trendsArr.getJSONObject(i)
                NaijaTrendPost(
                    id = t.getString("id"),
                    handle = t.getString("handle"),
                    displayName = t.getString("displayName"),
                    body = t.getString("body"),
                    hashtag = t.getString("hashtag"),
                    likes = t.getInt("likes"),
                    timeAgo = t.getString("timeAgo")
                )
            }

            val winnerRaw = root.optString("seasonWinnerName", "")
            GameState(
                season = root.getInt("season"),
                week = root.getInt("week"),
                day = DayOfWeek.valueOf(root.getString("day")),
                player = player,
                housemates = housemates,
                nominatedIds = nominatedIds,
                wagerPassed = root.getBoolean("wagerPassed"),
                hohPlayedThisWeek = root.getBoolean("hohPlayedThisWeek"),
                kitchenDramaDoneThisWeek = root.getBoolean("kitchenDramaDoneThisWeek"),
                wagerPlayedThisWeek = root.getBoolean("wagerPlayedThisWeek"),
                diaryDoneThisWeek = root.getBoolean("diaryDoneThisWeek"),
                poolMixerDoneThisWeek = root.getBoolean("poolMixerDoneThisWeek"),
                partyPlayedThisWeek = root.getBoolean("partyPlayedThisWeek"),
                evictionDoneThisWeek = root.getBoolean("evictionDoneThisWeek"),
                tickerHeadlines = tickerHeadlines,
                naijaTrends = trends,
                recentDramaSummary = root.optString("recentDramaSummary", ""),
                seasonWinnerName = winnerRaw.ifBlank { null }
            )
        } catch (e: Exception) {
            Log.e("GamePersistence", "Failed to load saved game", e)
            null
        }
    }

    suspend fun clearSave() = withContext(Dispatchers.IO) {
        runCatching { saveFile.delete() }
    }
}
