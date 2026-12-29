package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.data.model.CameraAngle
import com.example.data.model.WeatherCondition
import com.example.engine.MatchPhase
import com.example.engine.MatchSnapshot
import com.example.engine.PitchDim
import com.example.engine.PlayerAgent
import com.example.ui.theme.BarlowCondensed
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Football League 2027-style 3D Broadcast Pitch Renderer.
 * Features:
 * - Multi-tier stadium bowl with floodlight towers, sweeping beams, and glowing LED ribbon boards
 * - True perspective-projected emerald turf with mowing stripes & weather sheen (Clear/Night/Rain/Fog)
 * - 3D goal cages with cross-mesh nets & animated goal ripple wave
 * - Articulated athletes (boots, socks, legs in stride, shorts, shaded jersey, arms, head, hair)
 * - On-pitch pass-target indicator arrow, stamina ring under controlled player, shot power arc
 * - Floating nameplate under the controlled player & corner tactical radar minimap
 */
@Composable
fun PitchCanvas(
    snapshot: MatchSnapshot,
    showRadar: Boolean,
    modifier: Modifier = Modifier,
) {
    val homePrimary = remember(snapshot.homePrimaryHex) { hexToColor(snapshot.homePrimaryHex) }
    val homeSecondary = remember(snapshot.homeSecondaryHex) { hexToColor(snapshot.homeSecondaryHex, Color.White) }
    val awayPrimary = remember(snapshot.awayPrimaryHex) { hexToColor(snapshot.awayPrimaryHex, Color(0xFFEF4444)) }
    val awaySecondary = remember(snapshot.awaySecondaryHex) { hexToColor(snapshot.awaySecondaryHex, Color.White) }
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val isPortrait = h > w

        // 1. Stadium Sky & Upper Atmosphere
        val skyTop = when (snapshot.weather) {
            WeatherCondition.NIGHT -> Color(0xFF030712)
            WeatherCondition.RAIN -> Color(0xFF09131F)
            WeatherCondition.FOG -> Color(0xFF2B3A4A)
            WeatherCondition.CLEAR -> Color(0xFF0A2A52)
        }
        val skyMid = when (snapshot.weather) {
            WeatherCondition.NIGHT -> Color(0xFF0B172A)
            WeatherCondition.RAIN -> Color(0xFF142433)
            WeatherCondition.FOG -> Color(0xFF475569)
            WeatherCondition.CLEAR -> Color(0xFF1D4E7A)
        }
        drawRect(Brush.verticalGradient(listOf(skyTop, skyMid, Color(0xFF0A2218))), size = size)

        val horizonY = if (isPortrait) h * 0.16f else h * 0.21f
        val standTop = horizonY - (if (isPortrait) h * 0.085f else h * 0.12f)

        // Multi-tier Stadium Grandstands & Roof Fascia
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF070C16), Color(0xFF131D30), Color(0xFF0A111D)),
                startY = standTop,
                endY = horizonY,
            ),
            topLeft = Offset(0f, standTop),
            size = Size(w, horizonY - standTop),
        )
        // Upper roof overhang glow strip
        drawRect(
            color = Color(0xFF334155).copy(alpha = 0.5f),
            topLeft = Offset(0f, standTop),
            size = Size(w, 4f),
        )
        // Stadium tier divider band
        drawLine(
            color = Color(0xFF22D3EE).copy(alpha = 0.28f),
            start = Offset(0f, standTop + (horizonY - standTop) * 0.45f),
            end = Offset(w, standTop + (horizonY - standTop) * 0.45f),
            strokeWidth = 2.5f,
        )

        // Corner Floodlight Towers & Volumetric Beams
        val towerPositions = listOf(w * 0.11f, w * 0.89f)
        for (tx in towerPositions) {
            // Tower mast
            drawLine(
                color = Color(0xFF1E293B),
                start = Offset(tx, standTop - 16f),
                end = Offset(tx, standTop + 26f),
                strokeWidth = 6f,
            )
            // Bright LED rack
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(tx - 16f, standTop - 18f),
                size = Size(32f, 10f),
                cornerRadius = CornerRadius(3f, 3f),
            )
            if (snapshot.weather != WeatherCondition.CLEAR) {
                val beamAlpha = if (snapshot.weather == WeatherCondition.NIGHT) 0.22f else 0.14f
                val beamPath = Path().apply {
                    moveTo(tx - 12f, standTop - 12f)
                    lineTo(tx + 12f, standTop - 12f)
                    lineTo(if (tx < w * 0.5f) w * 0.55f else w * 0.99f, h * 0.72f)
                    lineTo(if (tx < w * 0.5f) w * 0.01f else w * 0.45f, h * 0.72f)
                    close()
                }
                drawPath(
                    beamPath,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = beamAlpha), Color.Transparent),
                        startY = standTop,
                        endY = h * 0.72f,
                    ),
                )
            }
        }

        // Packed Stadium Crowd Mosaic (two tiers of supporter dots)
        val crowdAlpha = if (snapshot.weather == WeatherCondition.FOG) 0.22f else 0.68f
        val cols = 64
        val rows = 4
        for (r in 0 until rows) {
            val cy = standTop + 10f + r * ((horizonY - standTop - 14f) / rows)
            for (c in 0 until cols) {
                val cx = (c + 0.5f) * (w / cols)
                val seed = (c * 31 + r * 17)
                val tint = when {
                    seed % 5 == 0 -> homePrimary
                    seed % 5 == 1 -> awayPrimary
                    seed % 7 == 0 -> Color(0xFFF5B700)
                    seed % 4 == 0 -> Color(0xFFE2E8F0)
                    else -> Color(0xFF475569)
                }
                drawCircle(tint.copy(alpha = crowdAlpha * (0.55f + (r * 0.1f))), radius = 2.6f, center = Offset(cx, cy))
            }
        }

        // 3D Projection function tailored for Broadcast TV / Replay zoom
        val isG2G = snapshot.cameraAngle == CameraAngle.GOAL_TO_GOAL
        val replayZoom = if (snapshot.phase == MatchPhase.REPLAY || snapshot.phase == MatchPhase.GOAL_CELEBRATION) 1.24f else 1.0f
        val perspectiveStrength = when (snapshot.cameraAngle) {
            CameraAngle.SIDELINE -> 0.48f
            CameraAngle.GOAL_TO_GOAL -> 0.52f
            CameraAngle.DYNAMIC -> 0.38f
            CameraAngle.TV -> 0.34f
        }
        val baseZoom = snapshot.cameraZoom * replayZoom * (if (isPortrait) 1.02f else 1.08f)

        fun project(wx: Float, wy: Float, wz: Float = 0f): Triple<Float, Float, Float> {
            val rx: Float
            val ry: Float
            if (isG2G || isPortrait) {
                rx = (wy - snapshot.cameraY * 0.55f) / (PitchDim.HALF_W * 1.12f)
                ry = (snapshot.cameraX * 0.72f - wx) / (PitchDim.HALF_L * 0.88f)
            } else {
                rx = (wx - snapshot.cameraX * 0.82f) / (PitchDim.HALF_L * 0.88f)
                ry = (wy - snapshot.cameraY * 0.48f) / (PitchDim.HALF_W * 1.14f)
            }
            val depth = (ry * 0.5f + 0.5f).coerceIn(-0.2f, 1.55f)
            val perspScale = (1f - perspectiveStrength + depth * perspectiveStrength * 1.48f) * baseZoom
            val sx = w * 0.5f + rx * (w * 0.49f) * perspScale
            val pitchTop = horizonY + (if (isPortrait) h * 0.02f else h * 0.03f)
            val pitchSpan = if (isPortrait) h * 0.68f else h * 0.72f
            val sy = pitchTop + (ry * 0.5f + 0.5f) * pitchSpan - wz * 15f * perspScale
            return Triple(sx, sy, perspScale)
        }

        // Trackside Apron (dark emerald surround beyond touchlines)
        val a1 = project(-PitchDim.HALF_L - 8f, -PitchDim.HALF_W - 6f)
        val a2 = project(PitchDim.HALF_L + 8f, -PitchDim.HALF_W - 6f)
        val a3 = project(PitchDim.HALF_L + 8f, PitchDim.HALF_W + 6f)
        val a4 = project(-PitchDim.HALF_L - 8f, PitchDim.HALF_W + 6f)
        val apronPath = Path().apply {
            moveTo(a1.first, a1.second); lineTo(a2.first, a2.second)
            lineTo(a3.first, a3.second); lineTo(a4.first, a4.second); close()
        }
        drawPath(apronPath, Color(0xFF0A3A24))

        // Glowing LED Perimeter Ad Boards
        val ledTopLeft = project(-PitchDim.HALF_L - 2f, -PitchDim.HALF_W - 2.8f)
        val ledTopRight = project(PitchDim.HALF_L + 2f, -PitchDim.HALF_W - 2.8f)
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(homePrimary, Color(0xFF00E676), Color(0xFFF5B700), Color(0xFF22D3EE), awayPrimary),
            ),
            start = Offset(ledTopLeft.first, ledTopLeft.second),
            end = Offset(ledTopRight.first, ledTopRight.second),
            strokeWidth = 9f,
        )
        drawLine(
            color = Color.White.copy(alpha = 0.55f),
            start = Offset(ledTopLeft.first, ledTopLeft.second - 4f),
            end = Offset(ledTopRight.first, ledTopRight.second - 4f),
            strokeWidth = 1.6f,
        )

        // 2. Lush Alternating Mowed Turf Stripes
        val darkGrass = when (snapshot.weather) {
            WeatherCondition.RAIN -> Color(0xFF0E4D2E)
            WeatherCondition.NIGHT -> Color(0xFF0F6238)
            WeatherCondition.CLEAR -> Color(0xFF147D44)
            WeatherCondition.FOG -> Color(0xFF196843)
        }
        val lightGrass = when (snapshot.weather) {
            WeatherCondition.RAIN -> Color(0xFF15663E)
            WeatherCondition.NIGHT -> Color(0xFF17804C)
            WeatherCondition.CLEAR -> Color(0xFF1D9654)
            WeatherCondition.FOG -> Color(0xFF217A4F)
        }
        val stripeCount = 14
        val stripeLen = PitchDim.LENGTH / stripeCount
        for (i in 0 until stripeCount) {
            val x0 = -PitchDim.HALF_L + i * stripeLen
            val x1 = x0 + stripeLen
            val p1 = project(x0, -PitchDim.HALF_W)
            val p2 = project(x1, -PitchDim.HALF_W)
            val p3 = project(x1, PitchDim.HALF_W)
            val p4 = project(x0, PitchDim.HALF_W)
            val path = Path().apply {
                moveTo(p1.first, p1.second); lineTo(p2.first, p2.second)
                lineTo(p3.first, p3.second); lineTo(p4.first, p4.second); close()
            }
            drawPath(path, if (i % 2 == 0) darkGrass else lightGrass)
        }

        // Subtle sunlit / floodlight pitch sheen
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = if (snapshot.weather == WeatherCondition.RAIN) 0.14f else 0.08f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.52f),
                radius = w * 0.55f,
            ),
            size = size,
        )

        // 3. Crisp White Pitch Markings
        val lineColor = Color.White.copy(alpha = 0.90f)
        fun drawLine3D(x1: Float, y1: Float, x2: Float, y2: Float, stroke: Float = 2.8f, color: Color = lineColor) {
            val a = project(x1, y1, 0f)
            val b = project(x2, y2, 0f)
            drawLine(color, Offset(a.first, a.second), Offset(b.first, b.second), strokeWidth = stroke)
        }
        drawLine3D(-PitchDim.HALF_L, -PitchDim.HALF_W, PitchDim.HALF_L, -PitchDim.HALF_W, 3.6f)
        drawLine3D(-PitchDim.HALF_L, PitchDim.HALF_W, PitchDim.HALF_L, PitchDim.HALF_W, 3.6f)
        drawLine3D(-PitchDim.HALF_L, -PitchDim.HALF_W, -PitchDim.HALF_L, PitchDim.HALF_W, 3.6f)
        drawLine3D(PitchDim.HALF_L, -PitchDim.HALF_W, PitchDim.HALF_L, PitchDim.HALF_W, 3.6f)
        drawLine3D(0f, -PitchDim.HALF_W, 0f, PitchDim.HALF_W, 3.0f)

        // Center Circle & Spot
        val circleSegs = 32
        for (i in 0 until circleSegs) {
            val a1 = (i.toFloat() / circleSegs) * Math.PI * 2.0
            val a2 = ((i + 1).toFloat() / circleSegs) * Math.PI * 2.0
            drawLine3D(
                (cos(a1) * PitchDim.CENTER_CIRCLE_R).toFloat(),
                (sin(a1) * PitchDim.CENTER_CIRCLE_R).toFloat(),
                (cos(a2) * PitchDim.CENTER_CIRCLE_R).toFloat(),
                (sin(a2) * PitchDim.CENTER_CIRCLE_R).toFloat(),
                2.6f,
            )
        }
        val cSpot = project(0f, 0f)
        drawCircle(lineColor, radius = 4.5f * cSpot.third, center = Offset(cSpot.first, cSpot.second))

        // Penalty Boxes, 6-Yard Goal Areas, Penalty Spots & D-Arcs
        for (side in listOf(-1f, 1f)) {
            val gx = side * PitchDim.HALF_L
            val px = side * (PitchDim.HALF_L - PitchDim.PENALTY_DEPTH)
            val ax = side * (PitchDim.HALF_L - PitchDim.GOAL_AREA_DEPTH)
            drawLine3D(px, -PitchDim.PENALTY_HALF_W, px, PitchDim.PENALTY_HALF_W, 2.7f)
            drawLine3D(gx, -PitchDim.PENALTY_HALF_W, px, -PitchDim.PENALTY_HALF_W, 2.7f)
            drawLine3D(gx, PitchDim.PENALTY_HALF_W, px, PitchDim.PENALTY_HALF_W, 2.7f)
            drawLine3D(ax, -PitchDim.GOAL_AREA_HALF_W, ax, PitchDim.GOAL_AREA_HALF_W, 2.2f)
            drawLine3D(gx, -PitchDim.GOAL_AREA_HALF_W, ax, -PitchDim.GOAL_AREA_HALF_W, 2.2f)
            drawLine3D(gx, PitchDim.GOAL_AREA_HALF_W, ax, PitchDim.GOAL_AREA_HALF_W, 2.2f)
            val pSpot = project(side * (PitchDim.HALF_L - PitchDim.PENALTY_SPOT_DIST), 0f)
            drawCircle(lineColor, radius = 3.8f * pSpot.third, center = Offset(pSpot.first, pSpot.second))
            // Penalty D-arc
            val arcCenter = side * (PitchDim.HALF_L - PitchDim.PENALTY_SPOT_DIST)
            for (k in -8 until 8) {
                val ang1 = (if (side > 0) Math.PI else 0.0) + k * 0.075
                val ang2 = (if (side > 0) Math.PI else 0.0) + (k + 1) * 0.075
                val x1 = arcCenter + (cos(ang1) * 9.15).toFloat()
                val x2 = arcCenter + (cos(ang2) * 9.15).toFloat()
                if ((side > 0 && x1 < px) || (side < 0 && x1 > px)) {
                    drawLine3D(x1, (sin(ang1) * 9.15).toFloat(), x2, (sin(ang2) * 9.15).toFloat(), 2.2f)
                }
            }
        }

        // Corner Flags
        val corners = listOf(
            -PitchDim.HALF_L to -PitchDim.HALF_W,
            -PitchDim.HALF_L to PitchDim.HALF_W,
            PitchDim.HALF_L to -PitchDim.HALF_W,
            PitchDim.HALF_L to PitchDim.HALF_W,
        )
        for ((cx, cy) in corners) {
            val base = project(cx, cy, 0f)
            val top = project(cx, cy, 1.5f)
            drawLine(Color.White, Offset(base.first, base.second), Offset(top.first, top.second), 2.4f)
            drawRect(Color(0xFFF5B700), topLeft = Offset(top.first, top.second), size = Size(8f * top.third, 5f * top.third))
        }

        // 4. Training Cones & Target Hoops
        for (cone in snapshot.trainingCones) {
            val cp = project(cone.x, cone.y, 0.3f)
            drawCircle(if (cone.cleared) Color(0xFF00E676) else Color(0xFFF97316), radius = 8f * cp.third, center = Offset(cp.first, cp.second))
            drawCircle(Color.White, radius = 3.5f * cp.third, center = Offset(cp.first, cp.second))
        }
        for (ring in snapshot.trainingTargets) {
            val rp = project(ring.x, ring.y, ring.z)
            drawCircle(Color(0xFFF5B700), radius = (ring.radius * 12f * rp.third).coerceAtLeast(12f), center = Offset(rp.first, rp.second), style = Stroke(width = 4.5f))
            drawCircle(Color(0xFFF5B700).copy(alpha = 0.25f), radius = (ring.radius * 12f * rp.third).coerceAtLeast(12f), center = Offset(rp.first, rp.second))
        }

        // 5. Pass-Target Indicator Line & Shot Power Arc (Signature FL27 Assist!)
        val controlled = snapshot.players.firstOrNull { it.id == snapshot.controlledPlayerId }
        if (controlled != null && snapshot.ball.ownerId == controlled.id && snapshot.trainingDrill == null) {
            val passTarget = snapshot.players
                .filter { it.team == 0 && it.id != controlled.id && !it.sentOff }
                .minByOrNull { mate ->
                    val dx = mate.x - controlled.x
                    val dy = mate.y - controlled.y
                    val d = hypot(dx, dy).coerceAtLeast(1f)
                    val dot = (dx * cos(controlled.facing) + dy * sin(controlled.facing)) / d
                    if (dot > 0.25f) d * (1.2f - dot) else 999f
                }
            if (passTarget != null && hypot(passTarget.x - controlled.x, passTarget.y - controlled.y) < 34f) {
                val pStart = project(controlled.x, controlled.y, 0.05f)
                val pEnd = project(passTarget.x, passTarget.y, 0.05f)
                drawLine(
                    color = Color(0xFF00E676).copy(alpha = 0.45f),
                    start = Offset(pStart.first, pStart.second),
                    end = Offset(pEnd.first, pEnd.second),
                    strokeWidth = 2.6f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                )
                drawOval(
                    color = Color(0xFF00E676).copy(alpha = 0.65f),
                    topLeft = Offset(pEnd.first - 14f * pEnd.third, pEnd.second - 7f * pEnd.third),
                    size = Size(28f * pEnd.third, 14f * pEnd.third),
                    style = Stroke(width = 2.2f),
                )
            }
        }

        // 6. 3D Goals with Back Mesh Nets & Dynamic Ripple
        drawGoal3D(-PitchDim.HALF_L, -1f, snapshot.netRippleLeft, ::project)
        drawGoal3D(PitchDim.HALF_L, 1f, snapshot.netRippleRight, ::project)

        // 7. Depth-Sorted Articulated 3D Athletes
        val sortedPlayers = snapshot.players.filter { !it.sentOff }.sortedBy { project(it.x, it.y).second }
        for (player in sortedPlayers) {
            val (px, py, pScale) = project(player.x, player.y, player.z)
            val isControlled = player.id == snapshot.controlledPlayerId
            val primary = when {
                player.isGk && player.team == 0 -> Color(0xFFF5B700)
                player.isGk && player.team == 1 -> Color(0xFF22D3EE)
                player.team == 0 -> homePrimary
                else -> awayPrimary
            }
            val secondary = if (player.team == 0) homeSecondary else awaySecondary
            val shortsColor = if (player.team == 0) Color(0xFFF1F5F9) else Color(0xFF0F172A)
            drawArticulatedAthlete(
                p = player,
                x = px,
                y = py,
                scale = pScale,
                primary = primary,
                secondary = secondary,
                shortsColor = shortsColor,
                isControlled = isControlled,
                shootCharge = if (isControlled) snapshot.shootCharge else 0f,
                textMeasurer = textMeasurer,
            )
        }

        // 8. 3D Ball with Spin Trail & Altitude Shadow Separation
        val trail = snapshot.ball.trail
        for (idx in trail.indices) {
            val tp = project(trail[idx].x, trail[idx].y, trail[idx].z)
            val alpha = (idx.toFloat() / trail.size.coerceAtLeast(1)) * 0.42f
            drawCircle(Color.White.copy(alpha = alpha), radius = 4.6f * tp.third, center = Offset(tp.first, tp.second))
        }
        val ballGround = project(snapshot.ball.x, snapshot.ball.y, 0f)
        val ballAir = project(snapshot.ball.x, snapshot.ball.y, snapshot.ball.z)
        val heightFactor = (1f - snapshot.ball.z * 0.08f).coerceIn(0.42f, 1.0f)
        drawOval(
            color = Color.Black.copy(alpha = 0.48f * heightFactor),
            topLeft = Offset(ballGround.first - 8f * ballGround.third * heightFactor, ballGround.second - 4.5f * ballGround.third * heightFactor),
            size = Size(16f * ballGround.third * heightFactor, 9f * ballGround.third * heightFactor),
        )
        val bRadius = (6.8f + snapshot.ball.z * 0.95f) * ballAir.third
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFE2E8F0), Color(0xFF94A3B8)),
                center = Offset(ballAir.first - bRadius * 0.25f, ballAir.second - bRadius * 0.25f),
                radius = bRadius * 1.4f,
            ),
            radius = bRadius,
            center = Offset(ballAir.first, ballAir.second),
        )
        drawCircle(Color(0xFF0F172A), radius = bRadius * 0.36f, center = Offset(ballAir.first + bRadius * 0.2f, ballAir.second - bRadius * 0.14f))
        drawCircle(Color(0xFF0F172A), radius = bRadius * 0.24f, center = Offset(ballAir.first - bRadius * 0.28f, ballAir.second + bRadius * 0.24f))

        // 9. Weather FX (Diagonal Rain Streaks / Atmospheric Fog)
        if (snapshot.weather == WeatherCondition.RAIN) {
            val phase = (snapshot.clockSeconds * 280f) % 45f
            for (r in 0 until 54) {
                val rx = ((r * 37f + phase * 3.8f) % w)
                val ry = ((r * 61f + phase * 13f) % h)
                drawLine(Color(0xFFBAE6FD).copy(alpha = 0.30f), Offset(rx, ry), Offset(rx - 10f, ry + 28f), strokeWidth = 1.8f)
            }
        }
        if (snapshot.weather == WeatherCondition.FOG) {
            drawRect(
                Brush.verticalGradient(
                    0f to Color(0xFFCBD5E1).copy(alpha = 0.44f),
                    0.45f to Color(0xFFCBD5E1).copy(alpha = 0.15f),
                    1f to Color.Transparent,
                ),
                size = size,
            )
        }

        // 10. FL27 Center-Bottom Tactical Radar Minimap
        if (showRadar && snapshot.trainingDrill == null) {
            val rw = if (isPortrait) w * 0.36f else w * 0.20f
            val rh = rw * (PitchDim.WIDTH / PitchDim.LENGTH)
            val rx = (w - rw) * 0.5f
            val ry = if (isPortrait) h * 0.87f else h * 0.82f
            drawRoundRect(
                color = Color(0xFF050A14).copy(alpha = 0.80f),
                topLeft = Offset(rx, ry),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(10f, 10f),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.32f),
                topLeft = Offset(rx, ry),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = 1.4f),
            )
            drawLine(Color.White.copy(alpha = 0.28f), Offset(rx + rw / 2f, ry), Offset(rx + rw / 2f, ry + rh), 1.2f)
            drawCircle(Color.White.copy(alpha = 0.24f), radius = rh * 0.18f, center = Offset(rx + rw / 2f, ry + rh / 2f), style = Stroke(1f))
            for (pl in snapshot.players) {
                if (pl.sentOff) continue
                val mx = rx + ((pl.x + PitchDim.HALF_L) / PitchDim.LENGTH) * rw
                val my = ry + ((pl.y + PitchDim.HALF_W) / PitchDim.WIDTH) * rh
                val dotC = if (pl.id == snapshot.controlledPlayerId) Color(0xFF00E676) else if (pl.team == 0) homePrimary else awayPrimary
                drawCircle(dotC, radius = if (pl.id == snapshot.controlledPlayerId) 4.2f else 2.8f, center = Offset(mx, my))
            }
            val bx = rx + ((snapshot.ball.x + PitchDim.HALF_L) / PitchDim.LENGTH) * rw
            val by = ry + ((snapshot.ball.y + PitchDim.HALF_W) / PitchDim.WIDTH) * rh
            drawCircle(Color.White, radius = 3.2f, center = Offset(bx, by))
        }
    }
}

private fun DrawScope.drawGoal3D(
    goalX: Float,
    sideSign: Float,
    ripple: Float,
    project: (Float, Float, Float) -> Triple<Float, Float, Float>,
) {
    val backX = goalX + sideSign * (2.9f + ripple * 1.6f)
    val bl = project(goalX, -PitchDim.GOAL_HALF_W, 0f)
    val br = project(goalX, PitchDim.GOAL_HALF_W, 0f)
    val tl = project(goalX, -PitchDim.GOAL_HALF_W, PitchDim.GOAL_HEIGHT)
    val tr = project(goalX, PitchDim.GOAL_HALF_W, PitchDim.GOAL_HEIGHT)
    val bbl = project(backX, -PitchDim.GOAL_HALF_W, 0f)
    val bbr = project(backX, PitchDim.GOAL_HALF_W, 0f)
    val btl = project(backX, -PitchDim.GOAL_HALF_W, PitchDim.GOAL_HEIGHT)
    val btr = project(backX, PitchDim.GOAL_HALF_W, PitchDim.GOAL_HEIGHT)

    val netFill = Color.White.copy(alpha = 0.22f + ripple * 0.28f)
    val topNet = Path().apply {
        moveTo(tl.first, tl.second); lineTo(btl.first, btl.second)
        lineTo(btr.first, btr.second); lineTo(tr.first, tr.second); close()
    }
    drawPath(topNet, netFill)
    val backNet = Path().apply {
        moveTo(btl.first, btl.second); lineTo(bbl.first, bbl.second)
        lineTo(bbr.first, bbr.second); lineTo(btr.first, btr.second); close()
    }
    drawPath(backNet, Color.White.copy(alpha = 0.14f + ripple * 0.20f))

    // Cross-mesh net lines
    val gridSteps = 5
    for (i in 1 until gridSteps) {
        val f = i.toFloat() / gridSteps
        val y = -PitchDim.GOAL_HALF_W + f * PitchDim.GOAL_WIDTH
        val tFront = project(goalX, y, PitchDim.GOAL_HEIGHT)
        val tBack = project(backX, y, PitchDim.GOAL_HEIGHT)
        val bBack = project(backX, y, 0f)
        drawLine(Color.White.copy(alpha = 0.34f), Offset(tFront.first, tFront.second), Offset(tBack.first, tBack.second), 1f)
        drawLine(Color.White.copy(alpha = 0.34f), Offset(tBack.first, tBack.second), Offset(bBack.first, bBack.second), 1f)
    }

    // Solid white metallic posts & crossbar
    drawLine(Color.White, Offset(bl.first, bl.second), Offset(tl.first, tl.second), 4.5f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(br.first, br.second), Offset(tr.first, tr.second), 4.5f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(tl.first, tl.second), Offset(tr.first, tr.second), 4.8f, cap = StrokeCap.Round)
}

private fun DrawScope.drawArticulatedAthlete(
    p: PlayerAgent,
    x: Float,
    y: Float,
    scale: Float,
    primary: Color,
    secondary: Color,
    shortsColor: Color,
    isControlled: Boolean,
    shootCharge: Float,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
) {
    // Ground contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(x - 13f * scale, y - 5.5f * scale),
        size = Size(26f * scale, 11f * scale),
    )

    // Controlled player marker ring + Stamina arc + Shot charge power arc!
    if (isControlled) {
        drawOval(
            color = Color(0xFF00E676).copy(alpha = 0.85f),
            topLeft = Offset(x - 18f * scale, y - 9.5f * scale),
            size = Size(36f * scale, 19f * scale),
            style = Stroke(width = 2.8f * scale),
        )
        // Floating active green triangle pointer above head
        val tri = Path().apply {
            moveTo(x, y - 47f * scale)
            lineTo(x - 6f * scale, y - 55f * scale)
            lineTo(x + 6f * scale, y - 55f * scale)
            close()
        }
        drawPath(tri, Color(0xFF00E676))

        // Live Shot Power arc beneath feet while charging
        if (shootCharge > 0.04f) {
            val arcColor = when {
                shootCharge > 0.84f -> Color(0xFFEF4444)
                shootCharge > 0.55f -> Color(0xFFF5B700)
                else -> Color(0xFF00E676)
            }
            drawArc(
                color = arcColor,
                startAngle = 15f,
                sweepAngle = (shootCharge * 150f).coerceAtMost(150f),
                useCenter = false,
                topLeft = Offset(x - 24f * scale, y - 14f * scale),
                size = Size(48f * scale, 26f * scale),
                style = Stroke(width = 4.2f * scale, cap = StrokeCap.Round),
            )
        }
    }

    val skinTone = when (p.id % 4) {
        0 -> Color(0xFFE0B48C)
        1 -> Color(0xFFC68642)
        2 -> Color(0xFF8D5524)
        else -> Color(0xFFF1C9A5)
    }
    val hairColor = if (p.id % 5 == 0) Color(0xFF452C14) else Color(0xFF0F172A)

    val diveX = if (p.diveTimer > 0f) p.diveDir * 15f * scale else 0f
    val slideY = if (p.slideTimer > 0f) 9f * scale else 0f
    val moving = hypot(p.vx, p.vy) > 0.6f
    val legSwing = if (moving) sin(p.stridePhase) * 6.5f * scale else 0f
    val armSwing = -legSwing * 0.7f
    val bob = if (moving) abs(sin(p.stridePhase)) * 3.8f * scale else 0f

    // Articulated Legs & Socks & Boots
    drawLine(skinTone, Offset(x - 4f * scale + diveX, y - 13f * scale + slideY), Offset(x - 4f * scale + legSwing + diveX, y - 1f * scale + slideY), strokeWidth = 3.8f * scale, cap = StrokeCap.Round)
    drawLine(skinTone, Offset(x + 4f * scale + diveX, y - 13f * scale + slideY), Offset(x + 4f * scale - legSwing + diveX, y - 1f * scale + slideY), strokeWidth = 3.8f * scale, cap = StrokeCap.Round)
    // Socks
    drawLine(primary, Offset(x - 4f * scale + legSwing * 0.6f + diveX, y - 6f * scale + slideY), Offset(x - 4f * scale + legSwing + diveX, y - 1f * scale + slideY), strokeWidth = 4.2f * scale, cap = StrokeCap.Round)
    drawLine(primary, Offset(x + 4f * scale - legSwing * 0.6f + diveX, y - 6f * scale + slideY), Offset(x + 4f * scale - legSwing + diveX, y - 1f * scale + slideY), strokeWidth = 4.2f * scale, cap = StrokeCap.Round)

    // Shorts
    drawRoundRect(
        color = shortsColor,
        topLeft = Offset(x - 7.5f * scale + diveX, y - 18f * scale - bob + slideY),
        size = Size(15f * scale, 7.5f * scale),
        cornerRadius = CornerRadius(2.5f * scale, 2.5f * scale),
    )

    // Shaded Jersey Torso + Collar Stripe
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(primary, primary.copy(alpha = 0.85f))),
        topLeft = Offset(x - 8.5f * scale + diveX, y - 31f * scale - bob + slideY),
        size = Size(17f * scale, 14.5f * scale),
        cornerRadius = CornerRadius(4.5f * scale, 4.5f * scale),
    )
    drawLine(
        color = secondary,
        start = Offset(x - 7.5f * scale + diveX, y - 28f * scale - bob + slideY),
        end = Offset(x + 7.5f * scale + diveX, y - 28f * scale - bob + slideY),
        strokeWidth = 3.0f * scale,
    )

    // Arms
    val gkStretch = if (p.isGk && p.diveTimer > 0f) p.diveDir * 10f * scale else 0f
    drawLine(skinTone, Offset(x - 8.5f * scale + diveX, y - 28f * scale - bob + slideY), Offset(x - 11f * scale + armSwing + diveX + gkStretch, y - 19f * scale - bob + slideY), strokeWidth = 3.2f * scale, cap = StrokeCap.Round)
    drawLine(skinTone, Offset(x + 8.5f * scale + diveX, y - 28f * scale - bob + slideY), Offset(x + 11f * scale - armSwing + diveX + gkStretch, y - 19f * scale - bob + slideY), strokeWidth = 3.2f * scale, cap = StrokeCap.Round)

    // Head + Hair
    drawCircle(skinTone, radius = 5.8f * scale, center = Offset(x + diveX, y - 36f * scale - bob + slideY))
    drawArc(
        color = hairColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(x - 5.8f * scale + diveX, y - 41.8f * scale - bob + slideY),
        size = Size(11.6f * scale, 8.6f * scale),
    )

    // Skill aura
    if (p.skillTimer > 0f) {
        drawCircle(Color(0xFF22D3EE).copy(alpha = 0.8f), radius = 20f * scale, center = Offset(x, y - 16f * scale), style = Stroke(width = 2.6f))
    }

    // Active Player Nameplate Pill below feet (FL27 style)
    if (isControlled) {
        val label = p.name.substringAfterLast(" ")
        val layout = textMeasurer.measure(
            text = label,
            style = TextStyle(
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = Color.White,
            ),
        )
        drawRoundRect(
            color = Color(0xFF0A0F1A).copy(alpha = 0.72f),
            topLeft = Offset(x - layout.size.width / 2f - 5f, y + 10f * scale),
            size = Size(layout.size.width + 10f, layout.size.height + 2f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        drawText(layout, topLeft = Offset(x - layout.size.width / 2f, y + 11f * scale))
    }
}
