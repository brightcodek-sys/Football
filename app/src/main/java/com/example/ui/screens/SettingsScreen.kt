package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CameraAngle
import com.example.data.model.Difficulty
import com.example.data.model.GameSettings
import com.example.data.model.WeatherCondition
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.BroadcastMuted
import com.example.ui.theme.BroadcastWhite
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PitchElectric
import com.example.ui.theme.StadiumBorder
import com.example.ui.theme.StadiumMidnight
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StadiumSurfaceElevated
import com.example.ui.theme.TrophyGold

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onBack: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumMidnight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BroadcastWhite)
            }
            Text("SETTINGS & ARCHITECTURE", style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(color = StadiumSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, StadiumBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Match Defaults")
                        Text("Camera Angle", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CameraAngle.entries.forEach { cam ->
                                FilterChip(
                                    selected = settings.defaultCamera == cam,
                                    onClick = { onUpdateSettings { it.copy(defaultCamera = cam) } },
                                    label = { Text(cam.label) },
                                )
                            }
                        }
                        Text("AI Difficulty", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Difficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = settings.defaultDifficulty == diff,
                                    onClick = { onUpdateSettings { it.copy(defaultDifficulty = diff) } },
                                    label = { Text(diff.label) },
                                )
                            }
                        }
                        Text("Default Weather", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WeatherCondition.entries.forEach { w ->
                                FilterChip(
                                    selected = settings.defaultWeather == w,
                                    onClick = { onUpdateSettings { it.copy(defaultWeather = w) } },
                                    label = { Text(w.label) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(color = StadiumSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, StadiumBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Audio & HUD")
                        ToggleRow("Offline Commentary (TTS)", "Real-time match calls with zero internet", settings.commentaryEnabled) { v ->
                            onUpdateSettings { it.copy(commentaryEnabled = v) }
                        }
                        ToggleRow("Synthesized Match SFX", "Whistle, kick thuds, goal roar, post clang", settings.sfxEnabled) { v ->
                            onUpdateSettings { it.copy(sfxEnabled = v) }
                        }
                        ToggleRow("Tactical Radar Minimap", "Show live 22-player pitch radar", settings.showRadar) { v ->
                            onUpdateSettings { it.copy(showRadar = v) }
                        }
                        ToggleRow("Career Auto-Save", "Commit results instantly to Room SQLite", settings.autoSaveCareer) { v ->
                            onUpdateSettings { it.copy(autoSaveCareer = v) }
                        }
                    }
                }
            }

            item {
                Surface(color = StadiumSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, StadiumBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionHeader("Bluetooth Controller Mapping")
                        KeyMapRow("Left Stick / D-Pad", "Move Player (push far to Sprint)")
                        KeyMapRow("Button B / Cross", "Pass (Attack) / Switch (Defense)")
                        KeyMapRow("Button A / Circle", "Hold to Shoot / Slide Tackle")
                        KeyMapRow("Button X / Square", "Through Ball / Lob / Press")
                        KeyMapRow("Button Y / Triangle", "Skill Move Stepover Burst")
                        KeyMapRow("Start / Menu", "Pause Match")
                    }
                }
            }

            item {
                Surface(color = StadiumSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.45f))) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Architecture Blueprint", "60 FPS offline-first design")
                        Surface(color = StadiumSurfaceElevated, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = """
com.example/
├── data/
│   ├── db/         Room SQLite (9 tables, multi-slot saves)
│   ├── model/      MatchConfig, Weather, Camera, Formations
│   ├── seed/       16 Leagues + All 211 FIFA Nations
│   └── repository/ Economy, OptionFile JSON/CSV, PhotoPicker
├── engine/
│   ├── MatchEngine      60Hz fixed-step + 180f replay buffer
│   └── CommentaryAudio  Offline TTS + PCM AudioTrack SFX
├── lan/
│   ├── LanProtocol  UDP 47777 beacon, QR payload, KitClash
│   └── LanManager   TCP 47778 lobby + UDP 47779 low-latency sync
└── ui/
    ├── components/  PitchCanvas 3D, VirtualControls, ZXing QR
    └── screens/     Home, Friendly, Match, Career, LAN, DB
                                """.trimIndent(),
                                fontFamily = JetBrainsMono,
                                fontSize = 10.sp,
                                color = PitchElectric,
                                lineHeight = 14.sp,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Text(
                            "LAN Sync: Host is authoritative at 60Hz. UDP beacon advertises lobby IP/port on 255.255.255.255:47777; TCP port 47778 handles reliable handshake, squad sync & kit clash validation; UDP port 47779 streams low-latency player input vectors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BroadcastMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun KeyMapRow(input: String, action: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(input, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = TrophyGold)
        Text(action, style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
    }
}
