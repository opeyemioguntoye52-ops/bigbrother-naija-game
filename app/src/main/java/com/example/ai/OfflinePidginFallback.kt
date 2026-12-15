package com.example.ai

import com.example.model.ActiveDialogue
import com.example.model.Archetype
import com.example.model.DayOfWeek
import com.example.model.DialogueOption
import com.example.model.Housemate
import com.example.model.MoodActivity
import com.example.model.NaijaTrendPost
import com.example.model.RoomId

object OfflinePidginFallback {

    fun buildNpcDialogue(
        npc: Housemate,
        playerName: String,
        room: RoomId,
        day: DayOfWeek,
        notice: String? = null
    ): ActiveDialogue {
        val opening = when {
            room == RoomId.KITCHEN && (npc.mood == MoodActivity.ARGUING || npc.mood == MoodActivity.COOKING) ->
                "Ah $playerName, thank God you enter kitchen! Somebody don finish the plantain wey I keep for dinner and nobody wan talk truth. Abi you see who carry am?"
            npc.archetype == Archetype.STRATEGIST ->
                "Shhh, come close $playerName. Look around this ${room.displayName}—people dey smile for camera, but Sunday eviction list go shock plenty people this week."
            npc.archetype == Archetype.LOVERBOY ->
                "Omo $playerName, your aura today loud pass studio speakers! Come join me vibe small—no be every time we go dey calculate votes for ${day.displayName}."
            npc.archetype == Archetype.HOT_TEMPERED ->
                "Abeg $playerName no vex me this afternoon! Some housemates feel say because dem dey smile, dem fit step on my toes inside this Lagos mansion."
            npc.archetype == Archetype.CLOUT_CHASER ->
                "Chai $playerName! Look up, red light dey blink on ${room.camCode}! If we drop one hot gist right now, NaijaTrends go scatter before midnight!"
            else ->
                "My person $playerName, how body? Make we keep peace for this house today o—Biggie no dey joke with Strikes this season."
        }

        val options = listOf(
            DialogueOption(
                label = "Hold my back, let's lock in a tight alliance.",
                tone = "Strategic",
                relationshipDelta = 18,
                fanbaseDelta = 3,
                strikeRisk = false,
                npcReply = "Now you dey talk like proper All-Star! My vote dey safe with you as long as you no cast my name for Diary Room.",
                newsHeadline = "WHISPERS: $playerName and ${npc.nickname} spotted sealing a quiet pact in ${room.displayName}."
            ),
            DialogueOption(
                label = "No dulling! Let's give viewers premium Lagos cruise & drama.",
                tone = "Bold / Viral",
                relationshipDelta = -4,
                fanbaseDelta = 8,
                strikeRisk = npc.archetype == Archetype.HOT_TEMPERED,
                npcReply = if (npc.archetype == Archetype.HOT_TEMPERED) {
                    "Eh?! Na me you dey try use catch cruise?! Watch your mouth before Biggie call both of us!"
                } else {
                    "Haha! You sabi the show business! Fans outside go definitely clip that one for tonight's highlight!"
                },
                newsHeadline = "SPOTTED: $playerName stirs up spicy banter with ${npc.nickname} on ${room.camCode}!"
            ),
            DialogueOption(
                label = "Calm down, make we just enjoy the moment and stay focused.",
                tone = "Diplomatic",
                relationshipDelta = 10,
                fanbaseDelta = 4,
                strikeRisk = false,
                npcReply = "True talk, $playerName. Patience na the real currency for Lagos House. Respect!",
                newsHeadline = "COOL HEADS: $playerName keeps the peace with ${npc.nickname} ahead of Sunday."
            )
        )

        return ActiveDialogue(
            speakerId = npc.id,
            speakerName = "${npc.name} (\"${npc.nickname}\")",
            speakerRole = "${npc.archetype.title} • Rel ${npc.relationshipWithPlayer}",
            speakerArchetype = npc.archetype,
            roomName = room.displayName,
            openingLine = opening,
            options = options,
            sourceLabel = "OFFLINE SCRIPT",
            isDiarySession = false,
            aiNotice = notice
        )
    }

    fun buildDiarySession(
        playerName: String,
        week: Int,
        fanbase: Int,
        strikes: Int,
        notice: String? = null
    ): ActiveDialogue {
        val opening = "$playerName, welcome to the Diary Room. We are in Week $week, your fanbase stands at $fanbase%, and you have $strikes strike(s). Speak freely: who in this house is playing the fakest game?"
        val options = listOf(
            DialogueOption(
                label = "Biggie, half the Lounge is smiling with snakes—I'm here to win.",
                tone = "Unfiltered",
                relationshipDelta = 0,
                fanbaseDelta = 7,
                strikeRisk = false,
                npcReply = "Biggie notes your honesty, $playerName. Viewers appreciate housemates who stand on business.",
                newsHeadline = "DIARY ROOM: $playerName drops bold truth bombs to Biggie!"
            ),
            DialogueOption(
                label = "Biggie, I'm protecting my real allies and keeping peace in the kitchen.",
                tone = "Loyal",
                relationshipDelta = 6,
                fanbaseDelta = 4,
                strikeRisk = false,
                npcReply = "Loyalty is rare in Lagos House, $playerName. Let us see if your allies protect you on Sunday.",
                newsHeadline = "DIARY ROOM: $playerName vows loyalty to core housemates."
            ),
            DialogueOption(
                label = "Honestly Biggie, the vibes are immaculate—I'm enjoying every cruise!",
                tone = "Charismatic",
                relationshipDelta = 4,
                fanbaseDelta = 6,
                strikeRisk = false,
                npcReply = "Enjoy the mansion while it lasts, $playerName. The game changes in one Sunday night.",
                newsHeadline = "DIARY ROOM: $playerName charms Biggie with pure Lagos energy."
            )
        )
        return ActiveDialogue(
            speakerId = "biggie",
            speakerName = "BIGGIE",
            speakerRole = "Voice of Lagos House • Confidential",
            speakerArchetype = null,
            roomName = "DIARY ROOM",
            openingLine = opening,
            options = options,
            sourceLabel = "OFFLINE SCRIPT",
            isDiarySession = true,
            aiNotice = notice
        )
    }

    fun buildFallbackTrends(eventSummary: String, playerName: String): List<NaijaTrendPost> = listOf(
        NaijaTrendPost(
            id = "ft_${System.currentTimeMillis()}_1",
            handle = "@NaijaGistHQ",
            displayName = "Naija Gist HQ",
            body = "$eventSummary — $playerName no come Lagos House to play hide and seek o! 😂🔥",
            hashtag = "#LagosHouseAllStars",
            likes = (1200..4900).random(),
            timeAgo = "Just now"
        ),
        NaijaTrendPost(
            id = "ft_${System.currentTimeMillis()}_2",
            handle = "@CruiseControllerNG",
            displayName = "Cruise Controller",
            body = "The camera work on this episode deserve award! Make nobody evict $playerName yet abeg 🙏✨",
            hashtag = "#NaijaTrends",
            likes = (850..3200).random(),
            timeAgo = "1m"
        )
    )
}
