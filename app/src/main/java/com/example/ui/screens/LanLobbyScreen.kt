package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.TeamEntity
import com.example.data.model.MatchConfig
import com.example.data.model.MatchMode
import com.example.data.model.StadiumCatalog
import com.example.data.model.WeatherCondition
import com.example.lan.LanHelpers
import com.example.lan.LanLobbyInfo
import com.example.lan.LanManager
import com.example.lan.LanPorts
import com.example.lan.LanRole
import com.example.ui.components.ClubCrest
import com.example.ui.components.HeroBannerImage
import com.example.ui.components.QrCodeCanvas
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AlertAmber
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
import com.example.ui.theme.StadiumSurfaceElevated

@Composable
fun LanLobbyScreen(
    lanManager: LanManager,
    clubs: List<TeamEntity>,
    nations: List<TeamEntity>,
    customTeams: List<TeamEntity>,
    onBack: () -> Unit,
    onLaunchLanMatch: (MatchConfig) -> Unit,
) {
    BackHandler {
        lanManager.stopAll()
        onBack()
    }

    val lanState by lanManager.state.collectAsState()
    var selectedTeam by remember(clubs, customTeams) { mutableStateOf(customTeams.firstOrNull() ?: clubs.firstOrNull()) }
    var pickingTeam by remember { mutableStateOf(false) }
    var weather by remember { mutableStateOf(WeatherCondition.NIGHT) }
    var stadium by remember { mutableStateOf(StadiumCatalog.presets.first()) }
    var durationMin by remember { mutableIntStateOf(3) }
    var joinInput by remember { mutableStateOf("") }

    val qrPayload = remember(lanState.localIp, selectedTeam, weather, stadium, durationMin) {
        LanLobbyInfo(
            hostIp = lanState.localIp,
            port = LanPorts.LOBBY_TCP,
            lobbyName = "${selectedTeam?.shortCode ?: "APX"} Arena",
            hostTeamId = selectedTeam?.id ?: "club_mci",
            hostTeamName = selectedTeam?.name ?: "Host XI",
            hostPrimaryHex = selectedTeam?.primaryHex ?: "#10B981",
            stadiumName = stadium.name,
            weather = weather,
            durationMinutes = durationMin,
        ).toQrPayload()
    }

    val clash = remember(selectedTeam, lanState.connectedPeerHex) {
        if (selectedTeam != null && lanState.connectedPeerHex != null) {
            LanHelpers.checkKitClash(selectedTeam!!.primaryHex, lanState.connectedPeerHex!!)
        } else null
    }

    LaunchedEffect(lanState.matchStartTrigger) {
        if (lanState.matchStartTrigger) {
            lanManager.clearStartTrigger()
            val myTeam = selectedTeam ?: clubs.firstOrNull() ?: return@LaunchedEffect
            val oppId = lanState.connectedPeerTeamId ?: clubs.getOrNull(1)?.id ?: "club_rma"
            onLaunchLanMatch(
                MatchConfig(
                    mode = if (lanState.mode == LanRole.HOSTING) MatchMode.LAN_HOST else MatchMode.LAN_CLIENT,
                    homeTeamId = myTeam.id,
                    awayTeamId = oppId,
                    stadiumName = stadium.name,
                    weather = weather,
                    durationMinutes = durationMin,
                    lanHostIp = if (lanState.mode == LanRole.HOSTING) lanState.localIp else joinInput.substringBefore(":"),
                ),
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumMidnight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { lanManager.stopAll(); onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BroadcastWhite)
            }
            Text("LOCAL LAN / HOTSPOT 1V1", style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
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
                HeroBannerImage(
                    drawableRes = R.drawable.img_lan_arena,
                    contentDescription = "Local multiplayer tactical pitch",
                    aspectRatio = 16f / 7.5f,
                ) {
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Text("ZERO INTERNET DATA REQUIRED", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastCyan, letterSpacing = 1.sp)
                        Text("UDP DISCOVERY • TCP LOBBY • LOW-LATENCY SYNC", style = MaterialTheme.typography.titleLarge, color = BroadcastWhite)
                    }
                }
            }

            // Status & Local IP card
            item {
                Surface(
                    color = StadiumSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.5f)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("DEVICE LAN IP", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                            Text("${lanState.localIp}:${LanPorts.LOBBY_TCP}", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BroadcastCyan)
                        }
                        Text(lanState.statusText, style = MaterialTheme.typography.bodySmall, color = PitchElectric)
                        if (clash != null && clash.hasClash) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AlertAmber, modifier = Modifier.size(16.dp))
                                Text(clash.recommendation, style = MaterialTheme.typography.bodySmall, color = AlertAmber)
                            }
                        }
                    }
                }
            }

            // My Squad Picker + Lobby Options
            item {
                Surface(color = StadiumSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, StadiumBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Lobby Settings")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                selectedTeam?.let { ClubCrest(it.shortCode, it.primaryHex, it.secondaryHex, size = 38.dp) }
                                Column {
                                    Text(selectedTeam?.name ?: "Select Squad", style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                                    Text("Career custom, club, or 211 nations", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                                }
                            }
                            OutlinedButton(onClick = { pickingTeam = true }) { Text("CHANGE") }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WeatherCondition.entries.forEach { w ->
                                FilterChip(selected = weather == w, onClick = { weather = w }, label = { Text(w.label) })
                            }
                            listOf(2, 3, 5).forEach { m ->
                                FilterChip(selected = durationMin == m, onClick = { durationMin = m }, label = { Text("${m}m") })
                            }
                        }
                    }
                }
            }

            // Host / Scan Actions
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val t = selectedTeam ?: return@Button
                            lanManager.startHosting(
                                lobbyName = "${t.shortCode} Hotspot",
                                hostTeamId = t.id,
                                hostTeamName = t.name,
                                hostPrimaryHex = t.primaryHex,
                                stadiumName = stadium.name,
                                weather = weather,
                                durationMinutes = durationMin,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BroadcastCyan, contentColor = StadiumDeep),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("btn_host_lan"),
                    ) {
                        Icon(Icons.Filled.Router, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("HOST MATCH", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                    OutlinedButton(
                        onClick = { lanManager.startDiscovering() },
                        modifier = Modifier.weight(1f).height(50.dp).testTag("btn_scan_lan"),
                    ) {
                        Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("SCAN WI-FI", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                }
            }

            // QR Code when hosting
            if (lanState.mode == LanRole.HOSTING) {
                item {
                    Surface(color = StadiumSurface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, BroadcastCyan.copy(alpha = 0.5f))) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("SCAN QR OR ENTER IP ON PLAYER 2", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastCyan)
                            QrCodeCanvas(payload = qrPayload, size = 160.dp)
                            Text(qrPayload, fontFamily = JetBrainsMono, fontSize = 9.sp, color = BroadcastMuted)
                            Button(
                                onClick = { lanManager.sendStartMatch() },
                                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (lanState.isConnected) "START 1V1 MATCH" else "START TEST MATCH", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }

            // Discovered Nearby Lobbies
            if (lanState.discoveredLobbies.isNotEmpty() && lanState.mode == LanRole.DISCOVERING) {
                item { SectionHeader("Discovered Local Matches") }
                items(lanState.discoveredLobbies, key = { it.hostIp }) { lobby ->
                    Surface(
                        onClick = {
                            val t = selectedTeam ?: return@Surface
                            lanManager.connectToHost(lobby.hostIp, lobby.port, t.id, t.name, t.primaryHex)
                        },
                        color = StadiumSurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.5f)),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(lobby.lobbyName, style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                                Text("${lobby.hostIp} • ${lobby.hostTeamName} • ${lobby.weather.label}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                            }
                            Text("JOIN", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, color = PitchElectric, fontSize = 18.sp)
                        }
                    }
                }
            }

            // Direct IP / QR Payload Join
            item {
                Surface(color = StadiumSurface, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, StadiumBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Direct IP / QR Payload Join")
                        OutlinedTextField(
                            value = joinInput,
                            onValueChange = { joinInput = it },
                            placeholder = { Text("192.168.43.1:47778 or APEXPITCH://...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                val parsed = LanLobbyInfo.parseQrOrIp(joinInput) ?: return@Button
                                val t = selectedTeam ?: return@Button
                                lanManager.connectToHost(parsed.first, parsed.second, t.id, t.name, t.primaryHex)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("CONNECT TO HOST", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }

    if (pickingTeam) {
        TeamPickerSheet(
            title = "Pick Your LAN Squad",
            clubs = clubs,
            nations = nations,
            customTeams = customTeams,
            onDismiss = { pickingTeam = false },
            onSelect = {
                selectedTeam = it
                pickingTeam = false
            },
        )
    }
}
