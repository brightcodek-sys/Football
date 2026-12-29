package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MatchMode
import com.example.data.model.MatchSummary
import com.example.engine.MatchEngine
import com.example.engine.MatchPhase
import com.example.ui.components.PitchCanvas
import com.example.ui.components.VirtualMatchControls
import com.example.ui.components.hexToColor
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.BroadcastMuted
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PitchElectric
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumDeep
import com.example.ui.theme.StadiumMidnight
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.TrophyGold

@Composable
fun MatchScreen(
    engine: MatchEngine,
    showRadar: Boolean,
    onExitMatch: () -> Unit,
    onFinishMatch: (MatchSummary) -> Unit,
) {
    val snapshot by engine.snapshot.collectAsState()
    val context = LocalContext.current
    val activity = remember(context) { context as? Activity }
    var landscapeLocked by remember { mutableStateOf(true) }

    // Auto-orient into immersive Football League 2027 landscape mode during live matches
    DisposableEffect(activity, landscapeLocked) {
        val original = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = if (landscapeLocked) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.requestedOrientation = original
        }
    }

    BackHandler {
        if (snapshot.phase == MatchPhase.LIVE || snapshot.phase == MatchPhase.KICKOFF) {
            engine.togglePause()
        } else {
            onExitMatch()
        }
    }

    // 60 FPS Choreographer fixed-delta loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                engine.step(dt)
            }
        }
    }

    val matchMinute = ((snapshot.clockSeconds / snapshot.totalMatchSeconds.coerceAtLeast(1f)) * 90f).toInt().coerceIn(0, 90)
    val clockLabel = if (snapshot.half == 2 && matchMinute >= 89) "90+1'" else String.format("%02d'", matchMinute)
    val totalPos = (snapshot.homePossessionTicks + snapshot.awayPossessionTicks).coerceAtLeast(1)
    val homePos = (snapshot.homePossessionTicks * 100) / totalPos

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumDeep),
    ) {
        val isPortrait = maxHeight > maxWidth

        PitchCanvas(
            snapshot = snapshot,
            showRadar = showRadar,
            modifier = Modifier.fillMaxSize(),
        )

        // FL27 Corner Broadcast Scoreboard Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (snapshot.trainingDrill != null) {
                Surface(
                    color = StadiumMidnight.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(snapshot.trainingDrill!!.title.uppercase(), fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = BroadcastCyan)
                        Text("SCORE ${snapshot.trainingScore}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TrophyGold)
                        Text("${snapshot.trainingHits}/${snapshot.trainingAttempts}", fontFamily = JetBrainsMono, fontSize = 12.sp, color = BroadcastWhite)
                    }
                }
            } else {
                // Authentic Broadcast Scorebug
                Surface(
                    color = StadiumMidnight.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(modifier = Modifier.width(4.dp).height(20.dp).background(hexToColor(snapshot.homePrimaryHex), RoundedCornerShape(2.dp)))
                        Text(snapshot.homeShort, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = BroadcastWhite)
                        Surface(color = Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(5.dp)) {
                            Text(
                                text = "${snapshot.homeScore} : ${snapshot.awayScore}",
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = PitchElectric,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Text(snapshot.awayShort, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = BroadcastWhite)
                        Box(modifier = Modifier.width(4.dp).height(20.dp).background(hexToColor(snapshot.awayPrimaryHex), RoundedCornerShape(2.dp)))
                        Surface(color = PitchEmerald, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = clockLabel,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = StadiumDeep,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        if (!isPortrait) {
                            Text("POS $homePos%", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                        }
                    }
                }
            }

            // Right utility icons
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(color = Color.Black.copy(alpha = 0.55f), shape = RoundedCornerShape(6.dp)) {
                    Text("${snapshot.activeFps} FPS", fontFamily = JetBrainsMono, fontSize = 10.sp, color = PitchElectric, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                }
                IconButton(onClick = { landscapeLocked = !landscapeLocked }, modifier = Modifier.testTag("btn_toggle_orientation")) {
                    Icon(Icons.Filled.ScreenRotation, contentDescription = "Toggle orientation", tint = BroadcastWhite)
                }
                IconButton(onClick = { engine.cycleCamera() }, modifier = Modifier.testTag("btn_cycle_camera")) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Switch camera angle", tint = BroadcastWhite)
                }
                if (snapshot.trainingDrill != null) {
                    IconButton(onClick = { engine.restartDrill() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Reset drill", tint = BroadcastWhite)
                    }
                }
                IconButton(onClick = { engine.togglePause() }, modifier = Modifier.testTag("btn_pause_match")) {
                    Icon(Icons.Filled.Pause, contentDescription = "Pause match", tint = BroadcastWhite)
                }
            }
        }

        // Dynamic Broadcast Event Banner
        AnimatedVisibility(
            visible = snapshot.bannerEvent != null,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 66.dp),
        ) {
            snapshot.bannerEvent?.let { ev ->
                val accent = when (ev.accentType) {
                    "GOLD" -> TrophyGold
                    "RED" -> AlertCrimson
                    "CYAN" -> BroadcastCyan
                    else -> PitchElectric
                }
                Surface(
                    color = StadiumMidnight.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(2.dp, accent),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(ev.title, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = accent, letterSpacing = 1.2.sp)
                        Text(ev.subtitle, fontFamily = JetBrainsMono, fontSize = 11.sp, color = BroadcastWhite)
                    }
                }
            }
        }

        // Slow-Mo Replay Pill
        if (snapshot.phase == MatchPhase.REPLAY) {
            Surface(
                onClick = { engine.skipReplay() },
                color = StadiumMidnight.copy(alpha = 0.88f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.5.dp, TrophyGold),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 22.dp)
                    .testTag("btn_skip_replay"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.FastForward, contentDescription = null, tint = TrophyGold)
                    Text("REPLAY  •  TAP TO SKIP", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = BroadcastWhite)
                }
            }
        } else if (snapshot.mode != MatchMode.AI_VS_AI && snapshot.phase != MatchPhase.PAUSED && snapshot.phase != MatchPhase.FULL_TIME && snapshot.phase != MatchPhase.HALF_TIME) {
            VirtualMatchControls(
                isAttacking = snapshot.isAttacking || snapshot.trainingDrill != null,
                isPortrait = isPortrait,
                shootCharge = snapshot.shootCharge,
                onJoystickChange = { x, y, sprint -> engine.updateJoystick(x, y, sprint) },
                onShootHeldChange = { held -> engine.setShootHeld(held) },
                onPassOrSwitch = { engine.triggerPassOrSwitch() },
                onLobOrPress = { engine.triggerLobOrPress() },
                onSkillMove = { engine.triggerSkillMove() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            )
        }

        // Pause Overlay
        if (snapshot.phase == MatchPhase.PAUSED) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.68f)), contentAlignment = Alignment.Center) {
                Surface(color = StadiumSurface, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, StadiumBorder), modifier = Modifier.padding(24.dp).fillMaxWidth(if (isPortrait) 0.88f else 0.52f)) {
                    Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("MATCH PAUSED", style = MaterialTheme.typography.displayMedium, color = BroadcastWhite)
                        Text("${snapshot.stadiumName} • ${snapshot.weather.label} • ${snapshot.cameraAngle.shortLabel}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = BroadcastMuted)
                        Button(onClick = { engine.togglePause() }, colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep), modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_resume_match")) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null); Spacer(Modifier.width(8.dp))
                            Text("RESUME", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        OutlinedButton(onClick = { engine.cycleCamera() }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("CAMERA: ${snapshot.cameraAngle.label.uppercase()}", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onExitMatch, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_quit_match")) {
                            Text("EXIT TO MENU", color = AlertCrimson, fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Half-Time Overlay
        if (snapshot.phase == MatchPhase.HALF_TIME) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)), contentAlignment = Alignment.Center) {
                Surface(color = StadiumSurface, shape = RoundedCornerShape(22.dp), border = BorderStroke(1.5.dp, TrophyGold), modifier = Modifier.padding(24.dp).fillMaxWidth(if (isPortrait) 0.88f else 0.55f)) {
                    Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("HALF TIME", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = TrophyGold)
                        Text("${snapshot.homeShort}  ${snapshot.homeScore} - ${snapshot.awayScore}  ${snapshot.awayShort}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = BroadcastWhite)
                        Text("Possession: $homePos% - ${100 - homePos}%  •  Shots: ${snapshot.homeShots} - ${snapshot.awayShots}", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                        Button(onClick = { engine.startSecondHalf() }, colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep), modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_start_second_half")) {
                            Text("START SECOND HALF", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }
        }

        // Full-Time Summary
        if (snapshot.phase == MatchPhase.FULL_TIME) {
            val summary = engine.buildSummary()
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.78f)), contentAlignment = Alignment.Center) {
                Surface(color = StadiumSurface, shape = RoundedCornerShape(24.dp), border = BorderStroke(1.5.dp, PitchEmerald), modifier = Modifier.padding(20.dp).fillMaxWidth(if (isPortrait) 0.92f else 0.62f)) {
                    Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("FULL TIME", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 34.sp, color = PitchElectric)
                        Text("${summary.homeTeamName} vs ${summary.awayTeamName}", style = MaterialTheme.typography.titleMedium, color = BroadcastMuted)
                        Text("${summary.homeScore}  -  ${summary.awayScore}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 40.sp, color = BroadcastWhite)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            StatPair("POSSESSION", "${summary.homePossession}% - ${summary.awayPossession}%")
                            StatPair("SHOTS", "${summary.homeShots} - ${summary.awayShots}")
                            StatPair("CARDS", "${summary.homeYellowCards}Y - ${summary.awayYellowCards}Y")
                        }
                        if (summary.scorers.isNotEmpty()) {
                            Text("Scorers: ${summary.scorers.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = TrophyGold)
                        }
                        Spacer(Modifier.height(4.dp))
                        Button(onClick = { onFinishMatch(summary) }, colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep), modifier = Modifier.fillMaxWidth().height(50.dp).testTag("btn_finish_match")) {
                            Text("CONTINUE", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPair(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontFamily = JetBrainsMono, fontSize = 9.sp, color = BroadcastMuted)
        Text(value, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BroadcastWhite)
    }
}
