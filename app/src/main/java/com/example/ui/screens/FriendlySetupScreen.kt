package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.TeamEntity
import com.example.data.model.CameraAngle
import com.example.data.model.Difficulty
import com.example.data.model.GameSettings
import com.example.data.model.MatchConfig
import com.example.data.model.MatchMode
import com.example.data.model.StadiumCatalog
import com.example.data.model.WeatherCondition
import com.example.lan.LanHelpers
import com.example.ui.components.ClubCrest
import com.example.ui.components.RatingBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AlertAmber
import com.example.ui.theme.BarlowCondensed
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
import com.example.ui.theme.TrophyGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendlySetupScreen(
    clubs: List<TeamEntity>,
    nations: List<TeamEntity>,
    customTeams: List<TeamEntity>,
    settings: GameSettings,
    onBack: () -> Unit,
    onKickoff: (MatchConfig) -> Unit,
) {
    BackHandler(onBack = onBack)

    val allTeams = remember(clubs, nations, customTeams) { customTeams + clubs + nations }
    var homeTeam by remember(allTeams) { mutableStateOf(clubs.firstOrNull() ?: allTeams.firstOrNull()) }
    var awayTeam by remember(allTeams) { mutableStateOf(clubs.getOrNull(1) ?: allTeams.getOrNull(1)) }
    var weather by remember { mutableStateOf(settings.defaultWeather) }
    var camera by remember { mutableStateOf(settings.defaultCamera) }
    var difficulty by remember { mutableStateOf(settings.defaultDifficulty) }
    var stadium by remember { mutableStateOf(StadiumCatalog.presets.first()) }
    var durationMin by remember { mutableIntStateOf(settings.defaultDurationMinutes) }
    var aiVsAi by remember { mutableStateOf(false) }
    var pickingHome by remember { mutableStateOf<Boolean?>(null) }

    val clash = remember(homeTeam, awayTeam) {
        if (homeTeam != null && awayTeam != null) {
            LanHelpers.checkKitClash(homeTeam!!.primaryHex, awayTeam!!.primaryHex)
        } else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumMidnight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("friendly_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BroadcastWhite)
            }
            Text(
                text = "EXHIBITION MATCH SETUP",
                style = MaterialTheme.typography.headlineMedium,
                color = BroadcastWhite,
                modifier = Modifier.weight(1f),
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Team Face-off Card
            item {
                Surface(
                    color = StadiumSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, StadiumBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TeamSelectSlot(
                                label = "HOME",
                                team = homeTeam,
                                modifier = Modifier.weight(1f).testTag("pick_home_team"),
                                onClick = { pickingHome = true },
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            ) {
                                Text("VS", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = TrophyGold)
                                IconButton(
                                    onClick = {
                                        val tmp = homeTeam
                                        homeTeam = awayTeam
                                        awayTeam = tmp
                                    },
                                ) {
                                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap teams", tint = BroadcastMuted)
                                }
                            }
                            TeamSelectSlot(
                                label = "AWAY",
                                team = awayTeam,
                                modifier = Modifier.weight(1f).testTag("pick_away_team"),
                                onClick = { pickingHome = false },
                            )
                        }

                        if (clash != null && clash.hasClash) {
                            Surface(
                                color = AlertAmber.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AlertAmber.copy(alpha = 0.55f)),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AlertAmber, modifier = Modifier.size(18.dp))
                                    Text(clash.recommendation, style = MaterialTheme.typography.bodySmall, color = AlertAmber)
                                }
                            }
                        }
                    }
                }
            }

            // Weather
            item {
                SectionHeader("Weather & Lighting")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WeatherCondition.entries.forEach { w ->
                        FilterChip(
                            selected = weather == w,
                            onClick = { weather = w },
                            label = { Text(w.label) },
                        )
                    }
                }
            }

            // Camera Angle
            item {
                SectionHeader("Camera Angle")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CameraAngle.entries.forEach { cam ->
                        FilterChip(
                            selected = camera == cam,
                            onClick = { camera = cam },
                            label = { Text(cam.label) },
                        )
                    }
                }
            }

            // Difficulty
            item {
                SectionHeader("AI Difficulty")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Difficulty.entries.forEach { d ->
                        FilterChip(
                            selected = difficulty == d,
                            onClick = { difficulty = d },
                            label = { Text(d.label) },
                        )
                    }
                }
            }

            // Duration & AI vs AI
            item {
                Surface(
                    color = StadiumSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, StadiumBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Match Duration (Real Mins)")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 5, 8).forEach { m ->
                                FilterChip(
                                    selected = durationMin == m,
                                    onClick = { durationMin = m },
                                    label = { Text("${m}m", fontFamily = JetBrainsMono) },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("AI vs AI Broadcast Mode", style = MaterialTheme.typography.titleMedium, color = BroadcastWhite)
                                Text("Watch both sides compete autonomously", style = MaterialTheme.typography.bodySmall, color = BroadcastMuted)
                            }
                            Switch(checked = aiVsAi, onCheckedChange = { aiVsAi = it })
                        }
                    }
                }
            }

            // Stadium Selector
            item {
                SectionHeader("Stadium")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StadiumCatalog.presets.forEach { st ->
                        Surface(
                            onClick = { stadium = st },
                            color = if (stadium.id == st.id) PitchEmerald.copy(alpha = 0.2f) else StadiumSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (stadium.id == st.id) PitchEmerald else StadiumBorder),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(st.name, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite, maxLines = 1)
                                Text("${st.city} • ${st.capacity / 1000}K", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Sticky Kickoff Button
        Surface(
            color = StadiumDeep,
            border = BorderStroke(1.dp, StadiumBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    val h = homeTeam ?: return@Button
                    val a = awayTeam ?: return@Button
                    onKickoff(
                        MatchConfig(
                            mode = if (aiVsAi) MatchMode.AI_VS_AI else MatchMode.FRIENDLY,
                            homeTeamId = h.id,
                            awayTeamId = a.id,
                            stadiumName = stadium.name,
                            stadiumCapacity = stadium.capacity,
                            weather = weather,
                            cameraAngle = camera,
                            difficulty = difficulty,
                            durationMinutes = durationMin,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(54.dp)
                    .testTag("btn_start_friendly_match"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("KICK OFF NOW", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = 1.sp)
            }
        }
    }

    // Team Picker Bottom Sheet
    if (pickingHome != null) {
        TeamPickerSheet(
            title = if (pickingHome == true) "Select Home Team" else "Select Away Team",
            clubs = clubs,
            nations = nations,
            customTeams = customTeams,
            onDismiss = { pickingHome = null },
            onSelect = { team ->
                if (pickingHome == true) homeTeam = team else awayTeam = team
                pickingHome = null
            },
        )
    }
}

@Composable
private fun TeamSelectSlot(
    label: String,
    team: TeamEntity?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = StadiumSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StadiumBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label, fontFamily = JetBrainsMono, fontSize = 9.sp, color = PitchElectric, letterSpacing = 1.sp)
            if (team != null) {
                ClubCrest(team.shortCode, team.primaryHex, team.secondaryHex, size = 48.dp, customCrestPath = team.customCrestPath)
                Text(
                    text = team.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = BroadcastWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                RatingBadge(team.overallRating)
            } else {
                Text("Tap to pick", color = BroadcastMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamPickerSheet(
    title: String,
    clubs: List<TeamEntity>,
    nations: List<TeamEntity>,
    customTeams: List<TeamEntity>,
    onDismiss: () -> Unit,
    onSelect: (TeamEntity) -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Clubs, 1=211 Nations, 2=Custom
    var query by remember { mutableStateOf("") }
    val source = when (tab) {
        1 -> nations
        2 -> customTeams
        else -> clubs
    }
    val filtered = remember(source, query) {
        if (query.isBlank()) source else source.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.shortCode.contains(query, ignoreCase = true) ||
                it.country.contains(query, ignoreCase = true)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = StadiumSurface) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Clubs (${clubs.size})") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Nations (${nations.size})") })
                if (customTeams.isNotEmpty()) {
                    FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("Career") })
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search club, country, or FIFA code...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(filtered, key = { it.id }) { team ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(team) }
                            .background(StadiumSurfaceElevated, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ClubCrest(team.shortCode, team.primaryHex, team.secondaryHex, size = 38.dp, customCrestPath = team.customCrestPath)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(team.name, style = MaterialTheme.typography.titleMedium, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${team.shortCode} • ${team.confederation} • ${team.country}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                        }
                        RatingBadge(team.overallRating)
                    }
                }
            }
        }
    }
}
