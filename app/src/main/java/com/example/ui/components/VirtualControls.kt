package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.PitchElectric
import com.example.ui.theme.StadiumMidnight
import com.example.ui.theme.TrophyGold
import kotlin.math.hypot

/**
 * Football League 2027 glossy translucent sports controls:
 * - Dynamic floating left stick with sprint outer ring glow
 * - Ergonomic right diamond: PASS/SWITCH, THROUGH/PRESS, SHOOT/TACKLE (hold to power + loft),
 *   plus SKILL burst chip!
 */
@Composable
fun VirtualMatchControls(
    isAttacking: Boolean,
    isPortrait: Boolean,
    shootCharge: Float,
    onJoystickChange: (x: Float, y: Float, sprinting: Boolean) -> Unit,
    onShootHeldChange: (Boolean) -> Unit,
    onPassOrSwitch: () -> Unit,
    onLobOrPress: () -> Unit,
    onSkillMove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        VirtualJoystick(isPortrait = isPortrait, onMove = onJoystickChange)

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (shootCharge > 0.04f) {
                    Box(
                        modifier = Modifier
                            .width(92.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(99.dp)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(shootCharge.coerceIn(0f, 1f))
                                .height(10.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(PitchElectric, TrophyGold, AlertCrimson),
                                    ),
                                ),
                        )
                    }
                }
                Surface(
                    onClick = onSkillMove,
                    color = Color(0xFF0A1628).copy(alpha = 0.62f),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, BroadcastCyan.copy(alpha = 0.85f)),
                    modifier = Modifier.testTag("btn_skill_move"),
                ) {
                    Text(
                        text = "SKILL",
                        fontFamily = BarlowCondensed,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 0.8.sp,
                        color = BroadcastCyan,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        maxLines = 1,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                GlassActionButton(
                    label = if (isAttacking) "PASS" else "SWITCH",
                    sub = if (isAttacking) "B" else "SW",
                    accentColor = if (isAttacking) PitchElectric else BroadcastCyan,
                    sizeDp = 64,
                    testTag = "btn_pass_switch",
                    onTap = onPassOrSwitch,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    GlassActionButton(
                        label = if (isAttacking) "THROUGH" else "PRESS",
                        sub = if (isAttacking) "LOB" else "PR",
                        accentColor = BroadcastCyan,
                        sizeDp = 58,
                        testTag = "btn_lob_press",
                        onTap = onLobOrPress,
                    )
                    GlassHoldActionButton(
                        label = if (isAttacking) "SHOOT" else "TACKLE",
                        sub = if (isAttacking) "HOLD" else "SLIDE",
                        accentColor = if (isAttacking) TrophyGold else AlertCrimson,
                        sizeDp = 72,
                        testTag = "btn_shoot_slide",
                        onHeldChange = onShootHeldChange,
                    )
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    isPortrait: Boolean,
    onMove: (x: Float, y: Float, sprinting: Boolean) -> Unit,
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 64f
    Box(
        modifier = Modifier
            .size(130.dp)
            .testTag("virtual_joystick")
            .pointerInput(isPortrait) {
                detectDragGestures(
                    onDragEnd = { knob = Offset.Zero; onMove(0f, 0f, false) },
                    onDragCancel = { knob = Offset.Zero; onMove(0f, 0f, false) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knob + dragAmount
                        val dist = hypot(next.x, next.y)
                        val clamped = if (dist > maxRadius) Offset(next.x / dist * maxRadius, next.y / dist * maxRadius) else next
                        knob = clamped
                        val normX = clamped.x / maxRadius
                        val normY = clamped.y / maxRadius
                        val sprint = (dist / maxRadius) > 0.78f
                        if (isPortrait) onMove(-normY, normX, sprint) else onMove(normX, normY, sprint)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val isSprinting = hypot(knob.x, knob.y) > maxRadius * 0.78f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(StadiumMidnight.copy(alpha = 0.16f), StadiumMidnight.copy(alpha = 0.56f)),
                    center = c,
                    radius = size.minDimension * 0.48f,
                ),
                radius = size.minDimension * 0.48f,
                center = c,
            )
            drawCircle(
                color = if (isSprinting) PitchElectric.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.42f),
                radius = size.minDimension * 0.48f,
                center = c,
                style = Stroke(width = if (isSprinting) 3.6f else 2.2f),
            )
            drawCircle(Color.White.copy(alpha = 0.18f), radius = size.minDimension * 0.34f, center = c, style = Stroke(width = 1.4f))
            val thumb = Offset(c.x + knob.x, c.y + knob.y)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        if (isSprinting) PitchElectric else Color.White.copy(alpha = 0.92f),
                        if (isSprinting) Color(0xFF059669) else Color(0xFF94A3B8).copy(alpha = 0.85f),
                    ),
                    center = Offset(thumb.x - 4f, thumb.y - 4f),
                    radius = 24.dp.toPx(),
                ),
                radius = 22.dp.toPx(),
                center = thumb,
            )
        }
    }
}

@Composable
private fun GlassActionButton(
    label: String,
    sub: String,
    accentColor: Color,
    sizeDp: Int,
    testTag: String,
    onTap: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(accentColor.copy(alpha = 0.28f), StadiumMidnight.copy(alpha = 0.68f)),
                ),
            )
            .border(2.2.dp, accentColor.copy(alpha = 0.9f), CircleShape)
            .testTag(testTag)
            .pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White, maxLines = 1)
            Text(sub, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = accentColor, maxLines = 1)
        }
    }
}

@Composable
private fun GlassHoldActionButton(
    label: String,
    sub: String,
    accentColor: Color,
    sizeDp: Int,
    testTag: String,
    onHeldChange: (Boolean) -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    if (pressed) listOf(accentColor.copy(alpha = 0.65f), accentColor.copy(alpha = 0.28f))
                    else listOf(accentColor.copy(alpha = 0.34f), StadiumMidnight.copy(alpha = 0.72f)),
                ),
            )
            .border(2.8.dp, accentColor, CircleShape)
            .testTag(testTag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onHeldChange(true)
                        tryAwaitRelease()
                        pressed = false
                        onHeldChange(false)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White, maxLines = 1)
            Text(sub, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = accentColor, maxLines = 1)
        }
    }
}
