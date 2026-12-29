package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.TeamEntity
import com.example.data.model.Confederation
import com.example.data.model.GameSettings
import com.example.data.model.MatchConfig
import com.example.data.model.MatchMode
import com.example.data.model.WeatherCondition
import com.example.ui.components.ClubCrest
import com.example.ui.components.RatingBadge
import com.example.ui.components.SectionHeader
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
import com.example.ui.theme.TrophyGold

enum class TournamentPreset(
    val title: String,
    val subtitle: String,
    val isNational: Boolean,
    val confederation: Confederation?,
    val accentHex: String,
) {
    WORLD_CUP("World Cup 2027", "All 211 FIFA Nations • Knockout", true, null, "#F5B700"),
    CHAMPIONS("Champions Trophy", "Elite Clubs • Europe & World", false, Confederation.UEFA, "#22D3EE"),
    AFCON("Africa Cup of Nations", "CAF Giants • Nigeria, Morocco, Egypt", true, Confederation.CAF, "#10B981"),
    EUROS("European Cup", "UEFA Nations Championship", true, Confederation.UEFA, "#3B82F6"),
    COPA("Copa America", "CONMEBOL South American Clash", true, Confederation.CONMEBOL, "#FACC15"),
    ASIAN_CUP("Asian Cup", "AFC Continental Knockout", true, Confederation.AFC, "#A78BFA"),
}

@Composable
fun TournamentScreen(
    clubs: List<TeamEntity>,
    nations: List<TeamEntity>,
    settings: GameSettings,
    onBack: () -> Unit,
    onPlayMatch: (MatchConfig) -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedPreset by remember { mutableStateOf(TournamentPreset.WORLD_CUP) }
    val eligibleTeams = remember(selectedPreset, clubs, nations) {
        val base = if (selectedPreset.isNational) nations else clubs
        val filtered = selectedPreset.confederation?.let { conf ->
            base.filter { it.confederation == conf.name }
        } ?: base
        filtered.sortedByDescending { it.overallRating }
    }

    var userTeam by remember(selectedPreset, eligibleTeams) {
        mutableStateOf(eligibleTeams.firstOrNull())
    }
    var roundIndex by remember(selectedPreset, userTeam) { mutableIntStateOf(0) } // 0=QF,1=SF,2=FINAL,3=CHAMPION
    var pickingTeam by remember { mutableStateOf(false) }

    val bracketOpponents = remember(selectedPreset, userTeam, eligibleTeams) {
        val pool = eligibleTeams.filter { it.id != userTeam?.id }
        listOf(
            pool.getOrNull(4) ?: pool.lastOrNull(),
            pool.getOrNull(2) ?: pool.firstOrNull(),
            pool.getOrNull(0) ?: pool.firstOrNull(),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumMidnight)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("tournament_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = BroadcastWhite)
            }
            Text("FL27 TOURNAMENTS & CUPS", style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Tournament Selector Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TournamentPreset.entries.forEach { preset ->
                        val active = preset == selectedPreset
                        val accent = Color(android.graphics.Color.parseColor(preset.accentHex))
                        Surface(
                            onClick = { selectedPreset = preset },
                            color = if (active) accent.copy(alpha = 0.22f) else StadiumSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) accent else StadiumBorder),
                            modifier = Modifier.width(172.dp).testTag("cup_${preset.name.lowercase()}"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (preset.isNational) Icons.Filled.Public else Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(preset.title.uppercase(), fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = BroadcastWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(preset.subtitle, style = MaterialTheme.typography.bodySmall, color = BroadcastMuted, maxLines = 2)
                            }
                        }
                    }
                }
            }

            // Your Selected Team Card
            item {
                Surface(
                    color = StadiumSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, StadiumBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        userTeam?.let {
                            ClubCrest(it.shortCode, it.primaryHex, it.secondaryHex, size = 54.dp, customCrestPath = it.customCrestPath)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("YOUR TEAM • ${selectedPreset.title.uppercase()}", fontFamily = JetBrainsMono, fontSize = 9.sp, color = TrophyGold)
                            Text(userTeam?.name ?: "Pick a team", style = MaterialTheme.typography.headlineMedium, color = BroadcastWhite, maxLines = 1)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                userTeam?.let { RatingBadge(it.overallRating) }
                                Text(userTeam?.confederation ?: "", fontFamily = JetBrainsMono, fontSize = 10.sp, color = BroadcastMuted)
                            }
                        }
                        OutlinedButton(onClick = { pickingTeam = true }) { Text("CHANGE") }
                    }
                }
            }

            // Interactive Knockout Bracket Roadmap (QF -> SF -> FINAL)
            item {
                SectionHeader("Knockout Bracket", "Win 3 matches to lift the trophy")
                Spacer(Modifier.height(8.dp))
                val roundLabels = listOf("QUARTER-FINAL", "SEMI-FINAL", "GRAND FINAL")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    roundLabels.forEachIndexed { idx, label ->
                        val opp = bracketOpponents.getOrNull(idx)
                        val isCurrent = idx == roundIndex
                        val isWon = idx < roundIndex
                        val accent = when {
                            isWon -> PitchElectric
                            isCurrent -> TrophyGold
                            else -> StadiumBorder
                        }
                        Surface(
                            color = if (isCurrent) StadiumSurfaceElevated else StadiumSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(if (isCurrent) 2.dp else 1.dp, accent),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$label ${if (isWon) "• WON ✓" else if (isCurrent) "• NEXT" else ""}",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        color = if (isWon) PitchElectric else if (isCurrent) TrophyGold else BroadcastMuted,
                                    )
                                    Text(
                                        text = "${userTeam?.name ?: "YOU"}  vs  ${opp?.name ?: "TBD"}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BroadcastWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isCurrent && userTeam != null && opp != null) {
                                    Button(
                                        onClick = {
                                            roundIndex = (roundIndex + 1).coerceAtMost(3)
                                            onPlayMatch(
                                                MatchConfig(
                                                    mode = MatchMode.FRIENDLY,
                                                    homeTeamId = userTeam!!.id,
                                                    awayTeamId = opp.id,
                                                    stadiumName = "${selectedPreset.title} Arena",
                                                    weather = if (idx == 2) WeatherCondition.NIGHT else settings.defaultWeather,
                                                    cameraAngle = settings.defaultCamera,
                                                    difficulty = settings.defaultDifficulty,
                                                    durationMinutes = settings.defaultDurationMinutes,
                                                ),
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = StadiumDeep),
                                        modifier = Modifier.testTag("btn_play_tournament_round"),
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("PLAY", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (roundIndex >= 3) {
                item {
                    Surface(
                        color = TrophyGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(2.dp, TrophyGold),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(44.dp))
                            Text("${selectedPreset.title.uppercase()} CHAMPION!", fontFamily = BarlowCondensed, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = TrophyGold)
                            Button(onClick = { roundIndex = 0 }) { Text("PLAY NEW BRACKET") }
                        }
                    }
                }
            }
        }
    }

    if (pickingTeam) {
        TeamPickerSheet(
            title = "Select ${selectedPreset.title} Team",
            clubs = if (selectedPreset.isNational) emptyList() else eligibleTeams,
            nations = if (selectedPreset.isNational) eligibleTeams else emptyList(),
            customTeams = emptyList(),
            onDismiss = { pickingTeam = false },
            onSelect = {
                userTeam = it
                pickingTeam = false
            },
        )
    }
}
