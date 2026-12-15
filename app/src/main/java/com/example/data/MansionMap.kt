package com.example.data

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.model.RoomId
import kotlin.math.hypot

enum class InteractivePropType {
    HOH_PODIUM,
    WAGER_BOARD,
    KITCHEN_ISLAND,
    DIARY_CHAIR,
    POOL_BAR,
    DJ_STAGE,
    EVICTION_STAGE
}

data class InteractiveProp(
    val id: String,
    val type: InteractivePropType,
    val roomId: RoomId,
    val x: Float,
    val y: Float,
    val radius: Float,
    val defaultActionLabel: String
)

data class RoomZone(
    val id: RoomId,
    val bounds: Rect
)

object MansionMap {
    const val WORLD_WIDTH = 1600f
    const val WORLD_HEIGHT = 1100f
    const val PLAYER_RADIUS = 20f
    const val WALL_THICKNESS = 22f

    // 5 Distinct Stylized Mansion Zones
    val rooms: List<RoomZone> = listOf(
        RoomZone(RoomId.LOUNGE, Rect(40f, 40f, 760f, 640f)),
        RoomZone(RoomId.KITCHEN, Rect(760f, 40f, 1560f, 520f)),
        RoomZone(RoomId.DIARY_ROOM, Rect(40f, 640f, 380f, 1060f)),
        RoomZone(RoomId.HOH_SUITE, Rect(380f, 640f, 880f, 1060f)),
        RoomZone(RoomId.GARDEN, Rect(880f, 520f, 1560f, 1060f))
    )

    // Static Walls & Solid Furniture Colliders
    val staticWalls: List<Rect> = listOf(
        // Outer Perimeter
        Rect(20f, 20f, WORLD_WIDTH - 20f, 44f),
        Rect(20f, WORLD_HEIGHT - 44f, WORLD_WIDTH - 20f, WORLD_HEIGHT - 20f),
        Rect(20f, 20f, 44f, WORLD_HEIGHT - 20f),
        Rect(WORLD_WIDTH - 44f, 20f, WORLD_WIDTH - 20f, WORLD_HEIGHT - 20f),

        // Lounge <-> Kitchen divider (doorway y=210..370)
        Rect(748f, 44f, 772f, 210f),
        Rect(748f, 370f, 772f, 520f),

        // Lounge <-> Diary Room divider (doorway x=170..270)
        Rect(44f, 628f, 170f, 652f),
        Rect(270f, 628f, 380f, 652f),

        // Lounge <-> HoH Suite divider (doorway x=560..670)
        Rect(380f, 628f, 560f, 652f),
        Rect(670f, 628f, 880f, 652f),

        // Diary Room <-> HoH Suite solid acoustic wall
        Rect(368f, 640f, 392f, 1060f),

        // HoH Suite <-> Garden solid wall
        Rect(868f, 640f, 892f, 1060f),

        // Kitchen <-> Garden patio divider (open arch x=1080..1280)
        Rect(760f, 508f, 1080f, 532f),
        Rect(1280f, 508f, 1560f, 532f),

        // Furniture Colliders — Main Lounge
        Rect(230f, 190f, 510f, 240f), // North Emerald Sofa
        Rect(140f, 260f, 195f, 450f), // West Sofa
        Rect(310f, 315f, 430f, 385f), // Center Glass Coffee Table
        Rect(85f, 70f, 260f, 110f),   // Giant Broadcast Screen / Stage Console

        // Furniture Colliders — Kitchen & Dining
        Rect(860f, 140f, 1140f, 215f), // Marble Island Counter
        Rect(1280f, 70f, 1490f, 130f), // Stove & Prep Counter
        Rect(1210f, 250f, 1450f, 370f), // 8-seat Dining Table

        // Furniture Colliders — Diary Room
        Rect(160f, 855f, 260f, 945f), // Iconic Diary Chair Base

        // Furniture Colliders — HoH Suite
        Rect(450f, 820f, 630f, 980f), // Luxury King Bed
        Rect(700f, 730f, 800f, 805f), // Champagne Lounge Table

        // Furniture Colliders — Garden & Pool
        Rect(1240f, 660f, 1490f, 860f), // Jacuzzi Pool Basin (keep walkable deck around it!)
        Rect(940f, 880f, 1130f, 980f)   // DJ Booth Stage
    )

    // Dynamic HoH Lock Gate across doorway x=560..670, y=628..652
    val hohDoorGate = Rect(560f, 628f, 670f, 652f)

    val interactiveProps: List<InteractiveProp> = listOf(
        InteractiveProp(
            id = "prop_hoh_podium",
            type = InteractivePropType.HOH_PODIUM,
            roomId = RoomId.LOUNGE,
            x = 175f,
            y = 140f,
            radius = 95f,
            defaultActionLabel = "HoH Arena"
        ),
        InteractiveProp(
            id = "prop_wager_board",
            type = InteractivePropType.WAGER_BOARD,
            roomId = RoomId.LOUNGE,
            x = 615f,
            y = 155f,
            radius = 90f,
            defaultActionLabel = "Wager Task"
        ),
        InteractiveProp(
            id = "prop_eviction_stage",
            type = InteractivePropType.EVICTION_STAGE,
            roomId = RoomId.LOUNGE,
            x = 370f,
            y = 265f,
            radius = 95f,
            defaultActionLabel = "Live Stage"
        ),
        InteractiveProp(
            id = "prop_kitchen_island",
            type = InteractivePropType.KITCHEN_ISLAND,
            roomId = RoomId.KITCHEN,
            x = 1000f,
            y = 245f,
            radius = 105f,
            defaultActionLabel = "Kitchen Gist"
        ),
        InteractiveProp(
            id = "prop_diary_chair",
            type = InteractivePropType.DIARY_CHAIR,
            roomId = RoomId.DIARY_ROOM,
            x = 210f,
            y = 835f,
            radius = 105f,
            defaultActionLabel = "Diary Chair"
        ),
        InteractiveProp(
            id = "prop_pool_bar",
            type = InteractivePropType.POOL_BAR,
            roomId = RoomId.GARDEN,
            x = 1210f,
            y = 755f,
            radius = 105f,
            defaultActionLabel = "Pool Mixer"
        ),
        InteractiveProp(
            id = "prop_dj_stage",
            type = InteractivePropType.DJ_STAGE,
            roomId = RoomId.GARDEN,
            x = 1035f,
            y = 855f,
            radius = 110f,
            defaultActionLabel = "Dance Floor"
        )
    )

    val npcWaypoints: Map<RoomId, List<Offset>> = mapOf(
        RoomId.LOUNGE to listOf(
            Offset(300f, 450f),
            Offset(480f, 440f),
            Offset(590f, 290f),
            Offset(250f, 520f),
            Offset(630f, 490f)
        ),
        RoomId.KITCHEN to listOf(
            Offset(840f, 310f),
            Offset(1020f, 320f),
            Offset(1120f, 240f),
            Offset(1140f, 430f),
            Offset(1350f, 430f)
        ),
        RoomId.GARDEN to listOf(
            Offset(1020f, 640f),
            Offset(1170f, 700f),
            Offset(1170f, 840f),
            Offset(1360f, 930f),
            Offset(1460f, 610f)
        )
    )

    fun roomAt(x: Float, y: Float): RoomId {
        return rooms.firstOrNull { it.bounds.contains(Offset(x, y)) }?.id ?: RoomId.LOUNGE
    }

    fun resolveMovement(
        currentX: Float,
        currentY: Float,
        dx: Float,
        dy: Float,
        radius: Float,
        canEnterHoH: Boolean
    ): Offset {
        val colliders = if (canEnterHoH) staticWalls else staticWalls + hohDoorGate
        // Slide X then Y for buttery smooth wall sliding
        var nextX = (currentX + dx).coerceIn(44f + radius, WORLD_WIDTH - 44f - radius)
        if (collidesCircle(nextX, currentY, radius, colliders)) {
            nextX = currentX
        }
        var nextY = (currentY + dy).coerceIn(44f + radius, WORLD_HEIGHT - 44f - radius)
        if (collidesCircle(nextX, nextY, radius, colliders)) {
            nextY = currentY
        }
        return Offset(nextX, nextY)
    }

    private fun collidesCircle(cx: Float, cy: Float, radius: Float, rects: List<Rect>): Boolean {
        for (rect in rects) {
            val closestX = cx.coerceIn(rect.left, rect.right)
            val closestY = cy.coerceIn(rect.top, rect.bottom)
            if (hypot(cx - closestX, cy - closestY) < radius) {
                return true
            }
        }
        return false
    }
}
