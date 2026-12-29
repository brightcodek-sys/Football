package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.db.LeagueEntity
import com.example.data.db.PlayerEntity
import com.example.data.db.TeamEntity
import com.example.data.model.Confederation
import com.example.data.model.KitPattern
import com.example.data.repository.OptionFileResult
import com.example.ui.components.AttributeBar
import com.example.ui.components.ClubCrest
import com.example.ui.components.KitShirtPreview
import com.example.ui.components.RatingBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatMoney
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
import com.example.ui.theme.TrophyGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatabaseScreen(
    leagues: List<LeagueEntity>,
    clubs: List<TeamEntity>,
    nations: List<TeamEntity>,
    inspectedSquad: List<PlayerEntity>,
    optionFileStatus: OptionFileResult?,
    onBack: () -> Unit,
    onInspectTeam: (String) -> Unit,
    onExportJson: (Uri) -> Unit,
    onImportOptionFile: (Uri) -> Unit,
) {
    BackHandler(onBack = onBack)

    var tab by remember { mutableIntStateOf(0) } // 0=Clubs/Leagues, 1=211 Nations, 2=Option Files
    var selectedLeagueId by remember { mutableStateOf<String?>(null) }
    var selectedConf by remember { mutableStateOf<Confederation?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectedTeam by remember { mutableStateOf<TeamEntity?>(null) }
    var inspectedPlayer by remember { mutableStateOf<PlayerEntity?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) onExportJson(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImportOptionFile(uri) }

    val filteredClubs = remember(clubs, selectedLeagueId, searchQuery) {
        clubs.filter { c ->
            (selectedLeagueId == null || c.leagueId == selectedLeagueId) &&
                (searchQuery.isBlank() || c.name.contains(searchQuery, true) || c.country.contains(searchQuery, true))
        }
    }
    val filteredNations = remember(nations, selectedConf, searchQuery) {
        nations.filter { n ->
            (selectedConf == null || n.confederation == selectedConf!!.name) &&
                (searchQuery.isBlank() || n.name.contains(searchQuery, true) || n.shortCode.contains(searchQuery, true))
        }
    }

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
            Text("WORLD DATABASE & OPTION FILES", style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("${leagues.size} Leagues • ${clubs.size} Clubs") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("${nations.size} FIFA Nations") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("JSON / CSV Mods") })
            }

            if (tab != 2) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (tab == 0) "Search clubs or countries..." else "Search all 211 FIFA nations...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            when (tab) {
                0 -> {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = selectedLeagueId == null, onClick = { selectedLeagueId = null }, label = { Text("All") })
                        leagues.forEach { lg ->
                            FilterChip(selected = selectedLeagueId == lg.id, onClick = { selectedLeagueId = lg.id }, label = { Text(lg.name) })
                        }
                    }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(filteredClubs, key = { it.id }) { team ->
                            TeamDatabaseRow(team) {
                                inspectedTeam = team
                                onInspectTeam(team.id)
                            }
                        }
                    }
                }
                1 -> {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = selectedConf == null, onClick = { selectedConf = null }, label = { Text("All (${nations.size})") })
                        Confederation.entries.forEach { c ->
                            FilterChip(selected = selectedConf == c, onClick = { selectedConf = c }, label = { Text(c.name) })
                        }
                    }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(filteredNations, key = { it.id }) { nation ->
                            TeamDatabaseRow(nation) {
                                inspectedTeam = nation
                                onInspectTeam(nation.id)
                            }
                        }
                    }
                }
                2 -> {
                    Surface(color = StadiumSurface, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, StadiumBorder)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader("Editable Local Option Files", "Zero permissions needed • Uses Android SAF")
                            Text(
                                "Update club names, kit colors, patterns, crests, and player rosters safely using editable JSON or CSV Option Files stored locally on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BroadcastMuted,
                            )
                            Button(
                                onClick = { exportLauncher.launch("apex_pitch_option_file.json") },
                                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_export_option_file"),
                            ) {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("EXPORT JSON OPTION FILE")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/*")) },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_import_option_file"),
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("IMPORT JSON OR CSV OPTION FILE")
                            }
                            optionFileStatus?.let { res ->
                                Text(
                                    text = res.message,
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    color = if (res.success) PitchElectric else TrophyGold,
                                )
                            }
                            Surface(color = StadiumSurfaceElevated, shape = RoundedCornerShape(12.dp)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("CSV SCHEMA:", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastCyan)
                                    Text(
                                        "team_id,player_name,position,overall,age,speed,passing,shooting,tackling,goalkeeping",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        color = BroadcastWhite,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Team Squad Sheet
    if (inspectedTeam != null) {
        val team = inspectedTeam!!
        ModalBottomSheet(onDismissRequest = { inspectedTeam = null }, containerColor = StadiumSurface) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClubCrest(team.shortCode, team.primaryHex, team.secondaryHex, size = 48.dp, customCrestPath = team.customCrestPath)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(team.name, style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
                        Text("${team.country} • ${team.confederation} • ${team.stadiumName}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                    }
                    KitShirtPreview(
                        team.primaryHex,
                        team.secondaryHex,
                        runCatching { KitPattern.valueOf(team.kitPattern) }.getOrDefault(KitPattern.SOLID),
                        size = 44.dp,
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(inspectedSquad, key = { it.id }) { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { inspectedPlayer = p }
                                .background(StadiumSurfaceElevated, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("#${p.shirtNumber}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = BroadcastMuted, modifier = Modifier.width(28.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, color = BroadcastWhite)
                                Text("${p.position} • Age ${p.age} • ${p.preferredFoot} foot (${p.weakFoot}★ WF)", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                            }
                            RatingBadge(p.overall)
                        }
                    }
                }
            }
        }
    }

    // Player Full 9-Attribute Inspector
    if (inspectedPlayer != null) {
        val p = inspectedPlayer!!
        ModalBottomSheet(onDismissRequest = { inspectedPlayer = null }, containerColor = StadiumSurface) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(p.name.uppercase(), style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
                        Text("${p.position} • Age ${p.age} • ${p.nationality} • POT ${p.potential}", fontFamily = JetBrainsMono, fontSize = 11.sp, color = TrophyGold)
                    }
                    RatingBadge(p.overall)
                }
                Text("Value ${formatMoney(p.marketValue)} • Wage ${formatMoney(p.weeklyWage)}/wk • Foot: ${p.preferredFoot} (${p.weakFoot}★ WF)", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                Spacer(Modifier.height(4.dp))
                AttributeBar("Speed", p.speed)
                AttributeBar("Acceleration", p.acceleration)
                AttributeBar("Stamina", p.stamina)
                AttributeBar("Ball Control", p.control)
                AttributeBar("Strength", p.strength)
                AttributeBar("Tackling", p.tackling)
                AttributeBar("Passing", p.passing)
                AttributeBar("Shooting", p.shooting)
                AttributeBar("Goalkeeping", p.goalkeeping)
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun TeamDatabaseRow(team: TeamEntity, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = StadiumSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StadiumBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ClubCrest(team.shortCode, team.primaryHex, team.secondaryHex, size = 40.dp, customCrestPath = team.customCrestPath)
            Column(modifier = Modifier.weight(1f)) {
                Text(team.name, style = MaterialTheme.typography.titleMedium, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${team.shortCode} • ${team.confederation} • ${team.country}", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
            }
            RatingBadge(team.overallRating)
        }
    }
}
