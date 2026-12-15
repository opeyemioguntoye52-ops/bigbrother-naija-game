package com.example.ui.game

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BroadcastCrimson
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.EditorialOffWhite
import com.example.ui.theme.Obsidian
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.WarmSandMuted
import com.example.ui.theme.WarmTerracotta
import kotlin.math.hypot

@Composable
fun VirtualThumbJoystick(
    onVectorChange: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(124.dp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                val maxRadius = size.width * 0.36f
                val center = Offset(size.width / 2f, size.height / 2f)

                detectDragGestures(
                    onDragStart = { startPos ->
                        isActive = true
                        val delta = startPos - center
                        val dist = hypot(delta.x, delta.y).coerceAtLeast(1f)
                        val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
                        knobOffset = clamped
                        onVectorChange(Offset(clamped.x / maxRadius, clamped.y / maxRadius))
                    },
                    onDragEnd = {
                        isActive = false
                        knobOffset = Offset.Zero
                        onVectorChange(Offset.Zero)
                    },
                    onDragCancel = {
                        isActive = false
                        knobOffset = Offset.Zero
                        onVectorChange(Offset.Zero)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val delta = change.position - center
                        val dist = hypot(delta.x, delta.y).coerceAtLeast(1f)
                        val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
                        knobOffset = clamped
                        val normX = clamped.x / maxRadius
                        val normY = clamped.y / maxRadius
                        if (hypot(normX, normY) < 0.12f) {
                            onVectorChange(Offset.Zero)
                        } else {
                            onVectorChange(Offset(normX, normY))
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.width * 0.44f
            val innerR = size.width * 0.19f

            drawCircle(
                color = Obsidian.copy(alpha = 0.65f),
                radius = outerR,
                center = center
            )
            drawCircle(
                color = if (isActive) AntiqueGold else AntiqueGold.copy(alpha = 0.45f),
                radius = outerR,
                center = center,
                style = Stroke(width = 2.5f)
            )
            // Cardinal directional ticks
            for (dir in listOf(
                Offset(0f, -outerR + 8f),
                Offset(0f, outerR - 8f),
                Offset(-outerR + 8f, 0f),
                Offset(outerR - 8f, 0f)
            )) {
                drawCircle(
                    color = AntiqueGold.copy(alpha = 0.45f),
                    radius = 2.5f,
                    center = center + dir
                )
            }

            // Thumbstick Nub
            val knobPos = center + knobOffset
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AntiqueGold, WarmTerracotta),
                    center = knobPos,
                    radius = innerR
                ),
                radius = innerR,
                center = knobPos
            )
            drawCircle(
                color = EditorialOffWhite.copy(alpha = 0.65f),
                radius = innerR,
                center = knobPos,
                style = Stroke(width = 1.8f)
            )
        }
    }
}

enum class ContextActionStyle {
    TALK,
    DIARY,
    CHALLENGE,
    LOCKED,
    IDLE
}

@Composable
fun ContextActionButton(
    label: String,
    subLabel: String?,
    style: ContextActionStyle,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = when (style) {
            ContextActionStyle.TALK -> AntiqueGold
            ContextActionStyle.DIARY -> BroadcastCrimson
            ContextActionStyle.CHALLENGE -> WarmTerracotta
            ContextActionStyle.LOCKED -> ObsidianCard
            ContextActionStyle.IDLE -> ObsidianCard.copy(alpha = 0.85f)
        },
        label = "action_bg"
    )
    val contentColor = when (style) {
        ContextActionStyle.TALK -> Obsidian
        ContextActionStyle.DIARY -> EditorialOffWhite
        ContextActionStyle.CHALLENGE -> EditorialOffWhite
        ContextActionStyle.LOCKED -> WarmSandMuted
        ContextActionStyle.IDLE -> WarmSandMuted
    }
    val icon: ImageVector = when (style) {
        ContextActionStyle.TALK -> Icons.Filled.ChatBubble
        ContextActionStyle.DIARY -> Icons.Filled.Mic
        ContextActionStyle.CHALLENGE -> Icons.Filled.Star
        ContextActionStyle.LOCKED -> Icons.Filled.Lock
        ContextActionStyle.IDLE -> Icons.Filled.Explore
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 148.dp, minHeight = 56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(bgColor)
            .border(
                width = 1.5.dp,
                color = if (enabled) EditorialOffWhite.copy(alpha = 0.45f) else DeepEmerald,
                shape = RoundedCornerShape(28.dp)
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag("context_action_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(contentColor.copy(alpha = 0.14f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.8f)
                )
            }
        }
    }
}
