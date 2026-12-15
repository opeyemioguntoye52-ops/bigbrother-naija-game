package com.example.model

enum class Archetype(
    val title: String,
    val badge: String,
    val description: String,
    val fanBonusLabel: String
) {
    STRATEGIST(
        title = "Strategist",
        badge = "MASTERMIND",
        description = "Calculates every vote, reads body language, and builds quiet power blocs.",
        fanBonusLabel = "+10% Nomination Influence"
    ),
    LOVERBOY(
        title = "Loverboy",
        badge = "HEARTTHROB",
        description = "Charms the house with smooth vibes, late-night pool talks, and viral ships.",
        fanBonusLabel = "+15% Ship & Fanbase Boost"
    ),
    HOT_TEMPERED(
        title = "Hot-Tempered",
        badge = "GINGER",
        description = "Brings raw Lagos fire to kitchen drama—high viral clout, high strike risk.",
        fanBonusLabel = "+20% NaijaTrends Clout"
    ),
    CLOUT_CHASER(
        title = "Clout Chaser",
        badge = "CAM-MAGNET",
        description = "Knows where every live camera is pointing and turns whispers into headlines.",
        fanBonusLabel = "+15% Viral Momentum"
    ),
    PEACEMAKER(
        title = "Peacemaker",
        badge = "DIPLOMAT",
        description = "Settles jollof beefs, protects alliances, and stays off the eviction chopping block.",
        fanBonusLabel = "Lowers Housemates' Hostility"
    )
}

enum class DayOfWeek(
    val shortCode: String,
    val displayName: String,
    val broadcastTitle: String,
    val missionHint: String
) {
    MONDAY(
        shortCode = "MON",
        displayName = "Monday",
        broadcastTitle = "HEAD OF HOUSE GAMES",
        missionHint = "Walk to the Lounge Arena Podium to battle for HoH Crown & Suite access."
    ),
    TUESDAY(
        shortCode = "TUE",
        displayName = "Tuesday",
        broadcastTitle = "ALLIANCE & KITCHEN WAHALA",
        missionHint = "Mingle in the Kitchen & Lounge. Defuse (or fuel) food drama and build alliances."
    ),
    WEDNESDAY(
        shortCode = "WED",
        displayName = "Wednesday",
        broadcastTitle = "WEEKLY WAGER CHALLENGE",
        missionHint = "Head to the Lounge Task Board to win Biggie's Weekly Wager!"
    ),
    THURSDAY(
        shortCode = "THU",
        displayName = "Thursday",
        broadcastTitle = "DIARY ROOM & NOMINATIONS",
        missionHint = "Walk into the Diary Room and sit in the Chair for Biggie's interrogation."
    ),
    FRIDAY(
        shortCode = "FRI",
        displayName = "Friday",
        broadcastTitle = "JACUZZI POOL MIXER",
        missionHint = "Hit the Garden & Jacuzzi Pool to flirt, strategize, and boost your Fanbase."
    ),
    SATURDAY(
        shortCode = "SAT",
        displayName = "Saturday",
        broadcastTitle = "SATURDAY NIGHT PARTY",
        missionHint = "Step onto the Garden DJ Dance Floor for the Afrobeats Rave!"
    ),
    SUNDAY(
        shortCode = "SUN",
        displayName = "Sunday",
        broadcastTitle = "LIVE EVICTION SHOW",
        missionHint = "Gather at the Main Lounge Stage for Chief Olamide's Live Eviction Reveal."
    );

    fun next(): DayOfWeek = entries[(ordinal + 1) % entries.size]
}

enum class RoomId(
    val camCode: String,
    val displayName: String,
    val accentLabel: String
) {
    LOUNGE("CAM 01", "MAIN LOUNGE", "LIVE"),
    KITCHEN("CAM 02", "KITCHEN & DINING", "HOTSPOT"),
    GARDEN("CAM 03", "GARDEN & POOL", "OUTDOOR"),
    HOH_SUITE("CAM 04", "HoH LUXURY SUITE", "VIP"),
    DIARY_ROOM("CAM 05", "DIARY ROOM", "CONFIDENTIAL")
}

enum class MoodActivity(
    val label: String,
    val tag: String
) {
    CHILLING("Chilling", "CHILL"),
    SCHEMING("Scheming", "SCHEME"),
    ARGUING("Arguing", "DRAMA"),
    FLIRTING("Flirting", "VIBE"),
    COOKING("Cooking", "JOLLOF"),
    DANCING("Dancing", "PARTY"),
    GOSSIPING("Gossiping", "GIST")
}

data class Housemate(
    val id: String,
    val name: String,
    val nickname: String,
    val archetype: Archetype,
    val bio: String,
    val skinColorHex: Long,
    val outfitColorHex: Long,
    val hairColorHex: Long,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val facingAngle: Float = 0f,
    val currentRoom: RoomId = RoomId.LOUNGE,
    val mood: MoodActivity = MoodActivity.CHILLING,
    val relationshipWithPlayer: Int = 10,
    val fanbaseScore: Int = 50,
    val strikes: Int = 0,
    val isHoH: Boolean = false,
    val isDeputy: Boolean = false,
    val isEvicted: Boolean = false,
    val isAllied: Boolean = false,
    val isShip: Boolean = false,
    val pauseSeconds: Float = 1.5f
)

data class PlayerProfile(
    val name: String,
    val archetype: Archetype,
    val skinColorHex: Long,
    val outfitColorHex: Long,
    val hairColorHex: Long,
    val x: Float = 430f,
    val y: Float = 470f,
    val facingAngle: Float = 0f,
    val fanbase: Int = 52,
    val strikes: Int = 0,
    val isHoH: Boolean = false,
    val isDeputy: Boolean = false,
    val isEliminated: Boolean = false
)

data class NaijaTrendPost(
    val id: String,
    val handle: String,
    val displayName: String,
    val body: String,
    val hashtag: String,
    val likes: Int,
    val timeAgo: String
)

data class DialogueOption(
    val label: String,
    val tone: String,
    val relationshipDelta: Int,
    val fanbaseDelta: Int,
    val strikeRisk: Boolean = false,
    val npcReply: String,
    val newsHeadline: String
)

data class ActiveDialogue(
    val speakerId: String,
    val speakerName: String,
    val speakerRole: String,
    val speakerArchetype: Archetype?,
    val roomName: String,
    val openingLine: String,
    val options: List<DialogueOption>,
    val sourceLabel: String, // "GEMINI LIVE AI" or "OFFLINE SCRIPT"
    val isDiarySession: Boolean = false,
    val selectedReply: String? = null,
    val selectedDeltaSummary: String? = null,
    val isLoading: Boolean = false,
    val aiNotice: String? = null
)

data class GameState(
    val season: Int = 8,
    val week: Int = 1,
    val day: DayOfWeek = DayOfWeek.MONDAY,
    val player: PlayerProfile,
    val housemates: List<Housemate>,
    val nominatedIds: List<String> = emptyList(),
    val wagerPassed: Boolean = false,
    val hohPlayedThisWeek: Boolean = false,
    val kitchenDramaDoneThisWeek: Boolean = false,
    val wagerPlayedThisWeek: Boolean = false,
    val diaryDoneThisWeek: Boolean = false,
    val poolMixerDoneThisWeek: Boolean = false,
    val partyPlayedThisWeek: Boolean = false,
    val evictionDoneThisWeek: Boolean = false,
    val tickerHeadlines: List<String>,
    val naijaTrends: List<NaijaTrendPost>,
    val recentDramaSummary: String = "Season premiere night! Everyone is sizing up alliances in the Lagos Mansion.",
    val seasonWinnerName: String? = null
)
