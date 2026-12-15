package com.example.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.data.InteractiveProp
import com.example.data.InteractivePropType
import com.example.data.MansionMap
import com.example.model.DayOfWeek
import com.example.model.GameState
import com.example.model.Housemate
import com.example.model.MoodActivity
import com.example.model.RoomId
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.DiaryCrimson
import com.example.ui.theme.EditorialOffWhite
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JakartaFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Obsidian
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PoolShimmer
import com.example.ui.theme.PoolTeal
import com.example.ui.theme.WarmSandMuted
import com.example.ui.theme.WarmTerracotta
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun MansionCanvas(
    gameState: GameState,
    animTimeSec: Float,
    nearestNpcId: String?,
    nearestProp: InteractiveProp?,
    highlightedPropType: InteractivePropType?,
    cameraOffsetOut: (Offset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer(cacheSize = 48)

    val labelStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = EditorialOffWhite
        )
    }
    val roomWatermarkStyle = remember {
        TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.6.sp,
            color = EditorialOffWhite.copy(alpha = 0.24f)
        )
    }
    val moodStyle = remember {
        TextStyle(
            fontFamily = JakartaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = Obsidian
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Responsive camera zoom based on available container dimensions
        val minDim = min(size.width, size.height)
        val zoom = (minDim / 680f).coerceIn(0.68f, 1.15f)
        val viewWorldW = size.width / zoom
        val viewWorldH = size.height / zoom

        val camX = (gameState.player.x - viewWorldW / 2f)
            .coerceIn(-40f, (MansionMap.WORLD_WIDTH - viewWorldW + 40f).coerceAtLeast(-40f))
        val camY = (gameState.player.y - viewWorldH / 2f)
            .coerceIn(-40f, (MansionMap.WORLD_HEIGHT - viewWorldH + 40f).coerceAtLeast(-40f))

        cameraOffsetOut(Offset(camX, camY))

        // Obsidian outer broadcast void
        drawRect(color = Obsidian)

        withTransform({
            scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
            translate(left = -camX, top = -camY)
        }) {
            drawRoomFloors(
                animTimeSec = animTimeSec,
                isPartyMode = gameState.day == DayOfWeek.SATURDAY || gameState.day == DayOfWeek.FRIDAY,
                canEnterHoH = gameState.player.isHoH || gameState.player.isDeputy,
                textMeasurer = textMeasurer,
                roomWatermarkStyle = roomWatermarkStyle
            )

            drawMansionFurniture(
                animTimeSec = animTimeSec,
                isPartyMode = gameState.day == DayOfWeek.SATURDAY,
                canEnterHoH = gameState.player.isHoH || gameState.player.isDeputy
            )

            drawInteractivePropHalos(
                props = MansionMap.interactiveProps,
                nearestProp = nearestProp,
                highlightedType = highlightedPropType,
                animTimeSec = animTimeSec,
                textMeasurer = textMeasurer,
                labelStyle = labelStyle
            )

            drawMansionWalls(canEnterHoH = gameState.player.isHoH || gameState.player.isDeputy)

            // Draw NPCs sorted by Y for subtle depth overlap
            val activeHousemates = gameState.housemates.filter { !it.isEvicted }.sortedBy { it.y }
            for (hm in activeHousemates) {
                drawCharacterSprite(
                    x = hm.x,
                    y = hm.y,
                    facingAngle = hm.facingAngle,
                    skinColor = Color(hm.skinColorHex),
                    outfitColor = Color(hm.outfitColorHex),
                    hairColor = Color(hm.hairColorHex),
                    isPlayer = false,
                    isHoH = hm.isHoH,
                    isDeputy = hm.isDeputy,
                    isHighlighted = hm.id == nearestNpcId,
                    nameLabel = hm.nickname,
                    mood = hm.mood,
                    isAllied = hm.isAllied,
                    isShip = hm.isShip,
                    animTimeSec = animTimeSec,
                    textMeasurer = textMeasurer,
                    labelStyle = labelStyle,
                    moodStyle = moodStyle
                )
            }

            // Draw Player Character
            val p = gameState.player
            drawCharacterSprite(
                x = p.x,
                y = p.y,
                facingAngle = p.facingAngle,
                skinColor = Color(p.skinColorHex),
                outfitColor = Color(p.outfitColorHex),
                hairColor = Color(p.hairColorHex),
                isPlayer = true,
                isHoH = p.isHoH,
                isDeputy = p.isDeputy,
                isHighlighted = false,
                nameLabel = p.name,
                mood = null,
                isAllied = false,
                isShip = false,
                animTimeSec = animTimeSec,
                textMeasurer = textMeasurer,
                labelStyle = labelStyle,
                moodStyle = moodStyle
            )

            // Draw subtle directional objective indicator ring around player
            val targetProp = MansionMap.interactiveProps.firstOrNull { it.type == highlightedPropType }
            if (targetProp != null) {
                val dx = targetProp.x - p.x
                val dy = targetProp.y - p.y
                val dist = kotlin.math.hypot(dx, dy)
                if (dist > 110f) {
                    val angle = atan2(dy, dx)
                    val tipX = p.x + cos(angle) * 42f
                    val tipY = p.y + sin(angle) * 42f
                    drawCircle(
                        color = AntiqueGold,
                        radius = 5f,
                        center = Offset(tipX, tipY)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawRoomFloors(
    animTimeSec: Float,
    isPartyMode: Boolean,
    canEnterHoH: Boolean,
    textMeasurer: TextMeasurer,
    roomWatermarkStyle: TextStyle
) {
    // 1. Main Lounge (40,40 -> 760,640) — Warm dark walnut + floor planks
    val loungeRect = MansionMap.rooms.first { it.id == RoomId.LOUNGE }.bounds
    drawRect(
        color = Color(0xFF211A15),
        topLeft = loungeRect.topLeft,
        size = loungeRect.size
    )
    for (y in 80..600 step 40) {
        drawLine(
            color = Color(0xFF2B221C),
            start = Offset(loungeRect.left, y.toFloat()),
            end = Offset(loungeRect.right, y.toFloat()),
            strokeWidth = 1.5f
        )
    }

    // 2. Open Kitchen & Dining (760,40 -> 1560,520) — Checkered warm stone tiles
    val kitchenRect = MansionMap.rooms.first { it.id == RoomId.KITCHEN }.bounds
    val tileSize = 40f
    var row = 0
    var ky = kitchenRect.top
    while (ky < kitchenRect.bottom) {
        var col = 0
        var kx = kitchenRect.left
        while (kx < kitchenRect.right) {
            val isAlt = (row + col) % 2 == 0
            drawRect(
                color = if (isAlt) Color(0xFF2B2520) else Color(0xFF231D19),
                topLeft = Offset(kx, ky),
                size = Size(
                    min(tileSize, kitchenRect.right - kx),
                    min(tileSize, kitchenRect.bottom - ky)
                )
            )
            kx += tileSize
            col++
        }
        ky += tileSize
        row++
    }

    // 3. Garden & Jacuzzi Pool (880,520 -> 1560,1060) — Deep Emerald Turf + Patio Stone
    val gardenRect = MansionMap.rooms.first { it.id == RoomId.GARDEN }.bounds
    drawRect(
        color = DeepEmerald,
        topLeft = gardenRect.topLeft,
        size = gardenRect.size
    )
    // Patio stone deck around pool & DJ booth
    drawRoundRect(
        color = Color(0xFF27221E),
        topLeft = Offset(915f, 560f),
        size = Size(610f, 460f),
        cornerRadius = CornerRadius(24f, 24f)
    )
    // Inner lush grass patch
    drawRoundRect(
        color = Color(0xFF144B38),
        topLeft = Offset(940f, 580f),
        size = Size(250f, 220f),
        cornerRadius = CornerRadius(18f, 18f)
    )

    // 4. HoH Luxury Suite (380,640 -> 880,1060) — Royal Gold & Obsidian Velvet Carpet
    val hohRect = MansionMap.rooms.first { it.id == RoomId.HOH_SUITE }.bounds
    drawRect(
        color = if (canEnterHoH) Color(0xFF2A1D12) else Color(0xFF1A1410),
        topLeft = hohRect.topLeft,
        size = hohRect.size
    )
    drawRect(
        color = AntiqueGold.copy(alpha = if (canEnterHoH) 0.14f else 0.05f),
        topLeft = Offset(hohRect.left + 28f, hohRect.top + 28f),
        size = Size(hohRect.width - 56f, hohRect.height - 56f),
        style = Stroke(width = 3f)
    )

    // 5. Diary Room (40,640 -> 380,1060) — Acoustic Crimson & Gold Chamber
    val diaryRect = MansionMap.rooms.first { it.id == RoomId.DIARY_ROOM }.bounds
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(DiaryCrimson.copy(alpha = 0.55f), Color(0xFF1A0D0E)),
            center = Offset(210f, 870f),
            radius = 240f
        ),
        topLeft = diaryRect.topLeft,
        size = diaryRect.size
    )
    // Acoustic wall ribs
    for (x in 65..355 step 24) {
        drawLine(
            color = AntiqueGold.copy(alpha = 0.12f),
            start = Offset(x.toFloat(), 660f),
            end = Offset(x.toFloat(), 1040f),
            strokeWidth = 2f
        )
    }

    // Room floor watermark labels
    val watermarks = listOf(
        Triple("CAM 01 • MAIN LOUNGE", 64f, 62f),
        Triple("CAM 02 • KITCHEN & DINING", 790f, 62f),
        Triple("CAM 03 • GARDEN & JACUZZI", 905f, 542f),
        Triple("CAM 04 • HoH VIP SUITE", 405f, 665f),
        Triple("CAM 05 • DIARY ROOM", 64f, 665f)
    )
    watermarks.forEach { (title, x, y) ->
        val layout = textMeasurer.measure(title, style = roomWatermarkStyle)
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(x, y)
        )
    }

    // Party disco floor lights if Friday/Saturday
    if (isPartyMode) {
        val pulse = 0.5f + 0.5f * sin(animTimeSec * 4.2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AntiqueGold.copy(alpha = 0.25f * pulse),
                    WarmTerracotta.copy(alpha = 0.15f),
                    Color.Transparent
                ),
                center = Offset(1040f, 830f),
                radius = 190f
            ),
            radius = 190f,
            center = Offset(1040f, 830f)
        )
    }
}

private fun DrawScope.drawMansionFurniture(
    animTimeSec: Float,
    isPartyMode: Boolean,
    canEnterHoH: Boolean
) {
    // --- MAIN LOUNGE ---
    // Woven Ankara Rug
    drawRoundRect(
        color = WarmTerracotta.copy(alpha = 0.72f),
        topLeft = Offset(220f, 260f),
        size = Size(320f, 220f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = AntiqueGold.copy(alpha = 0.7f),
        topLeft = Offset(234f, 274f),
        size = Size(292f, 192f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 3f)
    )

    // Giant Broadcast TV Screen / Console
    drawRoundRect(
        color = Color(0xFF0B0908),
        topLeft = Offset(85f, 70f),
        size = Size(175f, 40f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRect(
        color = AntiqueGold.copy(alpha = 0.7f),
        topLeft = Offset(94f, 77f),
        size = Size(157f, 6f)
    )

    // Emerald & Gold Lounge Sofas
    drawRoundRect(
        color = DeepEmerald,
        topLeft = Offset(230f, 190f),
        size = Size(280f, 50f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = AntiqueGold.copy(alpha = 0.65f),
        topLeft = Offset(230f, 190f),
        size = Size(280f, 50f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 2f)
    )
    drawRoundRect(
        color = DeepEmerald,
        topLeft = Offset(140f, 260f),
        size = Size(55f, 190f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = AntiqueGold.copy(alpha = 0.65f),
        topLeft = Offset(140f, 260f),
        size = Size(55f, 190f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 2f)
    )

    // Center Coffee Table
    drawRoundRect(
        color = Color(0xFF47372B),
        topLeft = Offset(310f, 315f),
        size = Size(120f, 70f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = AntiqueGold,
        topLeft = Offset(318f, 322f),
        size = Size(104f, 56f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 2f)
    )

    // --- KITCHEN & DINING ---
    // Marble & Gold Island Counter
    drawRoundRect(
        color = Color(0xFF3E352E),
        topLeft = Offset(860f, 140f),
        size = Size(280f, 75f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = AntiqueGold.copy(alpha = 0.8f),
        topLeft = Offset(864f, 144f),
        size = Size(272f, 67f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 2.5f)
    )
    // Jollof Pot on Island
    drawCircle(
        color = WarmTerracotta,
        radius = 16f,
        center = Offset(1000f, 177f)
    )
    drawCircle(
        color = AntiqueGold,
        radius = 6f,
        center = Offset(1000f, 177f)
    )

    // Stove & Prep Counter
    drawRoundRect(
        color = Color(0xFF2D2723),
        topLeft = Offset(1280f, 70f),
        size = Size(210f, 60f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    for (bx in listOf(1320f, 1365f, 1415f, 1460f)) {
        drawCircle(color = WarmTerracotta.copy(alpha = 0.8f), radius = 10f, center = Offset(bx, 100f))
    }

    // 8-Seat Dining Table
    drawRoundRect(
        color = Color(0xFF4D3423),
        topLeft = Offset(1210f, 250f),
        size = Size(240f, 120f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    for (sx in listOf(1245f, 1300f, 1360f, 1415f)) {
        drawCircle(color = EditorialOffWhite.copy(alpha = 0.7f), radius = 10f, center = Offset(sx, 275f))
        drawCircle(color = EditorialOffWhite.copy(alpha = 0.7f), radius = 10f, center = Offset(sx, 345f))
    }

    // --- DIARY ROOM ---
    // Iconic Sculpted Golden Diary Chair
    drawCircle(
        color = AntiqueGold.copy(alpha = 0.25f),
        radius = 68f,
        center = Offset(210f, 900f)
    )
    drawRoundRect(
        color = AntiqueGold,
        topLeft = Offset(160f, 855f),
        size = Size(100f, 90f),
        cornerRadius = CornerRadius(24f, 24f)
    )
    drawRoundRect(
        color = BroadcastCrimson,
        topLeft = Offset(174f, 868f),
        size = Size(72f, 64f),
        cornerRadius = CornerRadius(16f, 16f)
    )

    // --- HoH LUXURY SUITE ---
    // King Bed
    drawRoundRect(
        color = Color(0xFF3E2417),
        topLeft = Offset(450f, 820f),
        size = Size(180f, 160f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = EditorialOffWhite.copy(alpha = 0.88f),
        topLeft = Offset(460f, 855f),
        size = Size(160f, 115f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = AntiqueGold,
        topLeft = Offset(460f, 905f),
        size = Size(160f, 65f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    // Champagne Table
    drawCircle(
        color = AntiqueGold,
        radius = 36f,
        center = Offset(750f, 767f)
    )
    drawCircle(
        color = ObsidianCard,
        radius = 30f,
        center = Offset(750f, 767f)
    )

    // HoH VIP Door status threshold
    if (!canEnterHoH) {
        val pulse = 0.55f + 0.45f * sin(animTimeSec * 5f)
        drawLine(
            color = BroadcastCrimson.copy(alpha = pulse),
            start = Offset(560f, 640f),
            end = Offset(670f, 640f),
            strokeWidth = 6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), animTimeSec * 30f)
        )
    } else {
        drawRect(
            color = AntiqueGold.copy(alpha = 0.35f),
            topLeft = Offset(560f, 630f),
            size = Size(110f, 20f)
        )
    }

    // --- GARDEN & JACUZZI POOL ---
    // Shimmering Pool Water
    drawRoundRect(
        color = PoolTeal,
        topLeft = Offset(1240f, 660f),
        size = Size(250f, 200f),
        cornerRadius = CornerRadius(24f, 24f)
    )
    drawRoundRect(
        color = EditorialOffWhite.copy(alpha = 0.4f),
        topLeft = Offset(1240f, 660f),
        size = Size(250f, 200f),
        cornerRadius = CornerRadius(24f, 24f),
        style = Stroke(width = 4f)
    )
    // Animated water ripples
    val rippleR1 = 22f + ((animTimeSec * 28f) % 55f)
    val rippleAlpha1 = (1f - (rippleR1 - 22f) / 55f).coerceIn(0f, 1f) * 0.55f
    drawCircle(
        color = PoolShimmer.copy(alpha = rippleAlpha1),
        radius = rippleR1,
        center = Offset(1335f, 745f),
        style = Stroke(width = 2.5f)
    )
    val rippleR2 = 18f + (((animTimeSec + 1.1f) * 24f) % 50f)
    val rippleAlpha2 = (1f - (rippleR2 - 18f) / 50f).coerceIn(0f, 1f) * 0.5f
    drawCircle(
        color = PoolShimmer.copy(alpha = rippleAlpha2),
        radius = rippleR2,
        center = Offset(1415f, 790f),
        style = Stroke(width = 2.5f)
    )

    // DJ Booth Stage
    drawRoundRect(
        color = Color(0xFF1D1815),
        topLeft = Offset(940f, 880f),
        size = Size(190f, 100f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawRoundRect(
        color = if (isPartyMode) AntiqueGold else WarmTerracotta.copy(alpha = 0.7f),
        topLeft = Offset(944f, 884f),
        size = Size(182f, 92f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 3f)
    )
    // Turntable decks
    drawCircle(color = AntiqueGold, radius = 18f, center = Offset(995f, 930f))
    drawCircle(color = Obsidian, radius = 6f, center = Offset(995f, 930f))
    drawCircle(color = AntiqueGold, radius = 18f, center = Offset(1075f, 930f))
    drawCircle(color = Obsidian, radius = 6f, center = Offset(1075f, 930f))
}

private fun DrawScope.drawInteractivePropHalos(
    props: List<InteractiveProp>,
    nearestProp: InteractiveProp?,
    highlightedType: InteractivePropType?,
    animTimeSec: Float,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle
) {
    val pulse = 0.5f + 0.5f * sin(animTimeSec * 4.5f)
    for (prop in props) {
        val isMissionTarget = prop.type == highlightedType
        val isNearest = prop.id == nearestProp?.id
        if (isMissionTarget || isNearest) {
            val ringColor = if (isNearest) AntiqueGold else WarmTerracotta
            drawCircle(
                color = ringColor.copy(alpha = 0.25f + 0.2f * pulse),
                radius = 36f + 8f * pulse,
                center = Offset(prop.x, prop.y),
                style = Stroke(width = 3f)
            )
            val measured = textMeasurer.measure(prop.defaultActionLabel, style = labelStyle)
            val pillW = measured.size.width + 16f
            val pillH = measured.size.height + 8f
            drawRoundRect(
                color = Obsidian.copy(alpha = 0.85f),
                topLeft = Offset(prop.x - pillW / 2f, prop.y - 54f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawRoundRect(
                color = ringColor,
                topLeft = Offset(prop.x - pillW / 2f, prop.y - 54f),
                size = Size(pillW, pillH),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = 1.5f)
            )
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(prop.x - measured.size.width / 2f, prop.y - 50f)
            )
        }
    }
}

private fun DrawScope.drawMansionWalls(canEnterHoH: Boolean) {
    val wallColor = Color(0xFF3E322A)
    val wallCapColor = AntiqueGold.copy(alpha = 0.45f)
    for (rect in MansionMap.staticWalls) {
        // Only render perimeter and structural walls (skip furniture colliders already drawn nicely)
        val isStructural = rect.width <= 30f || rect.height <= 30f
        if (isStructural) {
            drawRect(
                color = wallColor,
                topLeft = rect.topLeft,
                size = rect.size
            )
            drawRect(
                color = wallCapColor,
                topLeft = rect.topLeft,
                size = rect.size,
                style = Stroke(width = 1.2f)
            )
        }
    }
    if (!canEnterHoH) {
        val gate = MansionMap.hohDoorGate
        drawRect(
            color = BroadcastCrimson.copy(alpha = 0.16f),
            topLeft = gate.topLeft,
            size = gate.size
        )
    }
}

private fun DrawScope.drawCharacterSprite(
    x: Float,
    y: Float,
    facingAngle: Float,
    skinColor: Color,
    outfitColor: Color,
    hairColor: Color,
    isPlayer: Boolean,
    isHoH: Boolean,
    isDeputy: Boolean,
    isHighlighted: Boolean,
    nameLabel: String,
    mood: MoodActivity?,
    isAllied: Boolean,
    isShip: Boolean,
    animTimeSec: Float,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
    moodStyle: TextStyle
) {
    val center = Offset(x, y)

    // Selection / Player halo
    if (isPlayer) {
        drawCircle(
            color = AntiqueGold.copy(alpha = 0.22f),
            radius = 29f,
            center = center
        )
        drawCircle(
            color = AntiqueGold,
            radius = 25f,
            center = center,
            style = Stroke(width = 2.2f)
        )
    } else if (isHighlighted) {
        val pulse = 0.6f + 0.4f * sin(animTimeSec * 6f)
        drawCircle(
            color = EditorialOffWhite.copy(alpha = pulse),
            radius = 27f,
            center = center,
            style = Stroke(width = 2.5f)
        )
    }

    // Soft drop shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(x - 16f, y + 6f),
        size = Size(32f, 16f)
    )

    // Character body rotated toward facing direction
    withTransform({
        rotate(degrees = (facingAngle * 180f / PI.toFloat()), pivot = center)
    }) {
        // Shoulders
        drawRoundRect(
            color = outfitColor,
            topLeft = Offset(x - 14f, y - 16f),
            size = Size(28f, 32f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = Obsidian.copy(alpha = 0.5f),
            topLeft = Offset(x - 14f, y - 16f),
            size = Size(28f, 32f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(width = 1.5f)
        )
        // Head
        drawCircle(
            color = skinColor,
            radius = 11.5f,
            center = Offset(x + 2f, y)
        )
        // Hair crown on back/top of head
        drawArc(
            color = hairColor,
            startAngle = 105f,
            sweepAngle = 150f,
            useCenter = true,
            topLeft = Offset(x - 10f, y - 12f),
            size = Size(24f, 24f)
        )
        // Subtle directional eyes
        drawCircle(color = Obsidian, radius = 1.8f, center = Offset(x + 9f, y - 3.5f))
        drawCircle(color = Obsidian, radius = 1.8f, center = Offset(x + 9f, y + 3.5f))
    }

    // HoH Crown or Deputy Badge above head
    if (isHoH) {
        val crownPath = Path().apply {
            moveTo(x - 10f, y - 24f)
            lineTo(x - 12f, y - 34f)
            lineTo(x - 5f, y - 29f)
            lineTo(x, y - 36f)
            lineTo(x + 5f, y - 29f)
            lineTo(x + 12f, y - 34f)
            lineTo(x + 10f, y - 24f)
            close()
        }
        drawPath(path = crownPath, color = AntiqueGold)
    } else if (isDeputy) {
        drawCircle(color = AntiqueGold, radius = 5f, center = Offset(x, y - 28f))
        drawCircle(color = EmeraldBright, radius = 3f, center = Offset(x, y - 28f))
    }

    // Mood / Activity pill above NPC
    if (mood != null) {
        val moodColor = when (mood) {
            MoodActivity.ARGUING -> BroadcastCrimson
            MoodActivity.FLIRTING -> WarmTerracotta
            MoodActivity.SCHEMING -> AntiqueGold
            MoodActivity.DANCING -> PoolShimmer
            MoodActivity.COOKING -> Color(0xFFE09F3E)
            MoodActivity.GOSSIPING -> Color(0xFFE27C55)
            MoodActivity.CHILLING -> EmeraldBright
        }
        val tagText = buildString {
            if (isShip) append("♥ ")
            else if (isAllied) append("★ ")
            append(mood.tag)
        }
        val mLayout = textMeasurer.measure(tagText, style = moodStyle)
        val pw = mLayout.size.width + 10f
        val ph = mLayout.size.height + 4f
        val py = y - (if (isHoH || isDeputy) 54f else 44f)
        drawRoundRect(
            color = moodColor,
            topLeft = Offset(x - pw / 2f, py),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawText(
            textLayoutResult = mLayout,
            topLeft = Offset(x - mLayout.size.width / 2f, py + 2f)
        )
    }

    // Crisp Name Tag Pill below character
    val nLayout = textMeasurer.measure(nameLabel, style = labelStyle)
    val nw = nLayout.size.width + 14f
    val nh = nLayout.size.height + 6f
    val ny = y + 22f
    drawRoundRect(
        color = if (isPlayer) AntiqueGold else Obsidian.copy(alpha = 0.85f),
        topLeft = Offset(x - nw / 2f, ny),
        size = Size(nw, nh),
        cornerRadius = CornerRadius(7f, 7f)
    )
    drawText(
        textLayoutResult = nLayout,
        color = if (isPlayer) Obsidian else EditorialOffWhite,
        topLeft = Offset(x - nLayout.size.width / 2f, ny + 3f)
    )
}
