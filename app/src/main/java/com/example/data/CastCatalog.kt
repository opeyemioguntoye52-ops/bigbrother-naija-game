package com.example.data

import com.example.model.Archetype
import com.example.model.DayOfWeek
import com.example.model.GameState
import com.example.model.Housemate
import com.example.model.MoodActivity
import com.example.model.NaijaTrendPost
import com.example.model.PlayerProfile
import com.example.model.RoomId

object CastCatalog {

    val skinSwatches = listOf(
        0xFF6B3E26L,
        0xFF8D5524L,
        0xFF4A2C1AL,
        0xFFA66A3EL,
        0xFFC68642L
    )

    val outfitSwatches = listOf(
        0xFFD4AF37L, // Antique Gold
        0xFFC85A32L, // Terracotta
        0xFF1C6B50L, // Emerald
        0xFF9B2226L, // Crimson
        0xFF2B6CB0L, // Royal Cobalt
        0xFFE7CA6BL  // Champagne
    )

    fun createInitialHousemates(): List<Housemate> = listOf(
        Housemate(
            id = "hm_tobi",
            name = "Tobi Adeyemi",
            nickname = "G-Boy",
            archetype = Archetype.STRATEGIST,
            bio = "Lagos tech-bro turned chess master. Never raises his voice, always counts the votes.",
            skinColorHex = 0xFF6B3E26L,
            outfitColorHex = 0xFF1C6B50L,
            hairColorHex = 0xFF1A1614L,
            x = 290f, y = 370f, targetX = 350f, targetY = 440f,
            currentRoom = RoomId.LOUNGE,
            mood = MoodActivity.SCHEMING,
            relationshipWithPlayer = 15,
            fanbaseScore = 58
        ),
        Housemate(
            id = "hm_zainab",
            name = "Zainab Bello",
            nickname = "Zee",
            archetype = Archetype.HOT_TEMPERED,
            bio = "Abuja baddie & self-appointed kitchen boss. Touch her smoky jollof pot and see thunder.",
            skinColorHex = 0xFF8D5524L,
            outfitColorHex = 0xFFC85A32L,
            hairColorHex = 0xFF231914L,
            x = 890f, y = 260f, targetX = 950f, targetY = 300f,
            currentRoom = RoomId.KITCHEN,
            mood = MoodActivity.COOKING,
            relationshipWithPlayer = 5,
            fanbaseScore = 62
        ),
        Housemate(
            id = "hm_chidi",
            name = "Chidi Okafor",
            nickname = "VibeLord",
            archetype = Archetype.LOVERBOY,
            bio = "Enugu fine boy with dimples and soft Pidgin poetry. Ready for a week-one ship.",
            skinColorHex = 0xFF7B482AL,
            outfitColorHex = 0xFFE7CA6BL,
            hairColorHex = 0xFF151210L,
            x = 1220f, y = 780f, targetX = 1320f, targetY = 790f,
            currentRoom = RoomId.GARDEN,
            mood = MoodActivity.FLIRTING,
            relationshipWithPlayer = 20,
            fanbaseScore = 60
        ),
        Housemate(
            id = "hm_amaka",
            name = "Amaka Nwosu",
            nickname = "CloutQueen",
            archetype = Archetype.CLOUT_CHASER,
            bio = "Lekki influencer who knows every camera angle in the mansion. Zero dull moments.",
            skinColorHex = 0xFFA66A3EL,
            outfitColorHex = 0xFFD4AF37L,
            hairColorHex = 0xFF3E2212L,
            x = 460f, y = 320f, targetX = 540f, targetY = 360f,
            currentRoom = RoomId.LOUNGE,
            mood = MoodActivity.GOSSIPING,
            relationshipWithPlayer = 0,
            fanbaseScore = 64
        ),
        Housemate(
            id = "hm_femi",
            name = "Femi Balogun",
            nickname = "Pastor",
            archetype = Archetype.PEACEMAKER,
            bio = "Calm Ibadan strategist who mediates fights with proverbs and warm tea.",
            skinColorHex = 0xFF4A2C1AL,
            outfitColorHex = 0xFF2B6CB0L,
            hairColorHex = 0xFF12100EL,
            x = 1040f, y = 330f, targetX = 990f, targetY = 360f,
            currentRoom = RoomId.KITCHEN,
            mood = MoodActivity.CHILLING,
            relationshipWithPlayer = 25,
            fanbaseScore = 54
        ),
        Housemate(
            id = "hm_kemi",
            name = "Kemi Ogunleye",
            nickname = "Pepper",
            archetype = Archetype.HOT_TEMPERED,
            bio = "Fashion designer from VI. Unapologetic clapbacks and fierce loyalty to her day-ones.",
            skinColorHex = 0xFF5D331DL,
            outfitColorHex = 0xFF9B2226L,
            hairColorHex = 0xFF4E1E16L,
            x = 950f, y = 410f, targetX = 870f, targetY = 380f,
            currentRoom = RoomId.KITCHEN,
            mood = MoodActivity.ARGUING,
            relationshipWithPlayer = -5,
            fanbaseScore = 57
        ),
        Housemate(
            id = "hm_dapo",
            name = "Dapo Lawal",
            nickname = "BigDap",
            archetype = Archetype.STRATEGIST,
            bio = "Silent observer who memorizes alliances and drops surgical Diary Room nominations.",
            skinColorHex = 0xFF4E2F1EL,
            outfitColorHex = 0xFF385A4BL,
            hairColorHex = 0xFF14110FL,
            x = 240f, y = 510f, targetX = 310f, targetY = 530f,
            currentRoom = RoomId.LOUNGE,
            mood = MoodActivity.SCHEMING,
            relationshipWithPlayer = 5,
            fanbaseScore = 49
        ),
        Housemate(
            id = "hm_ngozi",
            name = "Ngozi Eze",
            nickname = "Nunu",
            archetype = Archetype.LOVERBOY,
            bio = "Soft-life ambassador looking for real chemistry, poolside gist, and loyal friendships.",
            skinColorHex = 0xFFC68642L,
            outfitColorHex = 0xFFE27C55L,
            hairColorHex = 0xFF2A1810L,
            x = 1360f, y = 760f, targetX = 1280f, targetY = 820f,
            currentRoom = RoomId.GARDEN,
            mood = MoodActivity.FLIRTING,
            relationshipWithPlayer = 18,
            fanbaseScore = 59
        ),
        Housemate(
            id = "hm_sadiq",
            name = "Sadiq Musa",
            nickname = "Slick",
            archetype = Archetype.CLOUT_CHASER,
            bio = "Kano nightlife promoter and Saturday Night Party hypeman. Always first to spread hot gist.",
            skinColorHex = 0xFF6B3E26L,
            outfitColorHex = 0xFF3FA7B0L,
            hairColorHex = 0xFF181412L,
            x = 1140f, y = 890f, targetX = 1220f, targetY = 870f,
            currentRoom = RoomId.GARDEN,
            mood = MoodActivity.DANCING,
            relationshipWithPlayer = 12,
            fanbaseScore = 55
        )
    )

    fun createNewGame(
        playerName: String,
        archetype: Archetype,
        skinColorHex: Long,
        outfitColorHex: Long
    ): GameState {
        val cleanName = playerName.trim().ifBlank { "Ayo" }
        val initialFanbase = when (archetype) {
            Archetype.CLOUT_CHASER -> 56
            Archetype.LOVERBOY -> 55
            else -> 52
        }
        return GameState(
            season = 8,
            week = 1,
            day = DayOfWeek.MONDAY,
            player = PlayerProfile(
                name = cleanName,
                archetype = archetype,
                skinColorHex = skinColorHex,
                outfitColorHex = outfitColorHex,
                hairColorHex = 0xFF14110FL,
                x = 400f,
                y = 460f,
                fanbase = initialFanbase
            ),
            housemates = createInitialHousemates(),
            tickerHeadlines = listOf(
                "LIVE: $cleanName enters Lagos House: All Stars as the ${archetype.title}!",
                "ALERT: Head of House Arena opens today — walk to the Main Lounge Podium!",
                "GIST: Zee and Pepper already eyeing the Kitchen Jollof pot...",
                "NAIJATRENDS: #LagosHouseAllStars hits #1 across Lagos, Abuja & PH!"
            ),
            naijaTrends = listOf(
                NaijaTrendPost(
                    id = "t1",
                    handle = "@NaijaGistHQ",
                    displayName = "Naija Gist HQ",
                    body = "Omo $cleanName don enter the mansion with ${archetype.title} energy! We dey watch who go chop first HoH crown tonight.",
                    hashtag = "#LagosHouseAllStars",
                    likes = 1420,
                    timeAgo = "Just now"
                ),
                NaijaTrendPost(
                    id = "t2",
                    handle = "@LagosBaddie_",
                    displayName = "Toke of Lekki",
                    body = "Zee and Pepper in the same kitchen on Day 1?? Biggie wicked for this casting 😭🔥",
                    hashtag = "#KitchenWahala",
                    likes = 980,
                    timeAgo = "2m"
                ),
                NaijaTrendPost(
                    id = "t3",
                    handle = "@VibeCheckNG",
                    displayName = "Vibe Check",
                    body = "Chidi and Nunu already by the Jacuzzi Pool. Shippers don ready their anchor 🚢✨",
                    hashtag = "#LagosShips",
                    likes = 765,
                    timeAgo = "5m"
                )
            )
        )
    }
}
